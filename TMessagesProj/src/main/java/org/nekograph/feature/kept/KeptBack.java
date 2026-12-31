package org.nekograph.feature.kept;

import android.database.Cursor;
import android.text.TextUtils;

import org.nekograph.core.NekoDb;
import org.nekograph.core.StoredMessages;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The kept messages in Telegram's own tables: writes those that were only in a notification or went when the tables were emptied, and takes away what ends with a message. */
final class KeptBack {

    private KeptBack() {
    }

    /** On the thread of the storage. It comes into its chat like every new message, so the list of chats, the counter and the notification agree. */
    static void arrive(int account, TLRPC.Message m) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        final TLGen_Chat chat = m.dialog_id < 0 ? storage.getChat(-m.dialog_id) : null;
        final boolean listed = !StoredMessages.numbers(account, "SELECT 1 FROM dialogs WHERE did=" + m.dialog_id).isEmpty();
        // a topic would take it for its last message, and about a chat that is not in the list the server would be asked
        if (!listed || m.reply_to != null || ChatObject.isForum(chat) || ChatObject.isMonoForum(chat)) {
            store(account, m.dialog_id, Collections.singletonList(m), false);
            return;
        }
        m.unread = true;
        storage.putMessages(new ArrayList<>(Collections.singletonList(m)), true, false, false, 0, 0, 0);
        showLast(account, Collections.singletonList(m));
    }

    /**
     * On the thread of the storage. A page of the history has come from the server and is about to be stored: kept messages of this stretch that are not on the phone any more
     * are put back. Not earlier: without the history around them the chat would look as if it was loaded. type, max and topic: as in MessagesStorage.putMessages.
     */
    static void restore(int account, List<TLRPC.Message> page, long dialog, int type, int max, long topic) {
        final Set<Integer> lost = Kept.deletedIn(account, dialog);
        final int[] known = lost.isEmpty() ? null : stretch(page, type, max);
        if (known == null) return;
        final String messages = StoredMessages.messages(dialog, topic), holes = StoredMessages.holes(dialog, topic);
        lost.removeIf(id -> id < known[0]);
        if (type == MessagesController.LOAD_BACKWARD && !lost.isEmpty() && Collections.max(lost) > known[1] && isEnd(account, messages, holes, known[1])) known[1] = Integer.MAX_VALUE;
        lost.removeIf(id -> id > known[1]);
        // an empty message, by its first four bytes, has taken the place of a kept one
        if (!lost.isEmpty()) lost.removeAll(StoredMessages.numbers(account, "SELECT mid FROM " + messages + " AND mid IN(" + TextUtils.join(",", lost) + ") AND substr(data, 1, 4)<>x'84CAA690'"));
        if (lost.isEmpty()) return;
        final int newest = page.isEmpty() ? max : Math.max(max, newest(page));
        NekoDb.queue.postRunnable(() -> read(account, dialog, topic, lost, newest));
    }

    private static void read(int account, long dialog, long topic, Set<Integer> lost, int newest) {
        final List<TLRPC.Message> back = new ArrayList<>();
        final Set<Integer> traces = new HashSet<>(lost);
        boolean last = false;
        try (Cursor c = NekoDb.db().rawQuery("SELECT data FROM kept_message WHERE user_id=" + UserConfig.getInstance(account).getClientUserId() + " AND dialog_id=" + dialog + " AND kind=1 AND data IS NOT NULL AND msg_id IN(" + TextUtils.join(",", lost) + ")", null)) {
            while (c.moveToNext()) {
                final TLRPC.Message m = NekoDb.unpack(c.getBlob(0), dialog);
                if (m == null) continue;
                traces.remove(m.id);
                if (Kept.isOver(account, m) || topic != 0 && MessageObject.getTopicId(account, m, true) != topic) continue;
                last |= topic == 0 && m.id > newest;
                back.add(m);
            }
        } catch (Exception e) {
            FileLog.e(e);
            return;
        }
        // only the bin was left of them, and there is no message any more that could show it
        if (topic == 0) Kept.forgetTraces(account, dialog, traces);
        if (!back.isEmpty()) store(account, dialog, back, last);
    }

    /** The first and the last id between which the phone has everything after this page, by the rules of MessagesStorage.putMessages; null: it says nothing. */
    static int[] stretch(List<TLRPC.Message> page, int type, int max) {
        final boolean fromEnd = max == 0 && type != MessagesController.LOAD_AROUND_DATE && type != MessagesController.LOAD_FORWARD;
        if (page.isEmpty()) {
            if (fromEnd) return new int[]{1, Integer.MAX_VALUE};
            return type == MessagesController.LOAD_BACKWARD ? new int[]{1, max} : null;
        }
        int oldest = Integer.MAX_VALUE, newest = newest(page);
        for (TLRPC.Message m : page) oldest = Math.min(oldest, m.id);
        if (type == MessagesController.LOAD_BACKWARD) newest = Math.max(newest, max);
        else if (type == MessagesController.LOAD_FORWARD) oldest = Math.min(oldest, Math.max(max, 1));
        else if (fromEnd) newest = Integer.MAX_VALUE;
        return new int[]{oldest, newest};
    }

    private static int newest(List<TLRPC.Message> page) {
        int newest = 0;
        for (TLRPC.Message m : page) newest = Math.max(newest, m.id);
        return newest;
    }

    /** Nothing is stored after this message and no gap is known there. */
    private static boolean isEnd(int account, String messages, String holes, int id) {
        return StoredMessages.numbers(account, "SELECT mid FROM " + messages + " AND mid>" + id + " LIMIT 1").isEmpty() && StoredMessages.numbers(account, "SELECT start FROM " + holes + " AND end>" + id + " LIMIT 1").isEmpty();
    }

    /** Like old history: nothing is counted and no gap is closed. last: one of them is the newest of the chat. */
    private static void store(int account, long dialog, List<TLRPC.Message> messages, boolean last) {
        final TLGen_messages_Messages_messages page = new TLGen_messages_Messages_messages();
        for (TLRPC.Message m : messages) {
            m.unread = m.media_unread = false;
            page.messages.add(m);
        }
        MessagesStorage.getInstance(account).putMessages(page, dialog, -1, 0, false, 0, 0);
        if (last) showLast(account, messages);
    }

    /** On the main thread. The server does not have these messages any more: they are not pinned in their chat and give it no keyboard. */
    static void detach(int account, long dialog, Collection<Integer> ids) {
        final TLGen_ChatFull group = MessagesController.getInstance(account).getChatFull(-dialog);
        if (group != null && ids.contains(group.pinned_msg_id)) group.pinned_msg_id = 0;
        final TLGen_UserFull person = MessagesController.getInstance(account).getUserFull(dialog);
        if (person != null && ids.contains(person.pinned_msg_id)) person.pinned_msg_id = 0;
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        final String chat = " WHERE uid=" + dialog;
        storage.getStorageQueue().postRunnable(() -> {
            final ArrayList<Integer> pinned = new ArrayList<>(StoredMessages.numbers(account, "SELECT mid FROM chat_pinned_v2" + chat + " UNION SELECT pinned FROM " + (dialog < 0 ? "chat_settings_v2" : "user_settings") + " WHERE uid=" + Math.abs(dialog)));
            pinned.retainAll(ids);
            if (!pinned.isEmpty()) storage.updatePinnedMessages(dialog, pinned, false, -1, 0, false, null);
            final ArrayList<Integer> keyboards = new ArrayList<>(StoredMessages.numbers(account, "SELECT mid FROM bot_keyboard" + chat + " UNION SELECT mid FROM bot_keyboard_topics" + chat));
            keyboards.retainAll(ids);
            if (keyboards.isEmpty()) return;
            final String gone = chat + " AND mid IN(" + TextUtils.join(",", keyboards) + ")";
            final Set<Integer> topics = StoredMessages.numbers(account, "SELECT 0 FROM bot_keyboard" + gone + " UNION SELECT tid FROM bot_keyboard_topics" + gone);
            try {
                storage.getDatabase().executeFast("DELETE FROM bot_keyboard" + gone).stepThis().dispose();
                storage.getDatabase().executeFast("DELETE FROM bot_keyboard_topics" + gone).stepThis().dispose();
            } catch (Exception e) {
                FileLog.e(e);
            }
            final MediaDataController memory = MediaDataController.getInstance(account);
            memory.clearBotKeyboard(null, keyboards);
            // it does not know the numbers of a supergroup
            for (int topic : topics) memory.clearBotKeyboard(MessagesStorage.TopicKey.of(dialog, topic), null);
        });
    }

    /** The row of the chat in the list. */
    private static void showLast(int account, List<TLRPC.Message> messages) {
        final ArrayList<Integer> ids = new ArrayList<>();
        for (TLRPC.Message m : messages) ids.add(m.id);
        final TLRPC.Message one = messages.get(0);
        MessagesStorage.getInstance(account).updateDialogsWithDeletedMessages(one.dialog_id, one.peer_id.channel_id, ids, null);
    }
}
