package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;

import android.animation.ValueAnimator;
import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.Components.FragmentFloatingButton;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.utils.glass.source.GlassSource;

/**
 * A piece of glass that flows out of another one and back, as in MaterialGlass (MIT): both are one drop while it moves, the
 * melting is 4t(1-t) of its size, so it is crisp at both ends. The other piece goes on drawing itself.
 */
public final class GlassMelt {

    /** MaterialGlass melts 60dp for its buttons of 96dp. */
    private static final float REACH = 60 / 96f;
    /** Room around a column of buttons for the drop. */
    private static final int ROOM = 30;

    private final RectF piece = new RectF(), from = new RectF();
    private float radius, fromRadius, press, lit, corner, neck, t = 1;
    private int fromTint;
    private boolean pours, alone;
    /** The drop at the send button is on its way. */
    boolean flowing;
    private View bar;
    private Lens lens;

    private GlassMelt() {
    }

    static boolean works() {
        return Glass.on() && Build.VERSION.SDK_INT >= 33;
    }

    private static GlassMelt of(View view) {
        GlassMelt m = (GlassMelt) view.getTag(R.id.neko_glass_melt);
        if (m == null) view.setTag(R.id.neko_glass_melt, m = new GlassMelt());
        return m;
    }

    /** The glass a view draws itself: it can melt and changes its shape under a finger. */
    public static void piece(View view, BlurredBackgroundDrawable glass) {
        if (!works()) return;
        view.setTag(R.id.neko_glass_piece, glass);
        glass.melt = of(view);
        GlassRim.over(view, glass);
    }

    /** The glass of a menu: another class says where the drop is. */
    static GlassMelt pour(BlurredBackgroundDrawable glass) {
        if (glass.melt == null) glass.melt = new GlassMelt();
        return glass.melt;
    }

    /** alone: nobody else draws the piece it comes from */
    void between(RectF from, int fromTint, float corner, float neck, boolean alone) {
        this.from.set(from);
        this.fromTint = fromTint;
        this.corner = corner;
        this.neck = neck;
        this.alone = alone;
        fromRadius = Math.min(from.width(), from.height()) / 2;
        pours = true;
        t = .5f;
    }

    /** Under what the button shows, so its icon stays clear. */
    void light(float press) {
        lit = press;
    }

    /** @return false: there is no lens for this canvas, then Telegram draws the glass */
    public boolean draw(Canvas canvas, Rect at, GlassSource source, float x, float y, float intensity, float index, int tint, int shadow, float shadowRadius, float shadowY) {
        if (t <= 0 || !canvas.isHardwareAccelerated()) return t <= 0;
        final boolean menu = corner > 0;
        piece.set(at);
        radius = menu ? corner : Math.min(at.width(), at.height()) / 2f;
        if (!menu) alone = t >= 1;
        if (alone && !menu) {
            from.set(piece.centerX(), piece.centerY(), piece.centerX(), piece.centerY());
            fromRadius = 0;
        }
        lens().glass(canvas, source, x, y, intensity, index, tint, shadow, shadowRadius, shadowY);
        if (lit > .01f) GlassRim.lit(canvas, piece, radius, lit, piece.centerX());
        return true;
    }

    private Lens lens() {
        return lens == null ? lens = new Lens() : lens;
    }

    /** Telegram's animators give an eased value: back to the time, then out with a spring and in calmly. power: of its curve */
    private static float way(float eased, boolean out, float power) {
        final float x = Math.max(0, Math.min(1, eased));
        final float time = (float) (out ? 1 - Math.pow(1 - x, 1 / power) : Math.pow(x, 1 / power));
        return out ? GlassMotion.OUT.getInterpolation(time) : calm(time);
    }

    static float calm(float t) {
        return t * t * (3 - 2 * t);
    }

    static float part(float x, float start, float end) {
        return Math.max(0, Math.min(1, (x - start) / (end - start)));
    }

    /* The round buttons over the message field */

