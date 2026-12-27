package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.PopupSwipeBackLayout;
import org.telegram.ui.Components.chat.ViewPositionWatcher;

import java.util.ArrayList;
import java.util.List;

/** The rows of a menu in MaterialGlass have one light: it travels to the row under the finger, the edge ahead first, and letting go picks that row. */
public final class GlassRows {

    private static final float TINT = .12f;
    private static final int CORNER = GlassPour.CORNER - GlassPour.EDGE, AWAY = 24;
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF PLACE = new RectF();

    private final View host;
    private final GlassHold light = new GlassHold(GlassMotion.LIGHT, false);
    private final GlassBead pill = new GlassBead();
    /** row: has the light. start: where the finger came down. over: where it slid to */
    private View row, start, over;
    private boolean travels, slides;
    private float startX, startY;

    GlassRows(View host) {
        this.host = host;
    }

    /** What can be seen of the page that is open. */
    static List<View> of(ActionBarPopupWindowLayout menu) {
        final PopupSwipeBackLayout pages = menu.getSwipeBack();
        View page = menu;
        for (int i = 1; pages != null && pages.transitionProgress > .5f && i < pages.getChildCount(); i++) {
            if (pages.getChildAt(i).getVisibility() == View.VISIBLE) page = pages.getChildAt(i);
        }
        final List<View> rows = new ArrayList<>();
        if (page instanceof ActionBarPopupWindowLayout) {
            for (int i = 0; i < ((ActionBarPopupWindowLayout) page).getItemsCount(); i++) rows.add(((ActionBarPopupWindowLayout) page).getItemAt(i));
        } else if (page instanceof LinearLayout) {
            for (int i = 0; i < ((ViewGroup) page).getChildCount(); i++) rows.add(((ViewGroup) page).getChildAt(i));
        } else {
            rows.add(page);
        }
        final ScrollView list = rows.isEmpty() ? null : list(rows.get(0));
        rows.removeIf(row -> row.getVisibility() != View.VISIBLE || list != null && (row.getBottom() <= list.getScrollY() || row.getTop() >= list.getScrollY() + list.getHeight()));
        return rows;
    }

    private static ScrollView list(View row) {
        final ViewParent parent = row.getParent() == null ? null : row.getParent().getParent();
        return parent instanceof ScrollView ? (ScrollView) parent : null;
    }

    /** A row has no light of its own. @return false: as Telegram does it */
    public static boolean plain(ActionBarMenuSubItem row) {
        if (Glass.on() && !(row.getBackground() instanceof Press)) row.setBackground(new Press());
        return Glass.on();
    }

    static void plainAll(ViewGroup menu) {
        for (int i = 0; i < menu.getChildCount(); i++) {
            final View v = menu.getChildAt(i);
            if (v instanceof ActionBarMenuSubItem) plain((ActionBarMenuSubItem) v);
            else if (v instanceof ViewGroup) plainAll((ViewGroup) v);
        }
    }

    private void press(View row, boolean on) {
        if (on && row != this.row) {
            travels = this.row != null && light.press.at > .5f;
            if (travels) host.performHapticFeedback(Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.SEGMENT_TICK : HapticFeedbackConstants.CLOCK_TICK);
            this.row = row;
        }
        if (row == this.row) light.set(host, on);
    }

    /** Under the rows. */
    void draw(Canvas canvas, RectF sheet) {
        if (row == null || !find(row, host)) return;
        light.step(host);
        if (travels) travels = !pill.follow(host, PLACE.top, PLACE.bottom);
        else pill.put(PLACE.top, PLACE.bottom);
        paint(canvas, row, sheet.left, pill.left.at, sheet.right, pill.right.at, Math.max(0, Math.min(1, light.press.at)));
        if (light.press.at == 0) row = null;
    }

