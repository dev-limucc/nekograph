package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.text.TextUtils;
import android.view.View;

import org.nekograph.design.glass.Glass;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.utils.glass.fade.GlassFadeBlurredDrawable;
import org.telegram.utils.glass.fade.GlassFadeRangeParams;

/** The list fades out under a title bar. A bar with a second line has a short and dense edge, else the rows run through that line. */
public final class TitleEdge {

    private TitleEdge() {
    }

    public static void fit(View bar) {
        if (!Glass.on() || !(bar.getBackground() instanceof GlassFadeBlurredDrawable)) return;
        final SimpleTextView line = bar instanceof SimpleActionBar ? ((SimpleActionBar) bar).getSubtitleTextView() : bar instanceof ActionBar ? ((ActionBar) bar).getSubtitleTextView() : null;
        final boolean two = line != null && line.getVisibility() == View.VISIBLE && !TextUtils.isEmpty(line.getText());
        final GlassFadeBlurredDrawable edge = (GlassFadeBlurredDrawable) bar.getBackground();
        // for one line these are Telegram's values
        edge.setMaskRange(from(two ? 12 : 32));
        edge.setOverlayRange(from(two ? 12 : 56));
        edge.setOverlayOnlyRange(from(two ? 12 : 48));
        edge.setOverlayAlpha(two ? 235 : 160);
        edge.setOverlayOnlyAlpha(two ? 245 : 210);
    }

    private static GlassFadeRangeParams from(int height) {
        return new GlassFadeRangeParams(dp(height), GlassFadeRangeParams.Gravity.START, 0, 0);
    }
}
