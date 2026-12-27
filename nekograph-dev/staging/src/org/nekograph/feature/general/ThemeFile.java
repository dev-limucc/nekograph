package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.net.Uri;
import android.widget.Toast;

import org.nekograph.design.FilePick;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.ThemePreviewActivity;

import java.io.File;

/** Themes from and to files of the phone, and the look at one before it is used. */
public final class ThemeFile {

    /** Its entry in the menu of "Chat Settings". */
    public static final int MENU = 1000;
    /** With its picture a theme has a few megabytes. */
    private static final int MOST = 64 << 20;

    private ThemeFile() {
    }

    public static void choose(BaseFragment page) {
        FilePick.open(page, from -> open(page, from));
    }

    static void open(BaseFragment page, Uri from) {
        MediaFile.disk.postRunnable(() -> {
            final String name = String.valueOf(MediaController.getFileName(from)), path = MediaController.copyFileToCache(from, "attheme", MOST);
            // one value says where its picture begins, the others are colors
            final boolean right = path != null && Theme.getThemeFileValues(new File(path), null, null).size() > 1;
            if (path != null && !right) new File(path).delete();
            AndroidUtilities.runOnUIThread(() -> {
                final Theme.ThemeInfo theme = right ? Theme.applyThemeFile(new File(path), name, null, true) : null;
                if (theme == null) BulletinFactory.of(page).createErrorBulletin(getString(R.string.IncorrectTheme)).show();
                else page.presentFragment(new ThemePreviewActivity(theme, true, ThemePreviewActivity.SCREEN_TYPE_PREVIEW, false, false));
            });
        });
    }

    /** The menu of a theme with its first entry before the others. */
    public static CharSequence[] withPreview(CharSequence[] names) {
        final CharSequence[] all = new CharSequence[names.length + 1];
        all[0] = getString(R.string.ThemePreview);
        System.arraycopy(names, 0, all, 1, names.length);
        return all;
    }

    public static int[] withPreview(int[] icons) {
        final int[] all = new int[icons.length + 1];
        all[0] = R.drawable.msg_theme;
        System.arraycopy(icons, 0, all, 1, icons.length);
        return all;
    }

    /** Shows a theme of the list. The one in use comes back when it is not taken. */
    public static void preview(BaseFragment page, Theme.ThemeInfo theme) {
        Theme.applyThemeTemporary(theme, false);
        page.presentFragment(new ThemePreviewActivity(theme));
    }

    /** One of the list, not one that a message or a file has brought. */
    public static boolean isInstalled(Theme.ThemeInfo theme) {
        return Theme.getTheme(theme.getKey()) == theme;
    }

    /** Takes the theme that is shown. */
    public static void apply(Theme.ThemeInfo theme, boolean night) {
        Theme.clearPreviousTheme();
        Theme.applyTheme(theme, night);
        remember(theme);
    }

    /** The buttons for day and night come back to this one. */
    static void remember(Theme.ThemeInfo theme) {
        ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE).edit().putString(theme.isDark() ? "lastDarkTheme" : "lastDayTheme", theme.getKey()).apply();
    }

    /** An exported theme stays in the folder of the app too, and its owner hears where. */
    public static void keep(Activity activity, File theme) {
        final File files = FileLoader.checkDirectory(FileLoader.MEDIA_DIR_FILES);
        final File folder = new File(files != null ? files.getParentFile() : ApplicationLoader.applicationContext.getExternalFilesDir(null), "Themes");
        try {
            folder.mkdirs();
            final File kept = new File(folder, theme.getName());
            if (AndroidUtilities.copyFile(theme, kept)) Toast.makeText(activity, LocaleController.formatString(R.string.NekoThSaved, kept.getName(), folder.getPath()), Toast.LENGTH_LONG).show();
            else kept.delete();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
