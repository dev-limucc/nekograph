package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.util.function.Consumer;

/** A file that the user chooses in the file app of the phone. */
public final class FilePick {

    private static final int REQUEST = 9401;
    private static final NotificationCenter.NotificationCenterDelegate ANSWER = FilePick::answered;

    /** Who gets the file; a new question replaces one that was never answered. */
    private static Consumer<Uri> waiting;

    private FilePick() {
    }

    /** Any file of the phone. */
    public static void open(BaseFragment page, Consumer<Uri> done) {
        ask(page, new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), done);
    }

    /** A new file, in a place that is chosen now. */
    public static void create(BaseFragment page, String name, String kind, Consumer<Uri> done) {
        ask(page, new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(kind).putExtra(Intent.EXTRA_TITLE, name), done);
    }

    private static void ask(BaseFragment page, Intent forFile, Consumer<Uri> done) {
        waiting = done;
        NotificationCenter.getGlobalInstance().addObserver(ANSWER, NotificationCenter.onActivityResultReceived);
        try {
            page.startActivityForResult(forFile.addCategory(Intent.CATEGORY_OPENABLE), REQUEST);
        } catch (Exception e) {
            FileLog.e(e);
            BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoBackupFailed)).show();
        }
    }

    private static void answered(int id, int account, Object... args) {
        if ((int) args[0] != REQUEST || waiting == null) return;
        final Consumer<Uri> done = waiting;
        waiting = null;
        final Intent data = (Intent) args[2];
        if ((int) args[1] == Activity.RESULT_OK && data != null && data.getData() != null) done.accept(data.getData());
    }
}
