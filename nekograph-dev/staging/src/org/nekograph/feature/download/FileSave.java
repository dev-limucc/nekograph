package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.webkit.MimeTypeMap;

import androidx.annotation.RequiresApi;

import org.nekograph.design.Notes;
import org.nekograph.feature.kept.Protection;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.Components.BulletinFactory.FileType;
import org.telegram.ui.Components.PermissionRequest;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Puts files into the folders that every app can open. What is not on this phone yet is loaded first. */
public final class FileSave {

    /** Pictures and videos where the gallery finds them; everything to Download; what can be seen to the gallery, the rest to Download. */
    public enum Place { GALLERY, DOWNLOADS, FITTING }

    /** The numbers are those of MediaController.saveFile. */
    private static final int PICTURES = 0, MOVIES = 1, DOWNLOAD = 2, MUSIC = 3;
    private static final String[] FOLDERS = {Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_MOVIES, Environment.DIRECTORY_DOWNLOADS, Environment.DIRECTORY_MUSIC};
    private static final String UNKNOWN_KIND = "application/octet-stream";
    /** Our folder in each of them. */
    private static final String OURS = "Telegram";
    /** In letters: the file system counts 255 bytes, most letters outside of English have two, and a number may follow. */
    private static final int LONGEST_NAME = 120;
    /** Copying more than this takes so long that it is announced. */
    private static final long BIG = 30 << 20;
    /** What is saved right now: a second tap does not make a second file. */
    private static final Set<String> RUNNING = new HashSet<>();

    interface Content {
        void write(OutputStream out) throws Exception;
    }

    private static final class Item {
        final MediaFile file, moving;
        final int folder;
        final String name, kind;

        Item(MediaFile file, MediaFile moving, int folder, String name, String kind) {
            this.file = file;
            this.moving = moving;
            this.folder = folder;
            this.name = name;
            this.kind = kind;
        }

        Item named(String name) {
            return new Item(file, moving, folder, name, kind);
        }

        /** @return the folder it is in now, -1 when it could not be saved */
        int save() {
            final File from = file.file(), video = moving == null ? null : moving.file();
            if (from == null) return -1;
            if (video != null && write(folder, name, kind, out -> MediaController.writeMotionPhoto(from, video, out, null)) != null) return folder;
            final Content content = out -> {
                try (InputStream in = file.open(from)) {
                    copy(in, out);
                }
            };
            if (write(folder, name, kind, content) != null) return folder;
            return folder != DOWNLOAD && write(DOWNLOAD, name, kind, content) != null ? DOWNLOAD : -1;
        }
    }

    private FileSave() {
    }

    /** Not what has a timer or is seen once, unless the user keeps such media; never that of secret chats, never what is paid for. */
    public static boolean can(MessageObject m) {
        if (m == null || m.messageOwner == null || !m.isSent() || m.isSponsored() || m.isAnyKindOfSticker()) return false;
        final TLRPC.MessageMedia media = m.messageOwner.media;
        if (media == null || media != MessageObject.getMedia(m)) return false;
        if (media instanceof TLRPC.TL_messageMediaWebPage) {
            if (media.webpage == null || !(media.webpage.document instanceof TLRPC.TL_document)) return false;
        } else if ((media.photo == null || media.photo instanceof TLRPC.TL_photoEmpty) && (media.document == null || media.document instanceof TLRPC.TL_documentEmpty)) {
            return false;
        }
        final boolean secret = DialogObject.isEncryptedDialog(m.getDialogId());
        if (media.ttl_seconds != 0 || secret && m.messageOwner.ttl > 0 || m.needDrawBluredPreview()) return Protection.allowsOnce(m.getDialogId());
        return !Protection.forbids(m);
    }

    public static boolean canAll(List<MessageObject> messages) {
        for (MessageObject m : messages) if (!can(m)) return false;
        return !messages.isEmpty();
    }

    public static boolean isSeen(MessageObject m) {
        return m.isPhoto() || m.isVideo() || m.isRoundVideo() || m.isGif();
    }

    /** @return false when one of them cannot be saved */
    public static boolean save(List<MessageObject> messages, Place place, Notes notes) {
        if (!canAll(messages)) return false;
        save(messages.get(0).currentAccount, items(messages, place), notes, null);
        return true;
    }

    /** Only one that its folder does not have yet. A name of its own says nothing: other files can have it too. */
    public static void saveOnce(MessageObject message, Notes notes) {
        final Item item = items(Collections.singletonList(message), Place.FITTING).get(0);
        final boolean named = item.folder >= DOWNLOAD && !FileLoader.getDocumentFileName(item.file.document).isEmpty();
        MediaFile.disk.postRunnable(() -> {
            final boolean there = !named && isThere(item.folder, item.name);
            AndroidUtilities.runOnUIThread(() -> {
                if (there) notes.ended(true);
                else save(message.currentAccount, Collections.singletonList(item), notes, null);
            });
        });
    }

