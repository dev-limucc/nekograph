package org.nekograph.feature.lock;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.PasscodeActivity;

/** Telegram's page for a new passcode, for the code of a {@link Vault}. */
final class SetupPage extends PasscodeActivity {

    final Vault vault;

    SetupPage(Vault vault) {
        super(TYPE_SETUP_CODE);
        this.vault = vault;
    }

    @Override
    protected boolean hasCode() {
        return vault.isSet();
    }

    @Override
    protected int codeInfo(boolean pin) {
        return pin ? vault.newPin : vault.newPassword;
    }

    @Override
    protected int forgetInfo() {
        return R.string.NekoLockForget;
    }

    @Override
    protected PatternLook patternLook() {
        return PatternLook.of(vault);
    }

    @Override
    protected boolean storeCode(String code, int type) {
        final boolean first = !vault.isSet();
        vault.set(code, type);
        AndroidUtilities.hideKeyboard(fragmentView);
        if (first) LockSettings.changed(vault);
        finishFragment();
        return true;
    }
}
