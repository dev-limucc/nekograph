package org.nekograph.design;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.SparseArray;
import android.util.SparseIntArray;

import androidx.core.graphics.ColorUtils;

import org.nekograph.Neko;
import org.nekograph.core.Setting;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;

/**
 * The Material look as two ordinary Telegram themes, light and dark. The official Day and Night themes keep their brightness and
 * contrast; every blue moves to the accent of the phone and every grey to its neutral colours. Red, green and avatar colours stay.
 */
public final class MaterialTheme {

    private static final String LIGHT = "Material.attheme", DARK = "Material Dark.attheme";
    /** Raise when the rules below change, so that installed apps write the themes again. */
    private static final int RULES = 6;
    private static final String KEY_WRITTEN = "material_theme_written", KEY_INSTALLED = "material_theme_installed";

    private static final double GREY_CHROMA = 7, TINTED_GREY_CHROMA = 22;
    /** The blues of the official themes, as a LAB hue in degrees. */
    private static final double BLUE_FROM = 215, BLUE_TO = 305;
    private static final String[] KEEP = {"avatar_", "statisticChart", "premium", "gift_", "stories_", "color_", "code_", "chat_inCode", "chat_outCode", "wallpaperFileOffset"};

    private MaterialTheme() {
    }

    /** At start and when the app comes back: writes the themes when the colours of the phone have changed. One that the owner has deleted stays away. */
    public static void refresh() {
        refresh(false);
    }

    /** The owner has chosen other colours, and wants to see them, also when he has deleted one or changed one by hand. */
    public static void chosen() {
        refresh(true);
    }

