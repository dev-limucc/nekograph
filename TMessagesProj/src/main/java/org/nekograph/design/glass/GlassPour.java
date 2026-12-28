package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.lerp;

import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.AnimationUtils;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout;
import org.telegram.ui.ActionBar.MenuOverlayHost;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.Components.PopupSwipeBackLayout;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.utils.glass.source.GlassSourceColor;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Every menu, as MaterialGlass opens one: a bead drops out of what was tapped, on a neck until it is clear of it, and unrolls
 * into the sheet, its rows one after another; closed, the sheet rolls up and goes back in.
 */
public final class GlassPour {

    private static final GlassMotion.Spring OPEN = new GlassMotion.Spring(.75f, 200);
    /** It is a bead until here, then it unrolls. */
    private static final float BEAD = .4f;
    private static final float STAGGER = .08f, GONE = .02f, DISABLED = .38f;
    private static final int LENS = 0x4D;
    static final int CORNER = 24, EDGE = 6;
    private static final int GAP = 8, NECK = 40, OVER = 6, SHIFT = 12, FINGER = 44, BARE = 38, SMALL = 32, LARGE = 48, BUTTON = 64;
    /** What a window gets around it for the neck. */
    private static final int ROOM = 64;

    private static final RectF SAID = new RectF();
    private static WeakReference<View> said = new WeakReference<>(null), touchedIn = new WeakReference<>(null);
    private static float touchX, touchY;
    private static long saidAt, touchedAt;

    private final ActionBarPopupWindowLayout menu;
    private final View host;
    final GlassRows rows;
    private final GlassMotion.Moving out = new GlassMotion.Moving();
    private final RectF piece = new RectF(), from = new RectF(), sheet = new RectF(), source = new RectF();
    private final Path clip = new Path();
    private final Rect padding = new Rect();
    private final int[] place = new int[2];
    private List<View> moved;
    private boolean opened = true, placed, down, toLeft;
    private long last;
    public boolean done = true;

    /** host: draws the menu */
    private GlassPour(ActionBarPopupWindowLayout menu, View host) {
        this.menu = menu;
        this.host = host;
        rows = new GlassRows(host);
        out.put(1);
    }

    /** The next one of this menu. One that a new page has cut off would leave rows that cannot be seen. */
    private static GlassPour next(ActionBarPopupWindowLayout menu, View host) {
        rest(menu);
        return menu.pour = new GlassPour(menu, host);
    }

    private static void rest(ActionBarPopupWindowLayout menu) {
        final GlassPour before = menu.pour;
        menu.pour = null;
        if (before == null || before.done) return;
        before.done = true;
        before.opened = false;
        before.out.put(0);
        before.stagger();
    }

    private GlassPour begin() {
        placed = false;
        out.put(0);
        send(true);
        return this;
    }

    private void send(boolean opened) {
        if (done) {
            last = 0;
            moved = null;
        }
        this.opened = opened;
        done = false;
    }

    boolean isOpen() {
        return opened;
    }

    /** On by the time since the last draw. @return how far it is out */
    public float step(boolean opened) {
        if (opened != this.opened) send(opened);
        if (done) return out.at;
        final long now = AnimationUtils.currentAnimationTimeMillis();
        final float scale = ValueAnimator.getDurationScale();
        if (scale <= 0) out.put(opened ? 1 : 0);
        else if (last != 0) out.run(opened ? OPEN : GlassMotion.IN, opened ? 1 : 0, 1, (long) (Math.min(now - last, opened ? 64 : 1000) / scale));
        last = now;
        done = opened ? out.rests(1, .002f) : out.at < GONE;
        if (done) out.put(opened ? 1 : 0);
        stagger();
        return out.at;
    }

    /** The row next to where the menu comes from is the first one. */
    private void stagger() {
        if (moved == null) moved = GlassRows.of(menu);
        final int n = moved.size();
        final float step = Math.min(STAGGER, .4f / Math.max(1, n - 1));
        for (int i = 0; i < n; i++) {
            final View row = moved.get(i);
            final float seen = done ? 1 : GlassMelt.part(out.at, BEAD + (down ? i : n - 1 - i) * step, 1);
            GlassMelt.fade(row, seen * (row.isEnabled() || row.getAlpha() < 1 ? 1 : DISABLED));
            row.setTranslationY((down ? -1 : 1) * dp(SHIFT) * (1 - seen));
            if (done && opened && row instanceof ActionBarMenuSubItem) ((ActionBarMenuSubItem) row).onItemShown();
        }
        if (done) moved = null;
    }

    private float bell() {
        return Math.max(0, 4 * out.at * (1 - out.at));
    }

