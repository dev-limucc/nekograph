package org.nekograph.feature.kept;

import org.nekograph.core.NekoDb;
import org.nekograph.feature.ghost.Ghost;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Collections;

/** Updates as the server sends them, for the open chat. */
public final class KeptTest {

    /** The last message with a text is edited, the text before it is deleted. */
    public static String update(int account, boolean edit) {
        final ChatActivity chat = (ChatActivity) LaunchActivity.getSafeLastFragment();
        final ArrayList<MessageObject> texts = new ArrayList<>();
        for (MessageObject m : chat.messages) if (m.type == MessageObject.TYPE_TEXT && m.getId() > 0) texts.add(m);
        final MessageObject m = texts.get(edit ? 0 : 1);
        final TLGen_Update update;
        if (edit) {
            final TLGen_Update_updateEditMessage e = new TLGen_Update_updateEditMessage();
            e.message = NekoDb.unpack(NekoDb.pack(m.messageOwner), m.getDialogId());
            e.message.message += " (changed)";
            e.message.edit_date = (int) (System.currentTimeMillis() / 1000);
            e.message.flags |= TLRPC.MESSAGE_FLAG_EDITED;
            update = e;
        } else {
            final TLGen_Update_updateDeleteMessages d = new TLGen_Update_updateDeleteMessages();
            d.messages.add(m.getId());
            update = d;
        }
        Utilities.stageQueue.postRunnable(() -> MessagesController.getInstance(account).processUpdateArray(new ArrayList<>(Collections.singletonList(update)), null, null, false, 0));
        return (edit ? "edited " : "deleted ") + m.getId();
    }

    public static String leave(int account) {
        final TLMethod_account_updateStatus status = new TLMethod_account_updateStatus();
        status.offline = true;
        Ghost.block(account, status, null, null);
        return "leaving the app: " + (status.offline ? "offline" : "online");
    }

    public static String ghost(int account) {
        final StringBuilder said = new StringBuilder("ghost");
        final TLMethod_messages_setTyping speaking = new TLMethod_messages_setTyping();
        speaking.action = new TLGen_SendMessageAction_speakingInGroupCallAction();
        final TLObject[] requests = {new TLMethod_messages_setTyping(), speaking, new TLMethod_messages_readHistory(), new TLMethod_channels_readHistory(), new TLMethod_messages_readEncryptedHistory(),
                new TLMethod_stories_readStories(), new TLMethod_messages_getHistory()};
        for (TLObject r : requests) said.append(' ').append(r.getClass().getSimpleName()).append('=').append(Ghost.block(account, r, null, null) ? "held" : "sent");
        final TLMethod_account_updateStatus status = new TLMethod_account_updateStatus();
        Ghost.block(account, status, null, null);
        return said.append(" online=").append(!status.offline).toString();
    }
}
