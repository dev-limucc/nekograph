package org.nekograph.feature.kept;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.TextUtils;
import android.util.SparseArray;

import androidx.collection.LongSparseArray;

import org.nekograph.core.NekoDb;
import org.nekograph.core.OpenChats;
import org.nekograph.core.Peers;
import org.nekograph.core.Setting;
import org.nekograph.core.StoredMessages;
import org.nekograph.core.UserMap;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.select.ChatSelection;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Messages that somebody deleted stay in their chat, and the earlier texts of edited ones are kept. Only what this phone had already; never from secret chats. */
public final class Kept {

    static final int DELETED = 1, EDITED = 2;
    /** So many deleted messages are kept whole, of one chat and of all; the older ones only keep their bin. */
    private static final int CHAT_MAX = 500, ALL_MAX = 20_000;
    /** Earlier texts of one message. */
    private static final int TEXTS_MAX = 20;
    /** So many are deleted from the phone at once. */
    private static final int PIECE = 1000;
    private static final String STORED = "SELECT data, mid, uid, date FROM messages_v2 WHERE ";

    public static final Setting deleted = Setting.toggle("keep_deleted", R.string.NekoKeepDeleted, true).wasOff().info(R.string.NekoKeepDeletedInfo).keywords("anti delete recall trash");
    public static final Setting edits = Setting.toggle("keep_edits", R.string.NekoKeepEdits, true).wasOff().info(R.string.NekoKeepEditsInfo).keywords("history changed text");
    public static final Setting list = Setting.open("kept_list", R.string.NekoKeptTitle, page -> page.presentFragment(KeptPage.deleted(0))).icon(R.drawable.msg_delete);

