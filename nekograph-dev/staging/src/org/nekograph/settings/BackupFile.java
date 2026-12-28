package org.nekograph.settings;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.util.AtomicFile;

import org.nekograph.core.BackupPart;
import org.nekograph.core.NekoBackup;
import org.nekograph.core.Restart;
import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.FilePick;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Backup and restore as the user sees them: which parts, to and from which file. */
public final class BackupFile {

    private static final int MAX_BYTES = 32 << 20;
    private static final String KIND = "application/json", NAME = "nekograph-(account-)?[\\d-]+( \\(\\d+\\))?\\.json";

    private interface Source {
        InputStream open() throws IOException;
    }

    private interface Target {
        OutputStream open() throws IOException;
    }

    private BackupFile() {
    }

    static void menu(BaseFragment page) {
        final boolean signed = page.getUserConfig().isClientActivated();
        final Choices choices = new Choices().add(R.drawable.msg_download, getString(R.string.NekoBackupApp), () -> choose(page, false));
        if (signed) choices.add(R.drawable.msg_openprofile, getString(R.string.NekoBackupAccount), () -> choose(page, true));
        choices.add(R.drawable.msg_openin, getString(R.string.NekoBackupRestoreApp), () -> pick(page, false));
        if (signed) choices.add(R.drawable.msg_reset, getString(R.string.NekoBackupRestoreAccount), () -> pick(page, true));
        if (CleanStart.canUndo()) choices.add(R.drawable.msg_recent, getString(R.string.NekoBackupBefore), () -> before(page));
        choices.sheet(page);
    }

    // region backup

    private static void choose(BaseFragment page, boolean ofAccount) {
        final List<BackupPart> parts = BackupParts.of(page.getCurrentAccount(), ofAccount);
        String info = getString(R.string.NekoBackupReadable);
        for (BackupPart part : parts) if (BackupParts.isSecret(part)) info += "\n\n" + formatString(R.string.NekoBackupSecret, getString(part.title));
        tick(page, ofAccount ? R.string.NekoBackupAccount : R.string.NekoBackupApp, info, parts, R.string.Save, chosen -> {
            final Runnable toPhone = () -> FilePick.create(page, name(ofAccount), KIND, uri -> make(page, ofAccount, chosen,
                    () -> ApplicationLoader.applicationContext.getContentResolver().openOutputStream(uri, "wt"), () -> BulletinFactory.of(page).createSimpleBulletin(R.raw.contact_check, getString(R.string.NekoBackupSaved)).show()));
            if (!page.getUserConfig().isClientActivated()) {
                toPhone.run();
                return;
            }
            new Choices().add(R.drawable.msg_download, getString(R.string.NekoBackupSave), toPhone)
                    .add(R.drawable.msg_saved, getString(R.string.NekoBackupSend), () -> toSavedMessages(page, ofAccount, chosen)).sheet(page);
        });
    }

    private static String name(boolean ofAccount) {
        return (ofAccount ? "nekograph-account-" : "nekograph-") + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".json";
    }

    private static void toSavedMessages(BaseFragment page, boolean ofAccount, List<BackupPart> chosen) {
        final File file = new File(AndroidUtilities.getCacheDir(), name(ofAccount));
        make(page, ofAccount, chosen, () -> new FileOutputStream(file), () -> {
            SendMessagesHelper.prepareSendingDocument(AccountInstance.getInstance(page.getCurrentAccount()), file.getPath(), file.getPath(), null, null, KIND,
                    page.getUserConfig().getClientUserId(), null, null, null, null, null, false, 0, null, null, false);
            BulletinFactory.of(page).createSimpleBulletin(R.raw.saved_messages, getString(R.string.NekoBackupSent)).show();
        });
    }

    /** What is hidden or locked stays out of all parts, unless the part about it was chosen. */
    private static void make(BaseFragment page, boolean ofAccount, List<BackupPart> chosen, Target target, Runnable done) {
        final AlertDialog wait = Ask.wait(page);
        if (wait == null) return;
        final int account = page.getCurrentAccount();
        final boolean open = chosen.stream().anyMatch(BackupParts::isSecret);
        NekoBackup.write(account, ofAccount, chosen, chat -> !open && Locks.isGuarded(account, chat), text -> MediaFile.disk.postRunnable(() -> {
            final boolean written = text != null && write(text, target);
            AndroidUtilities.runOnUIThread(() -> {
                wait.dismiss();
                if (written) done.run();
                else say(page, R.string.ErrorOccurred);
            });
        }));
    }

