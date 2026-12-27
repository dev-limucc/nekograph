package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.NumberPicker;

/** When the app's own passcode is asked again: Telegram's wheel with one step more, at once. */
public final class AutoLock {

    /** Seconds in the background; with 0 it never locks by itself. */
    private static final int[] STEPS = {0, 1, 60, 5 * 60, 60 * 60, 5 * 60 * 60};

    private AutoLock() {
    }

    /** @return true, for the hook in front of Telegram's own wheel */
    public static boolean pick(BaseFragment page, Runnable changed) {
        final NumberPicker wheel = new NumberPicker(page.getParentActivity());
        wheel.setMinValue(0);
        wheel.setMaxValue(STEPS.length - 1);
        for (int i = 0; i < STEPS.length; i++) if (STEPS[i] == SharedConfig.autoLockIn) wheel.setValue(i);
        wheel.setFormatter(i -> name(STEPS[i]));
        page.showDialog(new AlertDialog.Builder(page.getParentActivity())
                .setTitle(getString(R.string.AutoLock))
                .setView(wheel)
                .setNegativeButton(getString(R.string.Done), (dialog, which) -> {
                    SharedConfig.autoLockIn = STEPS[wheel.getValue()];
                    UserConfig.getInstance(page.getCurrentAccount()).saveConfig(false);
                    changed.run();
                })
                .create());
        return true;
    }

    private static String name(int seconds) {
        if (seconds == 0) return getString(R.string.AutoLockDisabled);
        if (seconds == 1) return getString(R.string.NekoLockInstant);
        return formatString(R.string.AutoLockInTime, seconds < 60 * 60 ? formatPluralString("Minutes", seconds / 60) : formatPluralString("Hours", seconds / 60 / 60));
    }
}
