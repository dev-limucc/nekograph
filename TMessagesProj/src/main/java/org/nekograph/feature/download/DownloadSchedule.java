package org.nekograph.feature.download;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;

import java.util.Calendar;
import java.util.Map;

/** Starts and stops queues at their times. Alarms are lost on a reboot, so they are set again whenever the process starts. */
public final class DownloadSchedule extends BroadcastReceiver {

    private static final String START = "org.nekograph.downloads.START", STOP = "org.nekograph.downloads.STOP";
    /** When it should ring, in milliseconds: it may come later. */
    private static final String TIME = "time";

    @Override
    public void onReceive(Context context, Intent intent) {
        final int queueId = intent.getIntExtra("queue", 0);
        // without a queue: the clock or the zone was changed, and the alarms still stand at the old hour
        if (queueId == 0 && !isUsed()) return;
        final Map<String, ?> before = Downloads.prefs().getAll();
        // the alarm can be what has started the process: no account is loaded then
        ApplicationLoader.postInitApplication();
        Downloads.processStarted();
        final boolean start = START.equals(intent.getAction());
        final long time = intent.getLongExtra(TIME, System.currentTimeMillis());
        final PendingResult result = goAsync();
        int accounts = 0;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) accounts++;
        }
        if (accounts == 0) {
            result.finish();
            return;
        }
        final int[] left = {accounts};
        final Runnable done = () -> {
            if (--left[0] > 0) return;
            for (DownloadQueue q : Downloads.queues()) if (queueId == 0 || q.id == queueId) arm(q);
            result.finish();
        };
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated()) continue;
            final Downloads downloads = Downloads.get(a);
            downloads.whenLoaded(() -> {
                for (DownloadQueue q : Downloads.queues()) {
                    final int now = queueId == 0 ? jumped(q, before) : q.id == queueId && q.scheduled && isTicked(q, start, time) ? start ? 1 : -1 : 0;
                    if (now < 0) downloads.stopRun(q.id);
                    if (now <= 0) continue;
                    left[0]++;
                    downloads.start(q.id, done);
                }
                done.run();
            });
        }
    }

    /** The end of a span over midnight belongs to the day on which it began. */
    static boolean isTicked(DownloadQueue q, boolean start, long time) {
        final Calendar day = Calendar.getInstance();
        day.setTimeInMillis(time);
        if (!start && q.stopMinute <= q.startMinute) day.add(Calendar.DAY_OF_YEAR, -1);
        // Calendar: Sunday = 1 ... Saturday = 7; ours: Monday = bit 0
        return (q.days & 1 << (day.get(Calendar.DAY_OF_WEEK) + 5) % 7) != 0;
    }

    /**
     * An alarm does not ring while the phone is off.
     * @param before the times that were set in the process before
     * @return above 0 when the queue has missed its start since then, below 0 when it has missed its stop; of both the later one counts
     */
    static int missed(DownloadQueue q, Map<String, ?> before) {
        return Long.compare(last(q, START, before), last(q, STOP, before));
    }

    /**
     * Another zone or another time can jump over an alarm.
     * @param before the times that were set until now: the earlier one tells whether the queue was in its span
     * @return above 0 when the queue is in its span only now, below 0 when it is no longer, each on a day that is ticked
     */
    static int jumped(DownloadQueue q, Map<String, ?> before) {
        final Object start = before.get(START + q.id), stop = before.get(STOP + q.id);
        if (!q.scheduled || !(start instanceof Long) || !(stop instanceof Long)) return 0;
        final Calendar nextStart = next(q.startMinute), nextStop = next(q.stopMinute);
        final boolean inside = nextStop.before(nextStart);
        if (inside == ((Long) stop < (Long) start)) return 0;
        final Calendar last = inside ? nextStart : nextStop;
        last.add(Calendar.DAY_OF_YEAR, -1);
        return !isTicked(q, inside, last.getTimeInMillis()) ? 0 : inside ? 1 : -1;
    }

    /** When it should have rung last, 0 when it should not. */
    private static long last(DownloadQueue q, String action, Map<String, ?> before) {
        final Object first = before.get(action + q.id);
        long last = 0;
        if (!q.scheduled || !(first instanceof Long)) return last;
        final Calendar time = Calendar.getInstance();
        for (time.setTimeInMillis((Long) first); time.getTimeInMillis() <= System.currentTimeMillis(); time.add(Calendar.DAY_OF_YEAR, 1)) {
            if (isTicked(q, START.equals(action), time.getTimeInMillis())) last = time.getTimeInMillis();
        }
        return last;
    }

    /** False on Android 12+ until the user allows exact alarms; then queues may start some minutes late. */
    public static boolean isExact() {
        return Build.VERSION.SDK_INT < 31 || manager().canScheduleExactAlarms();
    }

    static boolean isUsed() {
        return Downloads.prefs().getBoolean("downloads_scheduled", false);
    }

    static void armAll() {
        for (DownloadQueue q : Downloads.queues()) arm(q);
    }

    static void arm(DownloadQueue q) {
        disarm(q);
        boolean used = false;
        for (DownloadQueue other : Downloads.queues()) used |= other.scheduled;
        Downloads.prefs().edit().putBoolean("downloads_scheduled", used).apply();
        if (!q.scheduled || q.days == 0) return;
        set(q, START, q.startMinute);
        set(q, STOP, q.stopMinute);
    }

    static void disarm(DownloadQueue q) {
        manager().cancel(intent(q, START, 0));
        manager().cancel(intent(q, STOP, 0));
        Downloads.prefs().edit().remove(START + q.id).remove(STOP + q.id).apply();
    }

    private static Calendar next(int minute) {
        final Calendar time = Calendar.getInstance();
        time.set(Calendar.HOUR_OF_DAY, minute / 60);
        time.set(Calendar.MINUTE, minute % 60);
        time.set(Calendar.SECOND, 0);
        time.set(Calendar.MILLISECOND, 0);
        if (time.getTimeInMillis() <= System.currentTimeMillis()) time.add(Calendar.DAY_OF_YEAR, 1);
        return time;
    }

    private static void set(DownloadQueue q, String action, int minute) {
        final long at = next(minute).getTimeInMillis();
        Downloads.prefs().edit().putLong(action + q.id, at).apply();
        try {
            if (isExact()) manager().setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(q, action, at));
            else manager().setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(q, action, at));
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static PendingIntent intent(DownloadQueue q, String action, long time) {
        final Context context = ApplicationLoader.applicationContext;
        return PendingIntent.getBroadcast(context, q.id, new Intent(context, DownloadSchedule.class).setAction(action).putExtra("queue", q.id).putExtra(TIME, time),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static AlarmManager manager() {
        return (AlarmManager) ApplicationLoader.applicationContext.getSystemService(Context.ALARM_SERVICE);
    }
}
