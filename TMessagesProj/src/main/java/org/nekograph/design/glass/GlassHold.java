package org.nekograph.design.glass;

import android.os.SystemClock;
import android.view.View;

/** What a finger does to a piece that something else draws: it grows on a calm spring and keeps its shape. A quick tap still shows most of it. */
final class GlassHold {

    private static final float SHOWN = .75f;

    /** shove: how far its neighbours have given way, behind the press and bouncy */
    final GlassMotion.Moving press = new GlassMotion.Moving(), shove = new GlassMotion.Moving();
    private final GlassMotion.Spring spring;
    private final boolean shoves;
    private boolean held, shown = true;
    private long last;

    GlassHold(GlassMotion.Spring spring, boolean shoves) {
        this.spring = spring;
        this.shoves = shoves;
    }

    void set(View view, boolean held) {
        if (this.held == held) return;
        this.held = held;
        if (held) shown = false;
        view.invalidate();
    }

    private int goal() {
        return held || !shown ? 1 : 0;
    }

    /** Call it on every draw; the view is drawn again until the piece rests. */
    void step(View view) {
        final long now = SystemClock.uptimeMillis();
        if (press.speed == 0 && shove.speed == 0) last = Math.max(last, now - 16);
        final long ms = Math.min(now - last, 64);
        last = now;
        final int to = goal();
        press.run(spring, to, 1, ms);
        if (shoves) shove.run(GlassMotion.SHOVE, to, 1, ms);
        if (press.at > SHOWN) shown = true;
        if (goal() == to && press.rests(to, .004f) && (!shoves || shove.rests(to, .004f))) {
            press.put(to);
            shove.put(to);
        } else {
            view.postInvalidateOnAnimation();
        }
    }
}
