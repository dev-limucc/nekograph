package org.nekograph.feature.general;

import android.util.Base64;

import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.core.BackupPart;
import org.nekograph.design.Pages;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** The pro themes in a backup, each as its whole file. One that others have by its link comes back from Telegram. */
public final class ThemeBackup implements BackupPart.Own {

    /** For all of them together. One that has no more room comes without its picture. */
    private static final int ROOM = 8 << 20;

    @Override
    public JSONObject save(int account) throws JSONException {
        final JSONObject all = new JSONObject();
        int room = ROOM;
        for (Theme.ThemeInfo theme : Theme.themes.toArray(new Theme.ThemeInfo[0])) {
            if (theme.info != null || !ProTheme.isPro(theme.pathToFile)) continue;
            try {
                final byte[] file = read(new File(theme.pathToFile), room);
                room -= file.length;
                all.put(theme.name, Base64.encodeToString(file, Base64.NO_WRAP));
            } catch (IOException e) {
                FileLog.e(e);
            }
        }
        return all.length() == 0 ? null : all;
    }

    private static byte[] read(File file, int room) throws IOException {
        final int picture = Theme.getThemeFileValues(file, null, null).get(Theme.key_wallpaperFileOffset, -1);
        final byte[] all = new byte[picture < 0 || file.length() <= room ? (int) file.length() : picture - ProTheme.PICTURE.length()];
        try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
            in.readFully(all);
        }
        return all;
    }

    /** What is in use stays in use. */
    @Override
    public void load(int account, JSONObject saved) {
        final Map<String, File> files = new HashMap<>();
        for (Iterator<String> names = saved.keys(); names.hasNext(); ) {
            final String name = names.next();
            final File file = write(saved.optString(name));
            if (file != null) files.put(name, file);
        }
        if (files.isEmpty()) return;
        AndroidUtilities.runOnUIThread(() -> {
            final Theme.ThemeInfo day = Theme.getCurrentTheme(), active = Theme.getActiveTheme();
            for (Map.Entry<String, File> one : files.entrySet()) put(one.getKey(), one.getValue());
            Theme.applyTheme(day);
            if (active != day) Theme.applyTheme(active, true);
            Pages.rebuild();
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.themeListUpdated);
        });
    }

    /** null when it is no pro theme, or when the phone is full */
    private static File write(String text) {
        final File file = new File(ApplicationLoader.getFilesDirFixed(), "theme" + Utilities.random.nextLong() + ".attheme");
        try {
            final byte[] theme = Base64.decode(text, Base64.NO_WRAP);
            if (!ProTheme.isPro(theme)) return null;
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(theme);
            }
            return file;
        } catch (IllegalArgumentException | IOException e) {
            FileLog.e(e);
            file.delete();
            return null;
        }
    }

    /** In the place of the pro theme with this name. Another theme that has the name by now stays. */
    private static void put(String name, File file) {
        final Theme.ThemeInfo known = Theme.getTheme(name);
        if (known != null && !ProTheme.isPro(known.pathToFile)) {
            file.delete();
            return;
        }
        final Theme.ThemeInfo theme = known != null ? known : Theme.createNewTheme(name, false);
        if (file.renameTo(new File(theme.pathToFile))) theme.previewParsed = false;
        else file.delete();
    }
}
