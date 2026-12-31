package org.nekograph.feature.message;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.feature.people.Blocked;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatActionCell;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;

/** Messages of blocked people in groups take no room. Their rows stay, so the group still counts them as read. */
public final class BlockedPeople {

    public static final Setting ignore = Setting.toggle("ignore_blocked", R.string.NekoIgnoreBlocked, false).info(R.string.NekoIgnoreBlockedInfo).keywords("hide block group user");

    /** A row type that the chat itself makes no row for. */
    private static final int ROW = ChatItemType.HIDDEN.viewType();

    private BlockedPeople() {
    }

    public static boolean hides(ChatActivity chat, MessageObject message) {
        if (!ignore.on() || message.contentType != ChatItemType.MESSAGE || message.isOut() || !ChatObject.isMegagroup(chat.getCurrentChat()) && !isSmallGroup(chat)) return false;
        Blocked.load(chat.getCurrentAccount());
        return chat.getMessagesController().blockePeers.indexOfKey(message.getFromChatId()) >= 0;
    }

    private static boolean isSmallGroup(ChatActivity chat) {
        return chat.getCurrentChat() != null && !ChatObject.isChannel(chat.getCurrentChat());
    }

    public static int type(ChatActivity chat, MessageObject message) {
        return hides(chat, message) ? ROW : ChatItemType.of(message).viewType();
    }

    /** @return the row for this type, or the one that is there already */
    public static View row(Context context, int type, View row, Theme.ResourcesProvider colors) {
        return type == ROW ? new Row(context, colors) : row;
    }

    /** The list comes in parts. */
    public static void loaded(ChatActivity chat, Runnable redraw) {
        if (ignore.on() && chat.getCurrentChat() != null) redraw.run();
    }

    private static final class Row extends ChatActionCell {

        Row(Context context, Theme.ResourcesProvider colors) {
            super(context, false, colors);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }

        @Override
        protected void onMeasure(int width, int height) {
            super.onMeasure(width, height);
            setMeasuredDimension(getMeasuredWidth(), 0);
        }

        @Override
        protected void onDraw(Canvas canvas) {
        }

        @Override
        public void drawBackground(Canvas canvas, boolean fromParent) {
        }

        @Override
        public void drawReactions(Canvas canvas, boolean fromParent, Integer only) {
        }

        @Override
        public void drawOutboundsContent(Canvas canvas) {
        }
    }
}
