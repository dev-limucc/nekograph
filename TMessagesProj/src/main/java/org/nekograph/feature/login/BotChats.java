package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.nekograph.core.Peers;
import org.nekograph.core.StoredMessages;
import org.nekograph.design.Progress;
import org.nekograph.feature.lock.Locks;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** The private chats of a bot as this phone has them, the newest first. Locked and hidden ones are never among them. */
final class BotChats {

    /** What the chats to delete have in common. */
    enum Filter { COMMANDS, STOPPED, BEFORE }

    /** So many are looked at in one go: sending and the chat list wait for the same thread. */
    private static final int PIECE = 200;
    private static final String LAST = "SELECT m.data, m.mid, m.uid, m.date FROM dialogs d INNER JOIN messages_v2 m ON m.uid = d.did AND m.mid = d.last_mid WHERE m.out = 0 AND d.did IN (";
    /** Most chats have answers of the bot, and need no longer look. */
    private static final String UNANSWERED = " AND NOT EXISTS (SELECT 1 FROM messages_v2 o WHERE o.uid = d.did AND o.out = 1)";

    private final int account;
    private final Filter filter;
    private final Progress progress;
    private final Consumer<Map<Long, Integer>> then;
    private final MessagesStorage storage;
    private final Map<Long, Integer> chats = new LinkedHashMap<>();

    private BotChats(int account, Filter filter, Progress progress, Consumer<Map<Long, Integer>> then) {
        this.account = account;
        this.filter = filter;
        this.progress = progress;
        this.then = then;
        storage = MessagesStorage.getInstance(account);
    }

    /** then runs on the main thread, once the people are known: the fitting chats with the time of their last message. */
    static void find(int account, Filter filter, int until, Progress progress, Consumer<Map<Long, Integer>> then) {
        final BotChats search = new BotChats(account, filter, progress, then);
        search.storage.getStorageQueue().postRunnable(() -> search.start(until));
    }

    /** With the time of their last message. On the thread that the database belongs to. */
    static Map<Long, Integer> all(SQLiteDatabase database, int account, int until) throws Exception {
        final Map<Long, Integer> chats = new LinkedHashMap<>();
        final long self = UserConfig.getInstance(account).getClientUserId();
        final SQLiteCursor row = database.queryFinalized("SELECT did, date FROM dialogs WHERE did > 0 AND date <= ? ORDER BY date DESC", until);
        try {
            while (row.next()) {
                final long id = row.longValue(0);
                if (DialogObject.isUserDialog(id) && id != self && !Locks.isGuarded(account, id)) chats.put(id, row.intValue(1));
            }
        } finally {
            row.dispose();
        }
        return chats;
    }

    /** A second connection for the disk thread: reading much then stops nobody. */
    static SQLiteDatabase open(int account) throws Exception {
        return new SQLiteDatabase(MessagesStorage.getInstance(account).getDatabaseFiles().get(0).getPath());
    }

    /** On the thread of the storage: new rows of the table of chats come into the chat list. */
    static void show(int account) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.resetAllUnreadCounters(false);
        storage.getDialogs(0, 0, 100, false);
    }

    private void start(int until) {
        try {
            chats.putAll(all(storage.getDatabase(), account, until));
        } catch (Exception e) {
            FileLog.e(e);
        }
        if (filter == Filter.BEFORE) finish();
        else check(new ArrayList<>(chats.keySet()), 0);
    }

    private void check(List<Long> all, int from) {
        final int to = Math.min(all.size(), from + PIECE);
        final List<Long> part = all.subList(from, to);
        final Set<Long> fitting = new HashSet<>();
        final String query = LAST + TextUtils.join(",", part) + ")" + (filter == Filter.COMMANDS ? UNANSWERED : "");
        for (TLRPC.Message last : StoredMessages.list(account, query, PIECE, (m, row) -> is(m, "/stop") || filter == Filter.COMMANDS && is(m, "/start"))) {
            if (filter == Filter.STOPPED || onlyCommands(last.dialog_id)) fitting.add(last.dialog_id);
        }
        for (long id : part) if (!fitting.contains(id)) chats.remove(id);
        if (to == all.size()) {
            finish();
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (progress.stopped) return;
            progress.say(getString(R.string.Loading), to, all.size());
            storage.getStorageQueue().postRunnable(() -> check(all, to));
        });
    }

    /** A message that cannot be read counts as another one: what is deleted does not come back. */
    private boolean onlyCommands(long chat) {
        try {
            final Integer stored = storage.getDatabase().executeInt("SELECT COUNT(*) FROM messages_v2 WHERE uid = ?", chat);
            return stored != null && stored == StoredMessages.list(account, "SELECT data, mid, uid, date FROM messages_v2 WHERE uid = " + chat, stored, (m, row) -> is(m, "/start") || is(m, "/stop")).size();
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    /** A link can add a word to the command. */
    private static boolean is(TLRPC.Message m, String command) {
        final String text = m.out || m.message == null ? "" : m.message.trim().toLowerCase(Locale.US);
        return text.equals(command) || text.startsWith(command + " ");
    }

    private void finish() {
        Peers.load(account, chats.keySet(), Collections.emptyList(), () -> {
            // nobody could tell whose chat it is
            chats.keySet().removeIf(id -> MessagesController.getInstance(account).getUser(id) == null);
            then.accept(chats);
        });
    }
}
