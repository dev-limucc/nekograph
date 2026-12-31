package org.nekograph.feature.input;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.view.View;

import org.nekograph.Hook;
import org.nekograph.feature.send.SendConfirm;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagePreviewParams;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.MessagePreviewView;

/** What is typed as it will look in the chat, with the ways to send it underneath: one more tab of Telegram's preview. */
public final class SendPreview {

    /** Comes after the tabs of {@link MessagePreviewView} for the answer, the forwarded messages and the link. */
    public static final int TAB = 3;

    private SendPreview() {
    }

    public static void item(ItemOptions options, ChatActivityEnterView field, ChatActivity chat) {
        // a draft of Telegram's editor for long texts takes the place of the field
        if (chat == null || field.getFieldText() == null || field.getEditField().getVisibility() != View.VISIBLE) return;
        options.add(R.drawable.neko_preview, getString(R.string.NekoMessagePreview), () -> {
            close(field);
            if (field.getFieldText() != null) open(chat);
        });
    }

    private static void open(ChatActivity chat) {
        final boolean alone = chat.messagePreviewParams == null;
        if (alone) chat.messagePreviewParams = new MessagePreviewParams(chat.getCurrentEncryptedChat() != null, chat.isPeerNoForwards(), ChatObject.isMonoForum(chat.getCurrentChat()));
        chat.openForwardingPreview(TAB);
        // for the chat it means that something is attached to the next message
        if (alone) chat.messagePreviewParams = null;
    }

    /** The menu of the held send button. */
    static void close(ChatActivityEnterView field) {
        if (field.messageSendPreview == null) return;
        field.messageSendPreview.dismiss(false);
        field.messageSendPreview = null;
    }

    /** Puts the tab behind the others and tells its place. */
    public static int tab(MessagePreviewView.TabsView tabs) {
        tabs.addTab(TAB, getString(R.string.NekoMessagePreviewTab));
        return tabs.tabs.size() - 1;
    }

    /** The message of the tab, made like Telegram's message for the preview of a link. */
    private static MessagePreviewParams.Messages message(ChatActivity chat, MessagePreviewParams shown) {
        final MessagePreviewParams own = new MessagePreviewParams(false, false, false);
        final CharSequence text = Hook.look(chat.getChatActivityEnterView().getEditField().getTextToUse());
        own.webpageTop = shown.webpageTop;
        own.updateLink(chat.getCurrentAccount(), shown.webpage, TextUtils.isEmpty(text) ? " " : text, shown.replyMessage == null ? null : shown.replyMessage.messages.get(0), shown.quote, null);
        final TLRPC.MessageMedia link = own.linkMessage.previewMessages.get(0).messageOwner.media;
        if (link != null) {
            link.force_small_media = shown.webpageSmall;
            link.force_large_media = !shown.webpageSmall;
        }
        return own.linkMessage;
    }

    public static MessagePreviewParams.Messages fill(ActionBarPopupWindow.ActionBarPopupWindowLayout menu, ChatActivity chat, MessagePreviewParams shown, MessagePreviewView view) {
        final ChatActivityEnterView field = chat.getChatActivityEnterView();
        final TLGen_User user = chat.getCurrentUser();
        final boolean self = UserObject.isUserSelf(user);
        add(menu, chat, view, R.drawable.msg_send, R.string.Send, () -> field.getSendButton().callOnClick());
        if (chat.canScheduleMessage()) {
            // the keyboard comes back first, it would not open behind the question
            add(menu, chat, view, R.drawable.msg_calendar2, self ? R.string.SetReminder : R.string.ScheduleMessage, () -> AndroidUtilities.runOnUIThread(() ->
                    AlertsCreator.createScheduleDatePickerDialog(chat.getParentActivity(), chat.getDialogId(), field::nekoSend, chat.getResourceProvider()), 270));
            // Telegram waits only for people whose last visit it knows exactly
            if (!self && user != null && !user.bot && user.status instanceof TLGen_UserStatus_userStatusOffline) {
                add(menu, chat, view, R.drawable.msg_online, R.string.SendWhenOnline, () -> field.nekoSend(true, 0x7FFFFFFE, 0));
            }
        }
        if (!self && field.getSlowModeTimer() == null) add(menu, chat, view, SendConfirm.soundIcon(), SendConfirm.soundName(), () -> field.nekoSend(false, 0, 0));
        ((ActionBarMenuSubItem) menu.getItemAt(0)).updateSelectorBackground(true, false);
        ((ActionBarMenuSubItem) menu.getItemAt(menu.getItemsCount() - 1)).updateSelectorBackground(menu.getItemsCount() == 1, true);
        return message(chat, shown);
    }

    private static void add(ActionBarPopupWindow.ActionBarPopupWindowLayout menu, ChatActivity chat, MessagePreviewView view, int icon, int title, Runnable send) {
        ActionBarMenuItem.addItem(menu, icon, getString(title), false, chat.getResourceProvider()).setOnClickListener(v -> {
            view.dismiss(true);
            send.run();
        });
    }
}
