package org.nekograph.feature.lock;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.nekograph.design.Ask;
import org.nekograph.design.glass.GlassKeys;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedFloat;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;

import java.math.BigInteger;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * The field a pattern is drawn on, in the place of the digits of Telegram's passcode screens.
 * The type of such a code is the number of its rows, so an old pattern can be drawn after another size was chosen.
 */
@SuppressLint("ViewConstructor")
public final class PatternPad extends View implements Theme.Colorable {

    private static final int SHORTEST = 2, DRAWN_MS = 300, WRONG_MS = 900, RED = 0xFFF05555;

    public final int size;
    private final PatternLook look;
    private final Runnable drawn;
    private IntSupplier ink;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final AnimatedFloat[] grown;
    private final StringBuilder code = new StringBuilder();
    private final Runnable clear = this::clear;
    private boolean drawing, wrong;
    private float x, y;

    private PatternPad(FrameLayout host, int size, PatternLook look, IntSupplier ink, Runnable drawn) {
        super(host.getContext());
        this.size = size;
        this.look = look;
        this.ink = ink;
        this.drawn = drawn;
        grown = new AnimatedFloat[size * size];
        for (int i = 0; i < grown.length; i++) grown[i] = new AnimatedFloat(this, 180, CubicBezierInterpolator.EASE_OUT_QUINT);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription(getString(R.string.NekoPatternDraw));
    }

    public static boolean isPattern(int type) {
        return type >= 2 && type <= 5;
    }

    /** Over the digits of the code screen; the button for the fingerprint stays. */
    public static PatternPad overDigits(PatternPad old, FrameLayout digits, View finger, View dots, int type, PatternLook look, Runnable drawn) {
        final PatternPad pad = put(old, digits, type, look, () -> GlassKeys.ink(digits), drawn, LayoutHelper.createFrame(236, 224, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 78, 0, 0));
        if (pad == null && old == null) return null;
        for (int i = 1; i < digits.getChildCount(); i++) {
            final View digit = digits.getChildAt(i);
            if (digit != pad && digit != finger) digit.setVisibility(pad == null ? VISIBLE : GONE);
        }
        dots.setVisibility(pad == null ? VISIBLE : GONE);
        return pad;
    }

