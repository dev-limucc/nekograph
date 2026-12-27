package org.nekograph.feature.notify;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;

import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import org.nekograph.core.AndroidPage;
import org.nekograph.core.OwnChannel;
import org.nekograph.core.Setting;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.general.General;
import org.nekograph.feature.ghost.AlwaysOnline;
import org.nekograph.feature.people.Watch;
import org.telegram.messenger.AppStartReceiver;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig.BackgroundActivityPrefs;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.AlertDialog;

/**
 * What goes on while the app is closed. Google's push does not reach this app, so Telegram's own service waits for messages under
 * a quiet notification. Before Android 11 it does so unseen when Android lets it; later ones freeze an app that is not in front.
 */
public final class KeepAlive {

    public static final Setting allow = Setting.action("keep_alive", R.string.NekoKeepAlive, page -> question(page.getParentActivity()))
            .info(R.string.NekoKeepAliveInfo).keywords("background battery push").when(KeepAlive::isLimited);

    private static final String CHANNEL = "neko_waiting";
    private static final int NOTICE = 7301;
    /** Milliseconds: to fetch what has come, between two looks at the connection, between two questions. */
    private static final long FETCH = 10_000, LOOK = 15 * 60_000, DAY = 24 * 60 * 60_000;

    private static PowerManager.WakeLock awake;
    /** The text, icon and color of the notification. */
    private static String shown;

    private KeepAlive() {
    }

    /** Before Telegram reads its two switches for this. Both are on until the owner changes them. */
    public static boolean first() {
        final SharedPreferences saved = saved();
        if (saved.contains("pushService")) return false;
        saved.edit().putBoolean("pushService", true).putBoolean("pushConnection", true).apply();
        return true;
    }

    /** The app has left the screen. Whoever logs out of the first account wipes the two switches. */
    public static void left() {
        if (first()) connect();
        ApplicationLoader.startPushService();
    }

    private static SharedPreferences saved() {
        return ApplicationLoader.applicationContext.getSharedPreferences("Notifications", Context.MODE_PRIVATE);
    }

    private static boolean runs() {
        return saved().getBoolean("pushService", true) || isNeeded();
    }

    /** Whether the network must not sleep; a message wakes it without this too. */
    public static boolean isNeeded() {
        return AlwaysOnline.holds() || Watch.special.on() || Watch.tracker.on();
    }

    public static boolean holds(int account) {
        return isNeeded() && !Accounts.isOff(account);
    }

    private static boolean isUsed(int account) {
        return UserConfig.getInstance(account).isClientActivated() && !Accounts.isOff(account);
    }

