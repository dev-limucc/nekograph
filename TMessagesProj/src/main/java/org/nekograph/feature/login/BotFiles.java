package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.net.Uri;
import android.os.Build;

import org.nekograph.design.FilePick;
import org.nekograph.design.Notes;
import org.nekograph.design.Progress;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.PermissionRequest;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;

/** The files of the bot page: written to the downloads of the phone, read again from wherever they are now. */
final class BotFiles {

    /** On the disk thread. Gives back what to tell the user, or null when there was nothing to write. */
    interface Write {
        String to(File file, Progress progress) throws Exception;
    }

    private static final int DOWNLOADS = 2, TEXT_MAX = 4 << 20;

    private BotFiles() {
    }

    /** As in "my_bot chats 2026-12-27.db". */
    static String name(int account, String what, String kind) {
        final UserConfig own = UserConfig.getInstance(account);
        final String bot = UserObject.getPublicUsername(own.getCurrentUser());
        return (bot == null ? String.valueOf(own.getClientUserId()) : bot) + " " + what + " " + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + kind;
    }

    static void save(BaseFragment page, String name, Write write) {
        if (Build.VERSION.SDK_INT >= 29) start(page, name, write);
        else PermissionRequest.ensurePermission(R.raw.permission_request_folder, R.string.PermissionStorageWithHint, Manifest.permission.WRITE_EXTERNAL_STORAGE, granted -> {
            if (granted) start(page, name, write);
        });
    }

    private static void start(BaseFragment page, String name, Write write) {
        final Progress progress = new Progress(page);
        progress.say(getString(R.string.Loading));
        MediaFile.disk.postRunnable(() -> {
            final Runnable note = done(name, write, progress);
            AndroidUtilities.runOnUIThread(() -> {
                progress.hide();
                if (!progress.stopped) note.run();
            });
        });
    }

    private static Runnable done(String name, Write write, Progress progress) {
        final File file = new File(FileLoader.getInternalCacheDir(), name);
        try {
            file.delete();
            final String text = write.to(file, progress);
            if (text == null) return () -> Notes.HERE.bad(getString(R.string.NoResult));
            if (progress.stopped || FileSave.save(DOWNLOADS, file, name) != null) return () -> Notes.HERE.good(text);
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            file.delete();
        }
        return () -> Notes.HERE.bad(getString(R.string.NekoSaveFailed));
    }

    static void fill(File file, String text) throws Exception {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** then gets the text of the file that the user chooses, on the main thread. */
    static void choose(BaseFragment page, Consumer<String> then) {
        FilePick.open(page, uri -> MediaFile.disk.postRunnable(() -> {
            final String text = read(uri);
            AndroidUtilities.runOnUIThread(() -> {
                if (text == null) Notes.HERE.bad(getString(R.string.NekoBackupFailed));
                else then.accept(text);
            });
        }));
    }

    private static String read(Uri uri) {
        final StringBuilder text = new StringBuilder();
        try (Reader in = new InputStreamReader(open(uri), StandardCharsets.UTF_8)) {
            final char[] part = new char[8192];
            for (int n; text.length() <= TEXT_MAX && (n = in.read(part)) > 0; ) text.append(part, 0, n);
            return text.length() > TEXT_MAX ? null : text.toString();
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    static InputStream open(Uri uri) throws Exception {
        return ApplicationLoader.applicationContext.getContentResolver().openInputStream(uri);
    }
}
