package org.nekograph.feature.send;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.nekograph.core.Setting;
import org.nekograph.design.Notes;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.ChatAttachAlert;
import org.telegram.ui.Components.ChatAttachAlertPhotoLayout;
import org.telegram.utils.settings.SharedSettings;

import java.util.ArrayList;
import java.util.List;

/** The chosen video of the gallery page goes as a round one: the middle of its picture, the user's cut or the first minute. */
public final class RoundFromVideo {

    public static final Setting on = Setting.toggle("attach_round_video", R.string.NekoRoundFromVideo, true).info(R.string.NekoRoundFromVideoInfo).keywords("circle convert кружок");

    /** Id of the entry in the menu of the gallery page; Telegram's own begin with 0. */
    public static final int ENTRY = -20;

    /** Telegram's limit for round videos, in microseconds. */
    private static final long LONGEST = 60_000_000;
    private static final int SOUND_BITRATE = 64_000;
    private static final int VIEW_ONCE = 0x7FFFFFFF;

    private RoundFromVideo() {
    }

    public static boolean isOffered(ChatAttachAlert sheet) {
        return chosen(sheet) != null;
    }

    /** The only chosen thing, when it is a video that can be a round one here; else null. */
    private static MediaController.PhotoEntry chosen(ChatAttachAlert sheet) {
        if (!on.on() || !(sheet.baseFragment instanceof ChatActivity) || sheet.isPhotoPicker || sheet.restrictEphemeralMessageTypes || sheet.getEditingMessageObject() != null) return null;
        final ChatActivity chat = (ChatActivity) sheet.baseFragment;
        final ArrayList<Object> order = ChatAttachAlertPhotoLayout.selectedPhotosOrder;
        if (chat.chatAttachAlert != sheet || order.size() != 1 || !takesRound(chat)) return null;
        final Object only = ChatAttachAlertPhotoLayout.selectedPhotos.get(order.get(0));
        return only instanceof MediaController.PhotoEntry && canBeRound((MediaController.PhotoEntry) only) ? (MediaController.PhotoEntry) only : null;
    }

    private static boolean takesRound(ChatActivity chat) {
        if (chat.isSecretChat()) return false;
        final TLRPC.UserFull person = chat.getCurrentUserInfo();
        return chat.getCurrentChat() != null ? ChatObject.canSendRoundVideo(chat.getCurrentChat()) : person == null || !person.voice_messages_forbidden;
    }

    /** What is painted on a video fits only its whole picture; a round one knows no price and no timer in seconds. A live photo is no video. */
    private static boolean canBeRound(MediaController.PhotoEntry video) {
        final boolean painted = video.paintPath != null || video.mediaEntities != null && !video.mediaEntities.isEmpty();
        return video.isVideo && !video.isLivePhoto && video.path != null && video.starsAmount == 0 && !painted && (video.ttl == 0 || video.ttl == VIEW_ONCE);
    }

    /** A tap in the menu of the gallery page. @param taken what its camera has taken: Telegram deletes the files that were not sent */
    public static boolean clicked(ChatAttachAlert sheet, int id, List<Object> taken) {
        if (id != ENTRY) return false;
        final MediaController.PhotoEntry video = chosen(sheet);
        if (video == null) {
            refuse(sheet);
            return true;
        }
        final ChatActivity chat = (ChatActivity) sheet.baseFragment;
        final AlertsCreator.ScheduleDatePickerDelegate send = (notify, date, repeat) -> prepare(chat, sheet, video, (info, price) -> {
            leave(chat, sheet, taken);
            final MediaController.PhotoEntry round = new MediaController.PhotoEntry(0, 0, 0, info.originalPath, 0, true, 0, 0, 0);
            round.ttl = video.ttl;
            video.reset();
            chat.sendMedia(round, info, notify, date, repeat, false, price);
        });
        if (chat.isInScheduleMode()) AlertsCreator.createScheduleDatePickerDialog(sheet.getContext(), chat.getDialogId(), send, chat.getResourceProvider());
        else send.didSelectDate(true, 0, 0);
        return true;
    }

