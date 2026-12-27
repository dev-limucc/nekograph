package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.GridLayout;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Paint.ColorPickerBottomSheet;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.IntConsumer;

/** One of a few good colours, or any other one from Telegram's own picker. */
public final class ColorChoice {

    private static final int OPAQUE = 0xFF000000;

    private ColorChoice() {
    }

    /** usual: the default, it stands first. alpha: the colour may be half transparent. */
    public static void show(BaseFragment page, CharSequence title, int[] good, int now, int usual, boolean alpha, IntConsumer chosen) {
        final Context context = page.getParentActivity();
        if (context == null) return;
        final Set<Integer> colors = new LinkedHashSet<>();
        colors.add(usual);
        for (int color : good) colors.add(color);
        colors.add(now);
        final GridLayout grid = new GridLayout(context);
        grid.setColumnCount(6);
        grid.setPadding(dp(16), dp(8), dp(16), 0);
        final AlertDialog[] dialog = new AlertDialog[1];
        for (int color : colors) {
            final View swatch = new View(context);
            swatch.setBackground(circle(page, color, color == now));
            swatch.setContentDescription(String.format("#%06X", color & ~OPAQUE));
            swatch.setOnClickListener(v -> {
                dialog[0].dismiss();
                chosen.accept(color);
            });
            final GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = p.height = dp(36);
            p.setMargins(dp(4), dp(6), dp(4), dp(6));
            grid.addView(swatch, p);
        }
        dialog[0] = new AlertDialog.Builder(context, page.getResourceProvider())
                .setTitle(title)
                .setView(grid)
                .setNeutralButton(getString(R.string.SelectColor), (d, which) -> any(page, now, alpha, chosen))
                .setNegativeButton(getString(R.string.Cancel), null)
                .create();
        page.showDialog(dialog[0]);
    }

    private static GradientDrawable circle(BaseFragment page, int color, boolean chosen) {
        final GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        circle.setStroke(dp(chosen ? 3 : 1), page.getThemedColor(chosen ? Theme.key_dialogTextBlack : Theme.key_divider));
        return circle;
    }

    /** Telegram's own picker at once. It tells its colour when it closes. */
    public static void any(BaseFragment page, int now, boolean alpha, IntConsumer chosen) {
        if (page.getParentActivity() == null) return;
        final ColorPickerBottomSheet picker = new ColorPickerBottomSheet(page.getParentActivity(), page.getResourceProvider());
        if (!alpha) picker.withoutAlpha();
        final int solid = alpha ? 0 : OPAQUE;
        picker.setColor(now).setColorListener(color -> {
            if ((color | solid) != (now | solid)) chosen.accept(color | solid);
        }).show();
    }
}
