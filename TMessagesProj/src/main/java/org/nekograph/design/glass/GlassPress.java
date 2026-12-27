package org.nekograph.design.glass;

import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.util.Property;
import android.view.View;
import android.view.ViewGroup;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/** The one press of MaterialGlass: the piece grows a little, and a quick tap still shows most of it. Where the parent would cut it off it gets smaller, as in Telegram. */
public final class GlassPress extends Property<View, Float> {

    private static final float GROWTH = .12f, SHOWN = .75f;
    private static final GlassPress PRESS = new GlassPress(true), STILL = new GlassPress(false);

    private final boolean grows;

    private GlassPress(boolean grows) {
        super(Float.class, "glassPress");
        this.grows = grows;
    }

    public static void apply(View view, float shrink) {
        view.setTag(R.id.neko_glass_press, shrink);
        animate(view, PRESS);
    }

    /** For a view whose size something else animates: only what it draws changes. */
    public static void still(View view) {
        if (Glass.on()) animate(view, STILL);
    }

    private static void animate(View view, GlassPress press) {
        final ObjectAnimator in = ObjectAnimator.ofFloat(view, press, 1), out = ObjectAnimator.ofFloat(view, press, 0);
        in.setInterpolator(GlassMotion.PRESS);
        in.setDuration(GlassMotion.PRESS.duration);
        out.setEvaluator((time, start, end) -> {
            final float from = ((Number) start).floatValue();
            if (from < .01f) return 0f;
            final float top = Math.max(from, SHOWN);
            if (time < .2f) return from + (top - from) * time / .2f;
            return top * (1 - GlassMotion.PRESS.getInterpolation((time - .2f) / .8f));
        });
        out.setInterpolator(null);
        out.setDuration(GlassMotion.PRESS.duration * 5 / 4);
        final StateListAnimator states = new StateListAnimator();
        states.addState(new int[]{android.R.attr.state_pressed}, in);
        states.addState(new int[0], out);
        view.setStateListAnimator(states);
    }

    /** How much of its size the view may grow: up to 6dp on a side and never past a parent that cuts. */
    private static float growth(View v) {
        final int size = Math.max(v.getWidth(), v.getHeight());
        if (size == 0) return 0;
        final int room = GlassRim.inset(v);
        float side = Math.min(size * GROWTH / 2, AndroidUtilities.dp(6));
        View child = v;
        int left = v.getLeft(), top = v.getTop(), right = v.getRight(), bottom = v.getBottom();
        for (int i = 0; i < 3 && child.getParent() instanceof ViewGroup; i++) {
            final ViewGroup parent = (ViewGroup) child.getParent();
            if (parent.getClipChildren()) {
                side = Math.min(side, Math.min(Math.min(left, parent.getWidth() - right), Math.min(top, parent.getHeight() - bottom)) + room);
                break;
            }
            left += parent.getLeft();
            right += parent.getLeft();
            top += parent.getTop();
            bottom += parent.getTop();
            child = parent;
        }
        return side < AndroidUtilities.dp(1) ? -(Float) v.getTag(R.id.neko_glass_press) : 2 * side / size;
    }

    @Override
    public Float get(View v) {
        if (!grows) return GlassMelt.pressed(v);
        final float growth = growth(v);
        return growth == 0 ? 0 : (v.getScaleX() - 1) / growth;
    }

    @Override
    public void set(View v, Float press) {
        if (!grows) {
            GlassMelt.pressed(v, press);
            return;
        }
        final float scale = 1 + growth(v) * press;
        v.setScaleX(scale);
        v.setScaleY(scale);
        GlassRim.give(v, Math.max(0, scale - 1) * v.getWidth() / 2);
        GlassMelt.press(v, press);
    }
}
