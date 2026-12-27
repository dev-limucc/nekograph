package org.nekograph.feature.message;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Color;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.core.Setting;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;

/** Two fingers on the text of a message change the size of all text. */
public final class TextPinch extends RecyclerView.SimpleOnItemTouchListener {

    public static final Setting setting = Setting.toggle("chat_pinch_text", R.string.NekoPinchText, true);

    private static final int SMALLEST = 12, LARGEST = 30;

    private final ChatActivity chat;
    private TextView number;
    private float start;
    private int size;

    public TextPinch(ChatActivity chat) {
        this.chat = chat;
    }

    @Override
    public boolean onInterceptTouchEvent(@NonNull RecyclerView list, @NonNull MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_POINTER_DOWN || e.getPointerCount() != 2 || !setting.on() || !onText(list, e)) return false;
        start = distance(e);
        size = SharedConfig.fontSize;
        list.requestDisallowInterceptTouchEvent(true);
        return start > 0;
    }

    @Override
    public void onTouchEvent(@NonNull RecyclerView list, @NonNull MotionEvent e) {
        final int action = e.getActionMasked();
        if (start == 0) return;
        if (action == MotionEvent.ACTION_MOVE && e.getPointerCount() > 1) {
            size = Math.max(SMALLEST, Math.min(LARGEST, Math.round(SharedConfig.fontSize * distance(e) / start)));
            show((e.getX(0) + e.getX(1)) / 2, (e.getY(0) + e.getY(1)) / 2);
        } else if (action != MotionEvent.ACTION_MOVE && action != MotionEvent.ACTION_POINTER_DOWN) {
            start = 0;
            if (number != null) number.setVisibility(View.GONE);
            if (action != MotionEvent.ACTION_CANCEL && size != SharedConfig.fontSize) apply(list);
        }
    }

    private static float distance(MotionEvent e) {
        return (float) Math.hypot(e.getX(1) - e.getX(0), e.getY(1) - e.getY(0));
    }

    private static boolean onText(RecyclerView list, MotionEvent e) {
        final View first = list.findChildViewUnder(e.getX(0), e.getY(0));
        if (!(first instanceof ChatMessageCell) || first != list.findChildViewUnder(e.getX(1), e.getY(1))) return false;
        final ChatMessageCell cell = (ChatMessageCell) first;
        final MessageObject message = cell.getMessageObject();
        if (message == null || message.isAnyKindOfSticker() || message.type != MessageObject.TYPE_TEXT && message.caption == null) return false;
        for (int i = 0; i < 2; i++) {
            if (cell.getPhotoImage().getVisible() && cell.getPhotoImage().isInsideImage(e.getX(i) - cell.getX(), e.getY(i) - cell.getY())) return false;
        }
        return true;
    }

    private void show(float x, float y) {
        if (number == null) {
            number = new TextView(chat.getContext());
            number.setTextColor(Color.WHITE);
            number.setTextSize(20);
            number.setGravity(Gravity.CENTER);
            number.setBackground(Theme.createRoundRectDrawable(dp(20), 0xaa000000));
            chat.contentView.addView(number, LayoutHelper.createFrame(64, 40, Gravity.LEFT | Gravity.TOP));
        }
        number.setText(String.valueOf(size));
        number.setTranslationX(x - dp(32));
        number.setTranslationY(chat.getChatListView().getY() + y - dp(80));
        number.setVisibility(View.VISIBLE);
    }

    private void apply(RecyclerView list) {
        SharedConfig.fontSize = size;
        SharedConfig.fontSizeIsDefault = false;
        MessagesController.getGlobalMainSettings().edit().putInt("fons_size", size).apply();
        Theme.createCommonMessageResources();
        for (MessageObject message : chat.messages) {
            message.resetLayout();
            message.caption = null;
            message.generateCaption();
        }
        if (list.getAdapter() != null) list.getAdapter().notifyDataSetChanged();
    }
}
