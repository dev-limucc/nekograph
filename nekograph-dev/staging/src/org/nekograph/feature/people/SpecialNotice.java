package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.service.notification.StatusBarNotification;
import android.view.View;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import org.nekograph.core.OwnChannel;
import org.nekograph.core.Setting;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.general.General;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.io.File;

/** "Ann is online". One notification for each person and kind; a new one takes the place of the old. */
public final class SpecialNotice {

    public static final Setting vibrate = OwnChannel.vibrate("special_vibrate", () -> true);
    public static final Setting sound = Setting.open("special_sound", R.string.NekoSpSound, SpecialNotice::openSettings).info(R.string.NekoSpSoundInfo);

    private static final String CHANNEL = "neko_special_contacts";

    private SpecialNotice() {
    }

    static void show(int account, TLRPC.User user, int type, String now) {
        if (Accounts.isQuiet(account) || Locks.isHidden(account, user.id)) return;
        AndroidUtilities.runOnUIThread(() -> {
            final boolean silent = isRecording();
            Utilities.globalQueue.postRunnable(() -> post(account, user, type, now, silent));
        });
    }

    /** A sound would be heard in the voice or video message that is being recorded. */
    private static boolean isRecording() {
        final BaseFragment page = LaunchActivity.getLastFragment();
        final View camera = page instanceof ChatActivity ? ((ChatActivity) page).instantCameraView : null;
        return MediaController.getInstance().isRecordingAudio() || camera != null && camera.getVisibility() == View.VISIBLE;
    }

    private static void post(int account, TLRPC.User user, int type, String now, boolean silent) {
        final Context context = ApplicationLoader.applicationContext;
        final Intent open = new Intent(context, LaunchActivity.class).setAction("com.tmessages.openchat" + tag(account) + user.id + "_" + type).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("userId", user.id).putExtra("currentAccount", account);
        channel();
        final NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL).setSmallIcon(General.notifyIcon()).setAutoCancel(true).setDefaults(NotificationCompat.DEFAULT_ALL).setSilent(silent)
                .setContentTitle(getString(R.string.NekoSpTitle)).setContentText(text(UserObject.getUserName(user), type, now))
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        OwnChannel.applyVibration(b, vibrate);
        final File picture = user.photo == null || user.photo.photo_small == null ? null : FileLoader.getInstance(account).getPathToAttach(user.photo.photo_small, true);
        if (picture != null && picture.exists()) b.setLargeIcon(BitmapFactory.decodeFile(picture.getPath()));
        try {
            NotificationManagerCompat.from(context).notify(tag(account) + user.id, type, b.build());
        } catch (SecurityException e) {
            FileLog.e(e);
        }
    }

    /** The chat was opened. */
    public static void hide(int account, long person) {
        if (Watch.of(account, person).kinds == 0) return;
        for (int type = 1; type <= PersonEvents.READ; type <<= 1) NotificationManagerCompat.from(ApplicationLoader.applicationContext).cancel(tag(account) + person, type);
    }

    /** The account got hidden: what stands there names its people. */
    public static void hideAll(int account) {
        final NotificationManager android = ApplicationLoader.applicationContext.getSystemService(NotificationManager.class);
        try {
            for (StatusBarNotification one : android.getActiveNotifications()) {
                if (one.getTag() != null && one.getTag().startsWith(tag(account))) android.cancel(one.getTag(), one.getId());
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    static void openSettings(BaseFragment page) {
        channel();
        OwnChannel.openSettings(page, CHANNEL);
    }

    private static void channel() {
        OwnChannel.create(CHANNEL, getString(R.string.NekoSpTitle), true);
    }

    private static String tag(int account) {
        return "special_" + account + "_";
    }

    private static String text(String name, int type, String now) {
        switch (type) {
            case PersonEvents.ONLINE: return formatString(R.string.NekoSpOnline, name);
            case PersonEvents.OFFLINE: return formatString(R.string.NekoSpOffline, name);
            case PersonEvents.PHOTO: return formatString(R.string.NekoSpPhoto, name);
            case PersonEvents.PHOTO_GONE: return formatString(PersonEvents.isCleared(now) ? R.string.NekoSpPhotoCleared : R.string.NekoSpPhotoGone, name);
            case PersonEvents.NAME: return formatString(R.string.NekoSpName, name, now);
            case PersonEvents.USERNAME: return formatString(R.string.NekoSpUsername, name, now.isEmpty() ? "-" : "@" + now);
            case PersonEvents.PHONE: return formatString(R.string.NekoSpPhone, name);
            default: return formatString(R.string.NekoSpRead, name);
        }
    }
}