    /** The bead is at x, y; the sheet grows from its corner next to it. */
    private void shape(float x, float y, float side) {
        final float open = Math.max(0, (out.at - BEAD) / (1 - BEAD)), small = (1 - Math.min(1, out.at / BEAD)) / 2;
        final float w = Math.min(lerp(side, sheet.width(), open), sheet.width() + dp(OVER)), h = Math.min(lerp(side, sheet.height(), open), sheet.height() + dp(OVER));
        final float left = toLeft ? lerp(x + side / 2, sheet.right, out.at) - w : lerp(x - side / 2, sheet.left, out.at);
        final float top = down ? lerp(y - side / 2, sheet.top, out.at) : lerp(y + side / 2, sheet.bottom, out.at) - h;
        piece.set(left, top, left + w, top + h);
        piece.inset(w * small, h * small);
    }

    private void aim(float x, float y) {
        toLeft = Math.abs(x - sheet.right) < Math.abs(x - sheet.left);
        down = Math.abs(y - sheet.top) <= Math.abs(y - sheet.bottom);
    }

    /** cut: the piece it comes from is there already, else it is a lens that goes away */
    private void draw(Canvas canvas, BlurredBackgroundDrawable glass, int fromTint, boolean cut, Utilities.Callback<Canvas> children) {
        if (piece.width() < 2) return;
        final float corner = Math.min(dp(CORNER), Math.min(piece.width(), piece.height()) / 2);
        final float neck = from.isEmpty() ? 0 : dp(NECK) * bell();
        if (from.isEmpty()) from.set(piece.centerX(), piece.centerY(), piece.centerX(), piece.centerY());
        GlassMelt.pour(glass).between(from, fromTint, corner, neck, !cut);
        glass.getPadding(padding);
        glass.setBounds(Math.round(piece.left) - padding.left, Math.round(piece.top) - padding.top, Math.round(piece.right) + padding.right, Math.round(piece.bottom) + padding.bottom);
        glass.setAlpha(255);
        glass.draw(canvas);
        clip.rewind();
        clip.addRoundRect(piece, corner, corner, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        canvas.translate(toLeft ? piece.right - sheet.right : piece.left - sheet.left, down ? piece.top - sheet.top : piece.bottom - sheet.bottom);
        rows.draw(canvas, sheet);
        children.run(canvas);
        canvas.restore();
    }

    /* A menu of the header */

    /** moving: a menu that is asked for again while it closes turns round. @return null: Telegram opens it */
    public static GlassPour of(GlassPour moving, MenuOverlayHost bar, ActionBarMenuItem item, BlurredBackgroundDrawable glass, ActionBarPopupWindowLayout menu, View overlay) {
        final boolean turns = moving != null && moving.menu == menu, pours = GlassMelt.works() && glass != null && item != null && (bar instanceof ActionBar || bar instanceof SimpleActionBar);
        if (!turns || !pours) rest(menu);
        if (!pours) return null;
        GlassMenu.look(glass);
        GlassMenu.rows(menu, glass);
        return menu.pour = turns ? moving : next(menu, overlay).begin();
    }

    public int top(RectF button) {
        return (int) button.bottom + dp(GAP);
    }

    /** Where the room of the menu starts: under the button, unless only a few rows would fit there. */
    public int room(RectF button, int top, int bottom) {
        return bottom - top(button) >= dp(160) ? top(button) : top;
    }

    /** glassy: the button is glass, else its icon gets a face while the menu is open. at: where the icon is */
    public void header(Canvas canvas, BlurredBackgroundDrawable glass, RectF button, boolean glassy, int tint, View icon, RectF at, RectF menu, Utilities.Callback<Canvas> children) {
        sheet.set(menu);
        final float open = Math.max(0, Math.min(1, out.at)), bare = dp(BARE) / 2f * Math.min(1, open * 2);
        if (glassy) source.set(button);
        else source.set(at.centerX() - bare, at.centerY() - bare, at.centerX() + bare, at.centerY() + bare);
        final boolean covered = RectF.intersects(source, sheet);
        final float round = source.height() / 2;
        clip.rewind();
        clip.addRoundRect(source, round, round, Path.Direction.CW);
        canvas.save();
        canvas.clipOutPath(clip);
        canvas.drawColor((int) (GlassMenu.DIM * open) << 24);
        canvas.restore();
        aim(at.centerX(), source.centerY());
        shape(at.centerX(), source.centerY(), side(source));
        if (covered) from.setEmpty();
        else from.set(source);
        draw(canvas, glass, glassy ? tint : 0, !covered, children);
        if (covered) return;
        GlassRim.accent(canvas, source, round, open);
        canvas.save();
        canvas.translate(at.left, at.top);
        icon.draw(canvas);
        canvas.restore();
    }

    private static float side(RectF button) {
        return Math.max(dp(SMALL), Math.min(dp(LARGE), Math.min(button.width(), button.height())));
    }

    /* A menu in a window of its own */

    public static void touch(View page, MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) touchedIn = new WeakReference<>(page.getRootView());
        touchX = event.getRawX();
        touchY = event.getRawY();
        touchedAt = SystemClock.uptimeMillis();
    }

