package org.nekograph.core;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/** A notification channel of ours. Sound, vibration and light belong to the channel, so Android's own page sets them. */
public final class OwnChannel {

    private OwnChannel() {
    }

    public static void create(String id, String name, boolean loud) {
        if (Build.VERSION.SDK_INT < 26) return;
        final NotificationChannel channel = new NotificationChannel(id, name, loud ? NotificationManager.IMPORTANCE_HIGH : NotificationManager.IMPORTANCE_LOW);
        channel.enableLights(loud);
        channel.enableVibration(loud);
        ApplicationLoader.applicationContext.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    /** Before Android 8 the app decides how its notifications vibrate. The names stand in Telegram's order. */
    public static Setting vibrate(String key, BooleanSupplier when) {
        return Setting.pick(key, R.string.Vibrate, 1, R.string.VibrationDisabled, R.string.VibrationDefault, R.string.Short, R.string.Long, R.string.OnlyIfSilent)
                .when(() -> Build.VERSION.SDK_INT < 26 && when.getAsBoolean());
    }

    /** Telegram's number for the choice: 0 as the phone does it, 1 short, 2 not at all, 3 long. */
    public static int vibration(Setting choice) {
        switch (choice.get()) {
            case 0: return 2;
            case 2: return 1;
            case 3: return 3;
            case 4: return ApplicationLoader.applicationContext.getSystemService(AudioManager.class).getRingerMode() == AudioManager.RINGER_MODE_NORMAL ? 2 : 0;
            default: return 0;
        }
    }

    /** The chosen vibration instead of the phone's own; sound and light stay as the phone does them. */
    public static void applyVibration(NotificationCompat.Builder b, Setting choice) {
        final int kind = vibration(choice);
        if (kind == 0) return;
        b.setDefaults(NotificationCompat.DEFAULT_ALL & ~NotificationCompat.DEFAULT_VIBRATE).setVibrate(kind == 1 ? new long[]{0, 100, 0, 100} : kind == 2 ? new long[]{0, 0} : new long[]{0, 1000});
    }

    /** All channels of the app with such an id go, those of Telegram too. */
    public static void delete(Predicate<String> unwanted) {
        if (Build.VERSION.SDK_INT < 26) return;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                final NotificationManager manager = ApplicationLoader.applicationContext.getSystemService(NotificationManager.class);
                for (NotificationChannel channel : manager.getNotificationChannels()) {
                    if (unwanted.test(channel.getId())) manager.deleteNotificationChannel(channel.getId());
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    /** The channel must exist. */
    public static void openSettings(BaseFragment page, String id) {
        final Context context = page.getParentActivity();
        if (Build.VERSION.SDK_INT < 26) AndroidPage.open(context, Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        else context.startActivity(settings(context, id));
    }

    /** Android's page of the channel, from Android 8 on. */
    public static Intent settings(Context context, String id) {
        return new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID, id);
    }
}
