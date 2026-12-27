package org.nekograph.feature.paint;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatAttachAlert;
import org.telegram.ui.Components.ChatAttachAlertPhotoLayout;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;

import java.util.function.IntSupplier;

/** The cell behind the camera in the gallery of a chat: makes a picture or a short video of colours. */
@SuppressLint("ViewConstructor")
public final class GradientCell extends FrameLayout {

    public static final int TYPE = 101;
    private static final int ROUND = 16;

    private final IntSupplier side;
    private final MotionBackgroundDrawable look = new MotionBackgroundDrawable(0xff1f8f7a, 0xff2b7fd4, 0xff2f9e7e, 0xff1f5fa8, true);

    public GradientCell(Context context, IntSupplier side) {
        super(context);
        this.side = side;
        setWillNotDraw(false);
        setPadding(0, 0, 0, dp(ChatAttachAlertPhotoLayout.GAP));
        setContentDescription(getString(R.string.NekoPaintColor));
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth() + dp(ROUND), view.getHeight() + dp(ROUND), dp(ROUND));
            }
        });
        final ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.msg_palette);
        icon.setColorFilter(Color.WHITE);
        addView(icon, LayoutHelper.createFrame(50, 50, Gravity.CENTER));
        final TextView name = new TextView(context);
        name.setText(getString(R.string.NekoPaintColor));
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        name.setTypeface(AndroidUtilities.bold());
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        addView(name, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM, 4, 0, 4, 6));
    }

    public static boolean isOffered(ChatAttachAlert panel) {
        return Painting.button.on() && panel.baseFragment instanceof ChatActivity && panel.getEditingMessageObject() == null
                && !panel.isPhotoPicker && !panel.isStickerMode && !panel.isPollAttach && !panel.storyMediaPicker;
    }

    /** False when something else was tapped. */
    public static boolean open(View view, ChatAttachAlert panel) {
        if (!(view instanceof GradientCell)) return false;
        final ChatActivity chat = (ChatActivity) panel.baseFragment;
        panel.dismiss(true);
        new GradientSheet(chat, new Gradient(), false, chat.getResourceProvider(), made -> {
            if (made.seconds > 0) GradientVideo.start(chat, made);
            else Painting.start(chat, made);
        }).show();
        return true;
    }

    @Override
    protected void onMeasure(int width, int height) {
        final int size = side.getAsInt();
        super.onMeasure(MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(size + getPaddingBottom(), MeasureSpec.EXACTLY));
    }

    /** Without the camera in front of it this is the round corner of the grid. */
    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        setClipToOutline(left <= ((View) getParent()).getPaddingLeft());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        look.setBounds(0, 0, getWidth(), getWidth());
        look.draw(canvas);
    }
}
