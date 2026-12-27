package org.nekograph.feature.message;

import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What two quick taps on a message do; 0 is Telegram's reaction. */
public final class DoubleTap {

    private static final int REACTION = 0, SAVED = 6;
    private static final int[] OPTIONS = {0, 0, ChatActivity.OPTION_REPLY, ChatActivity.OPTION_COPY, ChatActivity.OPTION_FORWARD, ChatActivity.OPTION_EDIT};

    public static final Setting in = pick("double_tap_in", R.string.NekoDoubleTapIn), out = pick("double_tap_out", R.string.NekoDoubleTapOut);

    private DoubleTap() {
    }

    private static Setting pick(String key, int title) {
        return Setting.pick(key, title, REACTION, R.string.NekoDoubleTapReaction, R.string.NekoDoubleTapNothing, R.string.Reply, R.string.Copy, R.string.Forward, R.string.Edit, R.string.NekoSendToSaved).keywords("reaction gesture quick");
    }

    private static MessageObject message(View cell) {
        return cell instanceof ChatMessageCell ? ((ChatMessageCell) cell).getPrimaryMessageObject() : null;
    }

    private static int action(MessageObject m) {
        return (m.isOutOwner() ? out : in).get();
    }

    /** null: Telegram decides. */
    public static Boolean waits(ChatActivity chat, View cell) {
        final MessageObject m = message(cell);
        if (m == null || action(m) == REACTION) return null;
        return !chat.getActionBar().isActionModeShowed() && run(chat, m, false);
    }

    public static boolean run(ChatActivity chat, View cell) {
        final MessageObject m = message(cell);
        if (m == null || action(m) == REACTION) return false;
        run(chat, m, true);
        return true;
    }

    private static boolean run(ChatActivity chat, MessageObject m, boolean go) {
        final int action = action(m);
        if (OPTIONS.length > action && OPTIONS[action] == 0 || m.isSponsored() || m.isSending() || chat instanceof MultiChatPage) return false;
        final MessageObject.GroupedMessages group = chat.getValidGroupedMessage(m);
        final List<MessageObject> messages = group == null ? Collections.singletonList(m) : new ArrayList<>(group.messages);
        if (action != SAVED) return !MessageMenu.isRefused(OPTIONS[action], m, messages) && chat.nekoOption(m, group, OPTIONS[action], go);
        final boolean can = MessageActions.canSendToSaved(chat, messages);
        if (can && go) MessageActions.sendToSaved(chat, messages);
        return can;
    }
}
