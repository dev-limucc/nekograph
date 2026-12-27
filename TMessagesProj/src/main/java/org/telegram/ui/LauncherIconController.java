package org.telegram.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

public class LauncherIconController {
    public static void tryFixLauncherIconIfNeeded() {
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (isEnabled(icon)) {
                return;
            }
        }

        setIcon(LauncherIcon.DEFAULT);
    }

    public static boolean isEnabled(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        int i = ctx.getPackageManager().getComponentEnabledSetting(icon.getComponentName(ctx));
        return i == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || i == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == LauncherIcon.DEFAULT;
    }

    public static void setIcon(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        PackageManager pm = ctx.getPackageManager();
        for (LauncherIcon i : LauncherIcon.values()) {
            pm.setComponentEnabledSetting(i.getComponentName(ctx), i == icon ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED :
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        }
    }

    public enum LauncherIcon {
        DEFAULT("DefaultIcon", R.drawable.neko_icon_graphite_bg, R.drawable.neko_icon_graphite_fg, R.string.NekoName), // NEKO:IC1
        PAPER("NekoPaperIcon", R.drawable.neko_icon_paper_bg, R.drawable.neko_icon_paper_fg, R.string.NekoIconPaper),
        SKY("NekoSkyIcon", R.drawable.neko_icon_sky_bg, R.drawable.neko_icon_sky_fg, R.string.NekoIconSky),
        AQUA("NekoAquaIcon", R.drawable.neko_icon_aqua_bg, R.drawable.neko_icon_aqua_fg, R.string.NekoIconAqua),
        SAKURA("NekoSakuraIcon", R.drawable.neko_icon_sakura_bg, R.drawable.neko_icon_sakura_fg, R.string.NekoIconSakura),
        VIOLET("NekoVioletIcon", R.drawable.neko_icon_violet_bg, R.drawable.neko_icon_violet_fg, R.string.NekoIconViolet),
        SUNSET("NekoSunsetIcon", R.drawable.neko_icon_sunset_bg, R.drawable.neko_icon_sunset_fg, R.string.NekoIconSunset),
        MINT("NekoMintIcon", R.drawable.neko_icon_mint_bg, R.drawable.neko_icon_mint_fg, R.string.NekoIconMint),
        DOT("NekoDotIcon", R.drawable.neko_icon_dot_bg, R.drawable.neko_icon_dot_fg, R.string.NekoIconDot),
        NEON("NekoNeonIcon", R.drawable.neko_icon_neon_bg, R.drawable.neko_icon_neon_fg, R.string.NekoIconNeon);

        public final String key;
        public final int background;
        public final int foreground;
        public final int title;
        public final boolean premium;

        private ComponentName componentName;

        public ComponentName getComponentName(Context ctx) {
            if (componentName == null) {
                componentName = new ComponentName(ctx.getPackageName(), "org.telegram.messenger." + key);
            }
            return componentName;
        }

        LauncherIcon(String key, int background, int foreground, int title) {
            this(key, background, foreground, title, false);
        }

        LauncherIcon(String key, int background, int foreground, int title, boolean premium) {
            this.key = key;
            this.background = background;
            this.foreground = foreground;
            this.title = title;
            this.premium = premium;
        }
    }
}
