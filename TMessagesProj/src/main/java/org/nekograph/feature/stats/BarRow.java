package org.nekograph.feature.stats;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

/** A name with its number, and under them a bar for its part of the whole. */
final class BarRow extends UItem.UItemFactory<BarRow.Bar> {
    static { setup(new BarRow()); }

    /** percent is that part, color a key of the theme. */
    static UItem of(CharSequence name, int messages, int percent, int color) {
        final UItem item = UItem.ofFactory(BarRow.class);
        item.id = color;
        item.text = name;
        item.subtext = StatRows.number(messages) + " · " + percent + "%";
        item.intValue = percent;
        return item;
    }

    @Override
    public Bar createView(Context context, RecyclerListView list, int account, int guid, Theme.ResourcesProvider colors) {
        return new Bar(context, colors);
    }

    @Override
    public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView list) {
        ((Bar) view).show(item, divider);
    }

    @Override
    public boolean isClickable() {
        return false;
    }

    @Override
    public boolean equals(UItem a, UItem b) {
        return a.id == b.id;
    }

    static final class Bar extends TextSettingsCell {

        private static final int SIDE = 21, TOP = 42, THICK = 6;

        private final Theme.ResourcesProvider colors;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF line = new RectF();
        private int percent, color;

        Bar(Context context, Theme.ResourcesProvider colors) {
            super(context, colors);
            this.colors = colors;
        }

        void show(UItem item, boolean divider) {
            setTextAndValue(item.text, item.subtext, divider);
            percent = item.intValue;
            color = item.id;
            setWillNotDraw(false);
            invalidate();
        }

        @Override
        protected void onMeasure(int width, int height) {
            super.onMeasure(width, height);
            setMeasuredDimension(getMeasuredWidth(), getMeasuredHeight() + dp(THICK + 4));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            final int full = Theme.getColor(color, colors);
            line.set(dp(SIDE), dp(TOP), getWidth() - dp(SIDE), dp(TOP + THICK));
            draw(canvas, Theme.multAlpha(full, .16f));
            if (percent == 0) return;
            final float length = Math.max(dp(THICK), line.width() * percent / 100);
            if (LocaleController.isRTL) line.left = line.right - length;
            else line.right = line.left + length;
            draw(canvas, full);
        }

        private void draw(Canvas canvas, int with) {
            paint.setColor(with);
            canvas.drawRoundRect(line, dp(THICK) / 2f, dp(THICK) / 2f, paint);
        }
    }
}
