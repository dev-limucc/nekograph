package org.nekograph.feature.download;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.NotificationCenter;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads files that are not on this phone yet and goes on when each of them is there, has failed or was stopped by the user.
 * A chat that is scrolled or closed does not stop them. All on the UI thread but {@link #keeps}.
 */
public final class FileWait implements NotificationCenter.NotificationCenterDelegate {

    /** A load can end without a word, and the answer to an earlier stop can come late: then it is asked for again. */
    private static final int CHECK = 3000, TRIES = 2;
    private static final Set<FileWait> ALL = ConcurrentHashMap.newKeySet();

    private final int account, priority;
    private final List<MediaFile> files;
    private final Map<String, MediaFile> missing = new ConcurrentHashMap<>();
    private final Map<String, Integer> tries = new HashMap<>();
    private final Runnable done, check = this::check;

    private FileWait(int account, List<MediaFile> files, int priority, Runnable done) {
        this.account = account;
        this.files = files;
        this.priority = priority;
        this.done = done;
    }

    /** What could not be loaded has no {@link MediaFile#file()} when it is done. */
    public static void start(int account, List<MediaFile> files, int priority, Runnable done) {
        final FileWait wait = new FileWait(account, files, priority, done);
        for (MediaFile file : files) if (file.exists() && file.file() == null) wait.missing.put(file.name, file);
        wait.begin();
    }

    /** For files that are known not to be here: reads no disk. */
    static void load(int account, List<MediaFile> missing, int priority, Runnable done) {
        final FileWait wait = new FileWait(account, missing, priority, done);
        for (MediaFile file : missing) wait.missing.put(file.name, file);
        wait.begin();
    }

    private void begin() {
        if (missing.isEmpty()) {
            done.run();
            return;
        }
        ALL.add(this);
        final NotificationCenter center = NotificationCenter.getInstance(account);
        center.addObserver(this, NotificationCenter.fileLoaded);
        center.addObserver(this, NotificationCenter.fileLoadFailed);
        center.addObserver(this, NotificationCenter.appDidLogout);
        DownloadService.update(account);
        for (MediaFile file : new ArrayList<>(missing.values())) file.load(priority);
        AndroidUtilities.runOnUIThread(check, CHECK);
    }

    /** Whether the user waits for one; what is saved by itself needs no service. */
    static boolean isAnyActive() {
        for (FileWait wait : ALL) if (wait.priority >= FileLoader.PRIORITY_HIGH) return true;
        return false;
    }

    public static boolean keeps(int account, String name) {
        for (FileWait wait : ALL) if (wait.account == account && wait.missing.containsKey(name)) return true;
        return false;
    }

    /** The user does not want this file any more. */
    static void stop(int account, String name) {
        for (FileWait wait : ALL) if (wait.account == account) wait.remove(name);
    }

    private void remove(String name) {
        if (missing.remove(name) != null && missing.isEmpty()) finish();
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.appDidLogout) {
            missing.clear();
            finish();
            return;
        }
        if (!(args[0] instanceof String) || !missing.containsKey((String) args[0])) return;
        final String name = (String) args[0];
        if (id == NotificationCenter.fileLoaded) {
            if (args.length > 1 && args[1] instanceof File) for (MediaFile file : files) if (name.equals(file.name)) file.loaded = (File) args[1];
            remove(name);
        } else if ((Integer) args[1] < 0) {
            remove(name); // the disk is full
        }
    }

    private void check() {
        for (MediaFile file : missing.values()) {
            if (file.isLoading()) continue;
            if (tries.merge(file.name, 1, Integer::sum) > TRIES) missing.remove(file.name);
            else file.load(priority);
        }
        if (missing.isEmpty()) finish();
        else AndroidUtilities.runOnUIThread(check, CHECK);
    }

    private void finish() {
        if (!ALL.remove(this)) return;
        AndroidUtilities.cancelRunOnUIThread(check);
        final NotificationCenter center = NotificationCenter.getInstance(account);
        center.removeObserver(this, NotificationCenter.fileLoaded);
        center.removeObserver(this, NotificationCenter.fileLoadFailed);
        center.removeObserver(this, NotificationCenter.appDidLogout);
        DownloadService.update(account);
        done.run();
    }
}