    /** bar: the glass of the message field, the lowest button comes out of it */
    public static void column(ViewGroup column, BlurredBackgroundDrawable bar) {
        if (!works()) return;
        column.setTag(R.id.neko_glass_piece, bar);
        final FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) column.getLayoutParams();
        lp.width += dp(ROOM);
        lp.height += dp(ROOM);
        lp.bottomMargin -= dp(ROOM);
        column.setPadding(dp(ROOM), 0, 0, dp(ROOM));
        column.setClipToPadding(false);
        column.setClipChildren(false);
    }

    /** rest: how far over the lowest place the button ends */
    public static void inColumn(ViewGroup column, ViewGroup button, boolean out, float visible, float rest) {
        final View glass = button.getChildAt(0);
        final Object bar = column.getTag(R.id.neko_glass_piece);
        if (!works() || bar == null || !(glass.getTag(R.id.neko_glass_piece) instanceof BlurredBackgroundDrawable) || button.getHeight() == 0) return;
        button.setClipChildren(false);
        final GlassMelt m = of(glass);
        final float way = way(visible, out, 2), middle = button.getTop() + glass.getTop() + glass.getHeight() / 2f;
        View below = null;
        for (int i = 0; i < column.getChildCount(); i++) {
            final View v = column.getChildAt(i);
            if (v != button && v.getVisibility() == View.VISIBLE && v.getTranslationY() > -rest + 1 && (below == null || v.getTranslationY() < below.getTranslationY())) below = v;
        }
        final Rect field = ((BlurredBackgroundDrawable) bar).getPaddedBounds();
        final float top = field.top - column.getTop() - column.getTranslationY();
        final float start = below != null ? below.getTranslationY() : top + dp(22) - middle;
        final float y = lerp(start, -rest, way);
        button.setAlpha(1);
        button.setTranslationY(y);
        if (!button.isPressed()) {
            button.setScaleX(1);
            button.setScaleY(1);
        }
        if (below != null) {
            final float half = glass.getWidth() / 2f - dp(6), cx = glass.getWidth() / 2f, cy = glass.getHeight() / 2f + start - y;
            m.from.set(cx - half, cy - half, cx + half, cy + half);
            m.fromRadius = half;
        } else {
            m.from.set(field);
            m.from.offset(-column.getLeft() - button.getLeft() - glass.getLeft(), -column.getTop() - column.getTranslationY() - button.getTop() - y - glass.getTop());
            m.fromRadius = dp(22);
        }
        m.fromTint = 0;
        m.t = visible >= 1 ? 1 : Math.min(way, .999f);
        final float content = part(way, .45f, .9f);
        for (int i = 0; i < ((ViewGroup) glass).getChildCount(); i++) fade(((ViewGroup) glass).getChildAt(i), content);
        if (button.getChildCount() > 1) fade(button.getChildAt(1), content);
        glass.invalidate();
    }

    /** Next to the alpha the view has for other reasons. */
    static void fade(View view, float alpha) {
        if (Build.VERSION.SDK_INT >= 29) view.setTransitionAlpha(alpha);
    }

    /* The small button over the round one of a list */

    /** The round one comes first and goes last, in between the small one flows out of it and back. @return false: as Telegram moves it */
    public static boolean floating(FragmentFloatingButton button, boolean out, float visible, Utilities.Callback<Float> shift) {
        if (!works() || !(button.getParent() instanceof ViewGroup) || button.getHeight() == 0) return false;
        final ViewGroup parent = (ViewGroup) button.getParent();
        final boolean small = GlassFab.small(button);
        FragmentFloatingButton other = null;
        for (int i = 0; i < parent.getChildCount(); i++) {
            final View v = parent.getChildAt(i);
            if (v != button && v instanceof FragmentFloatingButton && GlassFab.small(v) != small && (v.getVisibility() == View.VISIBLE || ((FragmentFloatingButton) v).getButtonVisible())) other = (FragmentFloatingButton) v;
        }
        if (other == null) return false;
        visible = Math.max(0, Math.min(1, visible));
        final float left = (float) (out ? 1 - Math.pow(1 - visible, .2f) : Math.pow(visible, .2f));
        final float round = calm(part(left, 0, .5f));
        button.setVisibility(visible > 0 ? View.VISIBLE : View.GONE);
        if (!small) {
            FragmentFloatingButton.setAnimatedVisibility(button, round);
            button.setVisibility(visible > 0 ? View.VISIBLE : View.GONE);
            shift.run(dp(40) * (1 - round));
            return true;
        }
        final float time = part(left, .45f, 1), way = out ? GlassMotion.OUT.getInterpolation(time) : calm(time);
        final float apart = other.getTop() + other.getTranslationY() + other.getHeight() / 2f - button.getTop() - button.getTranslationY() - button.getHeight() / 2f;
        final float cx = button.getWidth() / 2f, cy = button.getHeight() / 2f + apart * way + dp(40) * (1 - round), half = other.getWidth() / 2f * lerp(.4f, 1, round);
        final GlassMelt m = of(button);
        m.from.set(cx - half, cy - half, cx + half, cy + half);
        m.fromRadius = half;
        m.fromTint = GlassTint.accent();
        m.t = visible >= 1 ? 1 : Math.min(way, .999f);
        button.setAlpha(1);
        button.setScaleX(1);
        button.setScaleY(1);
        for (int i = 0; i < button.getChildCount(); i++) fade(button.getChildAt(i), part(way, .45f, .9f));
        button.invalidate();
        shift.run(apart * (1 - way));
        return true;
    }

    /* The buttons of the header */

    /** buttons: one button or the row of them on this piece of glass. @return false: nothing is pressed, the glass draws itself */
    public static boolean header(Canvas canvas, BlurredBackgroundDrawable glass, View bar, View buttons) {
        if (!works() || buttons == null) return false;
        final ViewGroup row = buttons instanceof ActionBarMenu ? (ViewGroup) buttons : null;
        View pressed = null;
        float press = .01f;
        for (int i = 0, n = row == null ? 1 : row.getChildCount(); i < n; i++) {
            final View v = row == null ? buttons : row.getChildAt(i);
            GlassRim.plain(v);
            final float held = held(v, bar);
            if (held > press) {
                press = held;
                pressed = v;
            }
        }
        if (pressed == null) return false;
        final RectF r = new RectF(glass.getPaddedBounds());
        final float corner = r.height() / 2, grown = 1 + dpf2(5) / r.width() * press;
        canvas.save();
        canvas.scale(grown, 1 + dpf2(5) / r.height() * press, r.centerX(), r.centerY());
        glass.draw(canvas);
        GlassRim.lit(canvas, r, corner, press, pressed.getX() + pressed.getWidth() / 2f + (row == null ? 0 : row.getX()));
        canvas.restore();
        return true;
    }

    /* The send button */

    /** The circle at the end of the message field, for the microphone and for sending. */
    public static void circle(View view, Canvas canvas, RectF rect, float radius, Paint paint) {
        final GlassMelt m = (GlassMelt) view.getTag(R.id.neko_glass_melt);
        final boolean works = works() && canvas.isHardwareAccelerated();
        if (!works || m != null && m.flowing) {
            canvas.drawRoundRect(rect, radius, radius, paint);
            if (works && m.t < 1) m.drop(canvas, rect, radius, paint.getColor());
            return;
        }
        final float press = m == null ? 0 : Math.max(0, m.press);
        rect.inset(-rect.width() * .06f * press, -rect.height() * .06f * press);
        Glass.draw(canvas, rect, rect.height() / 2, paint.getColor(), null);
        GlassRim.glow(canvas, rect, rect.height() / 2, press);
    }

    private void drop(Canvas canvas, RectF into, float corner, int color) {
        final float half = lerp(dpf2(8), dpf2(12), t), cx = lerp(into.left - dpf2(6), into.centerX(), t);
        piece.set(cx - half, into.centerY() - half, cx + half, into.centerY() + half);
        radius = half;
        from.set(into);
        fromRadius = corner;
        fromTint = color;
        lens().flat(canvas, color, part(t, 0, .15f));
    }

    /** The send button comes, once: what was next to the circle runs into it. */
    public static void send(View button) {
        if (!works() || !(button.getParent() instanceof ViewGroup)) return;
        final View circle = ((ViewGroup) button.getParent()).getChildAt(0);
        final GlassMelt m = of(circle), over = of(button);
        if (m.t < 1) return;
        m.t = 0;
        m.flowing = over.flowing = true;
        final ValueAnimator run = ValueAnimator.ofFloat(0, 1);
        run.setDuration(360);
        run.addUpdateListener(a -> {
            m.t = (float) a.getAnimatedValue();
            m.flowing = over.flowing = m.t < 1;
            circle.invalidate();
            button.invalidate();
        });
        button.post(run::start);
    }

    /** Under a finger the piece is lit, or the one a view consists of. */
    static void press(View view, float press) {
        GlassRim.press(view, press);
        if (view instanceof ViewGroup && ((ViewGroup) view).getChildCount() > 0) GlassRim.press(((ViewGroup) view).getChildAt(0), press);
        final GlassMelt m = (GlassMelt) view.getTag(R.id.neko_glass_melt);
        if (m == null) return;
        view.invalidate();
        if (m.bar != null) m.bar.invalidate();
    }

    /** For a button that something else draws: that is drawn again while a finger is on it. */
    static float held(View button, View drawnBy) {
        final GlassMelt m = of(button);
        if (m.bar == null) {
            m.bar = drawnBy;
            GlassPress.still(button);
        }
        return m.press;
    }

    static float pressed(View view) {
        return of(view).press;
    }

    static void pressed(View view, float press) {
        final GlassMelt m = of(view);
        m.press = press;
        view.invalidate();
        if (m.bar != null) m.bar.invalidate();
    }

    @TargetApi(33)
    private final class Lens {

        private final RuntimeShader shader = new RuntimeShader(AndroidUtilities.readRes(R.raw.neko_glass_melt));
        private final RenderNode node = new RenderNode("NekoMelt");
        private final Paint paint = new Paint();
        private final Rect bounds = new Rect();

        void glass(Canvas canvas, GlassSource source, float x, float y, float intensity, float index, int tint, int shadow, float shadowRadius, float shadowY) {
            place(dp(24));
            uniforms(bounds.left, bounds.top, tint, shadow);
            shader.setFloatUniform("refract_index", index);
            shader.setFloatUniform("refract_intensity", intensity);
            shader.setFloatUniform("fall", Math.max(1, shadowRadius), shadowY);
            node.setPosition(bounds);
            node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "img"));
            final Canvas c = node.beginRecording(bounds.width(), bounds.height());
            try {
                c.translate(-bounds.left - x, -bounds.top - y);
                source.draw(c, bounds.left + x, bounds.top + y, bounds.right + x, bounds.bottom + y);
            } finally {
                node.endRecording();
            }
            canvas.drawRenderNode(node);
        }

        void flat(Canvas canvas, int color, float alpha) {
            place(dp(2));
            uniforms(0, 0, color, 0);
            shader.setFloatUniform("refract_index", 1.5f);
            shader.setFloatUniform("refract_intensity", 0);
            shader.setFloatUniform("fall", 1, 0);
            shader.setInputShader("img", new LinearGradient(0, 0, 1, 0, color, color, Shader.TileMode.CLAMP));
            paint.setShader(shader);
            paint.setAlpha((int) (255 * alpha));
            canvas.drawRect(bounds, paint);
        }

        /** Both pieces, but of a wide one that draws itself only what is near. */
        private void place(int around) {
            final float reach = merge() / 2 + around;
            if (pours && alone) {
                bounds.set((int) (Math.min(piece.left, from.left) - reach), (int) (Math.min(piece.top, from.top) - reach), (int) (Math.max(piece.right, from.right) + reach), (int) (Math.max(piece.bottom, from.bottom) + reach));
                return;
            }
            bounds.set((int) (piece.left - 2 * reach), (int) (Math.min(piece.top, from.top) - reach), (int) (piece.right + 2 * reach), (int) (Math.max(piece.bottom, Math.min(from.bottom, piece.bottom + dp(60))) + reach));
        }

        private float merge() {
            return pours ? neck : REACH * piece.height() * 4 * Math.max(0, t * (1 - t));
        }

        private void uniforms(float left, float top, int tint, int shadow) {
            shader.setFloatUniform("piece", piece.centerX() - left, piece.centerY() - top, piece.width() / 2, piece.height() / 2);
            shader.setFloatUniform("from", from.centerX() - left, from.centerY() - top, from.width() / 2, from.height() / 2);
            shader.setFloatUniform("radii", radius, fromRadius);
            shader.setFloatUniform("merge", merge());
            shader.setFloatUniform("alone", alone ? 1 : 0);
            shader.setFloatUniform("thickness", Math.max(1, Math.min(dp(pours ? 12 : 11), piece.height() / 5)));
            shader.setFloatUniform("gleam", !pours ? .55f : ColorUtils.calculateLuminance(tint) < .4 ? .75f : 1);
            color("tint", tint);
            color("from_tint", fromTint == 0 ? tint : fromTint);
            color("shadow", shadow);
        }

        private void color(String name, int c) {
            final float a = Color.alpha(c) / 255f;
            shader.setFloatUniform(name, Color.red(c) / 255f * a, Color.green(c) / 255f * a, Color.blue(c) / 255f * a, a);
        }
    }
}
