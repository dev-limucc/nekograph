package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;

import org.nekograph.core.Setting;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RadioButton;

import java.util.Locale;

/** Telegraph's own themes among the official ones, in its order and with its names. Their colours are its files, among the assets like those of the official ones. */
public final class BuiltInThemes {

    private static final int WHITE = 0xFFFFFFFF, GREEN = 0xFFF0FEE0;

    /** Telegraph's number (the official themes have 1 to 5), the key it is chosen by, its name, its colour, and what its card shows: background, incoming, outgoing. */
    private static final Own[] ALL = {
            new Own(0, "Telegraph", R.string.NekoThTelegraph, 0xFF4CAF50, 0xFFE4EDE4),
            new Own(6, "Graphite", R.string.NekoThGraphite, 0xFFA4BFF9, 0xFF7A7E89, 0xFF989BA3, 0xFFA4BFF9),
            new Own(7, "Telegraph_Light", R.string.NekoThLight, 0xFF495368, 0xFFF1F5FF, 0xFF495368, 0xFFB8C2D7),
            new Own(8, "Telegraph_Red", R.string.Red, 0xFFF44336, 0xFFFFEEED),
            new Own(9, "Telegraph_Pink", R.string.Pink, 0xFFE91E63, 0xFFFFE3EB),
            new Own(10, "Telegraph_Purple", R.string.Purple, 0xFF9C27B0, 0xFFEDDDF0),
            new Own(11, "Telegraph_DeepPurple", R.string.NekoThDeepPurple, 0xFF673AB7, 0xFFE6CEF0),
            new Own(12, "Telegraph_Indigo", R.string.NekoThIndigo, 0xFF3F51B5, 0xFFBCC3EB),
            new Own(13, "Telegraph_Blue", R.string.Blue, 0xFF2196F3, 0xFFCDE6FA),
            new Own(14, "Telegraph_Cyan", R.string.ColorCyan, 0xFF00BCD4, 0xFFE0FBFF),
            new Own(15, "Telegraph_Teal", R.string.Teal, 0xFF009688, 0xFF9FD1CC),
            new Own(16, "Telegraph_Green", R.string.Green, 0xFF4CAF50, 0xFFE4EDE4),
            new Own(17, "Telegraph_Lime", R.string.NekoThLime, 0xFFCDDC39, 0xFFF1F5CB),
            new Own(18, "Telegraph_Yellow", R.string.Yellow, 0xFFFFEB3B, 0xFFFFFBDB),
            new Own(19, "Telegraph_Amber", R.string.NekoThAmber, 0xFFFFC107, 0xFFFFE699),
            new Own(20, "Telegraph_Orange", R.string.Orange, 0xFFFF9800, 0xFFFAB44D),
            new Own(21, "Telegraph_DeepOrange", R.string.NekoThDeepOrange, 0xFFFF5722, 0xFFFFD6C9),
            new Own(22, "Telegraph_Brown", R.string.Brown, 0xFF795548, 0xFFB5ACA8),
            new Own(23, "Telegraph_Grey", R.string.NekoThGrey, 0xFF9E9E9E, 0xFFD1D1D1),
            new Own(24, "Telegraph_BlueGrey", R.string.NekoThBlueGrey, 0xFF607D8B, 0xFFA2B0B8),
            new Own(25, "Telegraph_Ios", R.string.NekoShapeIos, 0xFF007AFF, WHITE, 0xFFEBEEF4, 0xFF7CB2FE),
            new Own(26, "Telegraph_WhatsApp", R.string.NekoThWhatsApp, 0xFF25D366, 0xFFFFFAE6, WHITE, 0xFFE7FFC7),
    };
    public static final int COUNT = ALL.length;
    private static final String FIRST = "first_themes";

    private static final class Own {
        final int number, name, color, ground, in, out;
        final String key, asset;
        int mark;

        Own(int number, String key, int name, int color, int ground) {
            this(number, key, name, color, ground, WHITE, GREEN);
        }

        Own(int number, String key, int name, int color, int ground, int in, int out) {
            this.number = number;
            this.key = key;
            this.asset = key.toLowerCase(Locale.ROOT) + ".attheme";
            this.name = name;
            this.color = color;
            this.ground = ground;
            this.in = in;
            this.out = out;
        }

