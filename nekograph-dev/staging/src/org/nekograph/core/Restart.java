package org.nekograph.core;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Intent;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

/** Closes the app and opens it again, the way Telegram does it. */
public final class Restart {

    private Restart() {
    }

    public static void now(Activity activity) {
        final Intent intent = activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
        activity.finishAffinity();
        activity.startActivity(intent);
        System.exit(0);
    }

    /** Says that a change waits for it, with a button that does it. */
    public static void offer(BaseFragment page) {
        BulletinFactory.of(page).createSimpleBulletin(R.raw.info, getString(R.string.NekoRestartNeeded), getString(R.string.NekoRestart), () -> {
            if (page.getParentActivity() != null) now(page.getParentActivity());
        }).show();
    }
}
