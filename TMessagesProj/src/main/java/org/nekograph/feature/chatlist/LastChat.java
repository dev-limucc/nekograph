package org.nekograph.feature.chatlist;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import org.nekograph.core.Setting;
import org.nekograph.feature.lock.HiddenAccounts;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ChatActivity;

/** A start from the icon of the app leads into the chat that was used last. Back goes to the list. */
public final class LastChat {

    public static final Setting on = Setting.toggle("open_last_chat", R.string.NekoLastChat, false).info(R.string.NekoLastChatInfo).keywords("start launch continue");

    private static final String KEY = "neko_last_chat";

    private LastChat() {
    }

    /** Beside the place in each chat that Telegram remembers. All of it goes when the account logs out. */
    private static SharedPreferences marks(int account) {
        return MessagesController.getNotificationsSettings(account);
    }

    /** The chat is on the screen. */
    public static void seen(ChatActivity chat) {
        if (on.on() && canReturn(chat)) marks(chat.getCurrentAccount()).edit().putLong(KEY, chat.getDialogId()).apply();
    }

    private static boolean canReturn(ChatActivity chat) {
        if (chat.getChatMode() != ChatActivity.MODE_DEFAULT || chat.isThreadChat() || chat.isTopic || chat.isReport() || chat.isInsideContainer || chat.isInPreviewMode() || chat.isInBubbleMode()) return false;
        final int account = chat.getCurrentAccount();
        final long dialog = chat.getDialogId();
        if (DialogObject.isEncryptedDialog(dialog) || ChatObject.isForum(account, dialog) || ChatObject.isMonoForum(account, dialog) || Locks.isGuarded(account, dialog)) return false;
        return dialog > 0 || !ChatObject.isNotInChat(chat.getCurrentChat());
    }

    /** The chat was left or deleted. */
    public static void forget(int account, long dialog) {
        if (marks(account).getLong(KEY, 0) == dialog) marks(account).edit().remove(KEY).apply();
    }

    /** Makes of such a start the one by which a notification opens its chat. A window that comes back has its own pages. */
    public static void lead(int account, Intent start, Bundle saved) {
        if (!on.on() || saved != null || start.getData() != null || !Intent.ACTION_MAIN.equals(start.getAction()) || !start.hasCategory(Intent.CATEGORY_LAUNCHER)) return;
        final long dialog = marks(account).getLong(KEY, 0);
        if (dialog == 0 || Locks.isGuarded(account, dialog) || !HiddenAccounts.isShown(account)) return;
        start.setAction("com.tmessages.openchat").putExtra(dialog > 0 ? "userId" : "chatId", Math.abs(dialog));
    }
}
