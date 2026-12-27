package org.nekograph.feature.files;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.os.Build;
import android.text.TextUtils;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.kept.KeptFiles;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FilePathDatabase;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.CacheControlActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Storage.CacheModel;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Where downloaded files go, how they are called, and removing them. */
public final class Storage {

    private static final int[] KINDS = {R.string.LocalPhotoCache, R.string.LocalVideoCache, R.string.LocalDocumentCache, R.string.LocalMusicCache, R.string.LocalAudioCache, R.string.LocalOther, R.string.NekoStorageKept};
    /** The last kind: these files cannot be loaded again. */
    private static final int KEPT = 1 << 6;

    public static final Setting device = Setting.open("storage_device", R.string.NekoStorageDevice, Storage::chooseDevice).info(R.string.NekoStorageDeviceInfo).keywords("sd card memory path");
    public static final Setting folder = Setting.text("storage_folder", R.string.NekoStorageFolder, "Telegram").page(Storage::askFolder).info(R.string.NekoStorageFolderInfo).keywords("directory path")
            .onChange(() -> ImageLoader.getInstance().checkMediaPaths());
    public static final Setting cleaner = Setting.open("storage_cleaner", R.string.NekoStorageCleaner, Storage::askClean).info(R.string.NekoStorageCleanerInfo).keywords("cache delete free space");
    public static final Setting names = Setting.toggle("storage_names", R.string.NekoStorageNames, false).info(R.string.NekoStorageNamesInfo);

    private Storage() {
    }

    public static String folder() {
        return folder.getText(UserConfig.selectedAccount);
    }

    /** Null keeps Telegram's name, which is a number. Files that are sent as a file keep their name anyway. */
    public static String nameOf(TLRPC.Document document) {
        if (!names.on() || document == null || MessageObject.isGifDocument(document) || MessageObject.isRoundVideoDocument(document) || MessageObject.isVoiceDocument(document) || MessageObject.isStickerDocument(document) || MessageObject.isAnimatedStickerDocument(document, true)) return null;
        final String name = FileLoader.getDocumentFileName(document);
        if (TextUtils.isEmpty(name)) return null;
        final int dot = name.lastIndexOf('.');
        final String date = new SimpleDateFormat("_yyyyMMdd_HHmmss", Locale.US).format(new Date(document.date * 1000L));
        return dot <= 0 ? name + date : name.substring(0, dot) + date + name.substring(dot);
    }

