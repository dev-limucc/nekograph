package org.nekograph.feature.voice;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.R;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.messenger.voip.VoIPServiceState;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;

/** The voice changer on the screen of a private call, in the corner; the official buttons there stand below it. */
public final class CallVoiceButton extends ImageView implements ViewTreeObserver.OnPreDrawListener {

    private static final int SIZE = 56;

    private final View like;
    private final View[] below;

    /** like: a part of the screen that is hidden and shown together with all buttons. */
    public CallVoiceButton(FrameLayout screen, View like, View... below) {
        super(screen.getContext());
        this.like = like;
        this.below = below;
        setImageResource(R.drawable.neko_voice);
        setBackground(Theme.createSelectorDrawable(ColorUtils.setAlphaComponent(Color.WHITE, 76)));
        setPadding(dp(16), dp(16), dp(16), dp(16));
        setContentDescription(getString(R.string.NekoVoice));
        setOnClickListener(v -> CallVoice.open(v.getContext()));
        ScaleStateListAnimator.apply(this);
        screen.addView(this, LayoutHelper.createFrame(SIZE, SIZE, Gravity.TOP | Gravity.RIGHT));
        place(0);
    }

    public void place(int top) {
        ((FrameLayout.LayoutParams) getLayoutParams()).topMargin = top;
        for (int i = 0; i < below.length; i++) ((FrameLayout.LayoutParams) below[i].getLayoutParams()).topMargin = top + dp(SIZE) * (i + 1);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        final VoIPServiceState call = VoIPService.getSharedState();
        final float alpha = call == null || call.getCallState() == VoIPService.STATE_ENDED ? 0 : like.getAlpha();
        setAlpha(alpha);
        setVisibility(alpha > 0 ? VISIBLE : INVISIBLE);
        return true;
    }
}
