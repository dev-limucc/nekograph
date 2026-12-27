package org.nekograph.feature.general;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.SparseIntArray;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;
import org.telegram.ui.Components.BulletinFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A theme that has pages for its colors instead of Telegram's editor. Its file begins with lines of ours: the mark, the theme color, and what the base has where
 * a color was changed. Whatever else reads a theme skips them, so they go with the file wherever it goes.
 */
public final class ProTheme {

    private static final String OURS = "neko_", MARK = OURS + "pro=1\n", MAIN = OURS + "color", OWN = OURS + "own_", MOVED = OURS + "base_";
    /** Room before the picture in a theme file: as long as our lines fit into it, the picture stays where Telegram has found it. */
    private static final int ROOM = 48 << 10, LINE = 512;
    static final String PICTURE = "WPS\n";
    private static final String FILE = ".attheme";
    /** Telegram works them out from the bubbles as long as the file does not name them. When it writes the file itself, or colors a theme, it names them. */
    private static final int[] WORKED_OUT = {
            Theme.key_chat_inTableBackground, Theme.key_chat_outTableBackground, Theme.key_chat_inTableBorder, Theme.key_chat_outTableBorder,
            Theme.key_chat_inDivider, Theme.key_chat_outDivider, Theme.key_chat_inArticleCodeBackground,
            Theme.key_chat_inArticleCodeScrollbarBackground, Theme.key_chat_outArticleCodeScrollbarBackground, Theme.key_chat_inArticleCodeScrollbar, Theme.key_chat_outArticleCodeScrollbar,
            Theme.key_chat_inArticleDetailsArrow, Theme.key_chat_outArticleDetailsArrow, Theme.key_chat_inArticleDetailsLine, Theme.key_chat_outArticleDetailsLine};

    /** Those with an open page: all pages of a theme change the same one. */
    private static final Map<Theme.ThemeInfo, ProTheme> open = new HashMap<>();
    private static Drawable badge;

    final Theme.ThemeInfo theme;
    /** All colors of the base, those that were set by hand, and what comes of it. */
    private final SparseIntArray base, own = new SparseIntArray();
    private SparseIntArray now;
    /** 0: that of the base */
    private int main;
    private boolean changed;

    private ProTheme(Theme.ThemeInfo theme, String lines) {
        this.theme = theme;
        now = Theme.getThemeFileValues(new File(theme.pathToFile), null, null);
        base = now.clone();
        for (String line : lines.split("\n")) read(line);
        for (int key : WORKED_OUT) base.delete(key);
    }

    /** "neko_own_chats_name=-1": set by hand, white in the base. Without a number the base does not name this color. */
    private void read(String line) {
        final int end = line.indexOf('=');
        if (end < 0) return;
        final String name = line.substring(0, end), value = line.substring(end + 1);
        if (name.equals(MAIN)) main = Utilities.parseInt(value);
        final boolean set = name.startsWith(OWN);
        if (!set && !name.startsWith(MOVED)) return;
        final int key = ThemeColors.stringKeyToInt(name.substring(set ? OWN.length() : MOVED.length()));
        if (key < 0) return;
        if (set && now.indexOfKey(key) >= 0) own.put(key, now.get(key));
        if (value.isEmpty()) base.delete(key);
        else base.put(key, Utilities.parseInt(value));
    }

    /** A new theme becomes a pro one. The file of one that starts from Telegram's usual theme also names what has no color there. */
    static ProTheme make(Theme.ThemeInfo theme) {
        final ProTheme pro = new ProTheme(theme, "");
        for (int i = pro.base.size() - 1; i >= 0; i--) if (pro.base.valueAt(i) == 0 && !Theme.hasThemeKey(pro.base.keyAt(i))) pro.base.removeAt(i);
        return pro;
    }

    /** main: its theme color, or 0. second: another one for these places. */
    void paint(int main, int second, boolean buttons, boolean send) {
        this.main = main;
        if (buttons) ThemeTint.buttons(own, second);
        if (send) ThemeTint.send(own, second);
        change();
    }

