package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.nekograph.core.Setting;
import org.nekograph.design.Choices;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Invitations that another app opens in this one: the user is asked first, or they are blocked. Links tapped inside this app never come here. */
public final class InviteGuard {

    enum Answer { OPEN, ASK, BLOCK }

    private static final int ALL = 1;
    private static final Set<String> HOSTS = new HashSet<>(Arrays.asList("t.me", "telegram.me", "telegram.dog"));
    /** An invitation, a shared folder, and a public chat, which is advertised in the same way. */
    private static final Set<String> KINDS = new HashSet<>(Arrays.asList("join", "addlist", "resolve"));

    public static final Setting on = Setting.toggle("invite_guard", R.string.NekoInvite, true).info(R.string.NekoInviteInfo).keywords("advertise ad blocker joinchat spam invitation реклама");
    public static final Setting notify = Setting.toggle("invite_notify", R.string.NekoInviteNotify, true).info(R.string.NekoInviteNotifyInfo).when(on::on);
    /** 0: the apps are asked about one by one, 1: all are blocked */
    public static final Setting type = Setting.pick("invite_type", R.string.NekoInviteType, 0, R.string.NekoInviteSelected, R.string.NekoFlagsAll).info(R.string.NekoInviteTypeInfo).when(on::on);
    public static final Setting blocked = Setting.text("invite_blocked", R.string.NekoInviteBlocked, "").when(() -> InviteApps.shows(InviteGuard.blocked)).view(page -> InviteApps.rows(page, InviteGuard.blocked));
    public static final Setting trusted = Setting.text("invite_trusted", R.string.NekoInviteTrusted, "").when(() -> InviteApps.shows(InviteGuard.trusted)).view(page -> InviteApps.rows(page, InviteGuard.trusted));

    /** Android names the sender only while an intent comes in, so it is kept for one that waits behind the code of the app. */
    private static Intent waiting, allowed;
    private static String waitingFrom, allowedFrom, openedHash;

    private InviteGuard() {
    }

    /** Before Telegram looks at an intent. One that is blocked, or asked about first, says nothing more to it. */
    public static void check(LaunchActivity activity, Intent intent, boolean fromOutside) {
        openedHash = null;
        if (!fromOutside || !on.on() || intent == null || !Intent.ACTION_VIEW.equals(intent.getAction()) || !isInvite(intent.getData())
                || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return;
        if (intent == allowed) {
            allow(intent, allowedFrom);
            return;
        }
        final String app = intent == waiting ? waitingFrom : sender(activity);
        waiting = null;
        switch (answer(app)) {
            case OPEN:
                allow(intent, app);
                break;
            case BLOCK:
                clear(intent, Intent.ACTION_MAIN);
                tellBlocked(app);
                // the user was in another app and stays there
                if (!activity.hasWindowFocus() && !AndroidUtilities.isInMultiwindow) AndroidUtilities.runOnUIThread(() -> activity.moveTaskToBack(true));
                break;
            case ASK:
                if (AndroidUtilities.needShowPasscode() || SharedConfig.isWaitingForPasscodeEnter) {
                    waiting = intent;
                    waitingFrom = app;
                    break;
                }
                final Intent link = new Intent(intent);
                clear(intent, null);
                AndroidUtilities.runOnUIThread(() -> ask(activity, link, app, 10));
        }
    }

    /** The sheet of an invitation says when another app opened it. */
    public static void note(LinearLayout sheet, String hash, Theme.ResourcesProvider colors) {
        if (openedHash == null || !openedHash.equals(hash)) return;
        final TextView text = new TextView(sheet.getContext());
        text.setText(formatString(R.string.NekoInviteBy, name(allowedFrom)));
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        text.setGravity(Gravity.CENTER);
        ThemeBind.textColor(text, Theme.key_dialogTextGray3, colors);
        sheet.addView(text, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 0, 24, 20));
    }

    /** app: null when Android does not know the sender. */
    static Answer answer(String app) {
        if (isOurs(app)) return Answer.OPEN;
        if (type.get() == ALL || app != null && InviteApps.has(blocked, app)) return Answer.BLOCK;
        return app != null && InviteApps.has(trusted, app) ? Answer.OPEN : Answer.ASK;
    }

