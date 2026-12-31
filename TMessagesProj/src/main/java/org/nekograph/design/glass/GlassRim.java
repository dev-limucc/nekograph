package org.nekograph.design.glass;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;

/** Light and shade of glass on a button, and what a finger does to it: it glows and keeps its shape. */
public final class GlassRim extends Drawable implements Theme.Colorable {

    private static final Paint GLOW = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint SHADE = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF BOUNDS = new RectF();

    private final RectF rect = new RectF();
    private final float radius;
    private final int color;
    private final BlurredBackgroundDrawable glass;
    /** With another theme: gives the button its colours again. null: whoever has the button does it. */
    private Runnable again;
    private int inset;
    private float press, left, right;

    private GlassRim(float radius, int color, BlurredBackgroundDrawable glass) {
        this.radius = radius;
        this.color = color;
        this.glass = glass;
    }

    /** inset: how far inside the view it lies */
    GlassRim(float radius, int color, int inset) {
        this(radius, color, null);
        this.inset = inset;
    }

    GlassRim again(Runnable again) {
        this.again = again;
        return this;
    }

    /** Telegram renews a button only when its own colour is another one, but glass also has the colour of the window in it. */
    @Override
    public void updateColors() {
        if (again != null && getCallback() != null) again.run();
    }

    private static boolean works() {
        return Glass.on() && Build.VERSION.SDK_INT >= 33;
    }

    /** Over a button with its own colour. radius in dp; more than half the height is a pill */
    public static void set(View button, boolean filled, int radius) {
        if (works()) button.setForeground(filled ? new GlassRim(AndroidUtilities.dp(radius), 0, null) : null);
    }

    /** The whole face of a round button. */
    public static void face(View button, int color) {
        if (!works() || button.getTag(R.id.neko_glass_piece) != null) return;
        final Drawable now = button.getBackground();
        if (!(now instanceof GlassRim) || ((GlassRim) now).color != color) button.setBackground(new GlassRim(AndroidUtilities.dp(100), color, null));
    }

    /** A bar that is one long button, with a round icon at its start. Again after a change of the theme. */
    public static void bar(View bar, ImageView icon) {
        if (!works()) return;
        face(bar, Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite), .85f));
        face(icon, GlassTint.accent());
        icon.setColorFilter(GlassTint.onAccent(null), PorterDuff.Mode.SRC_IN);
        if (bar.getStateListAnimator() == null) GlassPress.apply(bar, .02f);
    }

    /** Over a button that is a piece of Telegram's glass. */
    static void over(View button, BlurredBackgroundDrawable glass) {
        button.setForeground(new GlassRim(0, 0, glass));
    }

    static void press(View button, float press) {
        press(button.getForeground(), press);
        press(button.getBackground(), press);
    }

    private static void press(Drawable face, float press) {
        if (!(face instanceof GlassRim)) return;
        final GlassRim rim = (GlassRim) face;
        rim.press = Math.max(0, press);
        if (rim.glass != null && rim.glass.melt != null) rim.glass.melt.light(rim.press);
        rim.invalidateSelf();
    }

    /** The buttons next to a growing one in its row give it the room, as in the button group of MaterialGlass. */
    static void give(View button, float room) {
        if (!(button.getBackground() instanceof GlassRim) || !(button.getParent() instanceof ViewGroup)) return;
        final ViewGroup row = (ViewGroup) button.getParent();
        for (int i = 0; i < row.getChildCount(); i++) {
            final View v = row.getChildAt(i);
            if (v == button || !(v.getBackground() instanceof GlassRim) || v.getBottom() <= button.getTop() || v.getTop() >= button.getBottom()) continue;
            final GlassRim rim = (GlassRim) v.getBackground();
            final int after = v.getLeft() - button.getRight(), before = button.getLeft() - v.getRight(), near = AndroidUtilities.dp(24);
            if (after >= 0 && after < near) rim.left = room;
            else if (before >= 0 && before < near) rim.right = room;
            rim.invalidateSelf();
        }
    }

    static int inset(View button) {
        return button.getBackground() instanceof GlassRim ? ((GlassRim) button.getBackground()).inset : 0;
    }

    /** Only the light, over something that scrolls and keeps its own colour. */
    public static void light(Canvas canvas, RectF r, float alpha) {
        light(canvas, r, r.height() / 2, alpha);
    }

    private static void light(Canvas canvas, RectF r, float radius, float alpha) {
        if (!works() || !canvas.isHardwareAccelerated() || alpha <= .01f || r.isEmpty()) return;
        final int layer = alpha < 1 ? canvas.saveLayerAlpha(r, (int) (255 * alpha)) : -1;
        Glass.draw(canvas, r, radius, 0, null);
        if (layer >= 0) canvas.restoreToCount(layer);
    }

    public static void pill(Canvas canvas, Path pill, float alpha) {
        pill.computeBounds(BOUNDS, true);
        light(canvas, BOUNDS, alpha);
    }

    public static void pill(Canvas canvas, float left, float top, float right, float bottom, float alpha) {
        BOUNDS.set(left, top, right, bottom);
        light(canvas, BOUNDS, alpha);
    }

    public static void notice(Canvas canvas, Drawable back) {
        BOUNDS.set(back.getBounds());
        light(canvas, BOUNDS, AndroidUtilities.dp(16), 1);
    }

    /** Glass answers a finger itself, without Telegram's grey circle. Before the finger comes: a ripple keeps its first colour. */
    static void plain(View view) {
        final Drawable back = view.getBackground();
        if (back instanceof RippleDrawable && back != view.getTag(R.id.neko_glass_plain)) {
            ((RippleDrawable) back).setColor(ColorStateList.valueOf(0));
            view.setTag(R.id.neko_glass_plain, back);
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) plain(((ViewGroup) view).getChildAt(i));
    }

    /** Glass under a finger takes some more of the accent, with the light where the finger is. */
    static void lit(Canvas canvas, RectF r, float radius, float press, float x) {
        accent(canvas, r, radius, press);
        glow(canvas, r, radius, press, x, r.height());
    }

    static void accent(Canvas canvas, RectF r, float radius, float share) {
        SHADE.setColor(Theme.multAlpha(GlassTint.accent(), .22f * Math.min(1, share)));
        canvas.drawRoundRect(r, radius, radius, SHADE);
    }

    static void glow(Canvas canvas, RectF r, float radius, float press) {
        glow(canvas, r, radius, press, r.centerX(), Math.max(r.width(), r.height()));
    }

    static void glow(Canvas canvas, RectF r, float radius, float press, float x, float size) {
        if (press <= .01f) return;
        GLOW.setShader(new RadialGradient(x, r.centerY(), Math.max(1, size * .6f), GlassTint.dark() ? 0x2BFFFFFF : 0x59FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        GLOW.setAlpha((int) (255 * Math.min(1, press)));
        canvas.drawRoundRect(r, radius, radius, GLOW);
    }

    @Override
    public void draw(Canvas canvas) {
        if (!canvas.isHardwareAccelerated()) return;
        if ((glass != null || color == 0) && getCallback() instanceof View) plain((View) getCallback());
        rect.set(glass != null ? glass.getPaddedBounds() : getBounds());
        rect.inset(inset, inset);
        rect.left += left;
        rect.right -= right;
        final float half = Math.min(rect.width(), rect.height()) / 2, r = glass != null ? half : Math.min(radius, half);
        if (glass == null) Glass.draw(canvas, rect, r, color, null);
        if (glass == null) glow(canvas, rect, r, press);
        else if (press > .01f && glass.melt == null) lit(canvas, rect, r, press, rect.centerX());
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
