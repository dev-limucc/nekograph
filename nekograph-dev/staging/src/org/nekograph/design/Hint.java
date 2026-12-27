package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatSpannable;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.nekograph.feature.lock.Gate;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.HintView2;

import java.util.function.BooleanSupplier;

/** Explains a function once, when it is met for the first time: in a bubble at its button or in a line at the bottom of the page. */
public enum Hint {

    MORE("more", R.string.NekoHintMore),
    LINKS("links", R.string.NekoHintLinks),
    RECENT("recent", R.string.NekoHintRecent),
    MEMBERS("members", R.string.NekoHintMembers),
    PICTURE("picture", R.string.NekoHintPicture),
    SHORT("short", R.string.NekoHintShort),
    FORWARD("forward", R.string.NekoHintForward),
    TIMELINE("timeline", R.string.NekoHintTimeline),
    SPECIAL("special", R.string.NekoHintSpecial),
    MUTUAL("mutual", R.string.NekoHintMutual),
    CONTACT("contact", R.string.NekoHintContact);

    /** Seconds after a login without hints. */
    private static final int SETTLING = 60;
    /** Milliseconds; a little more than the hint of Telegram over the tabs waits, so that one comes first. */
    private static final int WAIT = 1800, TIME = 8000;
    private static final int WIDTH = 270, HEIGHT = 150, LINES = 4;

    private static long busyUntil;

    private final String key;
    private final int text;
    private Boolean known;

    Hint(String key, int text) {
        this.key = "neko_hint_" + key;
        this.text = text;
    }

    private boolean isKnown() {
        if (known == null) known = MessagesController.getGlobalMainSettings().getBoolean(key, false);
        return known;
    }

    /** It was explained, or the function was used before that. */
    public void done() {
        if (isKnown()) return;
        known = true;
        MessagesController.getGlobalMainSettings().edit().putBoolean(key, true).apply();
    }

    private boolean isDue(int account) {
        final UserConfig user = UserConfig.getInstance(account);
        return !isKnown() && SystemClock.elapsedRealtime() >= busyUntil && user.isClientActivated() && System.currentTimeMillis() / 1000 - user.loginTime >= SETTLING;
    }

    /** What cannot be shown now comes the next time. */
    private void later(int account, BooleanSupplier show) {
        if (!isDue(account)) return;
        AndroidUtilities.runOnUIThread(() -> {
            if (!isDue(account) || SharedConfig.isWaitingForPasscodeEnter || Gate.asks() || Bulletin.getVisibleBulletin() != null || !show.getAsBoolean()) return;
            busyUntil = SystemClock.elapsedRealtime() + TIME;
            done();
        }, WAIT);
    }

    /** A bubble that points at a button of the page. */
    public void point(BaseFragment page, View button, boolean below) {
        later(page.getCurrentAccount(), () -> {
            if (!isFree(page) || !(page.getFragmentView() instanceof FrameLayout) || !button.isShown() || !button.getGlobalVisibleRect(new Rect())) return false;
            final FrameLayout parent = (FrameLayout) page.getFragmentView();
            final HintView2 bubble = new HintView2(parent.getContext(), below ? HintView2.DIRECTION_TOP : HintView2.DIRECTION_BOTTOM);
            bubble.setPadding(dp(8), 0, dp(8), 0);
            bubble.setMultilineText(true).setMaxWidth(WIDTH).setAnchorGap(dp(4)).setDuration(TIME).setText(getString(text));
            bubble.setContentDescription(getString(text));
            bubble.setOnHiddenListener(() -> AndroidUtilities.removeFromParent(bubble));
            parent.addView(bubble, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, HEIGHT, Gravity.TOP | Gravity.FILL_HORIZONTAL));
            bubble.showForView(button, true);
            return true;
        });
    }

    /** A line at the bottom of the page; settings: what its button opens, or null. */
    public void tell(BaseFragment page, Runnable settings, Object... args) {
        later(page.getCurrentAccount(), () -> isFree(page) && say(BulletinFactory.of(page), settings, args));
    }

    /** The same on the page that is opened now. */
    public void tellNext(BaseFragment page) {
        later(page.getCurrentAccount(), () -> {
            final BaseFragment next = LaunchActivity.getSafeLastFragment();
            return isFree(next) && say(BulletinFactory.of(next), null);
        });
    }

    /** A line above a sheet: there a tap closes the sheet, so it has no button. */
    public void tell(int account, FrameLayout above, Theme.ResourcesProvider colors, Object... args) {
        later(account, () -> above.isAttachedToWindow() && say(BulletinFactory.of(above, colors), null, args));
    }

    private boolean say(BulletinFactory at, Runnable settings, Object... args) {
        final CharSequence line = formatSpannable(text, args);
        final Bulletin bulletin = settings == null ? at.createSimpleBulletin(R.raw.chats_infotip, line, LINES, Bulletin.DURATION_PROLONG)
                : at.createSimpleBulletin(R.raw.chats_infotip, line, getString(R.string.Settings), Bulletin.DURATION_PROLONG, settings);
        bulletin.show();
        return true;
    }

    /** It is in front, nothing lies on it, and no bubble of Telegram is there. */
    private static boolean isFree(BaseFragment page) {
        final BaseFragment front = LaunchActivity.getSafeLastFragment();
        return page != null && page.getParentActivity() != null && !page.isPaused() && !page.isInPreviewMode() && page.getVisibleDialog() == null
                && page.getFragmentView() != null && page.getFragmentView().isShown() && !hasBubble(page) && (front == null || !hasBubble(front));
    }

    private static boolean hasBubble(BaseFragment page) {
        if (!(page.getFragmentView() instanceof ViewGroup)) return false;
        final ViewGroup view = (ViewGroup) page.getFragmentView();
        for (int i = 0; i < view.getChildCount(); i++) {
            if (view.getChildAt(i) instanceof HintView2 && ((HintView2) view.getChildAt(i)).isShowing()) return true;
        }
        return false;
    }
}
