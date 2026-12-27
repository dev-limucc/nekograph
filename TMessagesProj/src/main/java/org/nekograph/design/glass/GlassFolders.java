package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.SparseIntArray;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.R;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.RecyclerListView;

/** The bar of the folders, after GlassSegmentedControl of MaterialGlass (MIT): a pill of glass that a finger can hold and pull. All colours are Telegram's. */
public final class GlassFolders {

    private static final float GROWTH = .06f;
    /** A finger that rests this long on the pill pulls it, a quicker one scrolls the folders. */
    private static final int GRAB = 120;

    private final GlassBead bead = new GlassBead();
    private final GlassHold hold = new GlassHold(GlassMotion.PRESS, false);
    private final RectF pill = new RectF();
    private boolean touched, pulled;
    private int over = -1, scroll;
    private long downAt;
    private float downX, fingerX;

    private GlassFolders() {
    }

    public static boolean works() {
        return GlassMelt.works();
    }

    private static GlassFolders of(View bar) {
        GlassFolders f = (GlassFolders) bar.getTag(R.id.neko_glass_folders);
        if (f == null) bar.setTag(R.id.neko_glass_folders, f = new GlassFolders());
        return f;
    }

    /** Where the pill goes. swiped: a finger moves the page, and the pill with it. */
    public static float[] way(float fromLeft, float fromWidth, float toLeft, float toWidth, float t, boolean swiped) {
        return GlassMotion.pill(fromLeft, fromWidth, toLeft, toWidth, swiped || !works() ? t : 1);
    }

    /** The folder the pill is on, also while a finger pulls it. */
    public static int over(View bar, int chosen) {
        final GlassFolders f = of(bar);
        return f.pulled && f.over >= 0 ? f.over : chosen;
    }

    /** Before the names. The bounds of theirs are where the pill belongs. */
    public static void pill(FilterTabsView bar, RecyclerListView list, SparseIntArray places, GradientDrawable theirs, boolean swiped, Canvas canvas) {
        if (!works()) {
            GlassTabs.pill(canvas, theirs);
            return;
        }
        of(bar).draw(bar, list, places, theirs, swiped, canvas);
    }

    private void draw(View bar, RecyclerListView list, SparseIntArray places, GradientDrawable theirs, boolean swiped, Canvas canvas) {
        final Rect to = theirs.getBounds();
        final View first = list.getChildAt(0);
        final int place = first == null ? -1 : list.getChildAdapterPosition(first);
        if (place >= 0) scroll = first.getLeft() - places.get(place);
        if (swiped) bead.put(to.left - scroll, to.right - scroll);
        else bead.follow(bar, to.left - scroll, to.right - scroll);
        hold.step(bar);
        final float press = Math.max(0, hold.press.at);
        pill.set(bead.left.at + scroll, to.top, bead.right.at + scroll, to.bottom);
        pill.inset(-Math.min(pill.width() * GROWTH, dp(3)) * press, -pill.height() * GROWTH * press);
        final float radius = pill.height() / 2;
        Glass.draw(canvas, pill, radius, GlassTabs.color(theirs), null);
        GlassRim.glow(canvas, pill, radius, press, Math.max(pill.left, Math.min(pill.right, fingerX)), pill.height() * 2);
    }

    /** chosen: -1 while the folders are moved around. @return whether the finger has the pill */
    public static boolean touch(FilterTabsView bar, RecyclerListView list, MotionEvent e, int chosen, Consumer<Integer> choose) {
        return works() && of(bar).finger(bar, list, e, chosen, choose);
    }

    private boolean finger(View bar, RecyclerListView list, MotionEvent e, int chosen, Consumer<Integer> choose) {
        fingerX = e.getX();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pulled = false;
                downX = fingerX;
                downAt = e.getEventTime();
                touched = chosen >= 0 && bar.isEnabled() && under(list) == chosen;
                over = chosen;
                hold.set(bar, touched);
                return false;
            case MotionEvent.ACTION_MOVE:
                if (pulled) {
                    final int now = under(list);
                    if (now >= 0 && now != over) {
                        over = now;
                        bar.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
                    }
                    bar.invalidate();
                    return true;
                }
                if (!touched || Math.abs(fingerX - downX) < ViewConfiguration.get(bar.getContext()).getScaledTouchSlop()) return false;
                final long held = e.getEventTime() - downAt;
                touched = false;
                if (held < ViewConfiguration.getLongPressTimeout() && (held >= GRAB || !list.canScrollHorizontally(1) && !list.canScrollHorizontally(-1))) {
                    pulled = true;
                    bar.getParent().requestDisallowInterceptTouchEvent(true);
                    final MotionEvent stop = MotionEvent.obtain(e);
                    stop.setAction(MotionEvent.ACTION_CANCEL);
                    list.dispatchTouchEvent(stop);
                    stop.recycle();
                } else {
                    hold.set(bar, false);
                }
                return pulled;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                hold.set(bar, false);
                touched = false;
                if (!pulled) return false;
                pulled = false;
                if (over != chosen && e.getActionMasked() == MotionEvent.ACTION_UP) choose.accept(over);
                bar.invalidate();
                return true;
        }
        return pulled;
    }

    private int under(RecyclerListView list) {
        final View tab = list.findChildViewUnder(fingerX - list.getLeft(), list.getHeight() / 2f);
        return tab == null ? RecyclerView.NO_POSITION : list.getChildAdapterPosition(tab);
    }
}