    /** The ending stays: Android adds one of its own to a name that does not fit the kind. @return null when nothing is left of the name */
    public static String named(String text, String old) {
        final String ending = old.lastIndexOf('.') > 0 ? old.substring(old.lastIndexOf('.')) : "";
        String name = FileLoader.fixFileName(text);
        if (name.regionMatches(true, name.length() - ending.length(), ending, 0, ending.length())) name = name.substring(0, name.length() - ending.length());
        name = name.substring(0, Math.min(name.length(), Math.max(1, LONGEST_NAME - ending.length()))).trim();
        return name.isEmpty() || name.startsWith(".") ? null : name + ending;
    }

    /** A picture of a video, for the gallery. */
    public static void savePicture(MessageObject video, MediaFile picture) {
        final String kind = "image/jpeg";
        save(video.currentAccount, Collections.singletonList(new Item(picture, null, PICTURES, newName("jpg", kind, video.messageOwner.date * 1000L, Math.abs(video.getRealId())), kind)), Notes.HERE, null);
    }

    /** The name that the file of this message gets in the folder. */
    public static String name(MessageObject message, Place place) {
        return items(Collections.singletonList(message), place).get(0).name;
    }

    /** @return false when nothing is left of the name */
    public static boolean saveAs(MessageObject message, Place place, String text, Notes notes) {
        final Item item = items(Collections.singletonList(message), place).get(0);
        final String name = named(text, item.name);
        if (name == null) return false;
        save(message.currentAccount, Collections.singletonList(item.named(name)), notes, null);
        return true;
    }

    public static boolean save(int account, TL_stories.StoryItem story, Notes notes) {
        final Item item = item(account, story);
        if (item == null) return false;
        save(account, Collections.singletonList(item), notes, null);
        return true;
    }

    /** Says nothing, and leaves a story alone that is in the gallery already. */
    public static void saveOnce(int account, TL_stories.StoryItem story) {
        final Item item = item(account, story);
        if (item != null) MediaFile.disk.postRunnable(() -> {
            if (!isThere(item.folder, item.name)) AndroidUtilities.runOnUIThread(() -> save(account, Collections.singletonList(item), Notes.NONE, null));
        });
    }

    private static Item item(int account, TL_stories.StoryItem story) {
        if (story == null || story.media == null) return null;
        final MediaFile file = MediaFile.of(account, story);
        if (!file.exists()) return null;
        final String kind = file.document == null ? "image/jpeg" : "video/mp4";
        return new Item(file, null, file.document == null ? PICTURES : MOVIES, newName(extension(file, kind), kind, story.date * 1000L, story.id), kind);
    }

    /** For the official lists, which tell the user themselves how many were saved. */
    public static void save(List<MessageObject> messages, Utilities.Callback<Integer> saved) {
        final List<MessageObject> files = new ArrayList<>();
        for (MessageObject m : messages) if (m != null && MediaFile.of(m).exists()) files.add(m);
        if (!files.isEmpty()) save(files.get(0).currentAccount, items(files, Place.DOWNLOADS), Notes.HERE, saved);
    }

    /** For MediaController.saveFile. @return where it is now, or null */
    public static Uri save(int type, File from, String name) {
        final String known = kind(from.getName(), type == PICTURES ? "image/jpeg" : type == MOVIES ? "video/mp4" : UNKNOWN_KIND);
        // the table of music refuses every other kind
        final String kind = type == MUSIC && !known.startsWith("audio/") ? "audio/mpeg" : known;
        final int folder = type > MOVIES ? type : kind.startsWith("image/") ? PICTURES : kind.startsWith("video/") ? MOVIES : DOWNLOAD;
        final long now = System.currentTimeMillis();
        final String called = !TextUtils.isEmpty(name) ? name : folder > MOVIES ? from.getName() : newName(FileLoader.getFileExtension(from), kind, now, (int) (now % 1000));
        return write(folder, called, kind, out -> {
            try (InputStream in = new FileInputStream(from)) {
                copy(in, out);
            }
        });
    }

    /** What is made here, for Download/Telegram or a folder in it. @return where it is now, or null */
    static Uri make(String inside, String name, Content content) {
        return write(DOWNLOAD, inside, name, kind(name, UNKNOWN_KIND), content);
    }

