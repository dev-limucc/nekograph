package org.nekograph.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.SharedPreferences;
import android.database.DatabaseUtils;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Neko;
import org.nekograph.Proof;
import org.nekograph.core.NekoDb;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.IconStrip;
import org.nekograph.design.MaterialTheme;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.general.General;
import org.nekograph.feature.general.PictureTouch;
import org.nekograph.feature.people.PersonEvents;
import org.nekograph.feature.people.SpecialNotice;
import org.nekograph.feature.people.Watch;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileUploadOperation;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_update;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The general settings down to where they are used: at once, on a page that is open, after a reset, and with a full disk. */
public final class Base2Test {

    private static final long PERSON = 880_000_001L, BOT = 880_000_002L;
    private static final int SECRET = 77_001, NEWEST = 12, KB = 1024;
    private static final String DARK = "Material Dark.attheme", FOLDER = "Neko test", SECONDS = ".*\\d:\\d\\d:\\d\\d.*";

    private static int told;
    private static long most, rows;

    private Base2Test() {
    }

    public static String run(int account, int part) {
        final Proof proof = new Proof("base2");
        if (part == 0) {
            material(proof);
            strip(proof);
            number(proof, account);
            folder(proof, account);
            halfSent(proof, account);
            halfLoaded(proof, account);
            fullDisk(proof);
        } else if (part == 1) {
            pictures(proof, account);
        } else if (part == 2) {
            notice(proof, account);
        } else {
            seconds(proof, account);
        }
        return proof.run();
    }

    /** One of the two is thrown away as in "Chat Settings", and another theme is in use. */
    private static void material(Proof proof) {
        final String before = Theme.getActiveTheme().getKey();
        proof.then(0, () -> {
            Theme.applyTheme(Theme.getTheme("Day"));
            Theme.deleteTheme(Theme.getTheme(DARK));
            MaterialTheme.refresh();
            Check.same("a deleted Material theme does not come back, and the theme in use stays", "null Day", Theme.getTheme(DARK) + " " + Theme.getActiveTheme().getKey());
            MaterialTheme.chosen();
            Check.same("with another main color it is there again", true, Theme.getTheme(DARK) != null);
            Theme.applyTheme(Theme.getTheme(before));
        });
    }

    private static void strip(Proof proof) {
        proof.then(500, () -> {
            General.notify.set(3);
            Proof.show(new NekoSettingsActivity(SettingsRegistry.section("general"), General.notify.key));
        }).then(1200, () -> {
            Check.same("the ring is around the chosen icon of notifications", 3, ring());
            Proof.called(R.string.NekoReset).performClick();
        }).then(600, () -> Proof.press(AlertDialog.BUTTON_POSITIVE)).then(700, () -> {
            Check.same("and around the first one when the page was reset", 0, ring());
            LaunchActivity.getLastFragment().finishFragment(false);
        });
    }

    private static int ring() {
        final View strip = Proof.find(LaunchActivity.getLastFragment().getFragmentView(), v -> v instanceof IconStrip);
        final ViewGroup icons = strip == null ? null : (ViewGroup) ((ViewGroup) strip).getChildAt(0);
        for (int i = 0; icons != null && i < icons.getChildCount(); i++) if (icons.getChildAt(i).isSelected()) return i;
        return -1;
    }

    /** Telegram's page of settings writes the number only when it is told that the person has changed. */
    private static void number(Proof proof, int account) {
        final NotificationCenter.NotificationCenterDelegate page = (id, a, args) -> told |= (int) args[0];
        proof.then(300, () -> {
            NotificationCenter.getInstance(account).addObserver(page, NotificationCenter.updateInterfaces);
            told = 0;
            Neko.hideMyNumber.set(true);
        }).then(300, () -> {
            Check.same("an open page is told that the own number is hidden now", true, (told & MessagesController.UPDATE_MASK_NAME) != 0);
            Neko.hideMyNumber.reset(account);
            NotificationCenter.getInstance(account).removeObserver(page, NotificationCenter.updateInterfaces);
        });
    }

