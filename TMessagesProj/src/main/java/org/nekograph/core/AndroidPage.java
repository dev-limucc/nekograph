package org.nekograph.core;

import android.content.Context;
import android.content.Intent;
import android.content.pm.verify.domain.DomainVerificationManager;
import android.content.pm.verify.domain.DomainVerificationUserState;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

/** Android's own settings pages about this app. */
public final class AndroidPage {

    private AndroidPage() {
    }

    /** Some phones do not have every page; the page of the app is on all of them. */
    public static void open(Context context, String page) {
        if (context != null && !start(context, page)) start(context, Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
    }

    private static boolean start(Context context, String page) {
        try {
            context.startActivity(about(context, page));
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    public static Intent about(Context context, String page) {
        return new Intent(page, Uri.fromParts("package", context.getPackageName(), null));
    }

    /** Whether Android stops the closed app to save the battery. */
    public static boolean savesBattery() {
        final Context context = ApplicationLoader.applicationContext;
        return !((PowerManager) context.getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(context.getPackageName());
    }

    /** Since Android 12 web links open in the browser until the owner gives them to the app. */
    public static boolean getsLinks() {
        if (Build.VERSION.SDK_INT < 31) return true;
        try {
            final Context context = ApplicationLoader.applicationContext;
            final DomainVerificationUserState state = context.getSystemService(DomainVerificationManager.class).getDomainVerificationUserState(context.getPackageName());
            return state == null || state.isLinkHandlingAllowed() && !state.getHostToStateMap().containsValue(DomainVerificationUserState.DOMAIN_STATE_NONE);
        } catch (Exception e) {
            FileLog.e(e);
            return true;
        }
    }
}
