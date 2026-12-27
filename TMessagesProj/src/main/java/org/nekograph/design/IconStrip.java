package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.nekograph.core.Setting;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/** The pictures of a setting side by side, the chosen one in a ring. */
public final class IconStrip extends HorizontalScrollView implements Theme.Colorable {

    private final LinearLayout row;
    private final Setting setting;
    private final BaseFragment page;

    public IconStrip(Context context, BaseFragment page, Setting setting) {
        super(context);
        this.page = page;
        this.setting = setting;
        setHorizontalScrollBarEnabled(false);
        setClipToPadding(false);
        setPadding(dp(14), dp(6), dp(14), dp(14));
        row = new LinearLayout(context);
        addView(row);
        for (int i = 0; i < setting.pictures.length; i++) {
            final int option = i;
            final ImageView icon = new ImageView(context);
            icon.setImageResource(setting.pictures[i]);
            icon.setScaleType(ImageView.ScaleType.CENTER);
            icon.setContentDescription(getString(setting.options[i]));
            icon.setOnClickListener(v -> {
                setting.set(page.getCurrentAccount(), option);
                ring();
            });
            row.addView(icon, LayoutHelper.createLinear(52, 52, 0, 0, 14, 0));
        }
        ring();
    }

    @Override
    public void updateColors() {
        ring();
    }

    private void ring() {
        final int chosen = setting.get(page.getCurrentAccount());
        for (int i = 0; i < row.getChildCount(); i++) {
            final GradientDrawable back = new GradientDrawable();
            back.setCornerRadius(dp(17));
            back.setColor(Color.BLACK);
            back.setStroke(dp(3), i == chosen ? Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader, page.getResourceProvider()) : Color.BLACK);
            row.getChildAt(i).setBackground(back);
            row.getChildAt(i).setSelected(i == chosen);
        }
    }
}
