package org.nekograph.feature.lock;

import android.os.Build;

import org.nekograph.core.Setting;
import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

/**
 * The picture of the app among the recent apps. Android 13 and newer can leave out just this picture, so screenshots stay possible.
 * Before, only the whole window can be protected, so it is protected only while the app is not in front.
 */
public final class RecentsCard {

    public static final Setting hide = Setting.toggle("hide_in_recents", R.string.NekoHideInRecents, false).info(R.string.NekoHideInRecentsInfo).keywords("recents task switcher overview preview").onChange(RecentsCard::update);

    private static boolean paused, secret;

    private RecentsCard() {
    }

    public static void front(boolean on) {
        paused = !on;
        secret = isSecret();
        apply(); // also without a change: a new activity does not know it yet
    }

    /** Something secret was opened or closed. Leaving the app closes it before Android takes the picture, so until the app is back nothing is taken as closed. */
    static void update() {
        final boolean now = paused && secret || isSecret();
        if (now == secret) return;
        secret = now;
        apply();
    }

    /** The window of the app asks this when it pauses and when it is back. */
    public static boolean needsWindow() {
        return Build.VERSION.SDK_INT < 33 && paused && secret;
    }

    private static boolean isSecret() {
        return hide.on() || Locks.isOpen() || Gate.isGuarded() || HiddenAccounts.isUp();
    }

    private static void apply() {
        if (Build.VERSION.SDK_INT >= 33 && LaunchActivity.instance != null) LaunchActivity.instance.setRecentsScreenshotEnabled(!secret);
    }
}
