package org.nekograph.feature.chatlist;

import static org.telegram.messenger.LocaleController.getString;

import androidx.collection.LongSparseArray;

import org.nekograph.core.Setting;
import org.nekograph.design.Pages;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.tlgen.*;
import org.telegram.ui.Components.SwipeGestureSettingsView;

import java.util.ArrayList;

/** Small switches for the chat list. */
public final class ListLook {

    public static final Setting downloads = Setting.toggle("list_downloads", R.string.NekoListDownloads, false).info(R.string.NekoListDownloadsInfo);
    public static final Setting stories = Setting.toggle("list_stories", R.string.NekoListStories, true);
    public static final Setting cleared = Setting.toggle("list_cleared", R.string.NekoListCleared, true).info(R.string.NekoListClearedInfo).onChange(ListLook::clearedChanged);
    public static final Setting noContacts = Setting.toggle("list_no_contacts", R.string.NekoListNoContacts, false).info(R.string.NekoListNoContactsInfo);
    public static final Setting swipe = Setting.toggle("list_swipe", R.string.NekoListSwipe, true).info(R.string.NekoListSwipeInfo);
    public static final Setting archiveInTabs = Setting.toggle("list_archive_in_tabs", R.string.NekoListArchiveInTabs, true).onChange(ListLook::sortAgain);
    public static final Setting topicsAsMessages = Setting.toggle("topics_as_messages", R.string.NekoTopicsAsMessages, false);
    public static final Setting topicsBeside = Setting.toggle("topics_beside_chats", R.string.NekoTopicsBeside, true);
    public static final Setting avatarRadius = Setting.slider("list_avatar_radius", R.string.NekoAvatarRadius, 28, 1, 32).onChange(Pages::rebuild);
    public static final Setting avatarSize = Setting.slider("list_avatar_size", R.string.NekoAvatarSize, 52, 0, 72).onChange(Pages::rebuild);
    public static final Setting avatarMargin = Setting.slider("list_avatar_margin", R.string.NekoAvatarMargin, 11, 0, 18).onChange(Pages::rebuild);

    private ListLook() {
    }

    /** Without tabs the swipe to the next folder archives too. */
    public static boolean archivesBySwipe(int account) {
        final int action = SharedConfig.getChatSwipeAction(account);
        return action == SwipeGestureSettingsView.SWIPE_GESTURE_ARCHIVE || action == SwipeGestureSettingsView.SWIPE_GESTURE_FOLDERS;
    }

    /** The last messages that are loaded have the line in them, and a row does not look at its message again while it is the same one. */
    private static void clearedChanged() {
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (!UserConfig.getInstance(account).isClientActivated()) continue;
            final LongSparseArray<ArrayList<MessageObject>> last = MessagesController.getInstance(account).dialogMessage;
            for (int i = 0; i < last.size(); i++) {
                if (last.valueAt(i) == null) continue;
                for (MessageObject m : last.valueAt(i)) {
                    if (m != null && m.messageOwner.action instanceof TLGen_MessageAction_messageActionHistoryClear) m.messageText = clearedText();
                }
            }
        }
        Pages.rebuild();
    }

    public static String clearedText() {
        return cleared.on() ? getString(R.string.HistoryCleared) : "";
    }

    private static void sortAgain() {
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (!UserConfig.getInstance(account).isClientActivated()) continue;
            MessagesController.getInstance(account).sortDialogs(null);
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload);
        }
    }

    /** A hidden archive stays where Telegram hides it, above all chats. */
    public static void addArchive(MessagesController controller, MessagesController.DialogFilter[] tabs) {
        final TLGen_Dialog archive = controller.dialogs_dict.get(DialogObject.makeFolderDialogId(1));
        if (archive == null || !archiveInTabs.on() || SharedConfig.archiveHidden || controller.getDialogs(1).isEmpty()) return;
        for (int i = 0; i < tabs.length; i++) {
            if (tabs[i] != null && (i == 0 || tabs[i] != tabs[0])) tabs[i].dialogs.add(0, archive);
        }
    }
}
