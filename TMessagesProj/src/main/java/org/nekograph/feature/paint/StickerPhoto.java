package org.nekograph.feature.paint;

import android.graphics.Bitmap;
import android.text.TextUtils;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.ui.ChatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A photo that goes out as a sticker: right before it is sent a small WebP takes its place, which Telegram's own sender knows as one. */
public final class StickerPhoto {

    private static final int SIDE = 512;

    private StickerPhoto() {
    }

    static boolean isAllowed(ChatActivity chat) {
        return chat.getCurrentChat() == null || ChatObject.canSendStickers(chat.getCurrentChat());
    }

    /** What has a text, a price or a time to live stays a photo, because a sticker has none of them. */
    static boolean becomes(ChatActivity chat, MediaController.PhotoEntry photo, VideoEditedInfo moving, boolean asFile) {
        return photo.sticker && !photo.isVideo && moving == null && !asFile && photo.ttl <= 0 && TextUtils.isEmpty(photo.caption) && chat.editingMessageObject == null;
    }

    /** From the editor of a single photo. False: it goes the usual way. */
    public static boolean send(ChatActivity chat, MediaController.PhotoEntry photo, VideoEditedInfo moving, boolean notify, int date, int repeat, boolean asFile, long stars) {
        if (!becomes(chat, photo, moving, asFile)) return false;
        final SendMessagesHelper.SendingMediaInfo info = new SendMessagesHelper.SendingMediaInfo();
        info.path = photo.imagePath != null ? photo.imagePath : photo.path;
        info.sticker = true;
        SendMessagesHelper.prepareSendingMedia(chat.getAccountInstance(), new ArrayList<>(Collections.singletonList(info)), chat.getDialogId(), chat.getReplyMessage(), chat.getThreadMessage(), null,
                chat.getReplyQuote(), false, false, null, notify, date, repeat, 0, false, null, chat.getMessageChatSendParams(), photo.effectId, false, stars, chat.getSendMonoForumPeerId(), chat.getSendMessageSuggestionParams());
        return true;
    }

    /** On the sender's own thread. asItIs: as files, or in the place of a message that is there. */
    public static void make(List<SendMessagesHelper.SendingMediaInfo> media, boolean asItIs) {
        for (SendMessagesHelper.SendingMediaInfo info : media) {
            if (!info.sticker) continue;
            final boolean fits = !asItIs && info.path != null && !info.isVideo && info.videoEditedInfo == null && info.ttl <= 0 && info.stars <= 0 && TextUtils.isEmpty(info.caption);
            final String file = fits ? file(info.path) : null;
            info.sticker = file != null;
            if (file == null) continue;
            info.path = file;
            info.originalPhotoEntry = null;
            info.highQuality = false;
        }
    }

    /** Reads and writes the disk. null when it can not be done. */
    static String file(String picture) {
        if (picture.endsWith(".webp") && SendMessagesHelper.shouldSendWebPAsSticker(picture, null)) return picture;
        final Bitmap small = ImageLoader.loadBitmap(picture, null, SIDE, SIDE, true);
        if (small == null) return null;
        try {
            final File file = File.createTempFile("sticker", ".webp", FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE));
            try (FileOutputStream out = new FileOutputStream(file)) {
                return small.compress(Bitmap.CompressFormat.WEBP, 95, out) ? file.getAbsolutePath() : null;
            }
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        } finally {
            small.recycle();
        }
    }
}
