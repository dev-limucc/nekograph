package org.nekograph.feature.download;

import android.net.Uri;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.secretmedia.EncryptedFileInputStream;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.Stories.StoriesController;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** The file of a message or a story: where it is on this phone and how it gets there. */
public final class MediaFile {

    /** Reads and writes whole files, one after another. */
    public static final DispatchQueue disk = new DispatchQueue("nekoFiles");

    /** null for a story */
    public final MessageObject message;
    /** null for a photo */
    public final TLRPC.Document document;
    /** null for a document */
    public final TLRPC.PhotoSize photo;
    /** as FileLoader calls it */
    public final String name;
    public final long size;

    private final int account;
    private final Object source;
    /** What this picture belongs to: a photo, or the document that it stands for. */
    private final TLObject album;
    /** Kept encrypted, because it can be seen only for a while. */
    private final boolean locked;
    /** Where FileLoader has just put it: its table of paths learns that a moment later, of another account never. */
    volatile File loaded;

    private MediaFile(int account, MessageObject message, Object source, TLRPC.Document document, TLObject album, int side) {
        this.account = account;
        this.message = message;
        this.source = source;
        this.document = document;
        this.album = album;
        final ArrayList<TLRPC.PhotoSize> sizes = album instanceof TLRPC.Photo ? ((TLRPC.Photo) album).sizes : album instanceof TLRPC.Document ? ((TLRPC.Document) album).thumbs : null;
        photo = document != null ? null : FileLoader.getClosestPhotoSizeWithSize(sizes, side, false, null, true);
        name = FileLoader.getAttachFileName(document != null ? document : photo);
        size = document != null ? document.size : photo != null ? photo.size : 0;
        locked = message != null && message.shouldEncryptPhotoOrVideo();
    }

    private MediaFile(MessageObject m, TLRPC.Document document, TLRPC.Photo album, int side) {
        this(m.currentAccount, m, m, document, album, side);
    }

    /** The best there is of it. */
    public static MediaFile of(MessageObject m) {
        final TLRPC.MessageMedia media = MessageObject.getMedia(m);
        final TLRPC.Document document = m.isLivePhoto() ? null : m.qualityToSave != null ? m.qualityToSave : m.getDocument();
        if (document != null) return new MediaFile(m, document, null, 0);
        if (media == null || media instanceof TLRPC.TL_messageMediaEmpty) {
            // the picture of "changed the group photo" or of an article is not in the media
            final TLRPC.Message message = m.messageOwner;
            return new MediaFile(m, null, message == null ? null : message.action != null ? message.action.photo : m.getPhoto(), AndroidUtilities.getPhotoSize());
        }
        if (media instanceof TLRPC.TL_messageMediaWebPage) return new MediaFile(m, null, media.webpage == null ? null : media.webpage.photo, AndroidUtilities.getPhotoSize());
        return new MediaFile(m, null, media.photo, AndroidUtilities.getPhotoSize(true));
    }

    /** The best there is; of a video in several qualities the one that is on this phone already. */
    public static MediaFile onPhone(MessageObject m) {
        final MediaFile best = of(m);
        final TLRPC.MessageMedia media = MessageObject.getMedia(m);
        if (best.document == null || m.qualityToSave != null || media == null || media.document == null || media.document == best.document) return best;
        final MediaFile first = new MediaFile(m, media.document, null, 0);
        return best.file() == null && first.file() != null ? first : best;
    }

    /** What moves in a live photo, or null. */
    public static MediaFile moving(MessageObject m) {
        final TLRPC.MessageMedia media = MessageObject.getMedia(m);
        return m.isLivePhoto() && media.document != null ? new MediaFile(m, media.document, null, 0) : null;
    }

    /** The picture that the sender has chosen for a video. */
    public static MediaFile cover(MessageObject m) {
        return new MediaFile(m.currentAccount, null, m, null, m.getVideoCover(), AndroidUtilities.getPhotoSize(true));
    }

    /** The small picture that came with a video. */
    public static MediaFile thumb(MessageObject m) {
        return new MediaFile(m.currentAccount, null, m, null, m.getDocument(), AndroidUtilities.getPhotoSize());
    }

    public static MediaFile of(int account, TL_stories.StoryItem story) {
        final TLRPC.Document video = org.telegram.messenger.utils.tlutils.TLMessageMediaHelper.getDocument(story.media) == null ? null : StoriesController.getStoryVideoDocument(account, story);
        return new MediaFile(account, null, story, video, story.media.photo, Integer.MAX_VALUE);
    }

    /** A sticker or an emoji. @param set what it belongs to: with it the server tells its address again */
    static MediaFile of(int account, TLRPC.Document sticker, Object set) {
        return new MediaFile(account, null, set, sticker, null, 0);
    }