    private static void chooseDevice(BaseFragment page) {
        final List<File> roots = AndroidUtilities.getRootDirs();
        final CharSequence[] names = new CharSequence[roots.size()];
        int now = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = about(roots.get(i), names.length > 2);
            if (!TextUtils.isEmpty(SharedConfig.storageCacheDir) && roots.get(i).getAbsolutePath().startsWith(SharedConfig.storageCacheDir)) now = i;
        }
        Ask.pick(page, getString(R.string.StoragePath), names, now, i -> {
            final String path = roots.get(i).getAbsolutePath();
            if (path.equals(SharedConfig.storageCacheDir)) return;
            if (isBuiltIn(path)) setDevice(path);
            else Ask.confirm(page, getString(R.string.SdCard), formatString(R.string.NekoStorageDeviceAsk, folderOn(path)), getString(R.string.Proceed), false, () -> setDevice(path));
        });
    }

    private static boolean isBuiltIn(String path) {
        return path.contains("/storage/emulated/");
    }

    /** several: the path tells one card from the other. */
    static String about(File root, boolean several) {
        final String free = AndroidUtilities.formatFileSize(root.getFreeSpace()), path = root.getAbsolutePath();
        if (isBuiltIn(path)) return getString(R.string.InternalStorage) + "\n" + formatString(R.string.StoragePathFreeInternal, free);
        return getString(R.string.SdCard) + "\n" + (several ? formatString(R.string.StoragePathFreeValueExternal, free, path) : formatString(R.string.StoragePathFreeExternal, free));
    }

    /** The app may only write to its own folders there, which Android deletes together with the app. */
    private static String folderOn(String card) {
        final Context context = ApplicationLoader.applicationContext;
        for (File own : Build.VERSION.SDK_INT >= 30 ? context.getExternalMediaDirs() : context.getExternalFilesDirs(null)) {
            if (own != null && own.getPath().startsWith(card)) return new File(own, folder()).getPath();
        }
        return card;
    }

    private static void setDevice(String path) {
        SharedConfig.storageCacheDir = path;
        SharedConfig.saveConfig();
        ImageLoader.getInstance().checkMediaPaths();
    }

    private static void askFolder(BaseFragment page) {
        TextPrompt.show(page, getString(R.string.NekoStorageFolder), folder(), R.string.NekoChange, TextPrompt.NAME, text -> {
            final String name = text.trim();
            if (name.isEmpty() || name.startsWith(".") || name.matches(".*[\\\\/:*?\"<>|].*")) return false;
            folder.setText(UserConfig.selectedAccount, name);
            ((NekoSettingsActivity) page).applied(folder);
            return true;
        });
    }

    // region cleaner

    /** What was really taken away. */
    private static final class Cleaned {
        int files;
        long size;

        void delete(File file) {
            final long length = file.length();
            if (!file.delete()) return;
            files++;
            size += length;
        }

        Cleaned clear(int place, int kind) {
            final File folder = FileLoader.checkDirectory(place);
            if (folder == null) return this;
            final String path = folder.getAbsolutePath();
            final int count = count(folder, kind);
            final long length = Utilities.getDirSize(path, kind, false);
            CacheControlActivity.cleanDirJava(path, kind, null, null);
            files += Math.max(0, count - count(folder, kind));
            size += Math.max(0, length - Utilities.getDirSize(path, kind, false));
            return this;
        }

        /** Without the mark that keeps the folder out of the gallery. */
        private static int count(File folder, int kind) {
            return CacheControlActivity.countDirJava(folder.getAbsolutePath(), kind) - (new File(folder, ".nomedia").exists() ? 1 : 0);
        }
    }

    private static void askClean(BaseFragment page) {
        Ask.tick(page, getString(R.string.NekoStorageCleaner), ~KEPT, KINDS, R.string.ClearMediaCache, bits -> {
            if ((bits & KEPT) != 0) Ask.confirm(page, getString(R.string.NekoStorageKept), getString(R.string.NekoStorageKeptText), getString(R.string.Delete), true, () -> free(page, () -> clean(bits)));
            else if (bits != 0) free(page, () -> clean(bits));
        });
    }

    /** On the queue of the table. */
    private static List<CacheModel.FileInfo> files(FilePathDatabase known, List<Long> dialogs) {
        final List<CacheModel.FileInfo> files = new ArrayList<>();
        for (long dialog : dialogs) {
            for (String path : known.nekoPaths(dialog)) {
                final File file = new File(path);
                if (isWhole(file)) files.add(new CacheModel.FileInfo(file));
            }
        }
        return files;
    }

    /** Half a file is still loading, or goes on another time. */
    private static boolean isWhole(File file) {
        return file.isFile() && !file.getName().endsWith(".temp") && !file.getName().endsWith(".pt");
    }

    private static Cleaned delete(FilePathDatabase known, List<CacheModel.FileInfo> files) {
        final Cleaned cleaned = new Cleaned();
        for (CacheModel.FileInfo f : files) cleaned.delete(f.file);
        known.removeFiles(files);
        return cleaned;
    }

    /** @param yes on the UI thread, when a file of this chat is on this phone */
    public static void whenFiles(int account, long dialog, Runnable yes) {
        final FilePathDatabase known = FileLoader.getInstance(account).getFileDatabase();
        known.getQueue().postRunnable(() -> {
            for (String path : known.nekoPaths(dialog)) {
                if (!isWhole(new File(path))) continue;
                AndroidUtilities.runOnUIThread(yes);
                return;
            }
        });
    }

    /** Without a question: the chat itself has just gone. */
    public static void deleteFiles(int account, long dialog) {
        final FilePathDatabase known = FileLoader.getInstance(account).getFileDatabase();
        known.getQueue().postRunnable(() -> {
            final List<CacheModel.FileInfo> files = files(known, Collections.singletonList(dialog));
            if (!files.isEmpty()) Utilities.globalQueue.postRunnable(() -> {
                delete(known, files);
                AndroidUtilities.runOnUIThread(() -> FileLoader.getInstance(account).checkCurrentDownloadsFiles());
            });
        });
    }

    /** Files of these chats; the messages stay and the files can be loaded again. */
    public static void cleanChats(BaseFragment page, List<Long> dialogs) {
        final FilePathDatabase known = page.getFileLoader().getFileDatabase();
        known.getQueue().postRunnable(() -> {
            final List<CacheModel.FileInfo> files = files(known, dialogs);
            long size = 0;
            for (CacheModel.FileInfo f : files) size += f.file.length();
            final long all = size;
            AndroidUtilities.runOnUIThread(() -> {
                if (page.getParentActivity() == null) return;
                if (files.isEmpty()) BulletinFactory.of(page).createSimpleBulletin(R.raw.ic_delete, getString(R.string.NekoStorageNothing)).show();
                else Ask.confirm(page, getString(R.string.ClearCache), formatString(dialogs.size() > 1 ? R.string.NekoStorageChatsAsk : R.string.NekoStorageChatAsk, AndroidUtilities.formatFileSize(all)), getString(R.string.Delete), true, () -> free(page, () -> delete(known, files)));
            });
        });
    }

    private static void free(BaseFragment page, Supplier<Cleaned> clean) {
        final AlertDialog wait = new AlertDialog(page.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        wait.setCanCancel(false);
        wait.show();
        Utilities.globalQueue.postRunnable(() -> {
            final Cleaned cleaned = clean.get();
            AndroidUtilities.runOnUIThread(() -> {
                wait.dismiss();
                ImageLoader.getInstance().clearMemory();
                FileLoader.getInstance(page.getCurrentAccount()).checkCurrentDownloadsFiles();
                CacheControlActivity.resetCalculatedTotalSIze();
                loadSounds();
                BulletinFactory.of(page).createSimpleBulletin(R.raw.ic_delete, formatString(R.string.NekoStorageFreed, formatPluralString("Files", cleaned.files), AndroidUtilities.formatFileSize(cleaned.size))).show();
            });
        });
    }

    /** The owner's own notification sounds are files too. */
    private static void loadSounds() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (UserConfig.getInstance(a).isClientActivated()) MediaDataController.getInstance(a).ringtoneDataStore.checkRingtoneSoundsLoaded();
    }

    /** The last number of clear() is Telegram's: 1 all but music, 2 music, 3 moving pictures, 5 all but unfinished downloads. */
    private static Cleaned clean(int bits) {
        final Cleaned cleaned = new Cleaned();
        if ((bits & 1) != 0) cleaned.clear(FileLoader.MEDIA_DIR_IMAGE, 0).clear(FileLoader.MEDIA_DIR_IMAGE_PUBLIC, 0);
        if ((bits & 2) != 0) cleaned.clear(FileLoader.MEDIA_DIR_VIDEO, 0).clear(FileLoader.MEDIA_DIR_VIDEO_PUBLIC, 0);
        if ((bits & 4) != 0) cleaned.clear(FileLoader.MEDIA_DIR_DOCUMENT, 1).clear(FileLoader.MEDIA_DIR_FILES, 1);
        if ((bits & 8) != 0) cleaned.clear(FileLoader.MEDIA_DIR_DOCUMENT, 2).clear(FileLoader.MEDIA_DIR_FILES, 2);
        if ((bits & 16) != 0) cleaned.clear(FileLoader.MEDIA_DIR_AUDIO, 0);
        if ((bits & 32) != 0) cleaned.clear(FileLoader.MEDIA_DIR_STORIES, 0).clear(FileLoader.MEDIA_DIR_CACHE, 3).clear(FileLoader.MEDIA_DIR_CACHE, 5);
        if ((bits & KEPT) != 0) {
            final int kept = KeptFiles.count();
            cleaned.size += KeptFiles.clear();
            cleaned.files += kept - KeptFiles.count();
        }
        return cleaned;
    }

    // endregion
}