    private static void paint(Canvas canvas, View row, float left, float top, float right, float bottom, float light) {
        PAINT.setColor(Theme.multAlpha(((ActionBarMenuSubItem) row).getTextView().getCurrentTextColor(), TINT * light));
        canvas.drawRoundRect(left + dp(GlassPour.EDGE), top, right - dp(GlassPour.EDGE), bottom, dp(CORNER), dp(CORNER), PAINT);
    }

    /** PLACE: without the edge of the sheet that belongs to the first and the last row */
    private static boolean find(View row, View in) {
        if (!ViewPositionWatcher.computeRectInParent(row, in, PLACE)) return false;
        PLACE.top += row.getPaddingTop();
        PLACE.bottom -= row.getPaddingBottom();
        return true;
    }

    /** A finger that goes from the row it came down on to another one takes the light along. A list that can scroll scrolls instead. */
    public static boolean touch(ActionBarPopupWindowLayout menu, MotionEvent e, Utilities.CallbackReturn<MotionEvent, Boolean> pass) {
        return menu.pour == null ? pass.run(e) : !menu.pour.isOpen() || menu.pour.rows.slide(menu, e, pass);
    }

    private boolean slide(ActionBarPopupWindowLayout menu, MotionEvent e, Utilities.CallbackReturn<MotionEvent, Boolean> pass) {
        final int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            slides = false;
            start = under(menu, e);
            startX = e.getX();
            startY = e.getY();
            final ScrollView list = start == null ? null : list(start);
            if (list != null && (list.canScrollVertically(1) || list.canScrollVertically(-1))) start = null;
        } else if (start != null && action == MotionEvent.ACTION_MOVE) {
            final View now = under(menu, e);
            if (!slides && now != null && now != start && Math.abs(e.getY() - startY) > Math.abs(e.getX() - startX)) {
                slides = true;
                final MotionEvent cancel = MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                pass.run(cancel);
                cancel.recycle();
            }
            final int far = dp(AWAY);
            if (slides && (now != null || e.getX() < -far || e.getY() < -far || e.getX() > menu.getWidth() + far || e.getY() > menu.getHeight() + far)) go(now);
        } else if (slides && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
            final View picked = action == MotionEvent.ACTION_UP ? over : null;
            go(null);
            slides = false;
            start = null;
            if (picked != null) picked.performClick();
            return true;
        }
        return slides || pass.run(e);
    }

    private void go(View row) {
        if (row == over) return;
        if (over != null) over.setPressed(false);
        over = row;
        if (over != null) over.setPressed(true);
    }

    private static View under(ActionBarPopupWindowLayout menu, MotionEvent e) {
        for (View row : of(menu)) {
            if (row instanceof ActionBarMenuSubItem && row.isEnabled() && row.isClickable() && find(row, menu) && PLACE.contains(e.getX(), e.getY())) return row;
        }
        return null;
    }

    /** What a row has instead of a ripple: it tells its menu, a row in anything else shows the same light. */
    private static final class Press extends Drawable {

        private boolean pressed;

        private GlassRows rows() {
            for (ViewParent p = ((View) getCallback()).getParent(); p != null; p = p.getParent()) {
                if (p instanceof ActionBarPopupWindowLayout && ((ActionBarPopupWindowLayout) p).pour != null) return ((ActionBarPopupWindowLayout) p).pour.rows;
            }
            return null;
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            boolean now = false;
            for (int s : state) now |= s == android.R.attr.state_pressed;
            if (now == pressed || !(getCallback() instanceof View)) return false;
            pressed = now;
            final GlassRows rows = rows();
            if (rows != null) rows.press((View) getCallback(), now);
            return rows == null;
        }

        @Override
        public void draw(Canvas canvas) {
            if (!pressed || !(getCallback() instanceof View) || rows() != null) return;
            final View row = (View) getCallback();
            paint(canvas, row, 0, row.getPaddingTop(), row.getWidth(), row.getHeight() - row.getPaddingBottom(), 1);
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
}
