package org.nekograph.core;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** People and chats that are in the database but maybe not in memory yet. */
public final class Peers {

    private Peers() {
    }

    /** The chat that a group was before it became a supergroup: its messages stand on the same page. 0 when it was none. */
    public static long older(int account, long dialog) {
        final TLGen_ChatFull info = dialog < 0 ? MessagesController.getInstance(account).getChatFull(-dialog) : null;
        return info == null ? 0 : -info.migrated_from_chat_id;
    }

    /** then runs on the main thread, once the chats themselves and everybody named in the messages are known. */
    public static void load(int account, Collection<Long> dialogs, Collection<TLRPC.Message> messages, Runnable then) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final ArrayList<Long> userIds = new ArrayList<>(), chatIds = new ArrayList<>(), emoji = new ArrayList<>();
            final Set<Integer> secretIds = new HashSet<>();
            for (long id : dialogs) {
                if (DialogObject.isEncryptedDialog(id)) secretIds.add(DialogObject.getEncryptedChatId(id));
                else (id > 0 ? userIds : chatIds).add(Math.abs(id));
            }
            for (TLRPC.Message m : messages) {
                if (DialogObject.isEncryptedDialog(m.dialog_id)) secretIds.add(DialogObject.getEncryptedChatId(m.dialog_id));
                MessagesStorage.addUsersAndChatsFromMessage(m, userIds, chatIds, emoji);
            }
            final ArrayList<TLGen_User> users = new ArrayList<>();
            final ArrayList<TLGen_Chat> chats = new ArrayList<>();
            final ArrayList<TLRPC.EncryptedChat> secrets = new ArrayList<>();
            try {
                if (!secretIds.isEmpty()) storage.getEncryptedChatsInternal(TextUtils.join(",", secretIds), secrets, userIds);
                if (!userIds.isEmpty()) storage.getUsersInternal(userIds, users);
                if (!chatIds.isEmpty()) storage.getChatsInternal(TextUtils.join(",", chatIds), chats);
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> {
                MessagesController.getInstance(account).putUsers(users, true);
                MessagesController.getInstance(account).putChats(chats, true);
                MessagesController.getInstance(account).putEncryptedChats(secrets, true);
                then.run();
            });
        });
    }
}
