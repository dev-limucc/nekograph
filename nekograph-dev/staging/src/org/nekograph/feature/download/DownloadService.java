package org.nekograph.feature.download;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.ServiceCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.LaunchActivity;

import java.util.HashSet;
import java.util.Set;

/** Keeps the app alive while files load; one quiet notification for every working queue. All on the UI thread. */
public final class DownloadService extends Service {

    /** plus the id of the queue */
    private static final int FIRST_ID = 1000;
    /** Milliseconds without news of any file: then there is no connection, and the phone may sleep. */
    private static final int PATIENCE = 10 * 60_000;

    private static DownloadService instance;
    private static boolean starting, posted;
    /** Android has had enough of this service until the app is on the screen again. */
    private static boolean refused;
    private static long lastPost;
    private static PowerManager.WakeLock awake;
    private final Set<Integer> shown = new HashSet<>();
    private static final Runnable post = DownloadService::post;

    /** Called on every change; starts, refreshes or ends the service. */
    static void update(int account) {
        if (!isNeeded()) {
            AndroidUtilities.cancelRunOnUIThread(post);
            posted = false;
            if (awake != null) awake.release();
            if (instance != null) instance.end();
            return;
        }
        stayAwake();
        if (instance == null) {
            if (starting || refused && ApplicationLoader.mainInterfacePaused) return;
            refused = false;
            try {
                final Context context = ApplicationLoader.applicationContext;
                final Intent intent = new Intent(context, DownloadService.class);
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent);
                else context.startService(intent);
                starting = true;
            } catch (Exception e) {
                // Android does not allow it from the background; the files load as long as the app lives
                FileLog.e(e);
            }
            return;
        }
        if (!posted) {
            posted = true;
            AndroidUtilities.runOnUIThread(post, Math.max(0, lastPost + 1000 - SystemClock.elapsedRealtime()));
        }
    }

    /** With a dark screen the phone falls asleep between two pieces of a file, service or not. */
    private static void stayAwake() {
        if (awake == null) {
            awake = ((PowerManager) ApplicationLoader.applicationContext.getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nekograph:files");
            awake.setReferenceCounted(false);
        }
        awake.acquire(PATIENCE);
    }

    private static boolean isNeeded() {
        if (FileWait.isAnyActive()) return true;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated() && Downloads.get(a).isAnythingActive()) return true;
        }
        return false;
    }

    private static void post() {
        posted = false;
        if (instance != null) instance.show();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        instance = this;
        starting = false;
        // always first: Android ends the app when a started foreground service shows nothing
        show();
        if (refused || !isNeeded()) end();
        return START_NOT_STICKY;
    }

    private void show() {
        lastPost = SystemClock.elapsedRealtime();
        final NotificationManagerCompat manager = NotificationManagerCompat.from(this);
        final Set<Integer> old = new HashSet<>(shown);
        shown.clear();
        boolean several = false;
        try {
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (!UserConfig.getInstance(a).isClientActivated()) continue;
                final Downloads downloads = Downloads.get(a);
                for (DownloadQueue q : Downloads.queues()) {
                    final QueueStatus status = QueueStatus.all(downloads, q.id);
                    if (!status.running || shown.contains(FIRST_ID + q.id)) continue;
                    several |= status.active > 1;
                    if (shown.isEmpty()) foreground(FIRST_ID + q.id, build(a, q, status));
                    else manager.notify(FIRST_ID + q.id, build(a, q, status));
                    shown.add(FIRST_ID + q.id);
                }
            }
            if (shown.isEmpty()) {
                foreground(FIRST_ID, build(UserConfig.selectedAccount, null, null));
                shown.add(FIRST_ID);
            }
        } catch (Exception e) {
            FileLog.e(e);
            if (shown.isEmpty()) showPlain();
        }
        old.removeAll(shown);
        for (int id : old) manager.cancel(id);
        if (several && !posted) {
            posted = true;
            AndroidUtilities.runOnUIThread(post, QueueStatus.ROTATION);
        }
    }

    private void showPlain() {
        try {
            foreground(FIRST_ID, plain().build());
        } catch (Exception e) {
            FileLog.e(e);
            refused = true;
        }
    }

    private void foreground(int id, Notification notification) {
        ServiceCompat.startForeground(this, id, notification, Build.VERSION.SDK_INT >= 29 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC : 0);
    }

    private NotificationCompat.Builder plain() {
        NotificationsController.checkOtherNotificationsChannel();
        return new NotificationCompat.Builder(this, NotificationsController.OTHER_NOTIFICATIONS_CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS);
    }

    private Notification build(int account, DownloadQueue q, QueueStatus status) {
        final int id = q == null ? DownloadQueue.MAIN : q.id;
        // getString alone would be the one of Android, which has no texts in the phone build
        final String name = LocaleController.getString(R.string.NekoDm);
        return plain()
                .setSubText(q == null ? name : name + " - " + q.title())
                .setContentText(status == null ? LocaleController.getString(R.string.Loading) : status.notification())
                .setProgress(100, status == null ? 0 : status.percent, status == null || status.isLoading())
                .setContentIntent(PendingIntent.getActivity(this, FIRST_ID + id, new Intent(Intent.ACTION_VIEW, Uri.parse("tg://settings/neko/downloads/" + id), this, LaunchActivity.class).putExtra("currentAccount", account), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE))
                .build();
    }

    private void end() {
        if (instance == this) instance = null;
        for (int id : shown) NotificationManagerCompat.from(this).cancel(id);
        shown.clear();
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    /** Android 15 ends this kind of service after six hours. */
    @Override
    public void onTimeout(int startId, int type) {
        refused = true;
        end();
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
