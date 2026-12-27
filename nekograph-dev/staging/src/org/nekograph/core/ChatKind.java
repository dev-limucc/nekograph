package org.nekograph.core;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

/** The kinds of chats an option can be limited to. */
public final class ChatKind {

    public static final int USER = 1, GROUP = 2, SUPERGROUP = 4, CHANNEL = 8, BOT = 16;
    public static final int ALL = USER | GROUP | SUPERGROUP | CHANNEL | BOT;
    /** In the order of the bits. */
    public static final int[] NAMES = {R.string.NekoTabUser, R.string.NekoTabGroup, R.string.NekoKindSupergroup, R.string.NekoTabChannel, R.string.NekoTabBot};

    private ChatKind() {
    }

    /** 0 while the chat is not loaded. */
    public static int of(int account, long dialogId) {
        final MessagesController mc = MessagesController.getInstance(account);
        if (DialogObject.isEncryptedDialog(dialogId)) return USER;
        if (DialogObject.isUserDialog(dialogId)) {
            final TLRPC.User user = mc.getUser(dialogId);
            return user == null ? 0 : UserObject.isBot(user) ? BOT : USER;
        }
        final TLRPC.Chat chat = mc.getChat(-dialogId);
        if (chat == null) return 0;
        return !ChatObject.isChannel(chat) ? GROUP : chat.megagroup ? SUPERGROUP : CHANNEL;
    }

    public static int nameOf(int kind) {
        return NAMES[Integer.numberOfTrailingZeros(kind)];
    }

    public static boolean isAdmin(int account, long dialogId) {
        return DialogObject.isChatDialog(dialogId) && ChatObject.hasAdminRights(MessagesController.getInstance(account).getChat(-dialogId));
    }
}
