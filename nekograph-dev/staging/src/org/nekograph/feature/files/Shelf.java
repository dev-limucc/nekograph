package org.nekograph.feature.files;

import org.nekograph.core.Peers;
import org.nekograph.core.ServerMessages;
import org.nekograph.core.StoredMessages;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** The rows of one tab, newest first, loaded page by page: what the phone has stored, of one chat then what is older, or all that one member sent. */
final class Shelf {

    static final int ALL = 0, DOWNLOADED = 1;
    /** The last one is how the other phone of a secret chat knows a message: without it a message is deleted here only. */
    private static final String COLUMNS = "data, mid, uid, date, (SELECT r.random_id FROM randoms_v2 r WHERE r.mid = media_v4.mid AND r.uid = media_v4.uid)";
    private static final int PAGE = 50, ENOUGH = 12, MOST = 800;

    final MediaKind kind;
    final ArrayList<MessageObject> rows = new ArrayList<>();
    private final int account;
    private final long member;
    private final Consumer<Shelf> changed;
    private long dialog;
    private int filter, round;
    private StoredMessages.Place place;
    private String query = "";
    private boolean more, loading;
    /** The next page comes from Telegram. */
    private boolean asking;

    Shelf(int account, long member, MediaKind kind, Consumer<Shelf> changed) {
        this.account = account;
        this.member = member;
        this.kind = kind;
        this.changed = changed;
    }

    /** Everything of a chat; dialog 0 is all chats. */
    void show(long dialog) {
        this.dialog = dialog;
        filter = ALL;
        query = "";
        start();
    }

    /** The page has gone: an answer that is still on its way means nothing, and nothing more is asked. */
    void close() {
        round++;
    }

    /** Only some of the same chat, as far as this kind has a filter and a search. */
    void narrow(int filter, String text) {
        final int wanted = kind.hasFilter() ? filter : ALL;
        final String words = kind.hasSearch() ? text.trim().toLowerCase(Locale.getDefault()) : "";
        if (wanted == this.filter && words.equals(query)) return;
        this.filter = wanted;
        query = words;
        start();
    }

    private void start() {
        round++;
        place = new StoredMessages.Place();
        more = true;
        loading = false;
        asking = member != 0;
        load();
    }

    boolean isLoading() {
        return loading;
    }

    void load() {
        if (loading || !more) return;
        loading = true;
        final int at = round;
        final boolean first = place.id == Integer.MAX_VALUE;
        if (asking) {
            ask(new ArrayList<>(), at, first);
            return;
        }
        final String of = "uid " + (dialog == 0 ? "!= 0" : "= " + dialog) + " AND type = " + kind.stored;
        // one chat down to the first gap; what is downloaded is stored here anyway
        final boolean[] older = {dialog != 0 && filter != DOWNLOADED && !DialogObject.isEncryptedDialog(dialog)};
        if (older[0]) MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> older[0] = !isWhole(of));
        read(new ArrayList<>(), of + (older[0] ? " AND mid >= IFNULL((SELECT MAX(end) FROM media_holes_v2 WHERE " + of + "), 0)" : ""), older, PAGE, at, first);
    }

    /** Part by part until a page is full. Every chat waits for the thread of the storage, so the files are looked for on another one, and nothing more is read once nobody waits for it. */
    private void read(List<TLRPC.Message> found, String where, boolean[] older, int count, int at, boolean first) {
        StoredMessages.part(account, COLUMNS, "media_v4", where, place, count, (m, row) -> {
            if (DialogObject.isEncryptedDialog(m.dialog_id)) m.random_id = row.longValue(4);
            return fits(m) && matches(m);
        }, part -> MediaFile.disk.postRunnable(() -> {
            part.removeIf(m -> !isWanted(m));
            AndroidUtilities.runOnUIThread(() -> {
                if (at != round) return;
                found.addAll(part);
                if (place.more && found.size() < PAGE) {
                    read(found, where, older, Math.min(2 * count, MOST), at, first);
                    return;
                }
                asking = older[0] && !place.more;
                more = asking || place.more;
                Peers.load(account, Collections.emptyList(), found, () -> MediaFile.disk.postRunnable(() -> {
                    final List<MessageObject> ready = objects(found);
                    AndroidUtilities.runOnUIThread(() -> {
                        if (at != round) return;
                        add(ready, first);
                        if (asking) load();
                        changed.accept(this);
                    });
                }));
            });
        }));
    }

    /** On the thread of the storage: Telegram has nothing that is not stored here. */
    private boolean isWhole(String of) {
        return !StoredMessages.numbers(account, "SELECT 1 FROM media_holes_v2 WHERE " + of + " GROUP BY uid HAVING MAX(end) = 1").isEmpty()
                || !StoredMessages.numbers(account, "SELECT 1 FROM media_counts_v2 WHERE " + of + " AND count = 0 AND old = 0").isEmpty();
    }

    private void ask(List<MessageObject> found, int at, boolean first) {
        final TLMethod_messages_search search = ServerMessages.ofMember(account, dialog, member, kind.onServer.get(), place.id == Integer.MAX_VALUE ? 0 : place.id, PAGE);
        search.q = query;
        ServerMessages.load(account, dialog, search, got -> MediaFile.disk.postRunnable(() -> {
            final List<TLRPC.Message> fitting = new ArrayList<>(got);
            fitting.removeIf(m -> !fits(m) || !isWanted(m));
            final List<MessageObject> ready = objects(fitting);
            AndroidUtilities.runOnUIThread(() -> {
                if (at != round) return;
                found.addAll(ready);
                more = !got.isEmpty();
                if (more) place.id = got.get(got.size() - 1).id;
                if (more && filter != ALL && found.size() < ENOUGH) {
                    ask(found, at, first);
                    return;
                }
                add(found, first);
                changed.accept(this);
            });
        }));
    }

    /** Not on the main thread: each of them looks for its file. */
    private List<MessageObject> objects(List<TLRPC.Message> found) {
        final List<MessageObject> objects = new ArrayList<>();
        for (TLRPC.Message m : found) objects.add(new MessageObject(account, m, false, true));
        return objects;
    }

    private void add(List<MessageObject> found, boolean first) {
        loading = false;
        if (first) rows.clear();
        rows.addAll(found);
    }

    private boolean fits(TLRPC.Message m) {
        return kind.fits.test(m) && !Locks.covers(account, MessageObject.getDialogId(m));
    }

    /** Reads the disk. */
    private boolean isWanted(TLRPC.Message m) {
        return filter == ALL || (MediaFile.onPhone(new MessageObject(account, m, false, false)).file() != null) == (filter == DOWNLOADED);
    }

    private boolean matches(TLRPC.Message m) {
        if (query.isEmpty()) return true;
        final TLRPC.Document document = MessageObject.getDocument(m);
        final String name = document == null ? "" : FileLoader.getDocumentFileName(document) + " " + MessageObject.getMusicTitle(document, true) + " " + MessageObject.getMusicAuthor(document, true);
        return (m.message + " " + name).toLowerCase(Locale.getDefault()).contains(query);
    }
}