    /** The next menu of this view comes out of a part of it. */
    public static void from(View view, RectF part) {
        said = new WeakReference<>(view);
        SAID.set(part);
        saidAt = SystemClock.uptimeMillis();
    }

    /** What Telegram places a menu at. bounds: in the view, they become the part that was tapped; a small view is a button as it is */
    public static void at(View view, RectF bounds) {
        if (isSaid() && said.get() == view) bounds.set(SAID);
        else if (Glass.on() && view != null && isButton(bounds.width(), bounds.height())) from(view, bounds);
    }

    private static boolean isSaid() {
        return SystemClock.uptimeMillis() - saidAt < 500;
    }

    private static boolean isButton(float width, float height) {
        return width > 0 && height > 0 && width <= dp(BUTTON) && height <= dp(BUTTON);
    }

    /** On the screen: a button, the finger or nothing. */
    private void find(View anchor) {
        final View button = isSaid() && said.get() != null ? said.get() : anchor != null && isButton(anchor.getWidth(), anchor.getHeight()) ? anchor : null;
        if (button != null) {
            if (isSaid()) source.set(SAID);
            else source.set(0, 0, button.getWidth(), button.getHeight());
            button.getLocationOnScreen(place);
            source.offset(place[0], place[1]);
        } else if (SystemClock.uptimeMillis() - touchedAt < (anchor == null ? 1000 : 2000) && (anchor == null || touchedIn.get() == anchor.getRootView())) {
            source.set(touchX, touchY, touchX, touchY);
            source.inset(-dp(FINGER) / 2f, -dp(FINGER) / 2f);
        }
    }

    private static ArrayList<ActionBarPopupWindowLayout> menus(View content) {
        final ArrayList<ActionBarPopupWindowLayout> found = new ArrayList<>();
        if (Glass.on()) menus(content, found);
        return found;
    }

