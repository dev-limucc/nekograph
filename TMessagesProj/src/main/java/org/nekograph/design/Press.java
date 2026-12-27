package org.nekograph.design;

import android.graphics.drawable.Drawable;
import android.view.View;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;

/** The mark under a finger, in the theme of its place; it changes together with that theme. */
public final class Press {

    private Press() {
    }

    public static void icon(View view, Theme.ResourcesProvider colors) {
        set(view, Theme.createSelectorDrawable(color(colors), Theme.RIPPLE_MASK_CIRCLE_20DP), colors);
    }

    public static void row(View view, Theme.ResourcesProvider colors) {
        set(view, Theme.createSelectorDrawable(color(colors), Theme.RIPPLE_MASK_ALL), colors);
    }

    /** radius in dp */
    public static void round(View view, int radius, Theme.ResourcesProvider colors) {
        set(view, Theme.createRadSelectorDrawable(color(colors), radius, radius), colors);
    }

    private static int color(Theme.ResourcesProvider colors) {
        return Theme.getColor(Theme.key_listSelector, colors);
    }

    private static void set(View view, Drawable mark, Theme.ResourcesProvider colors) {
        ThemeBind.selectorBackground(view, mark, null, ThemeBind.of(Theme.key_listSelector), colors);
    }
}
