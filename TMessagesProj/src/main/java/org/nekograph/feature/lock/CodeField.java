package org.nekograph.feature.lock;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import org.nekograph.design.Press;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.FingerprintController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

/** Asks for the code of the hidden section in the title bar, over the chat list. {@link Cover} does it on the whole screen. */
final class CodeField extends FrameLayout {

    private static final int PIN_LENGTH = 4;
    private static CodeField shown;

    private final Vault vault;
    private final Runnable accepted, tooMany;
    private final EditTextBoldCursor field;
    private int shift = -6;

    /** A pattern has to be drawn, and after too many wrong codes the whole screen counts the seconds. */
    static boolean fits(BaseFragment list) {
        final ActionBar bar = list.getActionBar();
        return !LockSettings.fullPage.on() && !PatternPad.isPattern(Vault.HIDDEN.type()) && SharedConfig.passcodeRetryInMs <= 0
                && bar != null && bar.getTranslationY() == 0 && !bar.isActionModeShowed();
    }

    static void show(BaseFragment list, Vault vault, Runnable accepted, Runnable tooMany) {
        hide();
        shown = new CodeField(list, vault, accepted, tooMany);
    }

    static boolean isUp() {
        return shown != null;
    }

    static void hide() {
        if (shown != null) shown.close();
    }

    private CodeField(BaseFragment list, Vault vault, Runnable accepted, Runnable tooMany) {
        super(list.getContext());
        this.vault = vault;
        this.accepted = accepted;
        this.tooMany = tooMany;
        final boolean pin = vault.type() == SharedConfig.PASSCODE_TYPE_PIN;
        final Theme.ResourcesProvider colors = list.getResourceProvider();
        ThemeBind.backgroundColor(this, Theme.key_windowBackgroundWhite, colors);
        setClickable(true);

        final ImageView back = new ImageView(getContext());
        back.setScaleType(ImageView.ScaleType.CENTER);
        back.setImageResource(R.drawable.ic_ab_back);
        ThemeBind.colorFilter(back, Theme.key_windowBackgroundWhiteBlackText, colors, PorterDuff.Mode.SRC_IN);
        Press.icon(back, colors);
        back.setContentDescription(getString(R.string.AccDescrGoBack));
        back.setOnClickListener(v -> close());
        addView(back, LayoutHelper.createFrame(54, LayoutHelper.MATCH_PARENT, Gravity.LEFT));

        field = new EditTextBoldCursor(getContext());
        field.setInputType(pin ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setTypeface(Typeface.DEFAULT);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        ThemeBind.textColor(field, Theme.key_windowBackgroundWhiteBlackText, colors);
        ThemeBind.hintTextColor(field, Theme.key_windowBackgroundWhiteHintText, colors);
        ThemeBind.cursorColor(field, Theme.key_windowBackgroundWhiteBlueText4, colors);
        field.setCursorWidth(1.5f);
        field.setCursorSize(dp(20));
        field.setHint(getString(R.string.EnterYourPasscode));
        field.setSingleLine(true);
        field.setBackground(null);
        field.setPadding(0, 0, 0, 0);
        field.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        field.setOnEditorActionListener((v, action, event) -> {
            check();
            return true;
        });
        if (pin) field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == PIN_LENGTH) check();
            }
        });
        addView(field, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.LEFT, 72, 0, 16, 0));

        list.getActionBar().addView(this, new FrameLayout.LayoutParams(LayoutHelper.MATCH_PARENT, ActionBar.getCurrentActionBarHeight(), Gravity.BOTTOM));
        setAlpha(0f);
        animate().alpha(1f).setDuration(150).start();
        field.requestFocus();
        AndroidUtilities.showKeyboard(field);
        fingerprint();
    }

    private void check() {
        final String code = field.getText().toString();
        if (code.isEmpty() || getParent() == null) return;
        if (Cover.accepts(vault, code)) {
            done();
            return;
        }
        vault.failed();
        BotWebViewVibrationEffect.NOTIFICATION_ERROR.vibrate();
        AndroidUtilities.shakeViewSpring(field, shift = -shift);
        field.setText("");
        if (SharedConfig.passcodeRetryInMs <= 0) return;
        close();
        tooMany.run();
    }

    private void done() {
        if (getParent() == null) return;
        vault.passed();
        close();
        accepted.run();
    }

    private void close() {
        shown = null;
        AndroidUtilities.hideKeyboard(field);
        AndroidUtilities.removeFromParent(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (shown == this) close();
    }

    private void fingerprint() {
        if (!LockSettings.hiddenFinger.on() || LaunchActivity.instance == null) return;
        try {
            final int strong = BiometricManager.Authenticators.BIOMETRIC_STRONG;
            if (BiometricManager.from(getContext()).canAuthenticate(strong) != BiometricManager.BIOMETRIC_SUCCESS || !FingerprintController.isKeyReady() || FingerprintController.checkDeviceFingerprintsChanged()) return;
            new BiometricPrompt(LaunchActivity.instance, ContextCompat.getMainExecutor(getContext()), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    done();
                }
            }).authenticate(new BiometricPrompt.PromptInfo.Builder().setTitle(getString(vault.asks)).setNegativeButtonText(getString(R.string.UsePIN)).setAllowedAuthenticators(strong).build());
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