    private static void menus(View view, ArrayList<ActionBarPopupWindowLayout> found) {
        if (view instanceof ActionBarPopupWindowLayout) {
            if (view.getVisibility() == View.VISIBLE && ((ActionBarPopupWindowLayout) view).getBackgroundDrawable() instanceof BlurredBackgroundDrawable) found.add((ActionBarPopupWindowLayout) view);
        } else if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) menus(((ViewGroup) view).getChildAt(i), found);
        }
    }

    /** What else is in the window. */
    private static void others(View view, ArrayList<ActionBarPopupWindowLayout> menus, ArrayList<View> found) {
        if (menus.contains(view)) return;
        for (ActionBarPopupWindowLayout menu : menus) {
            for (ViewParent p = menu.getParent(); p != null; p = p.getParent()) {
                if (p != view) continue;
                for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) others(((ViewGroup) view).getChildAt(i), menus, found);
                return;
            }
        }
        found.add(view);
    }

    private static ValueAnimator others(View content, ArrayList<ActionBarPopupWindowLayout> menus, float from, float to) {
        final ArrayList<View> others = new ArrayList<>();
        others(content, menus, others);
        final ValueAnimator fade = ValueAnimator.ofFloat(from, to);
        fade.setDuration(170);
        fade.addUpdateListener(a -> {
            for (View v : others) GlassMelt.fade(v, (float) a.getAnimatedValue());
        });
        return fade;
    }

    /** All rows are there. */
    public static void ready(View content) {
        for (ActionBarPopupWindowLayout menu : menus(content)) GlassMenu.look(menu);
    }

    /** Before the window is on the screen. */
    public static void shown(ActionBarPopupWindow window, View anchor, boolean animated) {
        final ArrayList<ActionBarPopupWindowLayout> menus = menus(window.getContentView());
        ready(window.getContentView());
        if (menus.isEmpty() || !GlassMelt.works()) return;
        for (ActionBarPopupWindowLayout menu : menus) {
            next(menu, menu).find(anchor);
            if (animated) menu.pour.begin();
        }
        saidAt = 0;
        window.setElevation(dp(ROOM) / 2f);
        if (!animated) return;
        window.setAnimationStyle(0);
        others(window.getContentView(), menus, 0, 1).start();
    }

    /** A menu came on the screen. One that nobody opens is there at once. */
    public static void attached(ActionBarPopupWindowLayout menu) {
        if (!GlassMelt.works() || menu.getParent() instanceof PopupSwipeBackLayout || !(menu.getBackgroundDrawable() instanceof BlurredBackgroundDrawable)) return;
        if (menu.pour == null || menu.pour.host != menu || menu.pour.done) {
            GlassMenu.look(menu);
            next(menu, menu);
        } else {
            free(menu);
        }
    }

    /** The neck may leave what holds the menu. */
    private static void free(View menu) {
        for (ViewParent p = menu.getParent(); p instanceof ViewGroup; p = p.getParent()) ((ViewGroup) p).setClipChildren(false);
    }

    /** Telegram is about to unfold what is in there. @return true: it pours */
    public static boolean pours(View content) {
        final ArrayList<ActionBarPopupWindowLayout> menus = GlassMelt.works() ? menus(content) : new ArrayList<>();
        for (ActionBarPopupWindowLayout menu : menus) {
            attached(menu);
            if (!menu.pour.done) continue;
            menu.pour.find(null);
            menu.pour.begin();
            free(menu);
        }
        return !menus.isEmpty();
    }

    /** @return false: it goes as Telegram does it */
    public static boolean hidden(View content, AnimatorSet with) {
        final ArrayList<ActionBarPopupWindowLayout> menus = GlassMelt.works() ? menus(content) : new ArrayList<>();
        if (menus.isEmpty()) return false;
        long longest = 0;
        for (ActionBarPopupWindowLayout menu : menus) {
            attached(menu);
            longest = Math.max(longest, menu.pour.close());
            menu.invalidate();
        }
        final ValueAnimator time = ValueAnimator.ofFloat(0, 1);
        time.setDuration(longest);
        with.playTogether(time, others(content, menus, 1, 0));
        return true;
    }

    /** @return how long it takes */
    private long close() {
        send(false);
        final GlassMotion.Moving ahead = new GlassMotion.Moving();
        ahead.at = out.at;
        ahead.speed = out.speed;
        long ms = 20;
        for (; ahead.at >= GONE; ms += 4) ahead.run(GlassMotion.IN, 0, 1, 4);
        return ms;
    }

    /** @return false: this menu has no glass, or something else draws it */
    public static boolean window(ActionBarPopupWindowLayout menu, Canvas canvas, Utilities.Callback<Canvas> children) {
        if (menu.pour == null || menu.pour.host != menu || !(menu.getBackgroundDrawable() instanceof BlurredBackgroundDrawable)) return false;
        menu.pour.window(canvas, (BlurredBackgroundDrawable) menu.getBackgroundDrawable(), children);
        return true;
    }

    private void window(Canvas canvas, BlurredBackgroundDrawable glass, Utilities.Callback<Canvas> children) {
        GlassMenu.look(glass);
        step(opened);
        glass.getPadding(padding);
        final float w = menu.getMeasuredWidth() * menu.getBackScaleX(), h = menu.getMeasuredHeight() * menu.getBackScaleY();
        final float x = menu.getSwipeBack() != null && menu.getSwipeBack().stickToRight ? menu.getMeasuredWidth() - w : 0, y = menu.shownFromBottom ? menu.getMeasuredHeight() - h : 0;
        sheet.set(x + padding.left, y + padding.top, x + w - padding.right, y + h - menu.subtractBackgroundHeight - padding.bottom);
        from.setEmpty();
        if (done) shape(0, 0, 0);
        else come(glass.getUnwrappedSource() instanceof GlassSourceColor);
        draw(canvas, glass, ColorUtils.setAlphaComponent(glass.getColorProvider().getBackgroundColor(), LENS), false, children);
        if (!done) menu.invalidate();
    }

    /** Out of the button or the finger; without one, or too far from it, out of the edge of the sheet. flat: there is nothing to see through a lens */
    private void come(boolean flat) {
        menu.getLocationOnScreen(place);
        final float side = source.isEmpty() ? dp(FINGER) : side(source), half = side / 2, room = dp(ROOM) - half;
        final boolean right = place[0] + menu.getMeasuredWidth() / 2 > AndroidUtilities.displaySize.x / 2;
        float x = source.isEmpty() ? right ? sheet.right : sheet.left : source.centerX() - place[0], y = source.isEmpty() ? sheet.top : source.centerY() - place[1];
        final boolean near = !source.isEmpty() && x > -room && y > -room && x < menu.getMeasuredWidth() + room && y < menu.getMeasuredHeight() + room;
        if (!placed) aim(x, y);
        placed = true;
        if (!near) {
            x = Math.max(sheet.left + half, Math.min(sheet.right - half, x));
            y = Math.max(sheet.top + half, Math.min(sheet.bottom - half, y));
        }
        shape(x, y, side);
        final float lens = near && !flat ? half * Math.min(1, bell()) : 0;
        if (lens >= 1) from.set(x - lens, y - lens, x + lens, y + lens);
    }
}
