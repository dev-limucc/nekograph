package org.nekograph.feature.notify;

import static org.telegram.messenger.LocaleController.getString;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.collection.LongSparseArray;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import org.nekograph.core.Setting;
import org.nekograph.feature.chatmenu.ChatSettings;
import org.nekograph.feature.lock.Viewers;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.AutoMessageHeardReceiver;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.DispatchQueue2;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.PopupReplyReceiver;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.PopupNotificationActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the notifications of Telegram show and offer. */
public final class Notices {

    public static final Setting invert = Setting.toggle("notifications_invert", R.string.NekoNtInvert, true).info(R.string.NekoNtInvertInfo).onChange(Notices::rebuild);
    public static final Setting themed = Setting.toggle("notice_theme_color", R.string.NekoNtColor, false).info(R.string.NekoNtColorInfo).onChange(Notices::rebuild);
    public static final Setting inlineReply = Setting.toggle("notifications_inline_reply", R.string.NekoNtInline, true).info(R.string.NekoNtInlineInfo).onChange(Notices::rebuild);
    public static final Setting directReply = Setting.toggle("notifications_direct_reply", R.string.NekoNtReply, true).info(R.string.NekoNtReplyInfo).onChange(Notices::rebuild);
    public static final Setting directRead = Setting.toggle("notifications_direct_read", R.string.NekoNtRead, true).info(R.string.NekoNtReadInfo).onChange(Notices::rebuild);
    public static final Setting popupRead = Setting.toggle("notifications_popup_read", R.string.NekoNtPopupRead, false).info(R.string.NekoNtPopupReadInfo);

    private static final String READ = "neko_read", AGAIN = "neko_again";

    private Notices() {
    }

    /** Of the icon and the name of the app in a notification. */
    public static int color() {
        return themed.on() ? Theme.getColor(Theme.key_featuredStickers_addButton) | 0xff000000 : 0xff11acfa;
    }

    /** Those on the screen get the new look at once. */
    public static void rebuild() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) NotificationsController.getInstance(a).showNotifications();
        }
    }

    /** Puts the lines into the summary; they come newest first. */
    public static void fill(NotificationCompat.InboxStyle style, List<String> lines) {
        if (!invert.on()) Collections.reverse(lines);
        for (String line : lines) style.addLine(line);
    }

    /** true: no notifications for single chats, and those on the screen go away. */
    public static boolean onlySummary(NotificationManagerCompat manager, LongSparseArray<Integer> shown) {
        if (inlineReply.on()) return false;
        for (int i = 0; i < shown.size(); i++) manager.cancel(shown.valueAt(i));
        shown.clear();
        return true;
    }

    /** Buttons under the summary; the notifications of single chats have their own. */
    public static void buttons(NotificationCompat.Builder b, int account, boolean canReply) {
        if (inlineReply.on()) return;
        final Context context = ApplicationLoader.applicationContext;
        // Android 6 gets the button of Telegram
        if (canReply && directReply.on() && Build.VERSION.SDK_INT >= 24) {
            final Intent reply = new Intent(context, PopupNotificationActivity.class).putExtra("force", true).putExtra("currentAccount", account)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
            b.addAction(R.drawable.ic_ab_reply, getString(R.string.Reply), PendingIntent.getActivity(context, account, reply, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        if (!directRead.on()) return;
        final Map<Long, Integer> newest = new HashMap<>();
        for (MessageObject m : NotificationsController.getInstance(account).getPushMessagesSnapshot()) {
            if (m.getId() > 0 && !m.isStoryPush && !m.isStoryReactionPush) newest.merge(m.getDialogId(), m.getId(), Math::max);
        }
        if (newest.isEmpty()) return;
        final long[] dialogs = newest.keySet().stream().mapToLong(d -> d).toArray();
        final Intent read = new Intent(context, PopupReplyReceiver.class).setAction(READ).putExtra("currentAccount", account)
                .putExtra("dialogs", dialogs).putExtra("ids", Arrays.stream(dialogs).mapToInt(newest::get).toArray());
        b.addAction(R.drawable.msg_markread, getString(R.string.MarkAsRead), PendingIntent.getBroadcast(context, account, read, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    }

    /** The "Read" button: every chat of the notification. */
    public static boolean read(Context context, int account, Intent intent) {
        if (!READ.equals(intent.getAction())) return false;
        final long[] dialogs = intent.getLongArrayExtra("dialogs");
        final int[] ids = intent.getIntArrayExtra("ids");
        for (int i = 0; i < dialogs.length; i++) {
            new AutoMessageHeardReceiver().onReceive(context, new Intent().putExtra("dialog_id", dialogs[i]).putExtra("max_id", ids[i]).putExtra("currentAccount", account));
        }
        return true;
    }

    /**
     * The reply window was opened by the notification itself: since Android 12 a receiver may not open it.
     * @return false when the app may have started just for it and still reads what is unread; "again" comes after that, once
     */
    public static boolean fillReplies(int account, Intent intent, Runnable again) {
        final NotificationsController nc = NotificationsController.getInstance(account);
        final ArrayList<MessageObject> all = new ArrayList<>();
        nc.popupReplyMessages = all;
        if (AndroidUtilities.needShowPasscode() || SharedConfig.isWaitingForPasscodeEnter) return true;
        for (MessageObject m : nc.getPushMessagesSnapshot()) {
            final boolean pin = m.messageOwner.mentioned && m.messageOwner.action instanceof TLGen_MessageAction_messageActionPinMessage;
            final boolean channel = m.messageOwner.peer_id.channel_id != 0 && !m.isSupergroup();
            if (!pin && !channel && !DialogObject.isEncryptedDialog(m.getDialogId()) && !ChatSettings.isReadOnly(account, m.getDialogId()) && !Viewers.staysInside(m)) all.add(0, m);
        }
        if (!all.isEmpty() || intent.getBooleanExtra(AGAIN, false)) return true;
        intent.putExtra(AGAIN, true);
        final DispatchQueue2 storage = MessagesStorage.getInstance(account).getStorageQueue();
        // the database opens, then it is read, then the screen's thread hands it to that of the notifications
        storage.postRunnable(() -> storage.postRunnable(() -> AndroidUtilities.runOnUIThread(() ->
                NotificationsController.notificationsQueue.postRunnable(() -> AndroidUtilities.runOnUIThread(again)))));
        return false;
    }

    /** A message stands in the popup window. */
    public static void shown(MessageObject m) {
        if (m == null || !popupRead.on()) return;
        MessagesController.getInstance(m.currentAccount).markDialogAsRead(m.getDialogId(), m.getId(), Math.max(0, m.getId()), m.messageOwner.date, true, 0, 0, true, 0);
    }
}