    private static boolean isOurs(String app) {
        return ApplicationLoader.applicationContext.getPackageName().equals(app);
    }

    static boolean isInvite(Uri link) {
        if (link == null || link.getScheme() == null) return false;
        final String scheme = link.getScheme().toLowerCase(Locale.ROOT);
        if (scheme.equals("tg")) return KINDS.contains(tail(link).split("[?/]", 2)[0]);
        final String path = link.getPath();
        if (path == null || !scheme.startsWith("http") || link.getHost() == null || !HOSTS.contains(link.getHost().toLowerCase(Locale.ROOT))) return false;
        return path.startsWith("/addlist/") || hash(link) != null;
    }

    /** tg:join?invite=x and tg://join?invite=x are the same. */
    private static String tail(Uri link) {
        return link.getEncodedSchemeSpecificPart().replaceFirst("^/+", "");
    }

    /** The code of an invitation, null for every other link. */
    static String hash(Uri link) {
        if ("tg".equalsIgnoreCase(link.getScheme())) return tail(link).startsWith("join") ? Uri.parse("tg://" + tail(link)).getQueryParameter("invite") : null;
        final String path = link.getPath();
        if (path.startsWith("/joinchat/")) return path.substring(10);
        // a phone number is written in the same way
        return path.startsWith("/+") && !TextUtils.isDigitsOnly(path.substring(2)) ? path.substring(2) : null;
    }

    private static String sender(Activity activity) {
        try {
            // what an app writes into its own intent proves nothing; without it Android answers
            if (activity.getIntent() != null) {
                activity.getIntent().removeExtra(Intent.EXTRA_REFERRER);
                activity.getIntent().removeExtra(Intent.EXTRA_REFERRER_NAME);
            }
            final Uri referrer = activity.getReferrer();
            if (referrer != null && "android-app".equals(referrer.getScheme())) return referrer.getHost();
        } catch (RuntimeException e) {
            FileLog.e(e);
        }
        return activity.getCallingPackage();
    }

    private static String name(String app) {
        return app == null ? getString(R.string.NekoInviteUnknown) : InviteApps.name(app);
    }

    /** {@code action}: a plain start of the app changes nothing on the screen; without an action Telegram closes what lies over the pages, as for every link. */
    private static void clear(Intent intent, String action) {
        intent.setAction(action);
        intent.setData(null);
    }

    /** The same intent may come a second time, after the code of the app. */
    private static void allow(Intent intent, String app) {
        allowed = intent;
        allowedFrom = app;
        openedHash = isOurs(app) ? null : hash(intent.getData());
    }

    private static void tellBlocked(String app) {
        if (notify.on()) toast(formatString(R.string.NekoInviteStopped, app == null ? name(null) : name(app) + " (" + app + ")"));
    }

    private static void toast(CharSequence text) {
        Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_LONG).show();
    }

    /** A page that moves can show nothing yet, so there are some tries. */
    private static void ask(LaunchActivity activity, Intent link, String app, int tries) {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (activity.isFinishing() || tries == 0) return;
        final Runnable show = () -> {
            allow(link, app);
            activity.onNewIntent(link);
        };
        final Choices choices = new Choices().text(formatString(R.string.NekoInviteAsk, name(app), app == null ? "?" : app)).add(getString(R.string.Show), show);
        if (app != null) {
            choices.add(getString(R.string.NekoInviteShowAlways), () -> {
                keep(page, trusted, app);
                show.run();
            });
        }
        choices.add(getString(R.string.NekoInviteBlock), () -> tellBlocked(app)).red();
        if (app != null) {
            choices.add(getString(R.string.NekoInviteBlockAlways), () -> keep(page, blocked, app)).red();
        }
        if (page == null || !choices.show(page, name(app))) AndroidUtilities.runOnUIThread(() -> ask(activity, link, app, tries - 1), 300);
    }

    private static void keep(BaseFragment page, Setting list, String app) {
        InviteApps.add(list, app);
        toast(getString(R.string.NekoInviteKept));
        if (page instanceof NekoSettingsActivity) ((NekoSettingsActivity) page).applied(list);
    }
}