    /** By chat and message: DELETED, EDITED or both. */
    private static final UserMap<Long, Map<Integer, Integer>> MARKS = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT dialog_id, msg_id, kind FROM kept_message WHERE user_id=?", new String[]{"" + user})) {
            while (c.moveToNext()) mark(into, c.getLong(0), c.getInt(1), c.getInt(2));
        }
    });

    private Kept() {
    }

    // region marks

    private static void mark(Map<Long, Map<Integer, Integer>> marks, long dialog, int id, int kind) {
        marks.computeIfAbsent(dialog, k -> new ConcurrentHashMap<>()).merge(id, kind, (a, b) -> a | b);
    }

    /** All accounts are there: the first chat that is opened shows its bins at once. */
    public static void start() {
        MARKS.listen(account -> OpenChats.gone(account, Kept::isDeleted));
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (UserConfig.getInstance(account).isClientActivated()) MARKS.of(account);
        }
    }

    /** Runs on the main thread, once the marks of the account are known. */
    public static void whenLoaded(int account, Runnable run) {
        MARKS.of(account);
        NekoDb.queue.postRunnable(() -> AndroidUtilities.runOnUIThread(run));
    }

    /** A chat is opened. */
    public static void opened(int account, long dialog) {
        whenLoaded(account, () -> {
            if (!hasDeleted(account, dialog)) return;
            KeptFiles.putBack(account, dialog);
            KeptBack.detach(account, dialog, deletedIn(account, dialog));
        });
    }

    private static boolean isMarked(int account, long dialog, int id, int kind) {
        final Map<Integer, Integer> chat = MARKS.of(account).get(dialog);
        return chat != null && (chat.getOrDefault(id, 0) & kind) != 0;
    }

    /** Stories, scheduled messages and quick replies have numbers of their own. */
    private static boolean isMarked(MessageObject m, int kind) {
        return m.messageOwner != null && !m.isStory() && !m.scheduled && !m.isQuickReply() && isMarked(m.currentAccount, m.getDialogId(), m.getRealId(), kind);
    }

    public static boolean isDeleted(int account, long dialog, int id) {
        return isMarked(account, dialog, id, DELETED);
    }

    public static boolean isDeleted(MessageObject m) {
        return isMarked(m, DELETED);
    }

    public static boolean wasEdited(MessageObject m) {
        return isMarked(m, EDITED);
    }

    public static boolean isAnyDeleted(List<MessageObject> messages) {
        for (MessageObject m : messages) if (isDeleted(m)) return true;
        return false;
    }

    public static boolean isAnyDeleted(int account, long dialog, Collection<Integer> ids) {
        for (int id : ids) if (isDeleted(account, dialog, id)) return true;
        return false;
    }

    /** A kept message is translated by its text, others by their numbers: they cannot go in one request. */
    public static boolean isOtherKind(MessageObject m, Collection<Integer> waiting) {
        return !waiting.isEmpty() && isDeleted(m) != isAnyDeleted(m.currentAccount, m.getDialogId(), waiting);
    }

    /** One message with its album, or all that are selected: is there nothing left to delete for others? */
    public static boolean areAllDeleted(MessageObject one, MessageObject.GroupedMessages group, SparseArray<MessageObject>[] selected) {
        for (MessageObject m : one == null && group == null ? ChatSelection.all(selected) : MessageMenu.messages(one, group)) if (!isDeleted(m)) return false;
        return true;
    }

    /** The messages of these pages have numbers of their own. */
    private static boolean isApart(int mode) {
        return mode == ChatActivity.MODE_SCHEDULED || mode == ChatActivity.MODE_QUICK_REPLIES || mode == ChatActivity.MODE_WELCOME_MESSAGES;
    }

    /** The server is not asked about it any more. */
    public static boolean isGone(int account, long dialog, int id, int mode) {
        return !isApart(mode) && isDeleted(account, dialog, id);
    }

    private static boolean hasAny(int account, long dialog, int kind) {
        final Map<Integer, Integer> chat = MARKS.of(account).get(dialog);
        if (chat == null) return false;
        for (int marks : chat.values()) if ((marks & kind) != 0) return true;
        return false;
    }

    public static boolean hasDeleted(int account, long dialog) {
        return hasAny(account, dialog, DELETED);
    }

    public static boolean hasTexts(int account, long dialog) {
        return hasAny(account, dialog, EDITED);
    }

    /** Every chat that something was kept of. */
    static Set<Long> chats(int account) {
        return MARKS.of(account).keySet();
    }

    static Set<Integer> deletedIn(int account, long dialog) {
        final Map<Integer, Integer> chat = MARKS.of(account).get(dialog);
        if (chat == null) return Collections.emptySet();
        final Set<Integer> ids = new HashSet<>();
        for (Map.Entry<Integer, Integer> e : chat.entrySet()) if ((e.getValue() & DELETED) != 0) ids.add(e.getKey());
        return ids;
    }

    // endregion
    // region deleted messages

    /** Others deleted these messages; the key is the channel or 0. @return what the app has to delete at once */
    public static LongSparseArray<ArrayList<Integer>> onDelete(int account, LongSparseArray<ArrayList<Integer>> gone) {
        if (gone == null || !deleted.on()) return gone;
        for (int i = 0; i < gone.size(); i++) keep(account, gone.keyAt(i), gone.valueAt(i));
        return null;
    }

    /** The same from a push, while the app is closed. @return whether it is done */
    public static boolean onPushDelete(int account, List<Integer> ids, long channel) {
        if (!deleted.on() || ids.isEmpty()) return false;
        keep(account, -channel, ids);
        return true;
    }

    /** The server was asked for stored messages again: those that it does not have any more are kept, nothing takes their place. */
    public static void onReload(int account, List<TLRPC.Message> answer, long dialog, int mode) {
        if (isApart(mode) || DialogObject.isEncryptedDialog(dialog)) return;
        final List<Integer> gone = new ArrayList<>();
        answer.removeIf(m -> {
            if (!(m instanceof TLRPC.TL_messageEmpty)) return false;
            if (isDeleted(account, dialog, m.id)) return true;
            if (deleted.on()) gone.add(m.id);
            return deleted.on();
        });
        if (!gone.isEmpty()) keep(account, ChatObject.isChannel(-dialog, account) ? dialog : 0, gone);
    }

    /** chat: the channel, or 0 for all others, whose messages are numbered together. */
    private static void keep(int account, long chat, List<Integer> ids) {
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            final List<TLRPC.Message> found = StoredMessages.list(account, STORED + (chat == 0 ? "is_channel=0" : "uid=" + chat) + " AND mid IN(" + TextUtils.join(",", ids) + ")", ids.size(), (m, row) -> true);
            final Set<Integer> unknown = new HashSet<>(ids);
            for (TLRPC.Message m : found) unknown.remove(m.id);
            for (TLRPC.Message m : StoredMessages.takeNoticed(account, chat, ids)) {
                if (!unknown.remove(m.id)) continue;
                KeptBack.arrive(account, m);
                found.add(m);
            }
            whenLoaded(account, () -> decide(account, chat, found, unknown));
        });
    }

    /** unknown: the phone has not stored them. */
    private static void decide(int account, long chat, List<TLRPC.Message> found, Set<Integer> unknown) {
        if (!unknown.isEmpty()) takeShown(account, chat, found, unknown);
        final ArrayList<Integer> all = new ArrayList<>(unknown);
        // by chat: the unread number is only counted again in a chat that is named
        final Map<Long, ArrayList<Integer>> gone = new HashMap<>();
        if (!unknown.isEmpty()) gone.put(chat, new ArrayList<>(unknown));
        found.removeIf(m -> {
            final boolean over = m instanceof TLRPC.TL_messageService || m instanceof TLRPC.TL_messageEmpty || isOver(account, m);
            if (!over) return false;
            all.add(m.id);
            gone.computeIfAbsent(m.dialog_id, k -> new ArrayList<>()).add(m.id);
            return true;
        });
        save(account, found, DELETED);
        if (all.isEmpty()) return;
        final LongSparseArray<ArrayList<Integer>> noticed = new LongSparseArray<>();
        noticed.put(chat, all);
        NotificationsController.getInstance(account).removeDeletedMessagesFromNotifications(noticed, false);
        gone.forEach((dialog, ids) -> MessagesController.getInstance(account).deleteMessages(ids, null, null, dialog, 0, true, ChatActivity.MODE_DEFAULT, true));
    }

    /** Comments are never stored, but he may be looking at them. */
    private static void takeShown(int account, long chat, List<TLRPC.Message> found, Set<Integer> unknown) {
        for (MessageObject m : OpenChats.find(account, m -> unknown.contains(m.getId()) && isOf(chat, m))) {
            final TLRPC.Message copy = copy(m);
            if (copy != null && unknown.remove(m.getId())) found.add(copy);
        }
    }

    private static boolean isOf(long chat, MessageObject m) {
        if (m.messageOwner == null || m.messageOwner.realId != 0 || m.scheduled) return false;
        return chat == 0 ? !(m.messageOwner.peer_id instanceof TLGen_Peer_peerChannel) : m.getDialogId() == chat;
    }

    /** A timer of the chat has run out, nobody has deleted it. */
    static boolean isOver(int account, TLRPC.Message m) {
        return m.ttl_period != 0 && m.date + m.ttl_period <= ConnectionsManager.getInstance(account).getCurrentTime() + 60;
    }

    private static TLRPC.Message copy(MessageObject m) {
        return NekoDb.unpack(NekoDb.pack(m.messageOwner), m.getDialogId());
    }

    // endregion
    // region earlier texts

    /** These messages are about to take the place of the old ones on this phone. */
    public static void onEdit(int account, LongSparseArray<ArrayList<MessageObject>> edited) {
        if (edited == null || !edits.on()) return;
        for (int i = 0; i < edited.size(); i++) {
            final Map<Integer, String> texts = new HashMap<>();
            for (MessageObject m : edited.valueAt(i)) texts.put(m.getId(), m.messageOwner.message);
            StoredMessages.load(account, stored(edited.keyAt(i), texts.keySet()), texts.size(), (m, row) -> isOther(m.message, texts.get(m.id)), found -> saveTexts(account, found));
        }
    }

    /** The server has taken an edit from this phone: the new text is stored already, the old one is only in here. */
    public static void onOwnEdit(MessageObject m) {
        if (!edits.on() || m == null || m.messageOwner == null || m.getId() <= 0 || m.scheduled || m.isQuickReply() || DialogObject.isEncryptedDialog(m.getDialogId()) || !isOther(m.previousMessage, m.messageOwner.message)) return;
        final TLRPC.Message old = copy(m);
        if (old == null) return;
        old.message = m.previousMessage;
        old.entities = m.previousMessageEntities == null ? new ArrayList<>() : m.previousMessageEntities;
        old.flags = old.entities.isEmpty() ? old.flags & ~TLRPC.MESSAGE_FLAG_HAS_ENTITIES : old.flags | TLRPC.MESSAGE_FLAG_HAS_ENTITIES;
        if (m.previousMedia != null) {
            old.media = m.previousMedia;
            old.flags |= TLRPC.MESSAGE_FLAG_HAS_MEDIA;
        }
        save(m.currentAccount, new ArrayList<>(Collections.singletonList(old)), EDITED);
    }

    /** On the thread of the storage: a page of the history is about to be stored. The rest as in MessagesStorage.putMessages; -2 is an edit that {@link #onEdit} has seen. */
    public static void onHistory(int account, List<TLRPC.Message> page, long dialog, int type, int max, long topic) {
        if (dialog == 0 || DialogObject.isEncryptedDialog(dialog)) return;
        try {
            if (edits.on() && type != -2) findEdits(account, page, dialog);
            if (deleted.on() && type >= 0) KeptBack.restore(account, page, dialog, type, max, topic);
        } catch (Exception e) {
            // the page has to be stored whatever happens here
            FileLog.e(e);
        }
    }

    /** They were edited while this phone did not listen. */
    private static void findEdits(int account, List<TLRPC.Message> page, long dialog) {
        final Map<Integer, TLRPC.Message> edited = new HashMap<>();
        for (TLRPC.Message m : page) if (m.edit_date != 0) edited.put(m.id, m);
        if (edited.isEmpty()) return;
        final List<TLRPC.Message> old = StoredMessages.list(account, stored(dialog, edited.keySet()), edited.size(), (m, row) -> m.edit_date < edited.get(m.id).edit_date && isOther(m.message, edited.get(m.id).message));
        if (!old.isEmpty()) Peers.load(account, Collections.emptyList(), old, () -> saveTexts(account, old));
    }

    private static String stored(long dialog, Collection<Integer> ids) {
        return STORED + "uid=" + dialog + " AND mid IN(" + TextUtils.join(",", ids) + ")";
    }

    private static boolean isOther(String old, String now) {
        return !TextUtils.isEmpty(old) && !old.equals(now);
    }

    private static void saveTexts(int account, List<TLRPC.Message> old) {
        old.removeIf(m -> {
            final TLGen_User from = MessagesController.getInstance(account).getUser(DialogObject.getPeerDialogId(m.from_id));
            // bots edit all the time to show how far they are
            return from != null && from.bot;
        });
        save(account, old, EDITED);
    }

    // endregion
    // region our table

    /** On the main thread; for deleted ones the marks have to be loaded, because each is kept only once. */
    private static void save(int account, List<TLRPC.Message> messages, int kind) {
        final Map<Long, Map<Integer, Integer>> marks = MARKS.of(account);
        final Set<Integer> ids = new HashSet<>();
        final Map<Long, ArrayList<Integer>> chats = new HashMap<>();
        if (kind == DELETED) messages.removeIf(m -> isMarked(account, m.dialog_id, m.id, DELETED));
        if (messages.isEmpty()) return;
        for (TLRPC.Message m : messages) {
            mark(marks, m.dialog_id, m.id, kind);
            ids.add(m.id);
            chats.computeIfAbsent(m.dialog_id, k -> new ArrayList<>()).add(m.id);
        }
        Collections.sort(messages, (a, b) -> Integer.compare(a.id, b.id));
        final long user = UserConfig.getInstance(account).getClientUserId();
        NekoDb.write(db -> {
            for (TLRPC.Message m : messages) {
                if (kind == EDITED && isNewest(db, user, m)) continue;
                db.execSQL("INSERT INTO kept_message(user_id, dialog_id, msg_id, kind, date, data) VALUES(?,?,?,?,?,?)", new Object[]{user, m.dialog_id, m.id, kind, kind == EDITED ? Math.max(m.date, m.edit_date) : m.date, NekoDb.pack(m)});
                if (kind == EDITED) db.execSQL("DELETE FROM kept_message WHERE id IN(SELECT id FROM kept_message WHERE user_id=" + user + " AND dialog_id=" + m.dialog_id + " AND msg_id=" + m.id + " AND kind=2 ORDER BY id DESC LIMIT -1 OFFSET " + TEXTS_MAX + ")");
            }
            if (kind == EDITED) return;
            for (long chat : chats.keySet()) if (count(marks.get(chat)) > CHAT_MAX) leaveTraces(db, user, " AND dialog_id=" + chat, CHAT_MAX);
            int all = 0;
            for (Map<Integer, Integer> chat : marks.values()) all += count(chat);
            if (all > ALL_MAX) leaveTraces(db, user, "", ALL_MAX);
            KeptFiles.save(account, messages);
        });
        if (kind != DELETED) return;
        OpenChats.gone(account, m -> isDeleted(m) && chats.containsKey(m.getDialogId()) && ids.contains(m.getRealId()));
        chats.forEach((dialog, gone) -> KeptBack.detach(account, dialog, gone));
    }

    /** Is this the text that was saved last? */
    private static boolean isNewest(SQLiteDatabase db, long user, TLRPC.Message m) {
        try (Cursor c = db.rawQuery("SELECT data FROM kept_message WHERE user_id=" + user + " AND dialog_id=" + m.dialog_id + " AND msg_id=" + m.id + " AND kind=2 ORDER BY id DESC LIMIT 1", null)) {
            final TLRPC.Message last = c.moveToFirst() ? NekoDb.unpack(c.getBlob(0), m.dialog_id) : null;
            return last != null && TextUtils.equals(last.message, m.message);
        }
    }

    private static int count(Map<Integer, Integer> chat) {
        int count = 0;
        for (int marks : chat.values()) if ((marks & DELETED) != 0) count++;
        return count;
    }

    /** Only the newest of these stay whole. */
    private static void leaveTraces(SQLiteDatabase db, long user, String chat, int whole) {
        db.execSQL("UPDATE kept_message SET data=NULL WHERE id IN(SELECT id FROM kept_message WHERE user_id=" + user + chat + " AND kind=1 AND data IS NOT NULL ORDER BY id DESC LIMIT -1 OFFSET " + whole + ")");
    }

    /** From this phone, for good. */
    static void remove(int account, long dialog, List<Integer> ids) {
        for (int i = 0; i < ids.size(); i += PIECE) {
            final ArrayList<Integer> piece = new ArrayList<>(ids.subList(i, Math.min(ids.size(), i + PIECE)));
            MessagesController.getInstance(account).deleteMessages(piece, null, null, dialog, 0, false, ChatActivity.MODE_DEFAULT, true);
            forget(account, dialog, piece);
        }
    }

    /** He has deleted these messages himself. */
    public static void forget(int account, long dialog, Collection<Integer> ids) {
        if (dialog == 0 || ids == null || ids.isEmpty()) return;
        final Map<Long, Map<Integer, Integer>> marks = MARKS.of(account);
        final Set<Integer> own = new HashSet<>(ids);
        final long user = UserConfig.getInstance(account).getClientUserId();
        NekoDb.queue.postRunnable(() -> {
            final Map<Integer, Integer> chat = marks.get(dialog);
            if (chat == null || !chat.keySet().removeAll(own)) return;
            NekoDb.write(db -> db.execSQL("DELETE FROM kept_message WHERE user_id=" + user + " AND dialog_id=" + dialog + " AND msg_id IN(" + TextUtils.join(",", own) + ")"));
            KeptFiles.delete(user, dialog, own);
        });
    }

    /** He has deleted a whole topic, or the direct messages of one person to his channel. Call it before they are taken out of the storage. */
    public static void forgetTopic(int account, long dialog, long topic) {
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> forget(account, dialog, StoredMessages.numbers(account, "SELECT mid FROM messages_topics WHERE uid=" + dialog + " AND topic_id=" + topic)));
    }

    /** On the queue of the table: only the bin was left of these messages. Their earlier texts stay. */
    static void forgetTraces(int account, long dialog, Set<Integer> ids) {
        final Map<Integer, Integer> chat = MARKS.of(account).get(dialog);
        if (chat == null || ids.isEmpty()) return;
        for (int id : ids) chat.computeIfPresent(id, (k, marks) -> (marks & ~DELETED) == 0 ? null : marks & ~DELETED);
        NekoDb.write(db -> db.execSQL("DELETE FROM kept_message WHERE user_id=" + UserConfig.getInstance(account).getClientUserId() + " AND dialog_id=" + dialog + " AND kind=" + DELETED + " AND data IS NULL AND msg_id IN(" + TextUtils.join(",", ids) + ")"));
    }

    /** The album that goes with a message, or null when only this kept part of it can be deleted. */
    public static MessageObject.GroupedMessages deletable(MessageObject message, MessageObject.GroupedMessages album, TLGen_Chat chat) {
        if (album == null || !isDeleted(message)) return album;
        for (MessageObject m : album.messages) if (!m.canDeleteMessage(false, chat)) return null;
        return album;
    }

    /** He has deleted the whole chat or its history. */
    public static void forgetChat(int account, long dialog) {
        final Map<Long, Map<Integer, Integer>> marks = MARKS.of(account);
        final long user = UserConfig.getInstance(account).getClientUserId();
        NekoDb.queue.postRunnable(() -> {
            final Map<Integer, Integer> chat = marks.get(dialog);
            if (chat == null || chat.isEmpty()) return;
            chat.clear();
            NekoDb.write(db -> db.execSQL("DELETE FROM kept_message WHERE user_id=" + user + " AND dialog_id=" + dialog));
            KeptFiles.delete(user, dialog, null);
        });
    }

    /** He has logged out of the account himself. */
    public static void forgetAccount(int account) {
        final Map<Long, Map<Integer, Integer>> marks = MARKS.of(account);
        final long user = UserConfig.getInstance(account).getClientUserId();
        NekoDb.queue.postRunnable(() -> {
            marks.clear();
            NekoDb.write(db -> db.execSQL("DELETE FROM kept_message WHERE user_id=" + user));
            KeptFiles.delete(user, 0, null);
        });
    }

    /** Single earlier texts, by their rows. */
    static void removeTexts(int account, long dialog, List<Integer> rows) {
        final Map<Long, Map<Integer, Integer>> marks = MARKS.of(account);
        final long user = UserConfig.getInstance(account).getClientUserId();
        NekoDb.write(db -> {
            db.execSQL("DELETE FROM kept_message WHERE id IN(" + TextUtils.join(",", rows) + ")");
            final Set<Integer> left = new HashSet<>();
            try (Cursor c = db.rawQuery("SELECT DISTINCT msg_id FROM kept_message WHERE user_id=" + user + " AND dialog_id=" + dialog + " AND kind=2", null)) {
                while (c.moveToNext()) left.add(c.getInt(0));
            }
            final Map<Integer, Integer> chat = marks.get(dialog);
            if (chat == null) return;
            chat.replaceAll((id, kinds) -> left.contains(id) ? kinds : kinds & ~EDITED);
            chat.values().removeIf(kinds -> kinds == 0);
        });
    }

    // endregion
}
