package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.nekograph.design.Readable;
import org.telegram.ui.ActionBar.Theme;

/**
 * Switch, checkbox, radio button and slider in glass, as in our MaterialGlass and in the sizes of Telegram: tinted glass is
 * the state, a bead in a tone of the same colour is what moves; it grows and lets some of the bar through, but keeps its colour.
 */
public final class GlassControls {

    /** How much of the bar is seen through a bead that moves. */
    private static final float SEEN = .28f;
    /** In dp: the drop of a switch, and how far it stays from the edge of the bar. */
    private static final float DROP = 16, EDGE = 2;

    private static final RectF RECT = new RectF();
    private static final Path CHECK = new Path();
    private static final Paint LINE = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Glass.Bar BAR = new Glass.Bar();
    /** The colour of the last bead. */
    private static int ground;

    static {
        LINE.setStyle(Paint.Style.STROKE);
        LINE.setStrokeCap(Paint.Cap.ROUND);
        LINE.setStrokeJoin(Paint.Join.ROUND);
    }

    private GlassControls() {
    }

    /** 0 at both ends, 1 half way. */
    private static float travel(float t) {
        return Math.max(0, Math.min(1, 4 * t * (1 - t)));
    }

    private static float part(float t, float from, float to) {
        final float x = Math.max(0, Math.min(1, (t - from) / (to - from)));
        return 1 - (1 - x) * (1 - x);
    }

    private static int alpha(int color, float alpha) {
        return Theme.multAlpha(color, Math.max(0, Math.min(1, alpha)));
    }

    /** official: the smaller track of Telegram, ours has the same middle. */
    public static void switchTrack(Canvas canvas, RectF official, int color) {
        BAR.rect.set(official.centerX() - dpf2(18), official.centerY() - dpf2(10), official.centerX() + dpf2(18), official.centerY() + dpf2(10));
        BAR.start = BAR.end = color;
        BAR.split = 0;
        Glass.draw(canvas, BAR.rect, dpf2(10), color, null);
    }

    /** Whether a switch that is seen flows to its new place, also where Telegram lets it jump. */
    public static boolean flows() {
        return Glass.on();
    }

    /** A finger is on the row of a switch, or no longer. */
    public static void hold(View view, boolean held) {
        if (Glass.on()) GlassBead.of(view).hold.set(view, held);
    }

    /** @return the middle of the bead */
    public static int switchBead(Canvas canvas, View view, float progress, boolean checked, Theme.ResourcesProvider theme) {
        final float way = BAR.rect.width() - dpf2(DROP + 2 * EDGE), left = BAR.rect.left + dpf2(EDGE) + (checked ? way : 0), right = left + dpf2(DROP);
        final GlassBead bead = GlassBead.of(view).soft(.6f);
        // set without an animation: Telegram is at the end already
        if (!bead.goesTo(left) && progress == (checked ? 1 : 0)) bead.put(left, right);
        else bead.follow(view, left, right);
        bead.hold.step(view);
        final float moving = Math.max(bead.moving(way), Math.min(1, bead.hold.press.at)), more = dpf2(1.5f) * moving, half = dpf2(DROP) / 2 + more;
        RECT.set(bead.left.at - more, BAR.rect.centerY() - half, bead.right.at + more, BAR.rect.centerY() + half);
        ground = ColorUtils.blendARGB(GlassTint.muted(BAR.start, theme), GlassTint.light(BAR.start), progress);
        Glass.draw(canvas, RECT, half, alpha(ground, 1 - SEEN * moving), BAR);
        return (int) RECT.centerX();
    }

    /** What Telegram draws on the bead has the colour of the bar, which is seen on its white one only. */
    public static void sign(Paint lines, Drawable icon) {
        if (Readable.contrast(lines.getColor(), ground) >= Readable.SEEN) return;
        lines.setColor(Readable.text(lines.getColor(), ground));
        if (icon != null) icon.setColorFilter(new PorterDuffColorFilter(lines.getColor(), PorterDuff.Mode.MULTIPLY));
    }

    public static void circle(Canvas canvas, float cx, float cy, float radius, int color) {
        RECT.set(cx - radius, cy - radius, cx + radius, cy + radius);
        Glass.draw(canvas, RECT, radius, color, null);
    }

    public static void rounded(Canvas canvas, float cx, float cy, float half, float radius, int color) {
        RECT.set(cx - half, cy - half, cx + half, cy + half);
        Glass.draw(canvas, RECT, radius, color, null);
    }

    private static void ring(Canvas canvas, float radius, int color, float progress) {
        if (progress >= 1) return;
        LINE.setStrokeWidth(dpf2(1.5f));
        LINE.setColor(alpha(color, 1 - progress));
        RECT.inset(dpf2(.75f), dpf2(.75f));
        canvas.drawRoundRect(RECT, radius - dpf2(.75f), radius - dpf2(.75f), LINE);
    }

    /** Clear glass with a ring; chosen, it fills and a bead comes out of its middle. */
    public static void radio(Canvas canvas, float cx, float cy, float size, float progress, int color, int checked) {
        final float half = (size / 2 - dpf2(.5f)) * (1 + .06f * travel(progress)), filled = part(progress, 0, .6f), bead = part(progress, .35f, 1);
        circle(canvas, cx, cy, half, ColorUtils.blendARGB(alpha(color, .12f), checked, filled));
        ring(canvas, half, color, filled);
        if (bead > 0) circle(canvas, cx, cy, half * .46f * (bead + .2f * travel(bead)), GlassTint.light(checked));
    }

    /** The same with corners; the tick is drawn once it is filled. It stays in its size, Telegram cuts off what is outside. */
    public static void checkbox(Canvas canvas, float cx, float cy, float size, float progress, int color, int checked, int tick) {
        final float half = size / 2 - dpf2(.5f), filled = part(progress, 0, .6f);
        final float radius = lerp(dpf2(5), dpf2(6), filled);
        rounded(canvas, cx, cy, half, radius, alpha(color, .12f));
        ring(canvas, radius, color, filled);
        if (filled > 0) {
            // a drop out of the middle: round on its way, the shape of the box when it fills it
            final float drop = half * (1 - (1 - filled) * (1 - filled));
            rounded(canvas, cx, cy, drop, lerp(drop, radius, filled * filled), checked);
        }
        final float drawn = part(progress, .35f, 1);
        if (drawn <= 0) return;
        final float u = size / 18, first = Math.min(1, drawn / .35f), second = Math.max(0, (drawn - .35f) / .65f);
        CHECK.rewind();
        CHECK.moveTo(cx - 4.2f * u, cy + .2f * u);
        CHECK.rLineTo(3 * u * first, 3 * u * first);
        if (second > 0) CHECK.rLineTo(5.6f * u * second, -5.8f * u * second);
        LINE.setStrokeWidth(2 * u);
        LINE.setColor(tick);
        canvas.drawPath(CHECK, LINE);
    }

    /** The bead of a slider is a lens over its bar: held, it grows. held: 0 to 1 */
    public static void slider(Canvas canvas, float cx, float cy, float held, float left, float right, float thickness, int start, int end) {
        BAR.rect.set(left, cy - thickness / 2, right, cy + thickness / 2);
        BAR.split = cx;
        BAR.start = start;
        BAR.end = end;
        held = held * held * (3 - 2 * held);
        final float w = lerp(dpf2(10), dpf2(14), held), h = lerp(dpf2(7), dpf2(9.5f), held);
        RECT.set(cx - w, cy - h, cx + w, cy + h);
        Glass.draw(canvas, RECT, h, alpha(start, 1 - SEEN * held), BAR);
    }
}