    public boolean exists() {
        return document != null || photo != null;
    }

    /** It can be read only with {@link #open}. */
    public boolean isLocked() {
        return locked;
    }

    /** Reads the disk. null when it is not complete on this phone. */
    public File file() {
        final File own = attached(), last = loaded;
        if (own != null) return own;
        if (last != null && isFull(last)) return last;
        for (File place : places()) if (isFull(place)) return place;
        return null;
    }

    /** Everything of a message that can have been loaded: the best there is, and the original of a video in several qualities or what moves in a live photo. */
    public static List<MediaFile> parts(MessageObject m) {
        final List<MediaFile> parts = new ArrayList<>();
        final TLRPC.MessageMedia media = MessageObject.getMedia(m);
        final MediaFile best = of(m);
        parts.add(best);
        if (media != null && media.document != null && media.document != best.document) parts.add(new MediaFile(m, media.document, null, 0));
        return parts;
    }

    /** The copy that this app has made itself to send it; null when it was sent from a folder of the user. */
    private static File ownCopy(MessageObject m) {
        final String path = m.messageOwner == null ? null : m.messageOwner.attachPath;
        return !TextUtils.isEmpty(path) && path.startsWith(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE).getPath()) ? new File(path) : null;
    }

    /** What the user has sent from own folders is not ours to delete. */
    public static boolean isLoaded(MessageObject m) {
        final File own = ownCopy(m);
        if (own != null && own.isFile()) return true;
        for (MediaFile part : parts(m)) if (!part.locked) for (File place : part.places()) if (place.isFile()) return true;
        return false;
    }

    public static boolean deleteLoaded(MessageObject m) {
        final File own = ownCopy(m);
        boolean gone = own != null && own.isFile() && own.delete();
        if (gone) m.messageOwner.attachPath = "";
        for (MediaFile part : parts(m)) if (!part.locked) for (File place : part.places()) gone |= place.isFile() && place.delete();
        return gone;
    }

    /** Where Telegram looks for it first, or null. Reads the table of paths. */
    public File place() {
        final List<File> places = places();
        return places.isEmpty() ? null : places.get(0);
    }

    private List<File> places() {
        final List<File> places = new ArrayList<>();
        final TLObject file = document != null ? document : photo;
        if (file == null) return places;
        for (int cache = 0; cache < 2; cache++) {
            final File place = FileLoader.getInstance(account).getPathToAttach(file, null, cache == 1, true);
            places.add(place);
            if (locked) places.add(new File(place.getPath() + ".enc"));
        }
        return places;
    }

    /** The file this phone has sent the message with. */
    private File attached() {
        if (message == null || TextUtils.isEmpty(message.messageOwner.attachPath)) return null;
        final TLRPC.MessageMedia media = MessageObject.getMedia(message);
        if (document != null && (media == null || media.document != document || message.isLivePhoto())) return null;
        final File own = new File(message.messageOwner.attachPath);
        return isFull(own) && !AndroidUtilities.isInternalUri(Uri.fromFile(own)) ? own : null;
    }

    private static boolean isFull(File file) {
        return file.isFile() && file.length() > 0;
    }

    /** @param file what {@link #file()} has found */
    public InputStream open(File file) throws Exception {
        if (!locked || !file.getName().endsWith(".enc")) return new FileInputStream(file);
        return new EncryptedFileInputStream(file, new File(FileLoader.getInternalCacheDir(), file.getName() + ".key"));
    }

    void load(int priority) {
        if (message != null) message.loadingCancelled = false;
        // stickers where the panel looks for them
        final int where = locked ? 2 : MessageObject.isAnyKindOfStickerOrEmoji(document) ? 1 : 0;
        if (document != null) FileLoader.getInstance(account).loadFile(document, source, priority, where);
        else if (photo != null) FileLoader.getInstance(account).loadFile(ImageLocation.getForObject(photo, album), source, null, priority, where);
    }

    void cancel() {
        if (document != null) FileLoader.getInstance(account).cancelLoadFile(document);
        else if (photo != null) FileLoader.getInstance(account).cancelLoadFile(photo);
    }

    boolean isLoading() {
        return FileLoader.getInstance(account).isLoadingFile(name);
    }

    /** Whether a load must not be stopped by something that only does not show the file any more. On any thread. */
    public static boolean keeps(int account, String name) {
        return name != null && (FileWait.keeps(account, name) || Downloads.keeps(account, name));
    }

    /** The user has stopped what this message loads, on whatever page. */
    public static void stop(MessageObject m) {
        if (m == null || m.messageOwner == null) return;
        for (MediaFile part : parts(m)) {
            if (!keeps(part.account, part.name)) continue;
            FileWait.stop(part.account, part.name);
            Downloads.stopLoading(part.account, part.name);
        }
    }
}
