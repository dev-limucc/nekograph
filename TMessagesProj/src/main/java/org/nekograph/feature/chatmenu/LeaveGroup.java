package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;

import org.nekograph.design.Ask;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

/** Leaving a basic group that stays in the list, and coming back alone. No other kind of chat lets somebody in again like that. */
public final class LeaveGroup {

    /** Who left the usual way has deleted the chat: that one must not come back into the list. */
    private static final String LEFT = "neko_left_groups";

    private LeaveGroup() {
    }

    static boolean isBasic(TLGen_Chat group) {
        return group instanceof TLGen_Chat_chat && !group.deactivated && !group.kicked && group.migrated_to == null;
    }

    static boolean canLeave(TLGen_Chat group) {
        return isBasic(group) && !group.left;
    }

    /** The group has been left, nobody was removed from it. */
    public static boolean canReturn(ChatActivity page) {
        final TLGen_Chat group = page.getCurrentChat();
        return isBasic(group) && group.left && page.getChatMode() == ChatActivity.MODE_DEFAULT && !page.isReport() && !page.isThreadChat();
    }

    /** Whether the list drops this group because the user is not in it. Any thread. */
    public static boolean isGone(int account, TLGen_Chat group) {
        final boolean out = ChatObject.isNotInChat(group);
        if (!isBasic(group)) return out;
        final boolean marked = marks().getBoolean(key(account, group.id), false);
        if (marked && !out) mark(account, group.id, false);
        return out && !marked;
    }

    private static void mark(int account, long id, boolean left) {
        final SharedPreferences.Editor marks = marks().edit();
        (left ? marks.putBoolean(key(account, id), true) : marks.remove(key(account, id))).apply();
    }

    private static SharedPreferences marks() {
        return ApplicationLoader.applicationContext.getSharedPreferences(LEFT, Context.MODE_PRIVATE);
    }

    private static String key(int account, long id) {
        return UserConfig.getInstance(account).getClientUserId() + "_" + id;
    }

    static void ask(ChatActivity page) {
        final TLGen_Chat group = page.getCurrentChat();
        if (!canLeave(group)) return;
        Ask.confirm(page, getString(R.string.NekoLeaveReturn), getString(R.string.NekoLeaveReturnInfo), getString(R.string.LeaveMegaMenu), true, () -> leave(page, group.id));
    }

    /** Only the leaving itself: neither the chat nor what was written there is deleted. */
    private static void leave(ChatActivity page, long id) {
        final MessagesController controller = page.getMessagesController();
        final TLMethod_messages_deleteChatUser request = new TLMethod_messages_deleteChatUser();
        request.chat_id = id;
        request.user_id = new TLGen_InputUser_inputUserSelf();
        page.getConnectionsManager().sendRequest(request, (answer, error) -> {
            if (!(answer instanceof TLGen_Updates)) {
                AndroidUtilities.runOnUIThread(() -> BulletinFactory.of(page).showForError(error));
                return;
            }
            final TLGen_Updates updates = (TLGen_Updates) answer;
            mark(page.getCurrentAccount(), id, true);
            controller.processUpdates(updates, false);
            AndroidUtilities.runOnUIThread(() -> {
                controller.putUsers(updates.users, false);
                controller.putChats(updates.chats, false);
                changed(page);
            });
        }, ConnectionsManager.RequestFlagInvokeAfter);
    }

    /** The bar at the bottom of a group that was left has been tapped. */
    public static boolean askToReturn(ChatActivity page) {
        if (!canReturn(page)) return false;
        final long id = page.getCurrentChat().id;
        Ask.confirm(page, getString(R.string.NekoReturnGroup), getString(R.string.NekoReturnGroupInfo), getString(R.string.OK), false, () ->
                page.getMessagesController().addUserToChat(id, page.getUserConfig().getCurrentUser(), 0, null, page, () -> {
                    mark(page.getCurrentAccount(), id, false);
                    changed(page);
                }));
        return true;
    }

    private static void changed(ChatActivity page) {
        page.getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_CHAT);
    }
}