    private static void refresh(boolean chosen) {
        try {
            final Context context = ApplicationLoader.applicationContext;
            final MaterialPalette palette = Neko.systemColors.on() && MaterialPalette.hasSystemColors() ? MaterialPalette.system(context) : MaterialPalette.seed(Neko.seedColor.get());
            final int written = palette.hashCode() * 31 + RULES;
            final SharedPreferences prefs = Setting.prefs();
            final boolean installed = prefs.getBoolean(KEY_INSTALLED, false) && (!chosen || Theme.getTheme(LIGHT) != null && Theme.getTheme(DARK) != null);
            if (installed && prefs.getInt(KEY_WRITTEN, 0) == written) return;

            final Theme.ThemeInfo active = Theme.getActiveTheme(), day = Theme.getCurrentTheme(), night = Theme.getCurrentNightTheme();
            final File light = write(LIGHT, "day.attheme", palette, false, chosen), dark = write(DARK, "night.attheme", palette, true, chosen);
            if (!installed) {
                if (Theme.applyThemeFile(dark, DARK, null, false) == null || Theme.applyThemeFile(light, LIGHT, null, false) == null) return;
                // they are in the list now, and what was on stays on
                Theme.setCurrentTheme(day);
                Theme.applyTheme(active, active == night && active != day);
            } else if (active != null && (LIGHT.equals(active.name) || DARK.equals(active.name))) {
                Theme.applyTheme(active, active == Theme.getCurrentNightTheme());
            }
            Pages.rebuild();
            prefs.edit().putBoolean(KEY_INSTALLED, true).putInt(KEY_WRITTEN, written).apply();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static File used(String name) {
        return new File(ApplicationLoader.getFilesDirFixed(), name);
    }

    /** Telegram's editor writes where the picture of a theme begins, as the first line; we do not. */
    private static boolean isEdited(File theme) throws Exception {
        try (BufferedReader lines = new BufferedReader(new FileReader(theme))) {
            final String first = lines.readLine();
            return first != null && first.startsWith(ThemeColors.getStringName(Theme.key_wallpaperFileOffset));
        }
    }

    private static File write(String name, String base, MaterialPalette palette, boolean dark, boolean chosen) throws Exception {
        final SparseIntArray values = Theme.getThemeFileValues(null, base, null);
        final SparseArray<String> names = ThemeColors.createColorKeysMap();
        final int[] defaults = Theme.getDefaultColors();
        final StringBuilder text = new StringBuilder(40000);
        for (int i = 0; i < names.size(); i++) {
            final int key = names.keyAt(i);
            final String keyName = names.valueAt(i);
            if (key == Theme.key_wallpaperFileOffset) continue;
            if (keyName.startsWith("chat_")) {
                // chats look as in the original: the default theme by day (its wallpaper comes when no key is set), Night by night
                final int own = values.indexOfKey(key);
                if (dark && own >= 0) put(text, keyName, values.valueAt(own));
                else if (!dark && !keyName.startsWith("chat_wallpaper") && key < defaults.length && defaults[key] != 0) put(text, keyName, defaults[key]);
                continue;
            }
            final int at = values.indexOfKey(key);
            // a key the base does not set follows its fallback key, if that is one we have recoloured
            final String fallback = names.get(Theme.getFallbackKeys().get(key, -1));
            if (at < 0 && (key >= defaults.length || fallback != null && (dark || defaults[key] == 0 || !fallback.startsWith("chat_")))) continue;
            final int color = at >= 0 ? values.valueAt(at) : defaults[key];
            text.append(keyName).append('=').append(keeps(keyName) ? color : recolor(color, palette)).append('\n');
        }
        // the page under the cards is a step away from the cards, as in Google's apps
        final MaterialPalette.Range n = palette.neutral;
        put(text, "windowBackgroundGray", n.tone(dark ? 5 : 94.5));
        put(text, "windowBackgroundWhite", n.tone(dark ? 12 : 99.5));
        put(text, "windowBackgroundGrayShadow", 0);
        // switches and sliders: the accent of the buttons
        final int button = recolor(values.get(Theme.key_featuredStickers_addButton, defaults[Theme.key_featuredStickers_addButton]), palette);
        put(text, "switchTrackChecked", button);
        put(text, "switch2TrackChecked", button);

        final File file = new File(ApplicationLoader.applicationContext.getCacheDir(), name);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(text.toString().getBytes(StandardCharsets.UTF_8));
        }
        // moved in one step: when the phone is full the old one stays whole
        final File used = used(name);
        return used.exists() && (chosen || !isEdited(used)) && file.renameTo(used) ? used : file;
    }

    /** Later lines win. */
    private static void put(StringBuilder text, String key, int color) {
        text.append(key).append('=').append(color).append('\n');
    }

    /** The light one, then the dark one; -1 for all other themes. */
    static int place(Theme.ThemeInfo theme) {
        return LIGHT.equals(theme.name) ? 0 : DARK.equals(theme.name) ? 1 : -1;
    }

    static boolean keeps(String key) {
        for (String k : KEEP) {
            if (key.startsWith(k)) return true;
        }
        return false;
    }

    static int recolor(int color, MaterialPalette palette) {
        final double[] lab = lab(color);
        // pure white and black are text and icons on colour: they stay exact
        return isGrey(lab) && (lab[0] > 99.5 || lab[0] < 0.5) ? color : recolor(color, lab, lab[0], palette);
    }

    /** With another brightness than its own; what is neither grey nor blue keeps its hue. */
    static int recolor(int color, double[] lab, double light, MaterialPalette palette) {
        final int alpha = color >>> 24;
        if (alpha == 0) return color;
        final int result;
        if (isGrey(lab)) result = palette.neutral.tone(light);
        else if (isBlue(lab)) result = (isGreyish(lab) ? palette.neutralVariant : palette.accent).tone(light);
        else if (light == lab[0]) return color;
        else result = ColorUtils.LABToColor(light, lab[1], lab[2]);
        return result & 0xFFFFFF | alpha << 24;
    }

    static double[] lab(int color) {
        final double[] lab = new double[3];
        ColorUtils.colorToLAB(color | 0xFF000000, lab);
        return lab;
    }

    private static boolean isGrey(double[] lab) {
        return Math.hypot(lab[1], lab[2]) < GREY_CHROMA;
    }

    /** Also a grey with a little colour in it. */
    static boolean isGreyish(double[] lab) {
        return Math.hypot(lab[1], lab[2]) < TINTED_GREY_CHROMA;
    }

    private static boolean isBlue(double[] lab) {
        final double hue = (Math.toDegrees(Math.atan2(lab[2], lab[1])) + 360) % 360;
        return hue >= BLUE_FROM && hue <= BLUE_TO;
    }

    /** The colour of the theme. */
    static boolean isAccent(double[] lab) {
        return isBlue(lab) && !isGreyish(lab);
    }
}
