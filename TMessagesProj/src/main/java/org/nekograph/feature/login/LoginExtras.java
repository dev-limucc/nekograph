package org.nekograph.feature.login;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

/** Extra ways to log in, shown under the phone number field, and where the code comes, under the field of the code. */
public final class LoginExtras {

    /** Telegram, from the shop, from its site and for tests, and Telegram X. */
    private static final String[] OFFICIAL = {"org.telegram.messenger", "org.telegram.messenger.web", "org.telegram.messenger.beta", "org.thunderdog.challegram"};

    private LoginExtras() {
    }

    public static void attach(LinearLayout phoneView, int account, Utilities.Callback<TLGen_auth_Authorization_authorization> onAuthorized, Runnable onPasswordNeeded) {
        final Context context = phoneView.getContext();
        final TextView button = button(phoneView, R.string.NekoQrLogin, true);
        button.setOnClickListener(v -> {
            AndroidUtilities.hideKeyboard(phoneView.findFocus());
            new QrLoginSheet(context, account, new QrLoginSheet.Callback() {
                @Override
                public void onAuthorized(TLGen_auth_Authorization_authorization authorization) {
                    onAuthorized.run(authorization);
                }

                @Override
                public void onPasswordNeeded() {
                    onPasswordNeeded.run();
                }
            }).show();
        });
        button(phoneView, R.string.NekoBotLogin, false).setOnClickListener(v -> {
            AndroidUtilities.hideKeyboard(phoneView.findFocus());
            final BaseFragment page = LaunchActivity.getSafeLastFragment();
            if (page != null) BotLogin.ask(page, account, onAuthorized);
        });
    }

    /** An app that is not Telegram's own hardly ever gets an SMS. */
    public static void attachTip(LinearLayout codeView) {
        final Context context = codeView.getContext();
        final TextView tip = new TextView(context);
        tip.setText(getString(R.string.NekoLoginTip));
        tip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tip.setLineSpacing(dp(2), 1f);
        tip.setPadding(dp(14), dp(9), dp(14), dp(9));
        ThemeBind.textColor(tip, Theme.key_windowBackgroundWhiteGrayText6);
        ground(tip, 14, .08f);
        codeView.addView(tip, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 20, 0, 0));
        final Intent telegram = official(context);
        tip.setOnClickListener(v -> open(context, telegram != null ? telegram : new Intent(Intent.ACTION_VIEW, Uri.parse(BuildVars.PLAYSTORE_APP_URL))));
        if (telegram != null) button(codeView, R.string.NekoOpenTelegram, false).setOnClickListener(v -> open(context, telegram));
    }

    private static Intent official(Context context) {
        for (String app : OFFICIAL) {
            final Intent start = context.getPackageManager().getLaunchIntentForPackage(app);
            if (start != null) return start;
        }
        return null;
    }

    private static void open(Context context, Intent app) {
        try {
            context.startActivity(app);
        } catch (ActivityNotFoundException e) {
            FileLog.e(e);
        }
    }

    private static void ground(TextView view, int radius, float strength) {
        final int key = Theme.key_windowBackgroundWhiteBlueText4, accent = Theme.getColor(key);
        ThemeBind.selectorBackground(view, Theme.createSimpleSelectorRoundRectDrawable(dp(radius), Theme.multAlpha(accent, strength), Theme.multAlpha(accent, .24f)), ThemeBind.multAlpha(key, strength), ThemeBind.multAlpha(key, .24f));
    }

    private static TextView button(LinearLayout phoneView, int text, boolean filled) {
        final TextView button = new TextView(phoneView.getContext());
        button.setText(getString(text));
        button.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        button.setTypeface(AndroidUtilities.bold());
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(24), 0, dp(24), 0);
        ThemeBind.textColor(button, Theme.key_windowBackgroundWhiteBlueText4);
        ground(button, 24, filled ? .12f : 0);
        phoneView.addView(button, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 48, Gravity.CENTER_HORIZONTAL, 16, filled ? 12 : 0, 16, 0));
        return button;
    }
}