    private static List<Item> items(List<MessageObject> messages, Place place) {
        final List<Item> items = new ArrayList<>();
        for (MessageObject m : messages) {
            final MediaFile file = MediaFile.onPhone(m);
            final String own = file.document == null ? "" : FileLoader.getDocumentFileName(file.document);
            final String kind = file.document == null ? "image/jpeg" : kind(own, TextUtils.isEmpty(file.document.mime_type) ? UNKNOWN_KIND : file.document.mime_type);
            // a quality is chosen in the viewer, which says that it goes to the gallery
            final boolean gallery = place == Place.GALLERY || place == Place.FITTING && isSeen(m) || m.qualityToSave != null;
            m.qualityToSave = null;
            final int folder = m.isMusic() ? MUSIC : !gallery ? DOWNLOAD : kind.startsWith("image/") ? PICTURES : kind.startsWith("video/") ? MOVIES : DOWNLOAD;
            final String extension = extension(file, kind), song = m.isMusic() ? songName(m, extension) : "";
            final String name = !own.isEmpty() && folder >= DOWNLOAD ? own : !song.isEmpty() ? song : newName(extension, kind, m.messageOwner.date * 1000L, Math.abs(m.getRealId()));
            // Android adds an ending of its own when the name does not fit the kind
            items.add(new Item(file, MediaFile.moving(m), folder, name, folder == DOWNLOAD && !own.isEmpty() ? kind(own, UNKNOWN_KIND) : kind));
        }
        return items;
    }

    private static void save(int account, List<Item> items, Notes notes, Utilities.Callback<Integer> saved) {
        whenAllowed(() -> start(account, items, notes, saved));
    }

    /** Before Android 10 the user has to allow it first. */
    public static void whenAllowed(Runnable write) {
        if (Build.VERSION.SDK_INT >= 29) write.run();
        else PermissionRequest.ensurePermission(R.raw.permission_request_folder, R.string.PermissionStorageWithHint, Manifest.permission.WRITE_EXTERNAL_STORAGE, granted -> {
            if (granted) write.run();
        });
    }

    private static void start(int account, List<Item> items, Notes notes, Utilities.Callback<Integer> saved) {
        final List<MediaFile> files = new ArrayList<>();
        final StringBuilder what = new StringBuilder().append(account);
        for (Item item : items) {
            files.add(item.file);
            if (item.moving != null) files.add(item.moving);
            what.append(' ').append(item.folder).append(item.file.name);
        }
        if (!RUNNING.add(what.toString())) {
            notes.ended(false);
            return;
        }
        boolean here = true;
        long size = 0;
        for (MediaFile file : files) {
            here &= file.file() != null;
            size += file.size;
        }
        if (!here) notes.loading(R.string.NekoSaveLoading);
        else if (size > BIG) notes.loading(R.string.NekoSaveBig);
        FileWait.start(account, files, notes == Notes.NONE ? FileLoader.PRIORITY_NORMAL : FileLoader.PRIORITY_HIGH, () -> MediaFile.disk.postRunnable(() -> {
            final int[] counts = new int[FOLDERS.length];
            for (Item item : items) {
                final int folder = item.save();
                if (folder >= 0) counts[folder]++;
            }
            AndroidUtilities.runOnUIThread(() -> {
                RUNNING.remove(what.toString());
                tell(counts, items.size(), notes, saved);
            });
        }));
    }

    private static void tell(int[] counts, int all, Notes notes, Utilities.Callback<Integer> saved) {
        int count = 0, places = 0;
        for (int i = 0; i < counts.length; i++) {
            count += counts[i];
            if (counts[i] > 0) places |= 1 << i;
        }
        if (saved != null) saved.run(count);
        if (count < all) {
            notes.bad(all == 1 ? getString(R.string.NekoSaveFailed) : formatString(R.string.NekoSaveSome, all - count, all));
            return;
        }
        if (saved != null) return;
        final FileType kind = kind(places, count == 1);
        if (kind == null) notes.good(formatString(R.string.NekoSaved, count));
        else notes.saved(kind, count);
    }

    /** null for a mix that has no official note */
    private static FileType kind(int places, boolean one) {
        switch (places) {
            case 1 << PICTURES:
                return one ? FileType.PHOTO : FileType.PHOTOS;
            case 1 << MOVIES:
                return one ? FileType.VIDEO : FileType.VIDEOS;
            case 1 << PICTURES | 1 << MOVIES:
                return FileType.MEDIA;
            case 1 << MUSIC:
                return one ? FileType.AUDIO : FileType.AUDIOS;
            case 1 << DOWNLOAD:
                return one ? FileType.UNKNOWN : FileType.UNKNOWNS;
        }
        return null;
    }

    private static String kind(String name, String other) {
        final String known = MimeTypeMap.getSingleton().getMimeTypeFromExtension(FileLoader.getFileExtension(new File(name)).toLowerCase(Locale.US));
        return known == null ? other : known;
    }

    /** "" when the song has no title */
    private static String songName(MessageObject m, String extension) {
        final String by = m.getMusicAuthor(false), title = m.getMusicTitle(false);
        final String name = TextUtils.isEmpty(title) ? "" : FileLoader.fixFileName(TextUtils.isEmpty(by) ? title : by + " - " + title);
        return TextUtils.isEmpty(name) ? "" : TextUtils.isEmpty(extension) ? name : name + "." + extension;
    }

