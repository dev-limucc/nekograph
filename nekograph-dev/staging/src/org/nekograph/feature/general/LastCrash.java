package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Build;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Clip;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** The fault that ended the app last, kept in one file on this phone. It is never sent. */
public final class LastCrash {

    public static final Setting row = Setting.action("last_crash", R.string.NekoLastCrash, LastCrash::show).when(() -> LastCrash.kept).keywords("error report log bug");

    static final int LONGEST = 32 * 1024;

    private static volatile boolean kept;

    private LastCrash() {
    }

    /** Stands in front of the one who handles such a fault already, and hands it on. */
    public static void install() {
        final Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, fault) -> {
            write(thread, fault);
            if (before != null) before.uncaughtException(thread, fault);
        });
        MediaFile.disk.postRunnable(() -> kept = file().length() > 0);
    }

    static File file() {
        return new File(ApplicationLoader.getFilesDirFixed(), "neko_last_crash.txt");
    }

    /** Whatever goes wrong here must not hide the fault itself. */
    private static synchronized void write(Thread thread, Throwable fault) {
        try {
            save(text(thread, fault));
            kept = true;
        } catch (Throwable ignored) {
        }
    }

    private static void save(String text) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file())) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** Of a long one the middle is left out: the start tells where, the end tells the first cause. */
    private static String text(Thread thread, Throwable fault) {
        final StringWriter text = new StringWriter();
        final PrintWriter out = new PrintWriter(text);
        out.printf(Locale.US, "%1$tF %1$tT\nNekograph %2$s (%3$d)\nAndroid %4$s (%5$d), %6$s %7$s\nThread %8$s\n\n", System.currentTimeMillis(), BuildVars.BUILD_VERSION_STRING, SharedConfig.buildVersion(),
                Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL, thread.getName());
        fault.printStackTrace(out);
        final String all = text.toString();
        return all.length() <= LONGEST ? all : all.substring(0, LONGEST / 2) + "\n...\n" + all.substring(all.length() - LONGEST / 2);
    }

    private static void show(BaseFragment page) {
        MediaFile.disk.postRunnable(() -> {
            final String text = AndroidUtilities.readRes(file());
            AndroidUtilities.runOnUIThread(() -> {
                if (text == null || page.getParentActivity() == null) return;
                page.showDialog(Ask.piece(page.getParentActivity(), page.getResourceProvider(), getString(R.string.NekoLastCrash), text, piece -> Clip.text(page, piece))
                        .setNeutralButton(getString(R.string.Delete), (d, w) -> delete(page)).makeRed(AlertDialog.BUTTON_NEUTRAL).create());
            });
        });
    }

    private static void delete(BaseFragment page) {
        kept = false;
        MediaFile.disk.postRunnable(() -> file().delete());
        if (page instanceof NekoSettingsActivity) ((NekoSettingsActivity) page).applied(row);
    }
}
