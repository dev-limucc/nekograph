package org.nekograph.feature.kept;

import android.database.Cursor;

import org.nekograph.core.NekoDb;
import org.nekograph.core.OpenChats;
import org.nekograph.core.Setting;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Copies of the files of deleted messages: the server does not have them any more, and Telegram's own folders get emptied. All on {@link MediaFile#disk}. */
public final class KeptFiles {

    public static final Setting on = Setting.toggle("keep_deleted_files", R.string.NekoKeepFiles, true).wasOff().info(R.string.NekoKeepFilesInfo).when(Kept.deleted::on).keywords("media photo video copy storage");
    private static final long ONE_MAX = 150L << 20, ALL_MAX = 500L << 20, FREE_MIN = 200L << 20;

    /** One copy; it is called user_chat_message_file, the last as Telegram calls the file. */
    private static final class Copy {
        private static final String NAME = "\\d+_-?\\d+_\\d+_.+";
        final File file;
        final long dialog, time;
        final int message;
        final String name;

        Copy(File file) {
            final String[] parts = file.getName().split("_", 4);
            this.file = file;
            dialog = Long.parseLong(parts[1]);
            message = Integer.parseInt(parts[2]);
            name = parts[3];
            time = file.lastModified();
        }
    }

    private KeptFiles() {
    }

