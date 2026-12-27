package org.nekograph.feature.general;

import android.provider.Settings;

import org.nekograph.core.AndroidPage;
import org.nekograph.core.Setting;
import org.nekograph.design.IconStrip;
import org.nekograph.feature.notify.Notices;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;

/** Small switches for the whole app. */
public final class General {

    public static final Setting boostUpload = Setting.toggle("boost_upload", R.string.NekoBoostUpload, false).keywords("speed faster send");
    public static final Setting seconds = Setting.toggle("time_seconds", R.string.NekoSeconds, false).info(R.string.NekoSecondsInfo).keywords("clock time")
            .onChange(() -> NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface));
    public static final Setting passcodeWallpaper = Setting.toggle("passcode_wallpaper", R.string.NekoPasscodeWallpaper, true).keywords("lock background");
    public static final Setting noCalls = Setting.toggle("no_calls", R.string.NekoNoCalls, false).info(R.string.NekoNoCallsInfo).keywords("phone voice video")
            .onChange(() -> NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.callTabsVisibleToggled));
    public static final Setting tablet = Setting.toggle("tablet_mode", R.string.NekoTablet, true).restart().when(() -> ApplicationLoader.applicationContext.getResources().getBoolean(R.bool.isTablet)).info(R.string.NekoTabletInfo).keywords("two columns fold");
    public static final Setting statusDot = Setting.toggle("status_dot", R.string.NekoStatusDot, true).info(R.string.NekoStatusDotInfo).keywords("online indicator last seen");

    public static final Setting links = Setting.action("own_links", R.string.NekoOwnLinks, f -> AndroidPage.open(f.getParentActivity(), Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS))
            .info(R.string.NekoOwnLinksInfo).when(() -> !AndroidPage.getsLinks()).keywords("t.me telegram.me browser open default supported");

    /** The number stays with its picture: new ones go to the end. */
    private static final int[] NOTIFY = {R.drawable.neko_notify_logo, R.drawable.neko_notify_line, R.drawable.neko_notify_round, R.drawable.neko_notify_head, R.drawable.neko_notify_paw};
    public static final Setting notify = Setting.pick("notify_icon", R.string.NekoNotifyIcon, 0, R.string.NekoName, R.string.NekoNotifyLine, R.string.NekoNotifyRound, R.string.NekoNotifyHead, R.string.NekoNotifyPaw)
            .pictures(NOTIFY).view(page -> new IconStrip(page.getContext(), page, General.notify)).keywords("status bar small icon").onChange(Notices::rebuild);

    private static final int RIGHT_TO_LEFT = 2, AS_THE_LANGUAGE = 1;
    public static final Setting layout = Setting.pick("screen_layout", R.string.NekoScreenLayout, AS_THE_LANGUAGE, R.string.NekoLeftToRight, R.string.Default, R.string.NekoRightToLeft)
            .view(page -> new LayoutWheel((NekoSettingsActivity) page)).restart().keywords("rtl ltr direction arabic");

    private General() {
    }

    private static boolean languageFromRight;

    public static boolean isRightToLeft(boolean language) {
        languageFromRight = language;
        return isRightToLeft();
    }

    /** As it is after the next start. */
    static boolean isRightToLeft() {
        return layout.get() == AS_THE_LANGUAGE ? languageFromRight : layout.get() == RIGHT_TO_LEFT;
    }

    public static int notifyIcon() {
        return NOTIFY[notify.get()];
    }
}
