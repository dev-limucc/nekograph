package org.nekograph.feature.chatmenu;

import android.app.Activity;
import android.content.SharedPreferences;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.SerializedData;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.WallpapersListActivity;
import org.telegram.utils.wallpaper.WallpaperFiles;

import java.io.File;

/** A wallpaper of our own, for one chat or for the chat list. It stays on this phone: nothing is uploaded and nobody else sees it. */
public final class OwnWallpaper {

    private static final String FILE = "_file", SLUG = "_slug", LIST = "list_";

    private static BaseFragment gallery;
    private static String chosenFor;
    private static Runnable chosen;

    private OwnWallpaper() {
    }

    private static SharedPreferences store() {
        return ApplicationLoader.applicationContext.getSharedPreferences("neko_wallpapers", Activity.MODE_PRIVATE);
    }

    private static String key(int account, long dialogId) {
        return UserConfig.getInstance(account).getClientUserId() + "_" + dialogId;
    }

    /** The chat list has one for each theme. */
    public static String list(Theme.ThemeInfo theme) {
        return LIST + theme.getKey();
    }

    /** A theme has another key now. */
    public static void renamed(String old, String now) {
        final SharedPreferences.Editor change = store().edit();
        for (String part : new String[]{"", FILE, SLUG}) {
            final String kept = store().getString(LIST + old + part, null);
            if (kept != null) change.putString(LIST + now + part, kept).remove(LIST + old + part);
        }
        change.apply();
    }

    static boolean has(int account, long dialogId) {
        return store().contains(key(account, dialogId));
    }

    static void choose(BaseFragment page, long dialogId) {
        choose(page, new WallpapersListActivity(WallpapersListActivity.TYPE_ALL), key(page.getCurrentAccount(), dialogId), () -> ChatSettings.changed(dialogId));
    }

    /** What is chosen in this gallery is kept under the key. */
    public static void choose(BaseFragment page, BaseFragment opened, String key, Runnable then) {
        chosenFor = key;
        chosen = then;
        gallery = opened;
        page.presentFragment(opened);
    }

    /** From now on the gallery sets the wallpaper of the app again. */
    public static void stopChoosing() {
        chosenFor = null;
        chosen = null;
        gallery = null;
    }

    static void remove(int account, long dialogId) {
        remove(key(account, dialogId));
        ChatSettings.changed(dialogId);
    }

    public static void remove(String key) {
        final String file = store().getString(key + FILE, null);
        if (file != null) new File(file).delete();
        store().edit().remove(key).remove(key + FILE).remove(key + SLUG).apply();
    }

    /** picture: a photo of the user; made: a wallpaper of Telegram, or the pattern over the colours of info. */
    public static boolean keep(File picture, Theme.OverrideWallpaperInfo info, TLGen_WallPaper made) {
        if (chosenFor == null) return false;
        final TLGen_WallPaper wallpaper = picture == null && made != null && made.document != null ? new TLGen_WallPaper_wallPaper() : new TLGen_WallPaper_wallPaperNoFile();
        if (wallpaper instanceof TLGen_WallPaper_wallPaper) {
            wallpaper.id = made.id;
            wallpaper.access_hash = made.access_hash;
            wallpaper.slug = made.slug;
            wallpaper.document = made.document;
            wallpaper.pattern = made.pattern;
            wallpaper.dark = made.dark;
        }
        wallpaper.settings = MessagesController.getWallpaperSetting(info);
        wallpaper.flags |= 4;
        // in a dark theme a photo is darkened by this, and nobody was asked how much
        if (picture != null || wallpaper.document != null && !wallpaper.pattern) wallpaper.settings.intensity = 0;
        // for the server they have no alpha, and black is no color
        wallpaper.settings.background_color = info.color;
        wallpaper.settings.second_background_color = info.gradientColor1;
        wallpaper.settings.third_background_color = info.gradientColor2;
        wallpaper.settings.fourth_background_color = info.gradientColor3;
        // Telegram has written its copies already
        for (String name : new String[]{info.fileName, info.originalFileName}) {
            final File copy = WallpaperFiles.userPicture(name);
            if (!copy.equals(picture)) copy.delete();
        }
        final String key = chosenFor;
        remove(key);
        // the default and that of the theme: a chat has them anyway, the chat list only when they are chosen
        if (picture != null || wallpaper.document != null || info.color != 0 || key.startsWith(LIST)) {
            final SerializedData data = new SerializedData(wallpaper.getObjectSize());
            wallpaper.serializeToStream(data);
            store().edit().putString(key, Utilities.bytesToHex(data.toByteArray())).putString(key + FILE, picture == null ? null : picture.getAbsolutePath()).putString(key + SLUG, info.slug).apply();
        }
        chosen.run();
        final BaseFragment list = gallery;
        stopChoosing();
        AndroidUtilities.runOnUIThread(list::removeSelfFromStack, 300);
        return true;
    }

    public static TLGen_WallPaper of(int account, long dialogId) {
        return of(key(account, dialogId));
    }

    public static TLGen_WallPaper of(String key) {
        final String saved = store().getString(key, null);
        if (saved == null) return null;
        try {
            final SerializedData data = new SerializedData(Utilities.hexToBytes(saved));
            final TLGen_WallPaper wallpaper = TLGen_WallPaper.TLdeserialize(data, data.readInt32(true), true);
            wallpaper.uploadingImage = store().getString(key + FILE, null);
            wallpaper.slug = store().getString(key + SLUG, wallpaper.slug);
            return wallpaper;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }
}
