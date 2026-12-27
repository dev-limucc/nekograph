package org.nekograph.feature.lock;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FingerprintController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.PasscodeView;
import org.telegram.ui.Components.PasscodeViewDialog;
import org.telegram.ui.LaunchActivity;

/** Telegram's passcode screen over everything, asking for the code of a {@link Vault}. */
final class Cover extends PasscodeViewDialog {

    private final Runnable leave;

    private Cover(Context context, CodeView view, Runnable leave) {
        super(context, view);
        this.leave = leave;
    }

    static Cover show(Activity activity, Vault vault, Runnable accepted, Runnable leave) {
        final CodeView view = new CodeView(activity, vault);
        // what to do without the code is for the owner only: before a page of the settings
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page instanceof NekoSettingsActivity && Gate.isCovered(page)) view.addHelp();
        final Cover cover = new Cover(activity, view, leave);
        view.hidden = cover::close;
        view.setDelegate(v -> accepted.run());
        cover.show();
        view.onShow(true, false);
        view.onResume();
        return cover;
    }

    static boolean accepts(Vault vault, String code) {
        if (!vault.check(code)) return false;
        // with an app passcode this is done when the app is unlocked
        if (SharedConfig.passcodeHash.isEmpty() && FingerprintController.isKeyReady() && FingerprintController.checkDeviceFingerprintsChanged()) FingerprintController.deleteInvalidKey();
        return true;
    }

    boolean asksFor(Vault vault) {
        return ((CodeView) passcodeView).vault == vault;
    }

    void resume() {
        passcodeView.onResume();
    }

    void fade() {
        passcodeView.dismiss();
    }

    void drop() {
        passcodeView.onPause();
        close();
    }

    @Override
    public void onBackPressed() {
        // once more while it fades: it is answered already
        if (Gate.isUp(this) && passcodeView.onBackPressed()) leave.run();
    }

    @Override
    public void dismiss() {
        onBackPressed();
    }

    @Override
    public boolean dispatchKeyEvent(@NonNull KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_UP) onBackPressed();
        return true;
    }

    private static final class CodeView extends PasscodeView {

        private final int[] page = new int[2], place = new int[2];
        private final Vault vault;
        private Runnable hidden;

        CodeView(Context context, Vault vault) {
            super(context, getString(vault.asks), null);
            this.vault = vault;
        }

        void addHelp() {
            final TextView help = new TextView(getContext());
            help.setText(getString(R.string.ForgotPasscode));
            help.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            help.setTextColor(0xffffffff);
            help.setGravity(Gravity.CENTER);
            help.setPadding(dp(16), 0, dp(16), 0);
            help.setOnClickListener(v -> AlertsCreator.createForgotPasscodeDialog(getContext()).show());
            addView(help, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 32, Gravity.TOP | Gravity.LEFT));
            // the field moves with the keyboard, and goes while the user has to wait
            getViewTreeObserver().addOnPreDrawListener(() -> {
                place(help);
                return true;
            });
        }

        /** Under the word, or between the title and the digits; these have no room there when the phone lies on its side. */
        private void place(View help) {
            final boolean word = codeType() == SharedConfig.PASSCODE_TYPE_PASSWORD;
            final boolean aside = !AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
            final View by = word || aside ? passwordFrameLayout : numbersFrameLayout;
            by.getLocationInWindow(place);
            getLocationInWindow(page);
            help.setTranslationX(place[0] - page[0] + (by.getWidth() * by.getScaleX() - help.getWidth()) / 2);
            help.setTranslationY(place[1] - page[1] + (word ? by.getHeight() + dp(8) : aside ? by.getHeight() - dp(42) : dp(42) * by.getScaleY()));
            help.setVisibility(passwordFrameLayout.getVisibility());
        }

        @Override
        protected boolean isAppLock() {
            return false;
        }

        @Override
        protected int codeType() {
            // asked for the first time while the official constructor runs
            return vault == null ? SharedConfig.PASSCODE_TYPE_PIN : vault.type();
        }

        @Override
        protected boolean checkPasscode(String code) {
            return accepts(vault, code);
        }

        @Override
        protected void onWrongCode() {
            vault.failed();
        }

        @Override
        protected void onRightCode() {
            vault.passed();
        }

        @Override
        protected PatternLook patternLook() {
            return PatternLook.of(vault);
        }

        @Override
        protected boolean useFingerprint() {
            return (vault == Vault.LOCKS ? LockSettings.lockFinger : vault == Vault.HIDDEN ? LockSettings.hiddenFinger : HiddenAccounts.finger).on();
        }

        @Override
        protected void onHidden() {
            hidden.run();
        }
    }
}
