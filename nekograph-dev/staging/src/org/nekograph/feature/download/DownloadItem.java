package org.nekograph.feature.download;

import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Cells.Messages.ChatItemType;

import java.util.ArrayList;
import java.util.List;

/** One message with a file. */
public final class DownloadItem {

    public enum State { WAITING, LOADING, PAUSED, FAILED, DONE }

    public final MessageObject message;
    public final long dialogId;
    public final int messageId;
    public int queueId;
    public long position;
    /** when it came into the queue, unix seconds */
    public int added;
    public State state = State.WAITING;
    public long loaded, total;
    /** bytes per second, smoothed */
    public long speed;

    /** The user started this file himself; it goes on when the queue stops. */
    boolean manual;
    /** Whether it is on the disk already is not known yet. */
    boolean checking;
    int attempts;
    long speedTime, speedBytes;
    final MediaFile file;
    /** All that the message had to load when it came into the queue. */
    private final List<String> names = new ArrayList<>();

    DownloadItem(MessageObject message, long dialogId, int queueId, long position) {
        this.message = message;
        this.dialogId = dialogId;
        this.messageId = message.getId();
        this.queueId = queueId;
        this.position = position;
        final List<MediaFile> parts = MediaFile.parts(message);
        file = parts.get(0);
        total = file.size;
        for (MediaFile part : parts) names.add(part.name);
    }

    /** Keeps the part that is already on the phone. */
    void cancel(int account) {
        file.cancel();
        // a file that was stopped before its first byte is cancelled without a word, and its row would keep loading
        org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> {
            if (state == State.LOADING || file.isLoading()) return;
            org.telegram.messenger.NotificationCenter.getInstance(account).postNotificationName(org.telegram.messenger.NotificationCenter.fileLoadFailed, file.name, 1);
        });
    }

    /** Whether m is this message after an edit that gave it another file. A video in several qualities stays the same whichever of them counts as the best. */
    boolean isEditedTo(MessageObject m) {
        // a scheduled message or a quick reply can have the number of this one; an edit keeps the date
        if (m.messageOwner.date != message.messageOwner.date) return false;
        for (MediaFile part : MediaFile.parts(m)) if (names.contains(part.name)) return false;
        return true;
    }

    /** Reads the disk: not on the UI thread. */
    boolean isOnDisk() {
        message.checkMediaExistance(false);
        return message.attachPathExists || message.mediaExists || file.file() != null;
    }

    void progress(long loaded, long total) {
        final long now = android.os.SystemClock.elapsedRealtime();
        if (speedTime == 0 || loaded < speedBytes) {
            speedTime = now;
            speedBytes = loaded;
        } else if (now - speedTime >= 700) {
            final long current = (loaded - speedBytes) * 1000 / (now - speedTime);
            speed = speed == 0 ? current : (speed * 2 + current) / 3;
            speedTime = now;
            speedBytes = loaded;
        }
        this.loaded = loaded;
        if (total > 0) this.total = total;
    }

    public String title() {
        final String name = message.getDocumentName();
        if (!android.text.TextUtils.isEmpty(name)) return name;
        return org.telegram.messenger.LocaleController.getString(message.isPhoto() ? org.telegram.messenger.R.string.AttachPhoto
                : message.isVoice() ? org.telegram.messenger.R.string.AttachAudio
                : message.isRoundVideo() ? org.telegram.messenger.R.string.AttachRound
                : message.isGif() ? org.telegram.messenger.R.string.AttachGif
                : message.isVideo() ? org.telegram.messenger.R.string.AttachVideo : org.telegram.messenger.R.string.AttachDocument);
    }

    void clearSpeed() {
        speed = speedTime = speedBytes = 0;
    }

    /** May this message be queued? A file of its own, nothing protected, nothing that destroys itself. */
    public static boolean canAdd(MessageObject m) {
        if (m == null || m.messageOwner == null || m.contentType != ChatItemType.MESSAGE || m.getId() <= 0 || m.isSending() || m.isSendError() || MessageActions.isApart(m)) return false;
        if (m.isAnyKindOfSticker() || m.isRoundOnce() || m.isVoiceOnce() || m.isSecretMedia() || m.needDrawBluredPreview()) return false;
        if (Protection.forbids(m)) return false;
        // the picture of a link belongs to the text
        if (MessageObject.getMedia(m) instanceof TLRPC.TL_messageMediaWebPage && m.getDocument() == null) return false;
        return MediaFile.of(m).exists();
    }

    public static boolean isMissing(MessageObject m) {
        return !m.attachPathExists && !m.mediaExists;
    }
}