    static String extension(MediaFile file, String kind) {
        final String known = FileLoader.getFileExtension(new File(file.name));
        return known.equals(file.name) ? MimeTypeMap.getSingleton().getExtensionFromMimeType(kind) : known;
    }

    /** @param time when it was sent */
    private static String newName(String extension, String kind, long time, int number) {
        final String what = kind.startsWith("image/") ? "IMG_" : kind.startsWith("video/") ? "VID_" : kind.startsWith("audio/") ? "voice_" : "file_";
        return what + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date(time)) + "_" + number + (TextUtils.isEmpty(extension) ? "" : "." + extension);
    }

    static void copy(InputStream in, OutputStream out) throws Exception {
        final byte[] part = new byte[1 << 16];
        for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
    }

    private static boolean isThere(int folder, String name) {
        if (Build.VERSION.SDK_INT < 29) return new File(place(folder, OURS), name).exists();
        try (Cursor found = ApplicationLoader.applicationContext.getContentResolver().query(collection(folder), new String[]{MediaStore.MediaColumns._ID}, MediaStore.MediaColumns.DISPLAY_NAME + " = ?", new String[]{name}, null)) {
            return found != null && found.moveToFirst();
        } catch (RuntimeException e) {
            FileLog.e(e);
            return false;
        }
    }

    private static File place(int folder, String inside) {
        return new File(Environment.getExternalStoragePublicDirectory(FOLDERS[folder]), inside);
    }

    private static Uri write(int folder, String name, String kind, Content content) {
        return write(folder, "", name, kind, content);
    }

    /** @param inside a folder in ours, "" for ours */
    private static Uri write(int folder, String inside, String name, String kind, Content content) {
        final String place = inside.isEmpty() ? OURS : OURS + "/" + inside;
        return Build.VERSION.SDK_INT >= 29 ? insert(folder, place, name, kind, content) : create(folder, place, name, content);
    }

    /** Other apps see the file when it is complete; a failed one leaves nothing. */
    @RequiresApi(29)
    private static Uri insert(int folder, String inside, String name, String kind, Content content) {
        final ContentResolver resolver = ApplicationLoader.applicationContext.getContentResolver();
        final ContentValues row = new ContentValues();
        row.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        row.put(MediaStore.MediaColumns.MIME_TYPE, kind);
        row.put(MediaStore.MediaColumns.RELATIVE_PATH, FOLDERS[folder] + "/" + inside);
        row.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri file = null;
        try {
            file = resolver.insert(collection(folder), row);
            if (file == null) return null;
            try (OutputStream out = resolver.openOutputStream(file)) {
                content.write(out);
            }
            if (show(resolver, file, name)) return file;
        } catch (Exception e) {
            FileLog.e(e);
        }
        if (file != null) resolver.delete(file, null, null);
        return null;
    }

    /** The phone can still list a file of this name that is long gone, and refuses the name: then it gets a number. */
    @RequiresApi(29)
    private static boolean show(ContentResolver resolver, Uri file, String name) {
        final ContentValues row = new ContentValues();
        row.put(MediaStore.MediaColumns.IS_PENDING, 0);
        for (int i = 1; ; i++) {
            try {
                return resolver.update(file, row, null, null) > 0;
            } catch (RuntimeException e) {
                if (i == 20) throw e;
                row.put(MediaStore.MediaColumns.DISPLAY_NAME, numbered(name, i));
            }
        }
    }

    private static String numbered(String name, int i) {
        final int dot = name.lastIndexOf('.') < 0 ? name.length() : name.lastIndexOf('.');
        return name.substring(0, dot) + " (" + i + ")" + name.substring(dot);
    }

    @RequiresApi(29)
    private static Uri collection(int folder) {
        final String volume = MediaStore.VOLUME_EXTERNAL_PRIMARY;
        return folder == PICTURES ? MediaStore.Images.Media.getContentUri(volume)
                : folder == MOVIES ? MediaStore.Video.Media.getContentUri(volume)
                : folder == MUSIC ? MediaStore.Audio.Media.getContentUri(volume) : MediaStore.Downloads.getContentUri(volume);
    }

    private static Uri create(int folder, String inside, String name, Content content) {
        final File place = place(folder, inside);
        place.mkdirs();
        File file = new File(place, name);
        for (int i = 1; file.exists(); i++) file = new File(place, numbered(name, i));
        try (OutputStream out = new FileOutputStream(file)) {
            content.write(out);
        } catch (Exception e) {
            FileLog.e(e);
            file.delete();
            return null;
        }
        AndroidUtilities.addMediaToGallery(file);
        return Uri.fromFile(file);
    }
}