    /** What "Edit" in the menu of a theme opens: the pages of a pro theme, and for every other one what Telegram has. */
    public static void edit(BaseFragment page, Theme.ThemeInfo theme, Runnable usual) {
        ThemeFile.remember(theme);
        Theme.turnOffAutoNight(page);
        find(theme, pro -> {
            if (page.getParentActivity() == null) return;
            if (pro == null) usual.run();
            else page.presentFragment(new ThemePage(pro));
        });
    }

    /** null for a usual theme */
    static void find(Theme.ThemeInfo theme, Consumer<ProTheme> then) {
        final ProTheme shown = open.get(theme);
        if (shown != null) {
            then.accept(shown);
            return;
        }
        final String path = theme.pathToFile;
        Utilities.themeQueue.postRunnable(() -> {
            final ProTheme pro = isPro(path) ? new ProTheme(theme, lines(path)) : null;
            AndroidUtilities.runOnUIThread(() -> then.accept(pro));
        });
    }

    /** One from a file has its ending in the name. */
    String name() {
        final String name = theme.getName();
        return name.endsWith(FILE) ? name.substring(0, name.length() - FILE.length()) : name;
    }

    void opened() {
        open.put(theme, this);
    }

    /** A theme that others have by its link gets its new colors there too, once. */
    void closed() {
        if (open.get(theme) == this) open.remove(theme);
        if (!changed || theme.info == null || !theme.info.creator || !Theme.themes.contains(theme)) return;
        changed = false;
        Utilities.themeQueue.postRunnable(() -> AndroidUtilities.runOnUIThread(() -> MessagesController.getInstance(theme.account).saveThemeToServer(theme, null)));
    }

    /** Our lines in this file, nothing in that of a usual theme. */
    public static String lines(String path) {
        if (path == null) return "";
        final StringBuilder all = new StringBuilder();
        try (BufferedReader in = new BufferedReader(new FileReader(path))) {
            for (String line; (line = in.readLine()) != null && line.startsWith(OURS); ) all.append(line).append('\n');
        } catch (IOException e) {
            // a theme that is just being made has no file yet
        }
        return all.toString();
    }

    public static boolean isPro(String path) {
        return lines(path).startsWith(MARK);
    }

    static boolean isPro(byte[] file) {
        return new String(file, 0, Math.min(file.length, MARK.length())).equals(MARK);
    }

    /** On the small picture of a pro theme among the others. */
    public static void badge(Canvas canvas, RectF picture, int color) {
        if (badge == null) badge = ApplicationLoader.applicationContext.getResources().getDrawable(R.drawable.verified_area).mutate();
        final int right = (int) picture.right - dp(6), bottom = (int) picture.bottom - dp(6);
        badge.setBounds(right - dp(14), bottom - dp(14), right, bottom);
        badge.setTint(color);
        badge.draw(canvas);
    }

    int color(ThemeRows.Row row) {
        if (row == ThemeRows.THEME) return main != 0 ? main : usual();
        // what a theme in use does not name can come from its background
        return theme == Theme.getActiveTheme() && now.indexOfKey(row.key()) < 0 ? Theme.getColor(row.key()) : ThemeTint.color(now, row.key());
    }

    private int usual() {
        return ThemeTint.color(base, Theme.key_featuredStickers_addButton);
    }

    void set(ThemeRows.Row row, int color) {
        if (row == ThemeRows.THEME) main = color;
        else row.paint(own, color);
        change();
    }

    /** Back to the colors of the base. */
    void reset(List<ThemeRows.Row> rows) {
        for (ThemeRows.Row row : rows) {
            if (row == ThemeRows.THEME) main = 0;
            else row.clear(own);
        }
        change();
    }

    void resetAll() {
        main = 0;
        own.clear();
        change();
    }

