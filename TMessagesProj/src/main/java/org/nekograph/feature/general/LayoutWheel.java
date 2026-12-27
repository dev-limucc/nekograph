package org.nekograph.feature.general;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.NumberPicker;

/** The side the app starts from, with a small chat row that shows it. */
final class LayoutWheel extends FrameLayout implements Theme.Colorable {

    private final NekoSettingsActivity page;
    private final NumberPicker wheel;

    LayoutWheel(NekoSettingsActivity page) {
        super(page.getContext());
        this.page = page;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final View preview = new View(getContext()) {
            @Override
            protected void onDraw(Canvas canvas) {
                final int height = getHeight(), radius = height / 2 - dp(12);
                if (General.isRightToLeft()) canvas.scale(-1, 1, getWidth() / 2f, 0);
                paint.setColor(Theme.getColor(Theme.key_divider, page.getResourceProvider()));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1));
                canvas.drawRoundRect(dp(1), dp(1), getWidth() - dp(1), height - dp(1), dp(6), dp(6), paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(dp(12) + radius, height / 2f, radius, paint);
                final int start = dp(24) + 2 * radius;
                for (int line = 0; line < 2; line++) {
                    final float y = height / 2f + (line == 0 ? -dp(6) : dp(6));
                    canvas.drawRoundRect(start, y - dp(2), line == 0 ? (start + getWidth()) / 2f : getWidth() - dp(14), y + dp(2), dp(2), dp(2), paint);
                }
            }
        };
        addView(preview, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 52, Gravity.CENTER_VERTICAL | Gravity.LEFT, 21, 0, 165, 0));

        final String[] names = new String[General.layout.options.length];
        for (int i = 0; i < names.length; i++) names[i] = getString(General.layout.options[i]);
        wheel = new NumberPicker(getContext(), 13, page.getResourceProvider());
        wheel.setWrapSelectorWheel(false);
        wheel.setMinValue(0);
        wheel.setMaxValue(names.length - 1);
        wheel.setDisplayedValues(names);
        wheel.setItemCount(3);
        wheel.setValue(General.layout.get());
        wheel.setOnValueChangedListener((picker, before, now) -> {
            General.layout.set(page.getCurrentAccount(), now);
            preview.invalidate();
            page.applied(General.layout);
        });
        addView(wheel, LayoutHelper.createFrame(132, 90, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, 21, 0));
    }

    /** Telegram's wheel would keep the old colour of its text. */
    @Override
    public void updateColors() {
        wheel.setTextColor(page.getThemedColor(Theme.key_dialogTextBlack));
    }

    @Override
    protected void onMeasure(int width, int height) {
        super.onMeasure(width, MeasureSpec.makeMeasureSpec(dp(98), MeasureSpec.EXACTLY));
    }
}
