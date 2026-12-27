package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Build;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import org.nekograph.Neko;
import org.telegram.ui.ActionBar.ActionBarLayout;

/** How pages open, close and follow the back swipe: Material shared-axis motion or, as in Telegram X, pages that slide over the whole width. */
public final class PageMotion {

    public static final int ANDROID = 0, TELEGRAM = 1, SLIDE = 2;

    private static final float OPEN_CLOSE_MS = 300f, EXIT_MS = 220f;
    private static final float TOP_TRAVEL_DP = 64f, UNDER_TRAVEL_DP = 24f, EXIT_TRAVEL_DP = 48f, UNDER_SLIDE_DP = 100f;
    /** The official predictive-back drawing reaches its smallest page at this offset. */
    private static final float BACK_OFFSET_DP = 56f;
    /** With this power half of the offset, the point of no return, is reached at a quarter of the screen width. */
    private static final double BACK_POWER = 2.41;
    private static final Interpolator EMPHASIZED = new PathInterpolator(0.05f, 0.7f, 0.1f, 1f), SLIDING = new DecelerateInterpolator(1.5f);

    private PageMotion() {
    }

    public static boolean isAndroid() {
        return Neko.pageMotion.get() == ANDROID;
    }

    public static boolean isSlide() {
        return Neko.pageMotion.get() == SLIDE;
    }

    /** The shrinking page is drawn by official code from Android 12 on. */
    public static boolean isAndroidBack() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isAndroid();
    }

    public static float duration(float official) {
        return isAndroid() || isSlide() ? OPEN_CLOSE_MS : official;
    }

    /** One frame of opening or closing a page. While closing, the leaving page is in {@code back}, on top. */
    public static boolean step(View front, View back, boolean open, float progress) {
        if (isSlide()) return slide(open ? front : back, open ? back : front, open ? 1f - SLIDING.getInterpolation(progress) : SLIDING.getInterpolation(progress));
        if (!isAndroid()) return false;
        final float eased = EMPHASIZED.getInterpolation(progress);
        final float side = front.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? -1 : 1;
        if (open) {
            front.setAlpha(Math.min(1f, progress / 0.28f));
            front.setTranslationX(side * dpf2(TOP_TRAVEL_DP) * (1f - eased));
            back.setTranslationX(-side * dpf2(UNDER_TRAVEL_DP) * eased);
        } else {
            back.setAlpha(1f - Math.min(1f, progress / 0.4f));
            back.setTranslationX(side * dpf2(TOP_TRAVEL_DP) * eased);
            front.setTranslationX(-side * dpf2(UNDER_TRAVEL_DP) * (1f - eased));
        }
        return true;
    }

    /** @param way 0: the upper page covers the screen, 1: it has left */
    private static boolean slide(View upper, View lower, float way) {
        final ActionBarLayout layout = (ActionBarLayout) upper.getParent();
        // this one also draws the shade over the lower page
        layout.setInnerTranslationX(way * layout.getWidth());
        upper.setAlpha(1f);
        upper.setTranslationX(way * layout.getWidth());
        lower.setTranslationX(-dpf2(UNDER_SLIDE_DP) * (1f - way));
        return true;
    }

    /** The lower page goes along while the finger or the end of its swipe moves the upper one. */
    public static void under(View lower, float way) {
        if (isSlide()) lower.setTranslationX(way <= 0 ? 0 : -dpf2(UNDER_SLIDE_DP) * (1f - way));
    }

    /** A profile that opens from its picture has a motion of its own; only the list below the picture slides. */
    public static void slideList(View list, float progress) {
        if (!isSlide()) return;
        list.setAlpha(progress == 0 ? 0f : 1f);
        list.setTranslationX(list.getMeasuredWidth() * (1f - progress));
    }

    public static void reset(View front, View back) {
        if (isSlide()) ((ActionBarLayout) front.getParent()).setInnerTranslationX(0);
        else if (!isAndroid()) return;
        front.setTranslationX(0);
        back.setTranslationX(0);
    }

    /** Page offset for a finger that moved {@code fraction} of the screen width. */
    public static float backOffset(float fraction, float official) {
        if (!isAndroidBack()) return official;
        final float f = Math.max(0f, Math.min(1f, fraction));
        return dpf2(BACK_OFFSET_DP) * (float) (1 - Math.pow(1 - f, BACK_POWER));
    }

    /** The finger was lifted and the page goes away: it fades out where it is, with a little more travel. */
    public static boolean exit(AnimatorSet set, View page, Object layout) {
        if (!isAndroidBack()) return false;
        final float target = page.getTranslationX() + dpf2(EXIT_TRAVEL_DP);
        set.playTogether(
                ObjectAnimator.ofFloat(page, View.TRANSLATION_X, target),
                ObjectAnimator.ofFloat(layout, "innerTranslationX", target),
                ObjectAnimator.ofFloat(page, View.ALPHA, 0f));
        set.setDuration((long) EXIT_MS);
        set.setInterpolator(EMPHASIZED);
        return true;
    }
}
