package org.nekograph.feature.general;

import android.graphics.Color;
import android.util.SparseIntArray;

import androidx.core.graphics.ColorUtils;
import androidx.core.math.MathUtils;

import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;

/** The colors of a theme around another main color. */
final class ThemeTint {

    /** They stand among the colors of a theme but are numbers. */
    private static final int[] NUMBERS = {Theme.key_wallpaperFileOffset, Theme.key_chat_wallpaper_gradient_rotation, Theme.key_chat_outBubbleGradientAnimated};
    /** A color, and the one it has to be told from: what is on it, or what is behind it when that is neither its page nor its bubble. */
    private static final int[][] PAIRS = {
            {Theme.key_chat_outBubble, Theme.key_chat_messageTextOut}, {Theme.key_chat_outBubbleSelected, Theme.key_chat_messageTextOut}, {Theme.key_chat_outBubbleGradient1, Theme.key_chat_messageTextOut},
            {Theme.key_chat_outBubbleGradient2, Theme.key_chat_messageTextOut}, {Theme.key_chat_outBubbleGradient3, Theme.key_chat_messageTextOut}, {Theme.key_chat_outTableBackground, Theme.key_chat_messageTextOut},
            {Theme.key_chat_outLoader, Theme.key_chat_outMediaIcon}, {Theme.key_chat_inLoader, Theme.key_chat_inMediaIcon}, {Theme.key_chat_outContactBackground, Theme.key_chat_outContactIcon}, {Theme.key_chat_inContactBackground, Theme.key_chat_inContactIcon},
            {Theme.key_chat_outMediaIcon, Theme.key_chat_outLoader}, {Theme.key_chat_outMediaIconSelected, Theme.key_chat_outLoaderSelected}, {Theme.key_chat_outContactIcon, Theme.key_chat_outContactBackground},
            {Theme.key_actionBarDefaultSubmenuItemIcon, Theme.key_actionBarDefaultSubmenuBackground}, {Theme.key_undo_cancelColor, Theme.key_undo_background},
            {Theme.key_dialogSearchIcon, Theme.key_dialogSearchBackground}, {Theme.key_dialogSearchHint, Theme.key_dialogSearchBackground}};
    /** In the names of the other colors that have white signs on them. */
    private static final String[] SURFACES = {"ackground", "Loader", "CheckBox", "FloatingButton", "MediaButton", "badge", "fastScrollActive"};
    private static final int WHITE = -1;

    private ThemeTint() {
    }

    /** main: the color around which these were made. They stay as they are. */
    static SparseIntArray of(SparseIntArray colors, int main, int color, Theme.ThemeInfo theme) {
        // texts take the color too, and stand on the page
        final int page = color(colors, Theme.key_windowBackgroundWhite), text = apart(color, page, main, page, 3, 4.5);
        final SparseIntArray now = shift(colors, main, text, theme);
        paint(now, color, Theme.key_switchTrackChecked, Theme.key_checkbox, Theme.key_chats_unreadCounter);
        paint(now, text, Theme.key_radioBackgroundChecked, Theme.key_glass_tabSelected, Theme.key_glass_tabSelectedText);
        // the count of a tab, the send arrow and some signs on buttons are always white, and words in a window have the color of its buttons
        final int strong = apart(apart(color, Color.WHITE, main, Color.WHITE, 3, 3), color(now, Theme.key_dialogBackground), main, page, 3, 3);
        paint(now, strong, Theme.key_telegram_color, Theme.key_chat_messagePanelSend);
        buttons(now, strong);
        final int over = over(color), silent = color(now, Theme.key_chats_unreadCounterMuted);
        paint(now, over, Theme.key_checkboxCheck, Theme.key_chats_unreadCounterText);
        // the count of a silent chat has the same text, on a dark grey by night
        if (over == Color.BLACK && contrast(over, silent) < 3) paint(now, ColorUtils.blendARGB(silent, Color.WHITE, 0.2f), Theme.key_chats_unreadCounterMuted);
        return now;
    }

    static void buttons(SparseIntArray colors, int color) {
        paint(colors, color, Theme.key_featuredStickers_addButton, Theme.key_chats_actionBackground);
        paint(colors, darker(color, 0.15f), Theme.key_featuredStickers_addButtonPressed, Theme.key_chats_actionPressedBackground);
        paint(colors, over(color), Theme.key_featuredStickers_buttonText, Theme.key_chats_actionIcon);
    }

    static void send(SparseIntArray colors, int color) {
        colors.put(Theme.key_chat_messagePanelSend, color);
    }