        /** A dark grey page with light texts. */
        boolean isNight() {
            return number == 6;
        }
    }

    private BuiltInThemes() {
    }

    /** A new app begins with the themes that Telegraph begins with; so does one that was given our Material themes at its start. */
    public static void first() {
        final SharedPreferences prefs = Setting.prefs();
        if (prefs.getBoolean(FIRST, false)) return;
        prefs.edit().putBoolean(FIRST, true).apply();
        final boolean fresh = MessagesController.getGlobalMainSettings().getString("theme", null) == null;
        final Theme.ThemeInfo day = Theme.getTheme("Telegraph"), night = Theme.getTheme("Dark Blue");
        final SharedPreferences.Editor last = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Context.MODE_PRIVATE).edit();
        if (fresh || isMaterial(Theme.getCurrentNightTheme())) {
            Theme.setCurrentNightTheme(night);
            Theme.saveAutoNightThemeConfig();
            last.putString("lastDarkTheme", night.getKey());
        }
        if (fresh || isMaterial(Theme.getCurrentTheme())) {
            Theme.applyTheme(day);
            last.putString("lastDayTheme", day.getKey());
        }
        last.apply();
        Theme.checkAutoNightThemeConditions(true);
    }

    /** Makes an empty theme the one with this index. */
    public static void fill(Theme.ThemeInfo theme, int index) {
        final Own own = ALL[index];
        theme.name = own.key;
        theme.assetName = own.asset;
        theme.sortIndex = own.number;
        theme.setPreviewBackgroundColor(own.ground);
        theme.setPreviewInColor(own.in);
        theme.setPreviewOutColor(own.out);
    }

    private static Own of(String asset) {
        if (asset != null) for (Own own : ALL) if (own.asset.equals(asset)) return own;
        return null;
    }

    /** null for a theme that is not one of these. */
    public static String name(Theme.ThemeInfo theme) {
        final Own own = of(theme.assetName);
        return own == null ? null : getString(own.name);
    }

    /** The mark of the chosen theme on its card: the usual white one is not seen on a light card. */
    public static void mark(Theme.ThemeInfo theme, RadioButton button) {
        final Own own = of(theme.assetName);
        if (own == null || own.isNight()) return;
        if (own.mark == 0) own.mark = Readable.text(own.color, own.ground);
        button.setColor(0x66000000, own.mark);
    }

    public static boolean isDark(Theme.ThemeInfo theme) {
        final Own own = of(theme.assetName);
        return own != null && own.isNight();
    }

    /** One order for every list of themes: Telegraph's, Material, then the others by name. */
    public static int compare(Theme.ThemeInfo a, Theme.ThemeInfo b) {
        final int order = Integer.compare(place(a), place(b));
        return order != 0 ? order : a.name.compareTo(b.name);
    }

    private static int place(Theme.ThemeInfo theme) {
        if (theme.assetName != null) return theme.sortIndex;
        final int material = MaterialTheme.place(theme);
        return material < 0 ? 100 : 50 + material;
    }

    /** Material and Material Dark are files like those of the user, but stand with the built-in ones. */
    public static boolean isMaterial(Theme.ThemeInfo theme) {
        return MaterialTheme.place(theme) >= 0;
    }

    /** Telegram changes between day and night only from a light theme to a dark one and back. A light one for the night, and Graphite in the place of another dark one, are put on and taken off too. */
    public static boolean isPair(Theme.ThemeInfo from, Theme.ThemeInfo to) {
        final Theme.ThemeInfo night = Theme.getCurrentNightTheme();
        return to != null && night != null && (from == night || to == night) && (!night.isDark() || isDark(from) || isDark(to));
    }

    /** Whether the theme that is shown is one of these or from a file, and has this colour. */
    public static boolean has(int key) {
        final Theme.ThemeInfo theme = Theme.getActiveTheme();
        return Theme.hasThemeKey(key) && (of(theme.assetName) != null || theme.pathToFile != null && !isMaterial(theme));
    }

    /** Telegram gives some parts the colour of others, whatever a theme says. Such a theme is asked, as in Telegraph. */
    public static int own(int key, int telegrams) {
        return has(key) ? key : telegrams;
    }

}
