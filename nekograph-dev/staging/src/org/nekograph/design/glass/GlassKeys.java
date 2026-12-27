package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.annotation.TargetApi;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.PasscodeView;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The keys of a code: as large as on the lock screen of Android 16, all of them one surface of MaterialGlass (MIT) with its own
 * shader and springs. A held key swells, melts into the keys next to it and then pushes them away.
 */
public final class GlassKeys extends Drawable implements Theme.Colorable {

    public static final int SIZE = 80, GAP = 10;
    private static final int COLUMNS = 3, DELETE = 11, FINGER = 10;
    private static final float TINT = .75f, SIDE = .06f;
    /** How far a key reaches for its neighbours while it is ahead of them, and while it is let go. */
    private static final int MELT = 85, LEAVE = 60;
    private static final int COLOR_MS = 150;

    private final PasscodeView page;
    private final FrameLayout keys;
    private final Supplier<Bitmap> behind;
    private final IntSupplier typed;
    private final Key[] slots = new Key[12];
    private final Lens lens = new Lens();
    private ColorDrawable ground;
    private int ink, fill;
    private boolean plain;
    private float filled;
    private long last;

    private GlassKeys(PasscodeView page, FrameLayout keys, Supplier<Bitmap> behind, IntSupplier typed) {
        this.page = page;
        this.keys = keys;
        this.behind = behind;
        this.typed = typed;
        for (int i = 0; i < keys.getChildCount(); i++) {
            final View view = keys.getChildAt(i);
            if (!(view instanceof PasscodeView.PasscodeButton)) continue;
            final int number = (Integer) view.getTag();
            slots[number == 0 ? 10 : number == FINGER ? 11 : number == DELETE ? 9 : number - 1] = new Key((ViewGroup) view, number);
        }
    }

    public static boolean works() {
        return GlassMelt.works();
    }

    /** Each time the page comes. @return what lies behind the keys: the wallpaper, or the page of the theme */
    public static Drawable look(PasscodeView page, View back, FrameLayout keys, Drawable wallpaper, Supplier<Bitmap> behind, IntSupplier typed) {
        if (!works()) return wallpaper;
        if (!(keys.getBackground() instanceof GlassKeys)) keys.setBackground(new GlassKeys(page, keys, behind, typed));
        final GlassKeys glass = (GlassKeys) keys.getBackground();
        // the wallpaper of a theme is not a choice
        glass.plain = wallpaper == null || Theme.getActiveTheme().overrideWallpaper == null;
        glass.ground = glass.plain ? new ColorDrawable() : null;
        if (glass.plain) back.setBackgroundColor(0);
        glass.updateColors();
        return glass.plain ? glass.ground : wallpaper;
    }

    /** What is written over the background of the keys. */
    public static int ink(View keys) {
        return keys.getBackground() instanceof GlassKeys ? ((GlassKeys) keys.getBackground()).ink : 0xFFFFFFFF;
    }

    /** The background or the number of digits is another one now. */
    public static void changed(View keys) {
        if (keys != null && keys.getBackground() instanceof GlassKeys) keys.invalidate();
    }

    /** Also while the page is open and the theme becomes another one. */
    @Override
    public void updateColors() {
        if (plain) ground.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        ink = plain ? Theme.getColor(Theme.key_windowBackgroundWhiteBlackText) : 0xFFFFFFFF;
        fill = plain ? Theme.multAlpha(GlassTint.quiet(ink, Theme.key_windowBackgroundWhite, null), TINT) : 0x38FFFFFF;
        write(page);
        for (Key key : slots) key.color(0);
        final ViewGroup window = (ViewGroup) page.getParent();
        if (window == null || window.getChildCount() > 1) return;
        final int light = plain && !GlassTint.dark() ? WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS : 0;
        page.post(() -> bars(page, light));
    }

    @TargetApi(30)
    private static void bars(View page, int light) {
        final WindowInsetsController bars = page.getWindowInsetsController();
        if (bars != null) bars.setSystemBarsAppearance(light, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
    }

    private void write(View view) {
        if (view instanceof PasscodeView.PasscodeButton) return;
        if (view.getClass() == View.class) view.setBackgroundColor(Theme.multAlpha(ink, .19f)); // the line under a password
        if (view instanceof TextView) ((TextView) view).setTextColor(ink);
        if (view instanceof EditTextBoldCursor) ((EditTextBoldCursor) view).setCursorColor(ink);
        if (view instanceof ImageView) ((ImageView) view).setColorFilter(ink, PorterDuff.Mode.SRC_IN);
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) write(((ViewGroup) view).getChildAt(i));
    }