    /** The app has started; Telegram starts the service by itself. */
    public static void started() {
        ContextCompat.registerReceiver(ApplicationLoader.applicationContext, new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                ApplicationLoader.startPushService();
            }
        }, new IntentFilter("android.os.action.POWER_SAVE_WHITELIST_CHANGED"), ContextCompat.RECEIVER_NOT_EXPORTED);
        if (isNeeded()) connect();
    }

    /** One of the switches behind it has changed. */
    public static void changed() {
        ApplicationLoader.startPushService();
        connect();
    }

    /** ConnectionsManager asks {@link #holds} for each of these. */
    private static void connect() {
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            if (!UserConfig.getInstance(i).isClientActivated()) continue;
            final ConnectionsManager server = ConnectionsManager.getInstance(i);
            server.setPushConnectionEnabled(server.isPushConnectionEnabled());
            if (holds(i)) server.resumeNetworkMaybe();
            else if (server.getPauseTime() != 0) ConnectionsManager.native_pauseNetwork(i);
        }
        AlwaysOnline.stay();
    }

    // region Android

    private static boolean isLimited() {
        return AndroidPage.savesBattery() && runs();
    }

    private static void question(Activity activity) {
        AndroidPage.open(activity, Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
    }

    /** At the start, once a day and three times at most: Telegram counts its own question about the same here too. */
    public static void ask(Activity activity) {
        final long now = System.currentTimeMillis();
        if (!isLimited() || UserConfig.getActivatedAccountsCount() == 0 || BackgroundActivityPrefs.getDismissedCount() >= 3 || now - BackgroundActivityPrefs.getLastCheckedBackgroundActivity() < DAY) return;
        BackgroundActivityPrefs.setLastCheckedBackgroundActivity(now);
        new AlertDialog.Builder(activity).setTitle(getString(R.string.AllowBackgroundActivity)).setMessage(getString(R.string.NekoKeepAliveAsk))
                .setPositiveButton(getString(R.string.Continue), (d, w) -> question(activity))
                .setNegativeButton(getString(R.string.ContactsPermissionAlertNotNow), null)
                .setOnDismissListener(d -> BackgroundActivityPrefs.increaseDismissedCount()).show();
    }

    /** Telegram's service was told to run: at the start, when the app leaves the screen, when Android's answer changes. */
    public static void run(Service service) {
        final boolean used = UserConfig.getActivatedAccountsCount() > 0;
        if (used) plan();
        if (Build.VERSION.SDK_INT < 26) return;
        final boolean limited = AndroidPage.savesBattery();
        if (!used || !limited && Build.VERSION.SDK_INT < 30) {
            ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE);
            return;
        }
        final String text = getString(limited ? R.string.NekoKeepAliveNoticeInfo : R.string.NekoKeepAliveNoticeHide);
        final String look = text + General.notifyIcon() + Notices.color();
        // shown again it would come back after it was swiped away
        if (look.equals(shown) && isInFront(service)) return;
        try {
            service.startForeground(NOTICE, notice(service, text, limited ? AndroidPage.about(service, Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) : OwnChannel.settings(service, CHANNEL)));
            shown = look;
        } catch (Exception e) { // Android 12 allows it only near the screen, or when it does not save battery here
            FileLog.e(e);
        }
    }

    /** Android tells an app of its own services only. */
    private static boolean isInFront(Service service) {
        for (ActivityManager.RunningServiceInfo one : service.getSystemService(ActivityManager.class).getRunningServices(Integer.MAX_VALUE)) {
            if (one.service.getClassName().equals(service.getClass().getName())) return one.foreground;
        }
        return false;
    }

    private static Notification notice(Context context, String text, Intent page) {
        final String name = getString(R.string.NekoKeepAliveNotice);
        context.getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_LOW));
        final PendingIntent tap = PendingIntent.getActivity(context, 0, page, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(context, CHANNEL).setSmallIcon(General.notifyIcon()).setColor(Notices.color()).setContentTitle(name)
                .setContentText(text).setContentIntent(tap).setShowWhen(false).build();
    }

    // endregion

    // region the connection

    private static void plan() {
        final Context context = ApplicationLoader.applicationContext;
        final PendingIntent look = PendingIntent.getBroadcast(context, 0, new Intent(context, AppStartReceiver.class), PendingIntent.FLAG_IMMUTABLE);
        ((AlarmManager) context.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + LOOK, look);
    }

    /** Now and then, and after an update of the app: the service may be gone, or the connection while the phone slept. */
    public static void look() {
        first();
        if (!runs()) return;
        ApplicationLoader.postInitApplication();
        if (UserConfig.getActivatedAccountsCount() == 0) return;
        plan();
        woken();
        ApplicationLoader.startPushService();
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            if (isUsed(i)) ConnectionsManager.getInstance(i).resumeNetworkMaybe();
        }
        AlwaysOnline.stay();
    }

    /** The phone must not fall asleep again before the messages are here. */
    public static synchronized void woken() {
        if (!ApplicationLoader.mainInterfacePaused) return;
        if (awake == null) {
            awake = ((PowerManager) ApplicationLoader.applicationContext.getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nekograph:messages");
            awake.setReferenceCounted(false);
        }
        awake.acquire(FETCH);
    }

    // endregion
}
