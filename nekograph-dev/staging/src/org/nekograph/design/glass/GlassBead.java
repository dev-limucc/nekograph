package org.nekograph.design.glass;

import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.R;

/** What slides in a control: each edge on its own spring, so it stretches to where it goes and can turn round on the way. */
final class GlassBead {

    /** Or its top and bottom. */
    final GlassMotion.Moving left = new GlassMotion.Moving(), right = new GlassMotion.Moving();
    /** What a finger on it does. */
    final GlassHold hold = new GlassHold(GlassMotion.PRESS, false);
    private float toLeft, soft = 1;
    private long last;

    static GlassBead of(View view) {
        GlassBead b = (GlassBead) view.getTag(R.id.neko_glass_bead);
        if (b == null) view.setTag(R.id.neko_glass_bead, b = new GlassBead());
        return b;
    }

    /** Under 1: slower, for a short way. */
    GlassBead soft(float soft) {
        this.soft = soft;
        return this;
    }

    boolean goesTo(float left) {
        return last != 0 && toLeft == left;
    }

    void put(float left, float right) {
        this.left.put(toLeft = left);
        this.right.put(right);
        last = SystemClock.uptimeMillis();
    }

    /** Call it on every draw; the view is drawn again until the bead rests. @return true: it does */
    boolean follow(View view, float left, float right) {
        final long now = SystemClock.uptimeMillis();
        if (last == 0) put(left, right);
        if (this.left.speed == 0 && this.right.speed == 0) last = Math.max(last, now - 16);
        final boolean ahead = left + right > this.left.at + this.right.at;
        final long ms = Math.min(now - last, 64);
        toLeft = left;
        this.left.run(ahead ? GlassMotion.TRAIL : GlassMotion.LEAD, left, soft, ms);
        this.right.run(ahead ? GlassMotion.LEAD : GlassMotion.TRAIL, right, soft, ms);
        final boolean rests = this.left.rests(left, .3f) && this.right.rests(right, .3f);
        last = now;
        if (rests) put(left, right);
        else view.postInvalidateOnAnimation();
        return rests;
    }

    /** 0 at rest, 1 when it crosses this way at full speed. */
    float moving(float way) {
        return Math.min(1, Math.abs(left.speed + right.speed) / (way * 16 * (float) Math.sqrt(soft)));
    }
}
