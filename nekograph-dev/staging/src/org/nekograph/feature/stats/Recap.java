package org.nekograph.feature.stats;

import static org.telegram.messenger.LocaleController.formatString;

import org.nekograph.core.Peers;
import org.nekograph.core.ServerMessages;
import org.nekograph.core.StoredMessages;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.lock.Locks;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

/** One month over all chats: private ones with both sides, groups with what I wrote myself. */
final class Recap {

    /** Until this day the month before is the one to look at. */
    private static final int FIRST_DAYS = 5;

    /** Chats whose messages of this month are not all on this phone. */
    final List<Long> missing = new ArrayList<>();
    /** By person: the messages of both sides. */
    final Map<Long, Integer> people = new HashMap<>();
    /** null until {@link #add}. */
    Count sum;
    /** So many chats are counted. */
    int all;
    /** cut: chats further down in the list are not loaded. searched: a group was completed by Telegram, which finds only what stands under my name. */
    boolean cut, searched;
    volatile boolean stopped;

    private final int account, from, to;
    private final Map<Long, Count> chats = new HashMap<>();
    /** By group: what I wrote there without my name. */
    private final Map<Long, Count> masked = new HashMap<>();

    /** month counts from the year 0. */
    Recap(int account, int month) {
        this.account = account;
        from = start(month);
        to = start(month + 1);
    }

    static int month(Calendar of) {
        return of.get(Calendar.YEAR) * 12 + of.get(Calendar.MONTH);
    }

    /** The month that is shown first. */
    static int first(Calendar now) {
        return month(now) - (now.get(Calendar.DAY_OF_MONTH) <= FIRST_DAYS ? 1 : 0);
    }

    /** The second in which a month begins on this phone. */
    static int start(int month) {
        final Calendar start = Calendar.getInstance();
        start.clear();
        start.set(month / 12, month % 12, 1);
        return (int) (start.getTimeInMillis() / 1000);
    }

