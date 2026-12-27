package org.nekograph.feature.bubble;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.core.graphics.PathParser;

import org.nekograph.core.Setting;
import org.nekograph.design.Pages;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.Cells.ChatMessageCell;

/** One of the two ticks after the time: the official picture, or a shape of the chosen style. */
public final class Tick extends Drawable {

    private static final int[] NAMES = {R.string.NekoShapeTelegram, R.string.NekoTickBold, R.string.NekoTickSharp, R.string.NekoTickHollow, R.string.NekoTickBrush, R.string.NekoTickDots, R.string.NekoTickSquares,
            R.string.NekoTickLines, R.string.NekoTickR, R.string.NekoTickSteps, R.string.NekoTickSmallR, R.string.NekoTickHearts};

    public static final Setting style = Setting.pick("tick_style", R.string.NekoTick, 0, NAMES).page(f -> f.presentFragment(new StylePage(Tick.style))).keywords("check mark ticks read sent hearts");
    public static final Setting hidden = Setting.toggle("chat_no_ticks", R.string.NekoTickHidden, false).info(R.string.NekoTickHiddenInfo).onChange(Pages::rebuild).keywords("check mark ticks read sent hide");

    private static final int HOLLOW = 3;
    private static final String BOLD = "M.3,6.6C1.6,6.4 2.6,7.4 3.3,8.4C5,5.4 7.4,2.8 10.3,1.4L11.2,2C8.2,4.2 6,7 4.4,10.4L2.9,10.4C2.2,8.8 1.4,7.6 .3,6.6Z", SHARP = "M0,6.2L3.2,7.8C5.2,4.6 8,2 11.8,.8C8.6,3.2 6,6.6 4.2,10.6Z",
            BRUSH = "M0,6L1.4,5.2L3.3,7.4C5.4,4.2 8.2,1.7 11.9,.6C8.6,3 5.9,6.4 4.1,10.6L2.8,10.4C2.2,8.6 1.2,7.2 0,6Z", LINE = "M4,10.4L7.4,1.8L9.4,1.8L6,10.4Z", HEART = "c-1,-1 -2.7,-2.2 -2.7,-3.9c0,-1.7 2.1,-2.1 2.7,-.6c.6,-1.5 2.7,-1.1 2.7,.6c0,1.7 -1.7,2.9 -2.7,3.9z";

    /** On 12 x 12: the first tick, and the second one, whose box stands 4 further to the right. */
    private static final String[][] SHAPES = {null, {BOLD, BOLD}, {SHARP, SHARP},
            {"M.8,6.8L2.3,5.6L4,7.4L8.9,1.4L10.6,2.6L4.2,10.4Z", "M3.4,8.4L8.9,1.4L10.6,2.6L4.2,10.4Z"},
            {BRUSH, BRUSH},
            {"M4.8,7.4a2.2,2.2 0 1 0 4.4,0a2.2,2.2 0 1 0 -4.4,0z", "M6.1,7.4a2.2,2.2 0 1 0 4.4,0a2.2,2.2 0 1 0 -4.4,0z"},
            {"M4.6,5.6h4.2v3.8h-4.2z", "M6.2,5.6h4.2v3.8h-4.2z"},
            {"M4.6,10.4L8,1.8L10,1.8L6.6,10.4Z", LINE},
            {"M1.6,5.4L4.4,6.8L7.4,2L9.6,2L5,10.4Z", "M4,2H7.8C11.4,2 11.4,6.6 8.5,7.1L11.3,10.4H8.8L6,6.9V5.6H7.6C9.1,5.6 9.1,3.6 7.6,3.6H4Z"},
            {"M5.6,10.4L7.6,5.2L9.6,5.2L7.6,10.4Z", LINE},
            {"M1.6,5.8L4,7C5.2,4.4 6.8,2.2 9,.8C7.6,3.8 6.2,6.8 5,10.2Z", "M6,5.2H9C11.4,5.2 11.4,8.1 9.7,8.5L11.4,10.4H9.7L8.2,8.7H7.5V10.4H6ZM7.5,6.4V7.6H8.8C9.7,7.6 9.7,6.4 8.8,6.4Z"},
            {"M6.4,10.2" + HEART, "M8.2,10.2" + HEART}};

    private static final Path[][] PATHS = new Path[SHAPES.length][2];

    private final Drawable official;
    private final boolean second;
    private final float shift;
    private int fixed = -1;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** shift: how far the shape moves so that a pair in the chat list, which stands wider apart, keeps its distance. */
    public Tick(Drawable official, boolean second, float shift) {
        this.official = official;
        this.second = second;
        this.shift = shift;
        paint.setColor(0xffffffff);
        paint.setStrokeWidth(.8f);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    /** What Telegram keeps free for the ticks of this message and does not need without them. A cell that was measured with another room is laid out again. */
    public static int room(ChatMessageCell cell, MessageObject message, int before) {
        final boolean bare = hidden.on() && message.isOutOwner() && message.isSent() && !message.isEditing() && !message.isSendError() && !message.notime && !message.isQuickReply();
        final int room = !bare ? 0 : AndroidUtilities.dp(message.type == MessageObject.TYPE_EMOJIS ? 24 : 20);
        if (room != before) cell.requestLayout();
        return room;
    }

    /** Both ticks in a style that need not be the chosen one. */
    static Tick[] pair(Context context, int style, int color) {
        final Tick[] pair = new Tick[2];
        for (int i = 0; i < 2; i++) {
            pair[i] = new Tick(context.getResources().getDrawable(i == 0 ? R.drawable.msg_check_s : R.drawable.msg_halfcheck).mutate(), i == 1, 0);
            pair[i].fixed = style;
            pair[i].setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY));
        }
        return pair;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final int style = fixed >= 0 ? fixed : Tick.style.get();
        if (style == 0) {
            official.setBounds(getBounds());
            official.draw(canvas);
        } else {
            canvas.save();
            canvas.translate(getBounds().left, getBounds().top);
            canvas.scale(getBounds().width() / (float) getIntrinsicWidth(), getBounds().height() / (float) getIntrinsicHeight());
            canvas.scale(AndroidUtilities.density, AndroidUtilities.density);
            canvas.translate(shift, 0);
            paint.setStyle(style == HOLLOW ? Paint.Style.STROKE : Paint.Style.FILL);
            canvas.drawPath(shape(style, second ? 1 : 0), paint);
            canvas.restore();
        }
    }

    private static Path shape(int style, int at) {
        if (PATHS[style][at] == null) PATHS[style][at] = PathParser.createPathFromPathData(SHAPES[style][at]);
        return PATHS[style][at];
    }

    @Override
    public int getIntrinsicWidth() {
        return official.getIntrinsicWidth();
    }

    @Override
    public int getIntrinsicHeight() {
        return official.getIntrinsicHeight();
    }

    @Override
    public void setAlpha(int alpha) {
        official.setAlpha(alpha);
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        official.setColorFilter(filter);
        paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    /** A chat with a theme of its own colours copies. */
    @Override
    public ConstantState getConstantState() {
        final ConstantState state = official.getConstantState();
        return state == null ? null : new ConstantState() {
            @NonNull
            @Override
            public Drawable newDrawable() {
                return new Tick(state.newDrawable().mutate(), second, shift);
            }

            @Override
            public int getChangingConfigurations() {
                return state.getChangingConfigurations();
            }
        };
    }
}