    private void change() {
        changed = true;
        now = main == 0 ? base.clone() : ThemeTint.of(base, usual(), main, theme);
        for (int key : WORKED_OUT) now.delete(key);
        for (int i = 0; i < own.size(); i++) now.put(own.keyAt(i), own.valueAt(i));
        Theme.setColors(theme, now);
        write();
    }

    /** A color that comes back to that of the base is no longer named. */
    private String head() {
        final StringBuilder head = new StringBuilder(MARK).append(MAIN).append('=').append(main).append('\n');
        for (int i = 0; i < now.size(); i++) {
            final int key = now.keyAt(i);
            final boolean set = own.indexOfKey(key) >= 0, named = base.indexOfKey(key) >= 0;
            if (!set && named && base.get(key) == now.valueAt(i)) continue;
            head.append(set ? OWN : MOVED).append(ThemeColors.getStringName(key)).append('=');
            if (named) head.append(base.get(key));
            head.append('\n');
        }
        return head.toString();
    }

    private void write() {
        final SparseIntArray colors = now.clone();
        final String head = head();
        final String path = theme.pathToFile;
        Utilities.themeQueue.postRunnable(() -> {
            final File file = new File(path);
            final boolean there = file.exists(), saved = there && save(file, head, colors);
            final int picture = saved ? Theme.getThemeFileValues(file, null, null).get(Theme.key_wallpaperFileOffset, -1) : 0;
            AndroidUtilities.runOnUIThread(() -> {
                if (!Theme.themes.contains(theme)) file.delete(); // it went while this was written
                else if (!path.equals(theme.pathToFile)) write(); // an upload gives it another file
                else if (saved) written(picture);
                else if (there) BulletinFactory.global().createErrorBulletin(getString(R.string.NekoTpFull)).show();
            });
        });
    }

    private void written(int picture) {
        if (now.get(Theme.key_wallpaperFileOffset, -1) != picture) {
            base.put(Theme.key_wallpaperFileOffset, picture);
            now.put(Theme.key_wallpaperFileOffset, picture);
            Theme.setColors(theme, now);
        }
        // its small picture in the list
        theme.previewParsed = false;
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.themeListUpdated);
    }

    /** Into a new file, which then takes the place of the old one: that one stays when there is no room. */
    private static boolean save(File file, String head, SparseIntArray colors) {
        final String[] link = new String[1];
        final int picture = Theme.getThemeFileValues(file, null, link).get(Theme.key_wallpaperFileOffset, -1) - PICTURE.length();
        final StringBuilder text = new StringBuilder(head);
        for (int i = 0; i < colors.size(); i++) {
            final int key = colors.keyAt(i);
            if (key != Theme.key_wallpaperFileOffset) text.append(ThemeColors.getStringName(key)).append('=').append(colors.valueAt(i)).append('\n');
        }
        if (link[0] != null) text.append("WLS=").append(link[0]).append('\n');
        if (picture >= 0) fill(text, picture >= text.length() ? picture : text.length() + ROOM);
        final File fresh = new File(file.getPath() + ".new");
        try (FileInputStream in = new FileInputStream(file); FileOutputStream out = new FileOutputStream(fresh)) {
            out.write(AndroidUtilities.getStringBytes(text.toString()));
            for (long at = picture; picture >= 0 && at < file.length(); ) at += in.getChannel().transferTo(at, file.length() - at, out.getChannel());
            out.getFD().sync();
            if (fresh.renameTo(file)) return true;
        } catch (IOException e) {
            FileLog.e(e);
        }
        fresh.delete();
        return false;
    }

    /** Lines of blanks: a reader takes no line that is longer than its buffer. */
    private static void fill(StringBuilder text, int length) {
        while (text.length() < length) {
            final char[] blanks = new char[Math.min(LINE, length - text.length())];
            Arrays.fill(blanks, ' ');
            blanks[blanks.length - 1] = '\n';
            text.append(blanks);
        }
    }
}
