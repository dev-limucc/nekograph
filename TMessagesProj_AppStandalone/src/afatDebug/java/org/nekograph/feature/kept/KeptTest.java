package org.nekograph.feature.kept;

import org.nekograph.core.NekoDb;
import org.nekograph.feature.ghost.Ghost;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.tgnet.tl.TL_update;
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
        final TLRPC.Update update;
        if (edit) {
            final TL_update.TL_updateEditMessage e = new TL_update.TL_updateEditMessage();
            e.message = NekoDb.unpack(NekoDb.pack(m.messageOwner), m.getDialogId());
            e.message.message += " (changed)";
            e.message.edit_date = (int) (System.currentTimeMillis() / 1000);
            e.message.flags |= TLRPC.MESSAGE_FLAG_EDITED;
            update = e;
        } else {
            final TL_update.TL_updateDeleteMessages d = new TL_update.TL_updateDeleteMessages();
            d.messages.add(m.getId());
            update = d;
        }
        Utilities.stageQueue.postRunnable(() -> MessagesController.getInstance(account).processUpdateArray(new ArrayList<>(Collections.singletonList(update)), null, null, false, 0));
        return (edit ? "edited " : "deleted ") + m.getId();
    }

    public static String leave(int account) {
        final TL_account.updateStatus status = new TL_account.updateStatus();
        status.offline = true;
        Ghost.block(account, status, null, null);
        return "leaving the app: " + (status.offline ? "offline" : "online");
    }

    public static String ghost(int account) {
        final StringBuilder said = new StringBuilder("ghost");
        final TLRPC.TL_messages_setTyping speaking = new TLRPC.TL_messages_setTyping();
        speaking.action = new TLRPC.TL_speakingInGroupCallAction();
        final TLObject[] requests = {new TLRPC.TL_messages_setTyping(), speaking, new TLRPC.TL_messages_readHistory(), new TLRPC.TL_channels_readHistory(), new TLRPC.TL_messages_readEncryptedHistory(),
                new TL_stories.TL_stories_readStories(), new TLRPC.TL_messages_getHistory()};
        for (TLObject r : requests) said.append(' ').append(r.getClass().getSimpleName()).append('=').append(Ghost.block(account, r, null, null) ? "held" : "sent");
        final TL_account.updateStatus status = new TL_account.updateStatus();
        Ghost.block(account, status, null, null);
        return said.append(" online=").append(!status.offline).toString();
    }
}