    /** It cannot be read, or something was painted on it after it was chosen. */
    private static void refuse(ChatAttachAlert sheet) {
        Notes.over(sheet.getContainer(), sheet.baseFragment.getResourceProvider()).bad(getString(R.string.NekoRoundFromBad));
    }

    /** Reads the video and asks for the price of a paid chat while the sheet is still open: when one of them fails, everything stays as it was. */
    private static void prepare(ChatActivity chat, ChatAttachAlert sheet, MediaController.PhotoEntry video, Utilities.Callback2<VideoEditedInfo, Long> go) {
        if (!chat.checkSlowModeAlert()) return;
        final String path = video.path;
        final VideoEditedInfo edits = video.editedInfo;
        Utilities.globalQueue.postRunnable(() -> {
            final VideoEditedInfo info = round(edits != null ? edits : SendMessagesHelper.createCompressionSettings(path, 0));
            if (info != null) info.originalBitrate = MediaController.getVideoBitrate(path);
            AndroidUtilities.runOnUIThread(() -> {
                if (chat.getParentActivity() == null || sheet.isDismissed() || chosen(sheet) != video) return;
                if (info != null) AlertsCreator.ensurePaidMessageConfirmation(chat.getCurrentAccount(), chat.getDialogId(), 1, price -> go.run(info, price));
                else refuse(sheet);
            });
        });
    }

    /** Closes the sheet as after sending. A round video has no caption: typed words wait in the text field of the chat. */
    private static void leave(ChatActivity chat, ChatAttachAlert sheet, List<Object> taken) {
        final CharSequence typed = sheet.getCommentView().getText();
        if (!TextUtils.isEmpty(typed)) chat.getChatActivityEnterView().setFieldText(typed);
        sheet.dismiss(true);
        ChatAttachAlertPhotoLayout.selectedPhotos.clear();
        ChatAttachAlertPhotoLayout.selectedPhotosOrder.clear();
        taken.clear();
    }

    /** How the video is converted, null when it cannot be read. The sizes are those of the whole picture as it lies in the file, the crop is a square in the middle of what is seen. */
    static VideoEditedInfo round(VideoEditedInfo source) {
        if (source == null || source.originalWidth <= 0 || source.originalHeight <= 0 || source.originalDuration <= 0) return null;
        final int side = SharedSettings.roundVideoOutputResolution.get().getSize();
        final boolean turned = source.rotationValue % 180 != 0;
        final int width = turned ? source.originalHeight : source.originalWidth, height = turned ? source.originalWidth : source.originalHeight;
        final MediaController.CropState crop = source.cropState != null ? source.cropState.clone() : new MediaController.CropState();
        final float square = Math.min(width * crop.cropPw, height * crop.cropPh);
        crop.cropPw = square / width;
        crop.cropPh = square / height;
        crop.transformWidth = crop.transformHeight = side;

        final VideoEditedInfo info = new VideoEditedInfo();
        info.roundVideo = true;
        info.originalPath = source.originalPath;
        info.originalWidth = source.originalWidth;
        info.originalHeight = source.originalHeight;
        info.originalDuration = source.originalDuration;
        info.rotationValue = source.rotationValue;
        info.filterState = source.filterState;
        info.cropState = crop;
        info.resultWidth = (int) Math.ceil(source.originalWidth * side / square);
        info.resultHeight = (int) Math.ceil(source.originalHeight * side / square);
        info.framerate = Math.min(source.framerate, SharedSettings.roundVideoFrameRate.get().getValue());
        info.bitrate = SharedSettings.roundVideoVideoBitrate.get();
        info.volume = source.muted ? 0 : source.volume;

        final long start = Math.max(0, source.startTime), end = source.endTime > 0 ? source.endTime : source.originalDuration;
        info.startTime = source.startTime;
        info.endTime = end - start > LONGEST ? start + LONGEST : source.endTime;
        info.estimatedDuration = Math.min(end - start, LONGEST) / 1000;
        info.estimatedSize = Math.max(1, info.estimatedDuration * (info.bitrate + SOUND_BITRATE) / 8000);
        return info;
    }

    /** Whether it was made here: no camera view waits to become this message. */
    public static boolean isFromGallery(VideoEditedInfo info) {
        return info != null && info.roundVideo && info.cropState != null;
    }
}