    /** Both run on the main thread: step with the number of chats that are done, then after the last one. */
    void count(IntConsumer step, Runnable then) {
        final MessagesController controller = MessagesController.getInstance(account);
        // a small archive comes with the chat list and is never asked for by itself
        cut = isCut(account, 0, from) || controller.dialogs_dict.get(DialogObject.makeFolderDialogId(1)) != null && !controller.isServerDialogsEndReached(1) && isCut(account, 1, from);
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final List<Long> dialogs = new ArrayList<>();
            SQLiteCursor row = null;
            try {
                row = storage.getDatabase().queryFinalized("SELECT did FROM dialogs WHERE date >= ?", from);
                while (row.next()) {
                    final long dialog = row.longValue(0);
                    if (DialogObject.isUserDialog(dialog) || DialogObject.isChatDialog(dialog)) dialogs.add(dialog);
                }
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (row != null) row.dispose();
            }
            Peers.load(account, dialogs, Collections.emptyList(), () -> {
                dialogs.removeIf(dialog -> !fits(account, dialog));
                all = dialogs.size();
                Kept.whenLoaded(account, () -> count(dialogs, 0, step, then));
            });
        });
    }

    /** Own talks with people and groups; nothing that is locked or hidden. */
    static boolean fits(int account, long dialog) {
        final MessagesController controller = MessagesController.getInstance(account);
        if (Locks.isGuarded(account, dialog)) return false;
        if (dialog < 0) {
            final TLGen_Chat chat = controller.getChat(-dialog);
            return chat != null && !ChatObject.isChannelAndNotMegaGroup(chat);
        }
        final TLGen_User user = controller.getUser(dialog);
        return !UserObject.isDeleted(user) && !UserObject.isBot(user) && !UserObject.isUserSelf(user) && !UserObject.isReplyUser(dialog)
                && !UserObject.isService(dialog) && dialog != UserObject.VERIFY && !MessagesController.isSupportUser(user);
    }

    /** Whether chats with messages since then can be missing: this phone knows only those that the list, or the archive as folder 1, has loaded, the newest first. */
    static boolean isCut(int account, int folder, int since) {
        final long[] end = UserConfig.getInstance(account).getDialogLoadOffsets(folder);
        final long date = end[UserConfig.i_dialogsLoadOffsetDate];
        return end[UserConfig.i_dialogsLoadOffsetId] != Integer.MAX_VALUE && (date <= 0 || date > since);
    }

    /** I wrote it as an anonymous admin or as a channel. */
    private boolean isMasked(TLRPC.Message m) {
        return m.dialog_id < 0 && MessageObject.getFromChatId(m) != UserConfig.getInstance(account).getClientUserId();
    }

    private void count(List<Long> dialogs, int done, IntConsumer step, Runnable then) {
        if (stopped) return;
        AndroidUtilities.runOnUIThread(done == dialogs.size() ? then : () -> step.accept(done));
        if (done == dialogs.size()) return;
        final long dialog = dialogs.get(done);
        final Source source = new Source(account, dialog, 0);
        final Count count = new Count(account, true), other = new Count(account, true);
        StoredMessages.each(account, source.messages() + " AND date < " + to, from, dialog < 0, m -> {
            (isMasked(m) ? other : count).add(m);
            return !stopped;
        }, () -> {
            chats.put(dialog, count);
            if (other.all() > 0) masked.put(dialog, other);
            if (Missing.of(source, from, to).any()) missing.add(dialog);
            count(dialogs, done + 1, step, then);
        });
    }

    /** Adds up the chats, without those that were locked or hidden meanwhile. */
    void add() {
        chats.keySet().removeIf(dialog -> Locks.isGuarded(account, dialog));
        masked.keySet().retainAll(chats.keySet());
        missing.removeIf(dialog -> Locks.isGuarded(account, dialog));
        people.clear();
        sum = new Count(account, true);
        chats.forEach((dialog, count) -> {
            sum.add(count);
            if (dialog > 0 && count.all() > 0) people.put(dialog, count.all());
        });
        masked.values().forEach(sum::add);
    }

    /** A chat in it has been locked or hidden. */
    boolean isOutdated() {
        for (long dialog : chats.keySet()) if (Locks.isGuarded(account, dialog)) return true;
        return false;
    }

    /** Asks Telegram for the chats that are not complete, one after the other. One that it refuses stays not complete. */
    void complete(Walk walk, Runnable then) {
        complete(walk, new ArrayList<>(missing), 0, then);
    }

    private void complete(Walk walk, List<Long> dialogs, int done, Runnable then) {
        if (done == dialogs.size()) {
            then.run();
            return;
        }
        walk.say(formatString(R.string.NekoRecapChats, done + 1, dialogs.size()), done, dialogs.size());
        final Long dialog = dialogs.get(done);
        final Count count = new Count(account, true);
        final Runnable next = () -> complete(walk, dialogs, done + 1, then);
        walk.go(dialog, before -> request(dialog, before), got -> {
            for (TLRPC.Message m : got.messages) if (m.date >= from && m.date < to && !isMasked(m)) count.add(m);
            return !got.messages.isEmpty() && got.messages.get(got.messages.size() - 1).date >= from;
        }, () -> {
            chats.put(dialog, count);
            searched |= ChatObject.isChannel(-dialog, account);
            missing.remove(dialog);
            next.run();
        }, next);
    }

    /** Telegram looks for one member only in groups, so a private chat is read from the end of the month back. */
    org.telegram.tgnet.TLMethod<?> request(long dialog, int before) {
        if (dialog < 0) {
            final TLMethod_messages_search search = ServerMessages.ofMember(account, dialog, UserConfig.getInstance(account).getClientUserId(), new TLGen_MessagesFilter_inputMessagesFilterEmpty(), before, Source.PAGE);
            search.min_date = from - 1;
            search.max_date = to;
            return search;
        }
        final TLMethod_messages_getHistory history = ServerMessages.all(account, dialog, before, Source.PAGE);
        if (before == 0 && to < ConnectionsManager.getInstance(account).getCurrentTime()) history.offset_date = to;
        return history;
    }
}
