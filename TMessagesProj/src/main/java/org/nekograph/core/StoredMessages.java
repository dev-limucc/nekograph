package org.nekograph.core;

import android.text.TextUtils;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Messages as they are stored on the phone; nothing is asked from the server. */
public final class StoredMessages {

    public interface Check {
        boolean fits(TLRPC.Message message, SQLiteCursor row) throws Exception;
    }

    /** So many rows are read at a time: sending and the chat list wait for the same thread. */
    private static final int PIECE = 2000;

    private StoredMessages() {
    }

    /** For a query: the table with the messages of a chat, or of one topic of it, and what its rows have to meet. */
    public static String messages(long dialog, long topic) {
        return (topic == 0 ? "messages_v2" : "messages_topics") + rows(dialog, topic);
    }

    /** The same for the gaps between them. */
    public static String holes(long dialog, long topic) {
        return (topic == 0 ? "messages_holes" : "messages_holes_topics") + rows(dialog, topic);
    }

    private static String rows(long dialog, long topic) {
        return " WHERE uid = " + dialog + (topic == 0 ? "" : " AND topic_id = " + topic);
    }

    /** Where a list goes on: behind this message. */
    public static final class Place {
        public int id = Integer.MAX_VALUE;
        public boolean more = true;
        private int date = Integer.MAX_VALUE;
        private long dialog = Long.MAX_VALUE;
    }

