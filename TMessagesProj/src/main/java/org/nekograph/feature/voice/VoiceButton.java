package org.nekograph.feature.voice;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

/** The highest of the round buttons over the microphone while a voice message is recorded. */
public final class VoiceButton {

    private final View view;
    private final BaseFragment page;
    private final RectF place = new RectF();
    private final Drawable icon;
    private boolean pressed;

    public VoiceButton(View view, BaseFragment page) {
        this.view = view;
        this.page = page;
        icon = view.getContext().getDrawable(R.drawable.neko_voice).mutate();
    }

    /** below: the button under this one; ground draws what all of them stand on. */
    public void draw(Canvas canvas, RectF below, float scale, boolean shown, Utilities.Callback<RectF> ground) {
        place.setEmpty();
        if (!shown || page == null || scale <= 0) return;
        place.set(below);
        place.bottom = below.top - dpf2(12);
        place.top = place.bottom - dpf2(36);
        canvas.save();
        canvas.scale(scale, scale, place.centerX(), place.centerY());
        ground.run(place);
        icon.setColorFilter(new PorterDuffColorFilter(page.getThemedColor(Voice.MESSAGE.isOn() ? Theme.key_featuredStickers_addButton : Theme.key_glass_defaultIcon), PorterDuff.Mode.SRC_IN));
        final int half = dp(12), x = (int) place.centerX(), y = (int) place.centerY();
        icon.setBounds(x - half, y - half, x + half, y + half);
        icon.draw(canvas);
        canvas.restore();
    }

    public boolean touch(MotionEvent event) {
        final boolean inside = place.contains(event.getX(), event.getY());
        if (event.getAction() == MotionEvent.ACTION_DOWN) pressed = inside;
        if (!pressed) return false;
        if (event.getAction() == MotionEvent.ACTION_UP) {
            pressed = false;
            if (inside) VoicePage.sheet(page.getParentActivity(), page.getResourceProvider(), Voice.MESSAGE, view::invalidate);
        }
        return true;
    }
}