    /** All colors near the main one move with it, the way Telegram colors its own themes. */
    private static SparseIntArray shift(SparseIntArray colors, int main, int color, Theme.ThemeInfo theme) {
        final SparseIntArray now = colors.clone();
        final float[] hsv = new float[3];
        Color.colorToHSV(main, hsv);
        // grey has no neighbours
        if (hsv[1] < 0.05f) return now;
        for (int key : NUMBERS) now.delete(key);
        final SparseIntArray old = now.clone();
        final TLGen_ThemeSettings_themeSettings own = new TLGen_ThemeSettings_themeSettings();
        own.accent_color = color;
        final Theme.ThemeInfo parent = new Theme.ThemeInfo(theme);
        parent.accentBaseColor = main;
        // a copy does not know whether it is dark, and would read its file
        Theme.setColors(parent, old);
        final Theme.ThemeAccent accent = parent.createNewAccent(own);
        accent.fillAccentColors(old, now);
        for (int[] pair : PAIRS) keep(pair[0], pair[1], old, now, 3, 4.5);
        for (int key = 0; key < Theme.colorsCount; key++) {
            final int behind = behind(key);
            final boolean page = behind == Theme.key_windowBackgroundWhite;
            // what has no color of its own follows another one, or lies on the page, which hardly moves
            if (now.indexOfKey(key) < 0 && (page || source(now, key) != key)) continue;
            keep(key, behind, old, now, 1, 3);
            if (page && key != behind) keep(key, Theme.key_windowBackgroundGray, old, now, 1, 3);
        }
        // nothing moves now: only what Telegram takes from these, like the bubble of its compact mode
        parent.accentBaseColor = accent.myMessagesAccentColor = color;
        accent.fillAccentColors(old, now);
        for (int key : NUMBERS) if (colors.indexOfKey(key) >= 0) now.put(key, colors.get(key));
        return now;
    }

    /** A color that moved, or what is behind it: they can still be told apart as in the base, within these limits. */
    private static void keep(int key, int behind, SparseIntArray old, SparseIntArray now, double low, double high) {
        final int color = color(now, key), other = color(now, behind), was = color(old, key), beside = color(old, behind);
        // what was hardly seen is a shade and no sign
        if (color == 0 || color == was && other == beside || contrast(was, beside) < 1.5) return;
        final int moved = apart(color, other, was, beside, low, high);
        if (moved != color) now.put(key, moved);
    }

    private static int behind(int key) {
        for (int[] pair : PAIRS) if (pair[0] == key) return pair[1];
        final String name = String.valueOf(ThemeColors.getStringName(key));
        // nobody reads the background of a chat
        if (name.startsWith("chat_wallpaper")) return key;
        if (!name.startsWith("windowBackgroundWhite")) for (String part : SURFACES) if (name.contains(part)) return WHITE;
        if (name.startsWith("chat_out") || name.endsWith("Out")) return Theme.key_chat_outBubble;
        return key != Theme.key_chat_inBubble && (name.startsWith("chat_in") || name.endsWith("In")) ? Theme.key_chat_inBubble : Theme.key_windowBackgroundWhite;
    }

    /** Makes a color darker or lighter until it can be told from the other one as those two in the base, within these limits. */
    private static int apart(int color, int other, int was, int beside, double low, double high) {
        final double least = MathUtils.clamp(contrast(was, beside), low, high);
        final int far = ColorUtils.calculateLuminance(was) > ColorUtils.calculateLuminance(beside) ? Color.WHITE : Color.BLACK;
        int moved = color;
        for (int part = 1; part <= 20 && contrast(moved, other) < least; part++) moved = ColorUtils.blendARGB(color, far, part / 20f);
        return moved;
    }

    private static double contrast(int color, int behind) {
        return ColorUtils.calculateContrast(color, behind | 0xFF000000);
    }

    /** A color that these do not name is that of the one it follows, or the usual one. */
    static int color(SparseIntArray colors, int key) {
        return key == WHITE ? Color.WHITE : Theme.getPreviewColor(colors, source(colors, key));
    }

    private static int source(SparseIntArray colors, int key) {
        final int other = Theme.getFallbackKeys().get(key, -1);
        return colors.indexOfKey(key) < 0 && other >= 0 && colors.indexOfKey(other) >= 0 ? other : key;
    }

    static void paint(SparseIntArray colors, int color, int... keys) {
        for (int key : keys) colors.put(key, color);
    }

    static int darker(int color, float part) {
        return ColorUtils.blendARGB(color, Color.BLACK, part);
    }

    /** What can be read on this color. */
    static int over(int color) {
        return contrast(Color.WHITE, color) < 3 ? Color.BLACK : Color.WHITE;
    }
}
