package org.nekograph.feature.chatlist;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.feature.chatmenu.OwnWallpaper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.WallpapersListActivity;

import java.io.File;
import java.util.ArrayList;

/** A picture or colors of its own behind the chat list, one for each theme, only on this phone. */
public final class ListBackground {

    private static final ArrayList<View> pages = new ArrayList<>();
    private static Theme.ThemeInfo theme;
    private static TLRPC.WallPaper wallpaper;
    private static int mean, accent;

    private ListBackground() {
    }

    /** That of the theme that is shown; the same object until it changes. */
    static TLRPC.WallPaper wallpaper() {
        final Theme.ThemeInfo now = Theme.getActiveTheme();
        if (theme == now && accent == now.currentAccentId) return wallpaper;
        theme = now;
        accent = now.currentAccentId;
        mean = 0;
        wallpaper = OwnWallpaper.of(OwnWallpaper.list(now));
        // Telegram shows black until a photo is loaded
        if (wallpaper != null && wallpaper.uploadingImage != null) wallpaper.thumbDrawable = new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888));
        return wallpaper;
    }

    /** The mean color of the picture; 0: there is none, or it is not loaded. */
    static int mean() {
        return wallpaper() == null ? 0 : mean;
    }

    static void setMean(int color) {
        mean = color;
    }

    /** The ground under glass and fades over the list. */
    public static int color(int plain) {
        final int color = mean();
        return color == 0 ? plain : color;
    }

    public static void open(BaseFragment page) {
        OwnWallpaper.choose(page, new Gallery(), OwnWallpaper.list(Theme.getActiveTheme()), ListBackground::changed);
    }

    public static void askRemove(BaseFragment page) {
        Ask.confirm(page, getString(R.string.NekoListBackgroundOff), getString(R.string.AreYouSure), getString(R.string.Disable), true, () -> {
            OwnWallpaper.remove(OwnWallpaper.list(Theme.getActiveTheme()));
            changed();
            page.finishFragment();
        });
    }

    private static void changed() {
        theme = null;
        for (View page : pages) page.invalidate();
    }

    /** The pages in a window are told when the picture changes. */
    static void setShown(View page, boolean shown) {
        if (shown) pages.add(page);
        else pages.remove(page);
    }

    public static boolean isGallery(BaseFragment page) {
        return page instanceof Gallery;
    }

    /** What a page of wallpapers marks as chosen: in the gallery of the list its picture. */
    public static Theme.OverrideWallpaperInfo marked(BaseFragment page, Theme.OverrideWallpaperInfo ofChats) {
        if (!isGallery(page)) return ofChats;
        final TLRPC.WallPaper now = wallpaper();
        if (now == null) return null;
        final Theme.OverrideWallpaperInfo info = new Theme.OverrideWallpaperInfo();
        info.slug = now.slug;
        if (now.uploadingImage != null) info.fileName = info.originalFileName = new File(now.uploadingImage).getName();
        info.color = Theme.getWallpaperColor(now.settings.background_color);
        info.gradientColor1 = Theme.getWallpaperColor(now.settings.second_background_color);
        info.gradientColor2 = Theme.getWallpaperColor(now.settings.third_background_color);
        info.gradientColor3 = Theme.getWallpaperColor(now.settings.fourth_background_color);
        info.rotation = AndroidUtilities.getWallpaperRotation(now.settings.rotation, false);
        info.intensity = now.settings.intensity / 100f;
        info.isBlurred = now.settings.blur;
        info.isMotion = now.settings.motion;
        return info;
    }

    /** Telegram's page of wallpapers, for the list instead of the chats. */
    private static final class Gallery extends WallpapersListActivity {

        Gallery() {
            super(TYPE_ALL);
        }

        @Override
        public View createView(Context context) {
            final View view = super.createView(context);
            simpleActionBar.setTitle(getString(R.string.NekoListBackground));
            return view;
        }

        @Override
        public void onFragmentDestroy() {
            super.onFragmentDestroy();
            OwnWallpaper.stopChoosing();
        }
    }
}
