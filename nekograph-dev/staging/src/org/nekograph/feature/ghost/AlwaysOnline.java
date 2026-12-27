package org.nekograph.feature.ghost;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.SharedPreferences;
import android.provider.Settings;

import org.nekograph.core.AndroidPage;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.notify.KeepAlive;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

/** Others see the user online while the app is closed too. Android has to exempt the app from saving battery for that; without it the switch stays off. */
public final class AlwaysOnline {

    public static final Setting on = Setting.toggle("always_online", R.string.NekoAlwaysOnline, false).info(R.string.NekoAlwaysOnlineInfo).keywords("last seen status").when(() -> !Ghost.hidesOnline()).onChange(AlwaysOnline::changed);

    /** When the user went to Android's question, in seconds, and for how long an answer counts. */
    private static final String ASKED = "always_wait";
    private static final int WAIT = 15 * 60;
    /** The server forgets it after a minute or more. */
    private static final int AGAIN = 50_000;
    private static final Runnable next = AlwaysOnline::stay;
    /** The last request of each account; without a network it waits. */
    private static final int[] sent = new int[UserConfig.MAX_ACCOUNT_COUNT];

    private AlwaysOnline() {
    }

    public static boolean holds() {
        return on.on() && !Ghost.hidesOnline();
    }

    private static void changed() {
        if (on.on() && AndroidPage.savesBattery()) {
            on.set(false);
            ask();
        } else KeepAlive.changed();
    }

    /** Again and again, whatever the server answers. Each request takes the place of the last one, so that no more than one waits for the network. */
    public static void stay() {
        AndroidUtilities.cancelRunOnUIThread(next);
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            if (sent[i] != 0) ConnectionsManager.getInstance(i).cancelRequest(sent[i], false);
            sent[i] = 0;
        }
        if (!holds()) return;
        AndroidUtilities.runOnUIThread(next, AGAIN);
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            if (!UserConfig.getInstance(i).isClientActivated() || Accounts.isOff(i)) continue;
            final ConnectionsManager server = ConnectionsManager.getInstance(i);
            server.resumeNetworkMaybe();
            sent[i] = server.sendRequest(new TL_account.updateStatus(), null);
        }
    }

    // region permission

    private static SharedPreferences prefs() {
        return Setting.prefs();
    }

    private static int now() {
        return (int) (System.currentTimeMillis() / 1000);
    }

    private static void ask() {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        final Activity activity = page == null ? null : page.getParentActivity();
        if (activity != null) Ask.confirm(page, getString(R.string.NekoAlwaysOnline), getString(R.string.NekoAlwaysOnlineAsk), getString(R.string.Continue), false, () -> {
            prefs().edit().putInt(ASKED, now()).apply();
            AndroidPage.open(activity, Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
        });
    }

    /** The app is on the screen again: the user may have answered, or changed it in the phone's settings. */
    public static void back() {
        if (on.on() || prefs().contains(ASKED)) check(now());
    }

    static void check(int now) {
        final int asked = prefs().getInt(ASKED, 0);
        final boolean exempt = !AndroidPage.savesBattery(), waits = asked != 0 && now - asked < WAIT;
        if (asked != 0 && (exempt || !waits)) prefs().edit().remove(ASKED).apply();
        if (exempt && waits) finish(true);
        else if (!exempt && on.on()) finish(false);
    }

    private static void finish(boolean value) {
        on.set(value);
        AndroidUtilities.runOnUIThread(() -> {
            final BaseFragment page = LaunchActivity.getSafeLastFragment();
            if (page != null) BulletinFactory.of(page).createSimpleBulletin(value ? R.raw.contact_check : R.raw.info, getString(value ? R.string.NekoAlwaysOnlineIsOn : R.string.NekoAlwaysOnlineLost)).show();
        }, 500);
    }

    // endregion
}