    private static boolean write(String text, Target target) {
        final byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_BYTES) return false;
        try (OutputStream out = target.open()) {
            out.write(bytes);
            return true;
        } catch (IOException | RuntimeException e) {
            FileLog.e(e);
            return false;
        }
    }

    /** For a copy that waits in the app: it counts only when it can be read again. */
    static boolean keep(File file, String text) {
        final AtomicFile safe = new AtomicFile(file);
        FileOutputStream out = null;
        try {
            out = safe.startWrite();
            out.write(text.getBytes(StandardCharsets.UTF_8));
            safe.finishWrite(out);
            return text.equals(text(() -> new FileInputStream(file))) && NekoBackup.open(text) != null;
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            FileLog.e(e);
            safe.failWrite(out);
            return false;
        }
    }

    /** One of those, or null. */
    static NekoBackup open(File file) {
        final String text = file.exists() ? text(() -> new FileInputStream(file)) : null;
        return text == null ? null : NekoBackup.open(text);
    }

    // endregion
    // region restore

    /** What {@link CleanStart} has changed. */
    private static void before(BaseFragment page) {
        Ask.confirm(page, getString(R.string.NekoBackupBefore), getString(R.string.NekoBackupBeforeInfo), getString(R.string.Restore), true, () -> {
            final Activity activity = page.getParentActivity();
            final AlertDialog wait = Ask.wait(page);
            if (wait != null) CleanStart.undo(restored -> end(page, activity, wait, restored));
        });
    }

    private static void pick(BaseFragment page, boolean ofAccount) {
        FilePick.open(page, uri -> read(page, () -> ApplicationLoader.applicationContext.getContentResolver().openInputStream(uri), backup -> {
            if (backup.isFor(ofAccount)) offer(page, backup);
            else BulletinFactory.of(page).createErrorBulletin(formatString(R.string.NekoBackupOtherKind, getString(ofAccount ? R.string.NekoBackupRestoreApp : R.string.NekoBackupRestoreAccount))).show();
        }));
    }

    /** @return whether this is a backup, which asks before it is used */
    public static boolean ask(File file, String name) {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page == null || name == null || !name.matches(NAME) || !file.exists()) return false;
        read(page, () -> new FileInputStream(file), backup -> offer(page, backup));
        return true;
    }

    /** done gets a backup that this version can read. */
    private static void read(BaseFragment page, Source source, Consumer<NekoBackup> done) {
        final AlertDialog wait = Ask.wait(page);
        if (wait == null) return;
        MediaFile.disk.postRunnable(() -> {
            final String text = text(source);
            final NekoBackup backup = text == null ? null : NekoBackup.open(text);
            AndroidUtilities.runOnUIThread(() -> {
                wait.dismiss();
                if (text == null) say(page, R.string.NekoBackupFailed);
                else if (backup == null) say(page, R.string.NekoBackupWrongFile);
                else if (backup.isNewer()) say(page, R.string.NekoBackupNewer);
                else done.accept(backup);
            });
        });
    }

    /** Empty when it is too long for a backup, null when it cannot be read. */
    private static String text(Source source) {
        try (InputStream in = source.open()) {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            final byte[] buffer = new byte[1 << 16];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
                if (out.size() > MAX_BYTES) return "";
            }
            return out.toString("UTF-8");
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            FileLog.e(e);
            return null;
        }
    }

    /** Which of its parts. */
    private static void offer(BaseFragment page, NekoBackup backup) {
        final int account = page.getCurrentAccount();
        if (!backup.belongsTo(account)) {
            say(page, R.string.NekoBackupOtherAccount);
            return;
        }
        final List<BackupPart> parts = new ArrayList<>();
        for (boolean ofAccount : new boolean[]{false, true}) {
            if (ofAccount && !page.getUserConfig().isClientActivated()) continue;
            for (BackupPart part : BackupParts.of(account, ofAccount)) if (backup.has(part)) parts.add(part);
        }
        if (parts.isEmpty()) {
            say(page, R.string.NekoBackupEmpty);
            return;
        }
        tick(page, R.string.NekoBackupUse, null, parts, R.string.Restore, chosen ->
                Ask.confirm(page, getString(R.string.NekoBackupUse), getString(R.string.NekoBackupUseInfo), getString(R.string.Restore), true, () -> restore(page, backup, chosen)));
    }

    private static void restore(BaseFragment page, NekoBackup backup, List<BackupPart> chosen) {
        final Activity activity = page.getParentActivity();
        final AlertDialog wait = Ask.wait(page);
        if (wait == null) return;
        final int account = page.getCurrentAccount();
        final Set<Long> secret = chosen.stream().anyMatch(BackupParts::isSecret) ? Collections.emptySet() : BackupParts.secret(backup);
        backup.load(account, chosen, chat -> Locks.isGuarded(account, chat), secret::contains, restored -> end(page, activity, wait, restored));
    }

    private static void end(BaseFragment page, Activity activity, AlertDialog wait, boolean restored) {
        wait.dismiss();
        if (!restored) {
            say(page, R.string.ErrorOccurred);
            return;
        }
        final AlertDialog dialog = new AlertDialog.Builder(activity, page.getResourceProvider()).setTitle(getString(R.string.NekoBackup)).setMessage(getString(R.string.NekoBackupRestored))
                .setPositiveButton(getString(R.string.OK), (d, w) -> Restart.now(activity)).create();
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }

    // endregion

    /** done is not called without a part. */
    private static void tick(BaseFragment page, int title, CharSequence info, List<BackupPart> parts, int button, Consumer<List<BackupPart>> done) {
        int bits = 0;
        final int[] names = new int[parts.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = parts.get(i).title;
            if (!BackupParts.isSecret(parts.get(i))) bits |= 1 << i;
        }
        Ask.tick(page, getString(title), info, bits, names, button, ticked -> {
            final List<BackupPart> chosen = new ArrayList<>();
            for (int i = 0; i < names.length; i++) if ((ticked & 1 << i) != 0) chosen.add(parts.get(i));
            if (!chosen.isEmpty()) done.accept(chosen);
        });
    }

    private static void say(BaseFragment page, int text) {
        BulletinFactory.of(page).createErrorBulletin(getString(text)).show();
    }
}
