package org.nekograph.feature.account;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.AnimatedLinearLayout;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;

/** Says above the chats and in a chat that the account is turned off; a tap turns it on. */
@SuppressLint("ViewConstructor")
public final class OffStrip extends TextView {

    private final AnimatedLinearLayout panel;
    private final int account;

    private OffStrip(BaseFragment page, AnimatedLinearLayout panel) {
        super(page.getContext());
        this.panel = panel;
        account = page.getCurrentAccount();
        final Theme.ResourcesProvider colors = page.getResourceProvider();
        setGravity(Gravity.CENTER);
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        setTypeface(AndroidUtilities.bold());
        ThemeBind.textColor(this, Theme.key_featuredStickers_addButton, colors);
        final SpannableStringBuilder text = new SpannableStringBuilder("* ").append(getString(R.string.NekoAcOffNow));
        text.setSpan(new ColoredImageSpan(R.drawable.neko_start), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        setText(text);
        setContentDescription(getString(R.string.NekoAcOffNow) + " " + getString(R.string.NekoAcTurnOn));
        ThemeBind.selectorBackground(this, Theme.createInsetRoundRectDrawable(Theme.multAlpha(page.getThemedColor(Theme.key_featuredStickers_addButton), .10f), dp(15), dp(3)), null, ThemeBind.multAlpha(Theme.key_featuredStickers_addButton, .10f), colors);
        ScaleStateListAnimator.apply(this, 0.04f, 1.5f);
        setOnClickListener(v -> Accounts.turnOn(account));
        NotificationCenter.getInstance(account).listen(this, NotificationCenter.didUpdateConnectionState, args -> update(true));
    }

    /** First of the strips above the list. */
    public static void add(BaseFragment page, AnimatedLinearLayout panel) {
        final OffStrip strip = new OffStrip(page, panel);
        panel.addView(strip, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 36));
        strip.update(false);
    }

    private void update(boolean animated) {
        panel.setViewVisible(this, Accounts.isOff(account), animated);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        update(false);
    }
}
