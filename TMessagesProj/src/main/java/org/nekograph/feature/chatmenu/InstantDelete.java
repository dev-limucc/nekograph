package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.Cells.ChatActionCell;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.Collections;

/** After one question every tap on a message deletes it, until the chat is left or the entry is chosen again. */
public final class InstantDelete {

    private static final int FILE = 1, ONLY_FILE = 2, FOR_ALL = 4;

    /** The open chat it works in, by its class guid, and what was ticked. */
    private static int chatOn, ticked;

    private InstantDelete() {
    }

    public static boolean isOn(ChatActivity chat) {
        return chat != null && chatOn == chat.getClassGuid();
    }

    static void toggle(ChatActivity chat) {
        if (isOn(chat)) {
            chatOn = 0;
            say(chat, R.string.NekoInstantOff);
            return;
        }
        Ask.tick(chat, getString(R.string.NekoInstant), getString(R.string.NekoInstantInfo), FILE | FOR_ALL, new int[]{R.string.NekoInstantFile, R.string.NekoInstantOnlyFile, R.string.NekoInstantAll}, R.string.OK, bits -> {
            chatOn = chat.getClassGuid();
            ticked = bits;
            say(chat, R.string.NekoInstantOn);
        });
    }

    private static void say(ChatActivity chat, int text) {
        BulletinFactory.of(chat).createSimpleBulletin(R.raw.ic_delete, getString(text)).show();
    }

    public static boolean tap(ChatActivity chat, View view) {
        final MessageObject message = message(view);
        if (message == null || !isOn(chat)) return false;
        // what is on its way stays, what could not be sent goes
        if (message.getId() <= 0 && !message.isSendError() || !message.canDeleteMessage(chat.isInScheduleMode(), chat.getCurrentChat())) return true;
        if ((ticked & (FILE | ONLY_FILE)) != 0) MessageActions.clearFiles(chat, Collections.singletonList(message));
        if ((ticked & ONLY_FILE) != 0) return true;
        final MessagesController controller = MessagesController.getInstance(chat.getCurrentAccount());
        final long dialog = message.getDialogId();
        final int topic = (int) chat.getTopicId();
        // what a bot showed only to him has a table and a request of its own
        if (message.isEphemeral()) controller.deleteEphemeralMessage(dialog, topic, message);
        else controller.deleteMessages(new ArrayList<>(Collections.singletonList(message.getId())), null, null, dialog, topic, (ticked & FOR_ALL) != 0, chat.getChatMode());
        return true;
    }

    /** Also "joined the group" is one; the date between them is not. */
    private static MessageObject message(View view) {
        final MessageObject message = view instanceof ChatMessageCell ? ((ChatMessageCell) view).getMessageObject() : view instanceof ChatActionCell ? ((ChatActionCell) view).getMessageObject() : null;
        return message == null || message.isDateObject ? null : message;
    }
}
