package org.nekograph.design.glass;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.TimeInterpolator;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;

/** The springs of MaterialGlass (docs/motion.md, MIT): the edge ahead is stiffer than the one behind it, out is playful, in is calm. */
public final class GlassMotion {

    static final Spring PRESS = new Spring(.8f, 200), SHOVE = new Spring(.45f, 60), LEAD = new Spring(.7f, 700), TRAIL = new Spring(.8f, 300), OUT = new Spring(.75f, 300), IN = new Spring(1, 400), LIGHT = new Spring(1, 1600);
    /** What a menu starts with; the rest it springs out of its corner. */
    private static final float SMALL = .6f;

    private static final int[] PLACE = new int[2];
    private static final float[] PILL = new float[2];

    private GlassMotion() {
    }

    /** From 0 to 1, over its own duration. */
    static final class Spring implements TimeInterpolator {
        final float damping, stiffness;
        final long duration;
        private final double decay, wave;

        Spring(float damping, float stiffness) {
            this.damping = damping;
            this.stiffness = stiffness;
            final double speed = Math.sqrt(stiffness);
            decay = damping * speed;
            wave = speed * Math.sqrt(1 - damping * damping);
            duration = (long) (1000 * Math.log(damping < 1 ? 500 : 5000) / decay);
        }

        @Override
        public float getInterpolation(float input) {
            if (input <= 0 || input >= 1) return input <= 0 ? 0 : 1;
            final double t = input * duration / 1000;
            return (float) (1 - Math.exp(-decay * t) * (wave == 0 ? 1 + decay * t : Math.cos(wave * t) + decay / wave * Math.sin(wave * t)));
        }
    }

    /** A value on its way: sent somewhere else, it keeps its speed. */
    static final class Moving {
        float at, speed;

        void put(float at) {
            this.at = at;
            speed = 0;
        }

        /** soft under 1: slower */
        void run(Spring spring, float to, float soft, long ms) {
            final float stiffness = spring.stiffness * soft, brake = 2 * spring.damping * (float) Math.sqrt(stiffness);
            for (; ms > 0; ms -= 4) {
                final float dt = Math.min(ms, 4) / 1000f;
                speed += (stiffness * (to - at) - brake * speed) * dt;
                at += speed * dt;
            }
        }

        boolean rests(float to, float near) {
            return Math.abs(to - at) < near && Math.abs(speed) < near * 12;
        }
    }

    /** How a menu goes to another page of it. */
    public static TimeInterpolator page(TimeInterpolator telegram) {
        return Glass.on() ? IN : telegram;
    }

    /** A menu comes out of the corner it belongs to. */
    public static void open(View menu) {
        if (!Glass.on() || menu instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout && ((ActionBarPopupWindow.ActionBarPopupWindowLayout) menu).pour != null) return;
        final ObjectAnimator grow = ObjectAnimator.ofPropertyValuesHolder(menu, PropertyValuesHolder.ofFloat(View.SCALE_X, SMALL, 1), PropertyValuesHolder.ofFloat(View.SCALE_Y, SMALL, 1));
        grow.setInterpolator(OUT);
        grow.setDuration(OUT.duration);
        grow.addUpdateListener(a -> {
            menu.getRootView().getLocationOnScreen(PLACE);
            menu.setPivotX(PLACE[0] + menu.getLeft() + menu.getWidth() / 2 < AndroidUtilities.displaySize.x / 2 ? 0 : menu.getWidth());
        });
        grow.start();
    }

    /** The pill between two tabs, also under a finger. @return its left and right */
    public static float[] pill(float fromLeft, float fromWidth, float toLeft, float toWidth, float t) {
        final float ahead = 1 - (1 - t) * (1 - t), behind = t * t;
        final boolean right = toLeft > fromLeft;
        PILL[0] = AndroidUtilities.lerp(fromLeft, toLeft, right ? behind : ahead);
        PILL[1] = AndroidUtilities.lerp(fromLeft + fromWidth, toLeft + toWidth, right ? ahead : behind);
        return PILL;
    }
}
