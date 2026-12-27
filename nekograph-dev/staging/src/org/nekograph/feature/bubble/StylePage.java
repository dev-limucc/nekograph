package org.nekograph.feature.bubble;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextPaint;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.core.Setting;
import org.nekograph.design.ListPage;
import org.nekograph.design.Pages;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.MessageDrawable;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SizeNotifierFrameLayout;

/** Bubble shapes or ticks, each drawn as it will look in a chat. A tap uses it at once. */
public final class StylePage extends ListPage {

    private final Setting style;
    private final boolean ticks;

    public StylePage(Setting style) {
        this.style = style;
        ticks = style == Tick.style;
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(style.title);
    }

    @Override
    protected void styleList() {
    }

    @Override
    public View createView(Context context) {
        final ViewGroup root = (ViewGroup) super.createView(context);
        final SizeNotifierFrameLayout wallpaper = new SizeNotifierFrameLayout(context);
        wallpaper.setOccupyStatusBar(false);
        final Runnable paper = () -> wallpaper.setBackgroundImage(Theme.getCachedWallpaper(), Theme.isWallpaperMotion());
        paper.run();
        NotificationCenter.getGlobalInstance().listen(wallpaper, NotificationCenter.didSetNewWallpapper, args -> paper.run());
        root.addView(wallpaper, 0, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return root;
    }

    @Override
    @SuppressLint("NotifyDataSetChanged")
    public void onThemeColorsChanged() {
        list.getAdapter().notifyDataSetChanged();
    }

    @Override
    @SuppressLint("NotifyDataSetChanged")
    protected void onRow(View row, int position) {
        if (style.get() == position) return;
        style.set(position);
        if (!ticks) {
            SharedConfig.bubbleRadius = BubbleShape.radius(position);
            MessagesController.getGlobalMainSettings().edit().putInt("bubbleRadius", SharedConfig.bubbleRadius).apply();
        }
        list.getAdapter().notifyDataSetChanged();
        Pages.rebuild();
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new RecyclerListView.SelectionAdapter() {
            @Override
            public boolean isEnabled(RecyclerView.ViewHolder holder) {
                return true;
            }

            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
                return new RecyclerListView.Holder(new Row(parent.getContext()));
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                ((Row) holder.itemView).set(position);
            }

            @Override
            public int getItemCount() {
                return style.options.length;
            }
        };
    }

    private final class Row extends View {

        private final MessageDrawable in = new MessageDrawable(MessageDrawable.TYPE_TEXT, false, false), out = new MessageDrawable(MessageDrawable.TYPE_TEXT, true, false);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG), time = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final String clock = LocaleController.getInstance().getFormatterDay().format(System.currentTimeMillis());
        private Tick[] pair;
        private String name;
        private int shape;

        Row(Context context) {
            super(context);
            text.setTextSize(dp(16));
            time.setTextSize(dp(12));
            setLayoutParams(new RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, dp(ticks ? 62 : 106)));
        }

        void set(int position) {
            shape = ticks ? BubbleShape.style.get() : position;
            pair = Tick.pair(getContext(), ticks ? position : Tick.style.get(), getThemedColor(Theme.key_chat_outSentCheckRead));
            name = getString(style.options[position]);
            setContentDescription(name);
            setSelected(style.get() == position);
            setBackgroundColor(isSelected() ? Theme.multAlpha(getThemedColor(Theme.key_featuredStickers_addButton), .22f) : 0);
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            if (!ticks) bubble(canvas, in, dp(11));
            bubble(canvas, out, getHeight() - dp(51));
            fill.setColor(0x33ffffff);
            canvas.drawRect(0, getHeight() - 1, getWidth(), getHeight(), fill);
        }

        private void bubble(Canvas canvas, MessageDrawable bubble, int top) {
            final boolean mine = bubble == out;
            final int words = (int) Math.ceil(text.measureText(name)), width = dp(8 + 11 + 8 + 11 + (mine ? 19 : 0)) + words + (int) Math.ceil(time.measureText(clock));
            final int left = mine ? getWidth() - dp(8) - width : dp(8), start = left + dp(mine ? 11 : 19), end = left + width - dp(mine ? 8 : 0);
            bubble.setBounds(left, top, left + width, top + dp(40));
            fill.setColor(getThemedColor(mine ? Theme.key_chat_outBubble : Theme.key_chat_inBubble));
            BubbleShape.show(shape, () -> bubble.draw(canvas, fill));
            text.setColor(getThemedColor(mine ? Theme.key_chat_messageTextOut : Theme.key_chat_messageTextIn));
            canvas.drawText(name, start, top + dp(24), text);
            time.setColor(getThemedColor(mine ? Theme.key_chat_outTimeText : Theme.key_chat_inTimeText));
            canvas.drawText(clock, start + words + dp(8), top + dp(31), time);
            if (!mine) return;
            for (int i = 0; i < 2; i++) {
                final int x = end - dp(i == 0 ? 24.5f : 20), y = top + dp(21);
                pair[i].setBounds(x, y, x + pair[i].getIntrinsicWidth(), y + pair[i].getIntrinsicHeight());
                pair[i].draw(canvas);
            }
        }
    }
}