    private static File folder() {
        return new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), "kept");
    }

    private static String start(long user, long dialog) {
        return user + "_" + (dialog == 0 ? "" : dialog + "_");
    }

    /** The oldest first. */
    private static List<Copy> list(String start) {
        final List<Copy> copies = new ArrayList<>();
        final File[] files = folder().listFiles((dir, name) -> name.startsWith(start) && name.matches(Copy.NAME));
        if (files == null) return copies;
        for (File file : files) copies.add(new Copy(file));
        Collections.sort(copies, (a, b) -> Long.compare(a.time, b.time));
        return copies;
    }

    // region keep

    static boolean fits(long size, long free) {
        return size > 0 && size <= ONE_MAX && free - size >= FREE_MIN;
    }

    /** From this one on they fit in together. The sizes are in the order of age, the oldest first. */
    static int firstThatStays(List<Long> sizes) {
        long all = 0;
        for (int i = sizes.size() - 1; i >= 0; i--) {
            all += sizes.get(i);
            if (all > ALL_MAX) return i + 1;
        }
        return 0;
    }

    /** The oldest message first. What is not on this phone yet cannot be kept. */
    static void save(int account, List<TLRPC.Message> messages) {
        if (!on.on()) return;
        final long user = UserConfig.getInstance(account).getClientUserId();
        MediaFile.disk.postRunnable(() -> {
            final List<File> files = new ArrayList<>();
            final List<String> names = new ArrayList<>();
            for (TLRPC.Message m : messages) {
                for (MediaFile part : MediaFile.parts(new MessageObject(account, m, false, false))) {
                    final File file = part.isLocked() ? null : part.file();
                    if (file == null || file.length() > ONE_MAX) continue;
                    files.add(file);
                    names.add(start(user, m.dialog_id) + m.id + "_" + part.name);
                }
            }
            if (!files.isEmpty()) save(files, names);
        });
    }

    /** The oldest copies go only for new ones that are there. */
    static void save(List<File> files, List<String> names) {
        final File folder = folder();
        try {
            if (folder.mkdirs()) new File(folder, ".nomedia").createNewFile();
        } catch (Exception e) {
            FileLog.e(e);
        }
        final Deque<File> old = new ArrayDeque<>();
        long all = 0;
        for (Copy copy : list("")) {
            old.add(copy.file);
            all += copy.file.length();
        }
        final List<Long> sizes = new ArrayList<>();
        for (File file : files) sizes.add(file.length());
        for (int i = firstThatStays(sizes); i < files.size(); i++) {
            final long size = sizes.get(i);
            if (!copy(files.get(i), new File(folder, names.get(i)), Math.max(0, all + size - ALL_MAX))) continue;
            all += size;
            while (all > ALL_MAX && !old.isEmpty()) {
                final File oldest = old.remove();
                all -= oldest.length();
                oldest.delete();
            }
        }
    }

    /** freed: so much space is given back right after it. */
    private static boolean copy(File from, File to, long freed) {
        if (!fits(from.length(), to.getParentFile().getUsableSpace() + freed)) return false;
        final boolean done = AndroidUtilities.copyFileSafe(from, to);
        if (!done) to.delete();
        return done;
    }

    // endregion
    // region put back

    /** A cleaned cache has taken the files away: they go back to where Telegram looks for them. dialog 0: of all chats. */
    static void putBack(int account, long dialog) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        MediaFile.disk.postRunnable(() -> {
            final List<Copy> copies = list(start(user, dialog));
            if (!copies.isEmpty()) NekoDb.queue.postRunnable(() -> {
                final Map<Copy, TLRPC.Message> messages = messages(user, copies);
                MediaFile.disk.postRunnable(() -> putBack(account, copies, messages));
            });
        });
    }

    private static Map<Copy, TLRPC.Message> messages(long user, List<Copy> copies) {
        final Map<Copy, TLRPC.Message> messages = new HashMap<>();
        for (Copy copy : copies) {
            try (Cursor c = NekoDb.db().rawQuery("SELECT data FROM kept_message WHERE user_id=" + user + " AND dialog_id=" + copy.dialog + " AND msg_id=" + copy.message + " AND kind=1 AND data IS NOT NULL", null)) {
                final TLRPC.Message m = c.moveToFirst() ? NekoDb.unpack(c.getBlob(0), copy.dialog) : null;
                if (m != null) messages.put(copy, m);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return messages;
    }

    private static void putBack(int account, List<Copy> copies, Map<Copy, TLRPC.Message> messages) {
        final Set<String> back = new HashSet<>();
        for (Copy copy : copies) {
            final TLRPC.Message m = messages.get(copy);
            // only the bin is left of its message
            if (m == null) copy.file.delete();
            else if (isBack(copy, new MessageObject(account, m, false, false))) back.add(start(copy.dialog, copy.message));
        }
        if (back.isEmpty()) return;
        AndroidUtilities.runOnUIThread(() -> {
            final Predicate<MessageObject> changed = m -> m.messageOwner != null && back.contains(start(m.getDialogId(), m.getRealId()));
            for (MessageObject m : OpenChats.find(account, changed)) m.checkMediaExistance(false);
            OpenChats.redraw(account, changed);
        });
    }

    private static boolean isBack(Copy copy, MessageObject m) {
        for (MediaFile part : MediaFile.parts(m)) {
            if (!copy.name.equals(part.name) || part.file() != null) continue;
            final File place = part.place(), folder = place == null ? null : place.getParentFile();
            return folder != null && (folder.isDirectory() || folder.mkdirs()) && copy(copy.file, place, 0);
        }
        return false;
    }

    // endregion
    // region delete

    /** He has deleted the file himself: the copy must not bring it back. */
    public static void delete(MessageObject m) {
        if (Kept.isDeleted(m)) delete(UserConfig.getInstance(m.currentAccount).getClientUserId(), m.getDialogId(), Collections.singleton(m.getRealId()));
    }

    /** ids null: of the whole chat. */
    static void delete(long user, long dialog, Set<Integer> ids) {
        MediaFile.disk.postRunnable(() -> {
            for (Copy copy : list(start(user, dialog))) if (ids == null || ids.contains(copy.message)) copy.file.delete();
        });
    }

    /** Of all accounts, on the thread of the storage page. */
    public static int count() {
        return list("").size();
    }

    /** Of all accounts, on the thread of the storage page. @return how much space that has freed */
    public static long clear() {
        long freed = 0;
        for (Copy copy : list("")) {
            final long size = copy.file.length();
            if (copy.file.delete()) freed += size;
        }
        return freed;
    }

    // endregion
}