    /**
     * The next part of a long list, newest first: so many of its rows are read, and those that fit are handed over on the main thread. After each part the thread of the storage is free again.
     * columns begin with data, mid, uid, date; where is what the rows of the table have to meet.
     */
    public static void part(int account, String columns, String table, String where, Place place, int count, Check check, Consumer<List<TLRPC.Message>> then) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        final long self = UserConfig.getInstance(account).getClientUserId();
        storage.getStorageQueue().postRunnable(() -> {
            // which ones they are says the index alone; without that the contents of all others would be read and sorted too
            final String order = " ORDER BY date DESC, mid DESC, uid DESC", behind = "(" + place.date + ", " + place.id + ", " + place.dialog + ")";
            final String query = "SELECT " + columns + " FROM " + table + " WHERE rowid IN(SELECT rowid FROM " + table + " WHERE " + where + " AND date <= " + place.date + " AND (date, mid, uid) < " + behind + order + " LIMIT " + count + ")" + order;
            final List<TLRPC.Message> found = new ArrayList<>();
            int read = 0;
            SQLiteCursor row = null;
            try {
                row = storage.getDatabase().queryFinalized(query);
                while (row.next()) {
                    read++;
                    place.id = row.intValue(1);
                    place.dialog = row.longValue(2);
                    place.date = row.intValue(3);
                    final TLRPC.Message m = parse(row, self);
                    if (m != null && check.fits(m, row)) found.add(m);
                }
                place.more = read == count;
            } catch (Exception e) {
                FileLog.e(e);
                // one broken message does not hide those behind it
                place.more = read > 0;
            } finally {
                if (row != null) row.dispose();
            }
            AndroidUtilities.runOnUIThread(() -> then.accept(found));
        });
    }

    /** The query gives data, mid, uid, date first. Stops after limit fitting ones; then runs on the main thread, with everybody named in them known. */
    public static void load(int account, String query, int limit, Check check, Consumer<List<TLRPC.Message>> then) {
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            final List<TLRPC.Message> found = list(account, query, limit, check);
            AndroidUtilities.runOnUIThread(() -> Peers.load(account, Collections.emptyList(), found, () -> then.accept(found)));
        });
    }

    /** The same query at once, on the thread of the storage. */
    public static List<TLRPC.Message> list(int account, String query, int limit, Check check) {
        final long self = UserConfig.getInstance(account).getClientUserId();
        final List<TLRPC.Message> found = new ArrayList<>();
        SQLiteCursor row = null;
        try {
            row = MessagesStorage.getInstance(account).getDatabase().queryFinalized(query);
            while (found.size() < limit && row.next()) {
                final TLRPC.Message m = parse(row, self);
                if (m != null && check.fits(m, row)) found.add(m);
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (row != null) row.dispose();
        }
        return found;
    }

    /**
     * Every sent message since a moment, oldest first, without keeping any. rows is the table and what its rows have to meet; own leaves out what others wrote.
     * take answers whether to go on. It runs on the thread of the storage, and so does done after the last message.
     */
    public static void each(int account, String rows, int since, boolean own, Predicate<TLRPC.Message> take, Runnable done) {
        piece(account, rows, since, 0, own, take, done);
    }

    private static void piece(int account, String rows, int since, int after, boolean own, Predicate<TLRPC.Message> take, Runnable done) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        final long self = UserConfig.getInstance(account).getClientUserId();
        storage.getStorageQueue().postRunnable(() -> {
            int read = 0, date = since, id = after;
            boolean more;
            SQLiteCursor row = null;
            try {
                row = storage.getDatabase().queryFinalized("SELECT data, mid, uid, date, out FROM " + rows + " AND mid > 0 AND date >= ? AND (date > ? OR mid > ?) ORDER BY date, mid LIMIT " + PIECE, since, since, after);
                while (row.next()) {
                    read++;
                    date = row.intValue(3);
                    id = row.intValue(1);
                    if (own && row.intValue(4) == 0) continue;
                    final TLRPC.Message m = parse(row, self);
                    if (m != null && !take.test(m)) return;
                }
                more = read == PIECE;
            } catch (Exception e) {
                FileLog.e(e);
                // one broken message does not hide those after it
                more = read > 0;
            } finally {
                if (row != null) row.dispose();
            }
            if (more) piece(account, rows, date, id, own, take, done);
            else done.run();
        });
    }

    /** On the thread of the storage. null when it is not stored. */
    public static TLRPC.Message find(int account, long dialog, int id) {
        SQLiteCursor row = null;
        try {
            row = MessagesStorage.getInstance(account).getDatabase().queryFinalized("SELECT data, mid, uid, date FROM messages_v2 WHERE uid = ? AND mid = ?", dialog, id);
            return row.next() ? parse(row, UserConfig.getInstance(account).getClientUserId()) : null;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        } finally {
            if (row != null) row.dispose();
        }
    }

    /** On the thread of the storage: the first number of every row. */
    public static Set<Integer> numbers(int account, String query) {
        final Set<Integer> found = new HashSet<>();
        SQLiteCursor row = null;
        try {
            row = MessagesStorage.getInstance(account).getDatabase().queryFinalized(query);
            while (row.next()) found.add(row.intValue(0));
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (row != null) row.dispose();
        }
        return found;
    }

    /**
     * On the thread of the storage: messages that this phone knows only from their notifications, with the text that was in there. Their notes for a restart are taken away.
     * chat: the channel, or 0 for all other chats, whose messages are numbered together.
     */
    public static List<TLRPC.Message> takeNoticed(int account, long chat, Collection<Integer> ids) {
        final String where = " FROM unread_push_messages WHERE is_reaction=0 AND mid IN(" + TextUtils.join(",", ids) + ")";
        final Set<Long> chats = new HashSet<>();
        final List<TLRPC.Message> found = list(account, "SELECT data, mid, uid, date, topicId, fm" + where + (chat == 0 ? "" : " AND uid=" + chat), ids.size(), (m, row) -> {
            if (chat == 0 && m.peer_id instanceof TLGen_Peer_peerChannel) return false;
            chats.add(m.dialog_id);
            complete(m, row.longValue(4));
            // the same: it only says that something has happened
            return !TextUtils.isEmpty(m.message) && !m.message.equals(row.stringValue(5));
        });
        if (chats.isEmpty()) return found;
        try {
            MessagesStorage.getInstance(account).getDatabase().executeFast("DELETE" + where + " AND uid IN(" + TextUtils.join(",", chats) + ")").stepThis().dispose();
        } catch (Exception e) {
            FileLog.e(e);
        }
        return found;
    }

    /** A push leaves out what a message needs to stand in a chat. */
    private static void complete(TLRPC.Message m, long topic) {
        // the top bit is only a sign of the push code
        m.flags &= Integer.MAX_VALUE;
        m.mentioned = m.media_unread = false;
        if (topic <= 0 || topic > Integer.MAX_VALUE) return;
        m.reply_to = new TLRPC.TL_messageReplyHeader();
        m.reply_to.flags |= 2 | 16;
        m.reply_to.forum_topic = true;
        m.reply_to.reply_to_msg_id = m.reply_to.reply_to_top_id = (int) topic;
        m.flags |= 8;
    }

    private static TLRPC.Message parse(SQLiteCursor row, long self) throws Exception {
        final NativeByteBuffer data = row.byteBufferValue(0);
        if (data == null) return null;
        final TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
        if (m != null) {
            m.readAttachPath(data, self);
            m.id = row.intValue(1);
            m.dialog_id = row.longValue(2);
            m.date = row.intValue(3);
        }
        data.reuse();
        return m;
    }
}
