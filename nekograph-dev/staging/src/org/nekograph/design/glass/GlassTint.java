package org.nekograph.design.glass;

import android.graphics.Color;

import androidx.core.graphics.ColorUtils;

import org.nekograph.design.Readable;
import org.telegram.ui.ActionBar.Theme;

/** The colours of glass are those of the theme of its place (null: the one of the app). Only what moves on a switch is lighter than its bar. */
final class GlassTint {

    /** Less than any accent of Telegram has: only one that is nearly white itself. */
    private static final float APART = 1.15f;

    private GlassTint() {
    }

    private static int window(Theme.ResourcesProvider theme) {
        return Theme.getColor(Theme.key_windowBackgroundWhite, theme) | 0xFF000000;
    }

    static boolean dark() {
        return dark(null);
    }

    static boolean dark(Theme.ResourcesProvider theme) {
        return ColorUtils.calculateLuminance(window(theme)) < .4;
    }

    static int accent() {
        return accent(null);
    }

    static int accent(Theme.ResourcesProvider theme) {
        return solid(Theme.getColor(Theme.key_featuredStickers_addButton, theme), theme);
    }

    /** Some themes have a half transparent accent: as it looks on their window. */
    static int solid(int color, Theme.ResourcesProvider theme) {
        return Color.alpha(color) == 255 ? color : ColorUtils.compositeColors(color, window(theme));
    }

    /** What a theme writes with on its accent. */
    static int onAccent(Theme.ResourcesProvider theme) {
        return Theme.getColor(Theme.key_featuredStickers_buttonText, theme);
    }

    /** The ground of a button that is not the main one of its page: grey, or that of its window where the grey of the theme would hide this text. */
    static int quiet(int text, int window, Theme.ResourcesProvider theme) {
        final int grey = Theme.getColor(Theme.key_windowBackgroundGray, theme), page = Theme.getColor(window, theme);
        return Readable.contrast(text, grey) < Readable.contrast(text, page) * .6 ? page : grey;
    }

    /** What moves on a bar filled with this colour: light, or dark where the bar is as good as white. */
    static int light(int fill) {
        final int light = ColorUtils.blendARGB(fill, 0xFFFFFFFF, dark() ? .7f : .8f);
        return Readable.contrast(light, fill) >= APART ? light : ColorUtils.blendARGB(fill, 0xFF000000, .5f);
    }

    /** What moves on an empty bar. */
    static int muted(int bar, Theme.ResourcesProvider theme) {
        return ColorUtils.blendARGB(bar | 0xFF000000, accent(theme), dark(theme) ? .62f : .55f);
    }
}