    private static void folder(Proof proof, int account) {
        proof.then(0, () -> Storage.folder.setText(account, FOLDER))
                .until(4000, () -> pictures().contains("/" + FOLDER + "/"))
                .then(0, () -> {
                    Check.shows("files go into the chosen folder", pictures(), "/" + FOLDER + "/", true);
                    Storage.folder.reset(account);
                })
                .until(4000, () -> pictures().contains("/Telegram/"))
                .then(0, () -> Check.shows("and into the usual one as soon as the row is reset", pictures(), "/Telegram/", true));
    }

    private static String pictures() {
        return String.valueOf(FileLoader.checkDirectory(FileLoader.MEDIA_DIR_IMAGE));
    }

    /** The app was ended while it sent a file, with 256 KB there already. An upload is told by its number on the server, and all its parts must have one size. */
    private static void halfSent(Proof proof, int account) {
        final File file = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "neko_half.bin");
        final FileUploadOperation[] all = new FileUploadOperation[3];
        proof.then(0, () -> {
            try (RandomAccessFile f = new RandomAccessFile(file, "rw")) {
                f.setLength(3000 * KB);
            }
            General.boostUpload.set(true);
            all[0] = upload(account, file);
        }).then(700, () -> {
            ((SharedPreferences) SaveTest.field(all[0], "preferences")).edit().putLong(SaveTest.field(all[0], "fileKey") + "_uploaded", 256 * KB).commit();
            all[1] = upload(account, file);
        }).then(700, () -> {
            Check.same("a file that is half sent goes on after a new start", true, id(all[0]) != 0 && id(all[0]) == id(all[1]));
            General.boostUpload.set(false);
            all[2] = upload(account, file);
        }).then(700, () -> {
            Check.same("without the faster upload its parts are smaller, so it begins anew", true, id(all[2]) != 0 && id(all[0]) != id(all[2]));
            for (FileUploadOperation one : all) one.cancel();
            General.boostUpload.reset(account);
            file.delete();
        });
    }

    private static FileUploadOperation upload(int account, File file) {
        final FileUploadOperation upload = new FileUploadOperation(account, file.getPath(), false, 0, ConnectionsManager.FileTypeFile);
        upload.setDelegate(new FileUploadOperation.FileUploadOperationDelegate() {
            @Override
            public void didFinishUploadingFile(FileUploadOperation operation, TLRPC.InputFile inputFile, TLRPC.InputEncryptedFile inputEncryptedFile, byte[] key, byte[] iv) {
            }

            @Override
            public void didFailedUploadingFile(FileUploadOperation operation) {
            }

            @Override
            public void didChangedUploadProgress(FileUploadOperation operation, long uploadedSize, long totalSize) {
            }
        });
        upload.start();
        return upload;
    }

    private static long id(FileUploadOperation upload) throws Exception {
        return (long) SaveTest.field(upload, "currentFileId");
    }

    /** All of it came in parts of 128 KB, before the faster download was turned on: the first three of one file, sixteen without the ninth of another. */
    private static void halfLoaded(Proof proof, int account) {
        final TLRPC.TL_document file = file(880_000_777, "application/zip"), video = file(880_000_778, "video/mp4"), torn = file(880_000_779, "application/zip");
        video.attributes.add(new TLRPC.TL_documentAttributeVideo());
        final File folder = FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE);
        proof.then(0, () -> {
            missing(folder, file, 384 * KB, file.size);
            missing(folder, torn, 1024 * KB, 1152 * KB, 2048 * KB, torn.size);
            try (RandomAccessFile f = new RandomAccessFile(new File(folder, "2_880000778_64.preload"), "rw")) {
                f.writeByte(1);
                f.writeLong(0);
                f.writeLong(128 * KB);
                f.write(new byte[128 * KB + 24]);
            }
            Neko.downloadsBoost.set(2);
            for (TLRPC.Document one : new TLRPC.Document[]{file, video, torn}) FileLoader.getInstance(account).loadFile(one, one, FileLoader.PRIORITY_HIGH, 0);
        }).then(2000, () -> {
            final Object load = load(account, file), other = load(account, video), third = load(account, torn);
            Check.same("what is missing of it is asked for in parts that fit, not in ones that the server refuses", 128 * KB, load == null ? "no download" : SaveTest.field(load, "currentDownloadChunkSize"));
            Check.same("of a video that was preloaded in smaller parts nothing is forgotten", 0L, other == null ? "no download" : length(other, "notLoadedBytesRanges") - length(other, "notRequestedBytesRanges") - asked(other));
            Check.same("a single part that is missing is not asked for in a larger one, or the file would be done too early", 128 * KB, third == null ? "no download" : SaveTest.field(third, "currentDownloadChunkSize"));
            for (TLRPC.Document one : new TLRPC.Document[]{file, video, torn}) FileLoader.getInstance(account).cancelLoadFile(one);
            Neko.downloadsBoost.reset(account);
        }).then(500, () -> {
            for (File f : folder.listFiles((dir, name) -> name.startsWith("2_88000077"))) f.delete();
        });
    }

    /** A file that is half loaded, with the start and the end of each hole. */
    private static void missing(File folder, TLRPC.Document file, long... holes) throws IOException {
        try (RandomAccessFile there = new RandomAccessFile(new File(folder, "2_" + file.id + ".temp"), "rw"); RandomAccessFile list = new RandomAccessFile(new File(folder, "2_" + file.id + "_64.pt"), "rw")) {
            there.setLength(holes[holes.length - 2]);
            list.writeInt(holes.length / 2);
            for (long one : holes) list.writeLong(one);
        }
    }

    private static TLRPC.TL_document file(long id, String type) {
        final TLRPC.TL_document file = new TLRPC.TL_document();
        file.id = id;
        file.dc_id = 2;
        file.mime_type = type;
        file.size = 15_000 * KB;
        return file;
    }

    private static Object load(int account, TLRPC.Document file) throws Exception {
        return ((Map<?, ?>) SaveTest.field(FileLoader.getInstance(account), "loadOperationPaths")).get(FileLoader.getAttachFileName(file));
    }

    private static long length(Object load, String ranges) throws Exception {
        long all = 0;
        for (Object range : (List<?>) SaveTest.field(load, ranges)) all += (long) SaveTest.field(range, "end") - (long) SaveTest.field(range, "start");
        return all;
    }

    /** What is on its way. */
    private static long asked(Object load) throws Exception {
        long all = 0;
        for (Object request : (List<?>) SaveTest.field(load, "requestInfos")) all += (int) SaveTest.field(request, "chunkSize");
        return all;
    }

    /** The database may not grow any more: SQLite says the same as on a full disk, and has taken the change back itself. */
    private static void fullDisk(Proof proof) {
        proof.then(0, () -> {
            NekoDb.write(db -> {
                most = db.getMaximumSize();
                db.setMaximumSize(db.getPageSize());
            });
            NekoDb.write(db -> db.execSQL("INSERT INTO kept_message(user_id, data) VALUES(-1, zeroblob(4000000))"));
            NekoDb.write(db -> db.setMaximumSize(most));
            NekoDb.write(db -> db.execSQL("INSERT INTO kept_message(user_id) VALUES(-1)"));
            NekoDb.queue.postRunnable(() -> rows = DatabaseUtils.longForQuery(NekoDb.db(), "SELECT COUNT(*) FROM kept_message WHERE user_id=-1", null));
        }).then(1500, () -> {
            Check.same("on a full disk only the change is lost, and the next one is kept", 1, rows);
            NekoDb.write(db -> db.execSQL("DELETE FROM kept_message WHERE user_id=-1"));
        });
    }

    /** The chat list is in front. */
    private static void pictures(Proof proof, int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        proof.then(0, () -> {
            PictureTouch.user.set(2);
            mc.getUser(BOT).bot = true;
            Check.same("a tap on the picture of a bot is taken", true, touch(row(BOT)));
        }).then(1000, () -> {
            opened("and opens its profile, not the chat with it", BOT);
            mc.getUser(BOT).bot = false;
        }).then(700, () -> {
            final TLRPC.TL_encryptedChat chat = new TLRPC.TL_encryptedChat();
            chat.id = SECRET;
            chat.user_id = PERSON;
            mc.putEncryptedChat(chat, false);
            final DialogCell row = row(PERSON);
            Proof.put(row, "currentDialogId", DialogObject.makeEncryptedDialogId(SECRET));
            final boolean taken = touch(row);
            Proof.put(row, "currentDialogId", PERSON);
            Check.same("one on the picture of a secret chat too", true, taken);
        }).then(1000, () -> {
            opened("and opens the profile of the person", PERSON);
            PictureTouch.user.reset(account);
        });
    }

    private static DialogCell row(long dialog) {
        return (DialogCell) Proof.find(LaunchActivity.getLastFragment().getFragmentView(), v -> v instanceof DialogCell && ((DialogCell) v).getDialogId() == dialog);
    }

    private static boolean touch(DialogCell row) {
        return PictureTouch.tap((RecyclerListView) row.getParent(), row, row.avatarImage.getCenterX(), row.avatarImage.getCenterY());
    }

    private static void opened(String claim, long person) {
        final BaseFragment page = LaunchActivity.getLastFragment();
        Check.same(claim, "ProfileActivity " + person, page.getClass().getSimpleName() + " " + (page instanceof ProfileActivity ? ((ProfileActivity) page).getDialogId() : 0));
        if (page instanceof ProfileActivity || page instanceof ChatActivity) page.finishFragment(false);
    }

    private static void notice(Proof proof, int account) {
        proof.then(0, () -> {
            General.notify.set(4);
            Watch.setSpecial(account, PERSON, PersonEvents.ONLINE);
            final TL_update.TL_updateUserStatus news = new TL_update.TL_updateUserStatus();
            news.user_id = PERSON;
            news.status = new TLRPC.TL_userStatusOnline();
            news.status.expires = ConnectionsManager.getInstance(account).getCurrentTime() + 300;
            Utilities.stageQueue.postRunnable(() -> MessagesController.getInstance(account).processUpdateArray(new ArrayList<>(Collections.singletonList(news)), null, null, false, 0));
        }).until(6000, () -> shown(account) != null).then(0, () -> {
            final Notification notice = shown(account);
            Check.same("\"is online\" comes with the chosen icon", General.notifyIcon(), notice == null ? "no notice" : notice.getSmallIcon().getResId());
            SpecialNotice.hide(account, PERSON);
            Watch.setSpecial(account, PERSON, 0);
            General.notify.reset(account);
        });
    }

    private static Notification shown(int account) {
        for (StatusBarNotification one : ApplicationLoader.applicationContext.getSystemService(NotificationManager.class).getActiveNotifications()) if (("special_" + account + "_" + PERSON).equals(one.getTag())) return one.getNotification();
        return null;
    }

    /** A chat is in front; the settings come over it, as from a link in it. */
    private static void seconds(Proof proof, int account) {
        proof.then(0, () -> {
            Check.same("a message has its usual time", false, time().matches(SECONDS));
            Proof.show(new NekoSettingsActivity(SettingsRegistry.section("general"), General.seconds.key));
        }).then(1200, () -> Proof.row(getString(General.seconds.title))).then(1000, () -> LaunchActivity.getLastFragment().finishFragment(false))
                .until(5000, () -> Proof.cell(NEWEST) != null)
                .then(500, () -> {
                    Proof.that(time().matches(SECONDS), "with the switch the chat below the settings shows seconds too", time());
                    General.seconds.reset(account);
                });
    }

    private static String time() throws Exception {
        final ChatMessageCell message = Proof.cell(NEWEST);
        return message == null ? "no message" : String.valueOf(SaveTest.field(message, "currentTimeString"));
    }
}
