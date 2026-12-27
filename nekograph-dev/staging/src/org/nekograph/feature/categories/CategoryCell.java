package org.nekograph.feature.categories;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

/** An icon in a circle, with or without a name under it. */
public final class CategoryCell extends FrameLayout {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextView name;
    private Drawable icon;
    private boolean selected;

    CategoryCell(Context context, boolean named) {
        super(context);
        setWillNotDraw(false);
        name = new TextView(context);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        ThemeBind.textColor(name, Theme.key_dialogTextBlack);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setVisibility(named ? VISIBLE : GONE);
        addView(name, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 6, 68, 6, 0));
    }

    public void set(int icon, CharSequence text, boolean selected) {
        this.icon = getContext().getDrawable(icon).mutate();
        this.selected = selected;
        name.setText(text);
        setContentDescription(text);
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(w), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(dp(name.getVisibility() == VISIBLE ? 104 : 72), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (icon == null) return;
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        final int x = getWidth() / 2, y = dp(36), r = dp(26), half = dp(13);
        paint.setColor(selected ? accent : Theme.multAlpha(accent, .12f));
        canvas.drawCircle(x, y, r, paint);
        icon.setColorFilter(new PorterDuffColorFilter(selected ? Theme.getColor(Theme.key_featuredStickers_buttonText) : accent, PorterDuff.Mode.SRC_IN));
        icon.setBounds(x - half, y - half, x + half, y + half);
        icon.draw(canvas);
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setSelected(selected);
    }
}
