package org.nekograph.core;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;

import java.util.Locale;

/** Telegram's number stands in front, the one of our build behind it: 13.4.6-15, and for Android 7421015. */
public final class AppVersion {

    private static final int BUILDS = 1000, LEAST = 1_000_000;

    private AppVersion() {
    }

    /** 13.4.6-15 */
    public static String own() {
        try {
            return ApplicationLoader.applicationContext.getPackageManager().getPackageInfo(ApplicationLoader.applicationContext.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return BuildVars.BUILD_VERSION_STRING;
        }
    }

    /** As Telegram's own app says it, for its servers, its support and the pages of bots: 13.4.6 (74219). Our build is nobody's business. */
    public static String telegram(PackageInfo app) {
        return String.format(Locale.US, "%s (%d)", telegram(app.versionName), telegram(app.versionCode));
    }

    public static String telegram(String name) {
        final int own = name.indexOf('-');
        return own < 0 ? name : name.substring(0, own);
    }

    /** Its last digit is the kind of app; 9 is the one from Telegram's site. */
    public static int telegram(int code) {
        return code < LEAST ? code : code / BUILDS * 10 + 9;
    }
}