    @Override
    public void draw(Canvas canvas) {
        final Bitmap seen = behind.get();
        if (seen == null || !canvas.isHardwareAccelerated()) return;
        fade();
        for (Key key : slots) key.hold.step(keys);
        for (int i = 0; i < slots.length; i++) slots[i].place(i);
        lens.look(seen);
        for (int i = 0; i < slots.length; i++) if (slots[i].shown()) lens.draw(canvas, i);
    }

    /** The delete key takes the accent as soon as there is something to delete. */
    private void fade() {
        final long now = SystemClock.uptimeMillis();
        final int to = typed.getAsInt() > 0 ? 1 : 0;
        if (filled != to) {
            final float step = Math.min(now - last, 32) / (float) COLOR_MS;
            filled = to > filled ? Math.min(to, filled + step) : Math.max(to, filled - step);
            slots[9].color(filled);
            keys.postInvalidateOnAnimation();
        }
        last = now;
    }

    private Key at(int slot, int columns, int rows) {
        final int column = slot % COLUMNS + columns, row = slot / COLUMNS + rows;
        if (column < 0 || column >= COLUMNS || row < 0 || row >= slots.length / COLUMNS) return null;
        final Key key = slots[row * COLUMNS + column];
        return key.shown() ? key : null;
    }

    private static float shove(Key key) {
        return key == null ? 0 : key.hold.shove.at * dp(SIZE) * SIDE;
    }

    private final class Key {

        final ViewGroup view;
        final GlassHold hold = new GlassHold(GlassMotion.PRESS, true);
        final RectF box = new RectF();
        float corner, melt;
        int tint;

        Key(ViewGroup view, int number) {
            this.view = view;
            view.setBackground(null);
            view.setForeground(null);
            view.setStateListAnimator(null);
            view.setClipChildren(false);
            view.getLayoutParams().width = view.getLayoutParams().height = dp(SIZE);
            view.setOnTouchListener((v, e) -> {
                final int action = e.getActionMasked();
                hold.set(keys, action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE && v.isPressed());
                return false;
            });
            if (number >= FINGER) return;
            final TextView digit = (TextView) view.getChildAt(1), letters = (TextView) view.getChildAt(2);
            if (number == 0) letters.setText("");
            final boolean both = letters.length() > 0;
            digit.setTypeface(Typeface.DEFAULT);
            digit.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 32);
            letters.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            ((FrameLayout.LayoutParams) digit.getLayoutParams()).topMargin = both ? -dp(8) : 0;
            ((FrameLayout.LayoutParams) letters.getLayoutParams()).topMargin = dp(20);
        }

        boolean shown() {
            return view.getVisibility() == View.VISIBLE && view.getWidth() > 0;
        }

        void color(float accent) {
            tint = plain ? ColorUtils.blendARGB(fill, Theme.multAlpha(GlassTint.accent(), TINT), accent) : ColorUtils.blendARGB(fill, 0x73FFFFFF, accent);
            final int on = plain ? ColorUtils.blendARGB(ink, GlassTint.onAccent(null), accent) : ink;
            ((ImageView) view.getChildAt(0)).setColorFilter(on, PorterDuff.Mode.SRC_IN);
            ((TextView) view.getChildAt(1)).setTextColor(on);
            ((TextView) view.getChildAt(2)).setTextColor(Theme.multAlpha(on, .7f));
        }