    /** In the place of the two fields of the page for a new code. */
    public static PatternPad overFields(PatternPad old, View pin, View password, int type, PatternLook look, Runnable drawn) {
        final PatternPad pad = put(old, (FrameLayout) pin.getParent(), type, look, () -> Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), drawn, LayoutHelper.createFrame(264, 264, Gravity.CENTER_HORIZONTAL));
        if (pad == null) return null;
        AndroidUtilities.updateViewVisibilityAnimated(pin, false, 1f, false);
        AndroidUtilities.updateViewVisibilityAnimated(password, false, 1f, false);
        return pad;
    }

    private static PatternPad put(PatternPad old, FrameLayout host, int type, PatternLook look, IntSupplier ink, Runnable drawn, FrameLayout.LayoutParams place) {
        if (old != null && old.size == type && old.getParent() == host) {
            old.ink = ink;
            old.clear();
            return old;
        }
        if (old != null) host.removeView(old);
        if (!isPattern(type)) return null;
        final PatternPad pad = new PatternPad(host, type, look, ink, drawn);
        host.addView(pad, place);
        return pad;
    }

    /** Adds "Pattern" to the menu of the page for a new code. */
    public static void offer(BaseFragment page, ActionBarMenuItem menu, ActionBarMenuSubItem toDigits, PatternLook look, IntConsumer use) {
        menu.setContentDescription(getString(R.string.AccDescrMoreOptions));
        menu.addSubItem(0, R.drawable.msg_edit, getString(R.string.NekoPatternUse)).setOnClickListener(v -> {
            menu.toggleSubMenu();
            final CharSequence[] names = new CharSequence[look.size.options.length];
            for (int i = 0; i < names.length; i++) names[i] = getString(look.size.options[i]);
            Ask.pick(page, getString(R.string.NekoPatternSize), names, look.size.get(), size -> {
                look.size.set(size);
                toDigits.setText(getString(R.string.PasscodeSwitchToPIN));
                toDigits.setIcon(R.drawable.msg_pin_code);
                use.accept(size + 2);
            });
        });
    }

    public String code() {
        return code.toString();
    }

    /** Called while {@link #drawn} runs. */
    public void wrong() {
        wrong = true;
        if (look.noError.on()) clear();
        else later(WRONG_MS);
        invalidate();
    }

    private void clear() {
        removeCallbacks(clear);
        code.setLength(0);
        drawing = wrong = false;
        invalidate();
    }

    private void later(int ms) {
        removeCallbacks(clear);
        postDelayed(clear, ms);
    }

    private float step() {
        return Math.min(getWidth(), getHeight()) / (float) size;
    }

    private float nodeX(int node) {
        return getWidth() / 2f + (node % size - (size - 1) / 2f) * step();
    }

    private float nodeY(int node) {
        return getHeight() / 2f + (node / size - (size - 1) / 2f) * step();
    }

    private boolean has(int node) {
        return code.indexOf(String.valueOf((char) ('A' + node))) >= 0;
    }

    @Override
    @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        final int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            // the digits fade while the user has to wait after too many tries
            if (((View) getParent()).getAlpha() < .9f) return false;
            clear();
            drawing = true;
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if (!drawing) return true;
        if (action == MotionEvent.ACTION_CANCEL) {
            clear();
            return true;
        }
        for (int i = 0; i < event.getHistorySize(); i++) reach(event.getHistoricalX(i), event.getHistoricalY(i));
        reach(event.getX(), event.getY());
        if (action == MotionEvent.ACTION_UP) {
            drawing = false;
            if (code.length() < SHORTEST) {
                clear();
            } else {
                later(DRAWN_MS);
                drawn.run();
            }
        }
        invalidate();
        return true;
    }

    private void reach(float x, float y) {
        this.x = x;
        this.y = y;
        for (int node = 0; node < grown.length; node++) {
            if (has(node) || Math.hypot(x - nodeX(node), y - nodeY(node)) > step() * .3f) continue;
            if (code.length() > 0) {
                // dots that are passed over belong to the pattern
                final int last = code.charAt(code.length() - 1) - 'A', columns = node % size - last % size, rows = node / size - last / size;
                final int parts = BigInteger.valueOf(columns).gcd(BigInteger.valueOf(rows)).intValue();
                for (int i = 1; i < parts; i++) {
                    final int between = last + i * (rows / parts * size + columns / parts);
                    if (!has(between)) add(between);
                }
            }
            add(node);
            return;
        }
    }

    private void add(int node) {
        code.append((char) ('A' + node));
        if (look.vibrate.on()) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final boolean seen = !look.unseen.on() || wrong;
        final int color = ink.getAsInt(), now = wrong ? RED : color;
        if (seen && code.length() > 0) {
            line.rewind();
            for (int i = 0; i < code.length(); i++) {
                final int node = code.charAt(i) - 'A';
                if (i == 0) line.moveTo(nodeX(node), nodeY(node));
                else line.lineTo(nodeX(node), nodeY(node));
            }
            if (drawing) line.lineTo(x, y);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(4));
            paint.setColor(Theme.multAlpha(now, .5f));
            canvas.drawPath(line, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        for (int node = 0; node < grown.length; node++) {
            final boolean on = seen && has(node);
            final float t = grown[node].set(on ? 1 : 0);
            paint.setColor(on ? now : color);
            canvas.drawCircle(nodeX(node), nodeY(node), AndroidUtilities.lerp(dp(6), dp(9), t), paint);
        }
    }

    @Override
    public void updateColors() {
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        clear();
    }
}