        /** It takes the room from its neighbours, and gives way to them. */
        void place(int slot) {
            final float grow = Math.max(0, hold.press.at) * dp(SIZE) * SIDE;
            box.set(view.getLeft() - grow + shove(at(slot, -1, 0)), view.getTop() - grow + shove(at(slot, 0, -1)),
                    view.getRight() + grow - shove(at(slot, 1, 0)), view.getBottom() + grow - shove(at(slot, 0, 1)));
            final float half = Math.min(box.width(), box.height()) / 2;
            corner = half;
            final float ahead = hold.press.at - hold.shove.at;
            melt = dp(ahead > 0 ? MELT : LEAVE) * Math.abs(ahead);
            final float x = box.centerX() - (view.getLeft() + view.getRight()) / 2f, y = box.centerY() - (view.getTop() + view.getBottom()) / 2f;
            for (int i = 0; i < view.getChildCount(); i++) {
                final View content = view.getChildAt(i);
                content.setTranslationX(x);
                content.setTranslationY(y);
                content.setScaleX(1 + 2 * grow / dp(SIZE));
                content.setScaleY(content.getScaleX());
            }
            // Telegram lets the keys come in
            box.inset(box.width() * (1 - view.getScaleX()) / 2, box.height() * (1 - view.getScaleY()) / 2);
        }
    }

    /** GlassShader of MaterialGlass as it is. Every key draws the field around it, with the keys it can touch. */
    @TargetApi(33)
    private final class Lens {

        private static final int NEAR = 5;
        private final RuntimeShader shader = new RuntimeShader(AndroidUtilities.readRes(R.raw.neko_glass_shapes));
        private final Paint paint = new Paint();
        private final Matrix place = new Matrix(), toKeys = new Matrix();
        private final float[] centers = new float[2 * NEAR], halves = new float[2 * NEAR], corners = new float[4 * NEAR], tints = new float[4 * NEAR], melts = new float[NEAR];
        private int count;

        Lens() {
            shader.setFloatUniform("strength", 100);
            shader.setFloatUniform("aberration", 32);
            shader.setFloatUniform("lightAngle", (float) Math.toRadians(45));
            shader.setFloatUniform("fresnelPower", 1);
            shader.setFloatUniform("rimSharpness", 4);
            shader.setFloatUniform("rimStrength", 1);
            shader.setFloatUniform("rimFloor", .15f);
            // sizedFor(80dp)
            shader.setFloatUniform("bevelWidth", AndroidUtilities.dpf2(16.8f));
            shader.setFloatUniform("extrusion", AndroidUtilities.dpf2(5.2f));
        }

        /** The small copy of the background, laid where the background is. */
        void look(Bitmap seen) {
            final View field = (View) keys.getParent(), back = (View) field.getParent();
            place.set(keys.getMatrix());
            place.postTranslate(keys.getLeft() + field.getLeft(), keys.getTop() + field.getTop());
            place.invert(toKeys);
            toKeys.preScale(back.getWidth() / (float) seen.getWidth(), back.getHeight() / (float) seen.getHeight());
            final BitmapShader image = new BitmapShader(seen, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            image.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
            image.setLocalMatrix(toKeys);
            shader.setInputShader("background", image);
        }

        void draw(Canvas canvas, int slot) {
            final Key key = slots[slot];
            count = 0;
            add(key);
            add(at(slot, -1, 0));
            add(at(slot, 1, 0));
            add(at(slot, 0, -1));
            add(at(slot, 0, 1));
            shader.setIntUniform("count", count);
            shader.setFloatUniform("centers", centers);
            shader.setFloatUniform("halfSizes", halves);
            shader.setFloatUniform("cornerRadii", corners);
            shader.setFloatUniform("tints", tints);
            shader.setFloatUniform("mergeRadii", melts);
            paint.setShader(shader);
            paint.setAlpha((int) (255 * key.view.getAlpha()));
            final int room = dp(GAP) / 2;
            canvas.drawRect(key.view.getLeft() - room, key.view.getTop() - room, key.view.getRight() + room, key.view.getBottom() + room, paint);
            GlassRim.glow(canvas, key.box, key.corner, key.hold.press.at);
        }

        private void add(Key key) {
            if (key == null) return;
            final int i = count++;
            centers[2 * i] = key.box.centerX();
            centers[2 * i + 1] = key.box.centerY();
            halves[2 * i] = key.box.width() / 2;
            halves[2 * i + 1] = key.box.height() / 2;
            for (int c = 0; c < 4; c++) {
                corners[4 * i + c] = key.corner;
                tints[4 * i + c] = (key.tint >> (c == 3 ? 24 : 16 - 8 * c) & 0xFF) / 255f;
            }
            melts[i] = key.melt;
        }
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
