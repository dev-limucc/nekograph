package org.nekograph.feature.send;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.util.Log;
import android.view.View;

import org.nekograph.Proof;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatAttachAlertPhotoLayout;
import org.telegram.utils.settings.SharedSettings;

import java.io.File;
import java.nio.ByteBuffer;

/** A video of the gallery goes as a round one: how it is cut, when it is offered, and what really comes out of clips that are made here. A group of the user's own is open. */
public final class RoundTest {

    private static final int WIDTH = 640, HEIGHT = 360, SQUARE = (WIDTH - HEIGHT) / 2;
    /** Brightness and colour of what is painted: red, blue, white, grey. */
    private static final int[][] PAINT = {{82, 90, 240}, {41, 240, 110}, {235, 128, 128}, {90, 128, 128}};

    /** Brightness or colour of one point. */
    private interface Painter {
        int at(int plane, int x, int y);
    }

    private interface Maker {
        void make() throws Exception;
    }

    private RoundTest() {
    }

    public static String run() {
        final ChatActivity chat = Proof.chat();
        final File[] clips = new File[2];
        final Thread maker = maker(() -> {
            clips[0] = clip("made_up_long.mp4", WIDTH, HEIGHT, 65, 4, 0, RoundTest::halves);
            clips[1] = clip("made_up_turned.mp4", WIDTH, HEIGHT, 4, 15, 90, RoundTest::halves);
        });
        final MessageObject[] sent = new MessageObject[2];
        return new Proof("round")
                .then(0, () -> {
                    maker.start();
                    table();
                    open(chat);
                })
                .then(1500, () -> offers(chat))
                .until(40_000, () -> !maker.isAlive())
                .then(0, () -> {
                    chat.chatAttachAlert.getCommentView().setText("made up words");
                    send(chat, clips[0], null);
                })
                .until(15_000, () -> (sent[0] = newest(chat, null)) != null)
                .until(2000, () -> !chat.chatAttachAlert.isShowing())
                .then(0, () -> {
                    Proof.that(sent[0] != null && sent[0].isRoundVideo(), "the chosen video stands in the chat as a round one", sent[0]);
                    Proof.that(!chat.chatAttachAlert.isShowing() && ChatAttachAlertPhotoLayout.selectedPhotosOrder.isEmpty(), "the sheet is closed, nothing is chosen any more", ChatAttachAlertPhotoLayout.selectedPhotosOrder);
                    Proof.that("made up words".contentEquals(String.valueOf(chat.getChatActivityEnterView().getFieldText())), "the typed words wait in the text field", chat.getChatActivityEnterView().getFieldText());
                    chat.getChatActivityEnterView().setFieldText("");
                })
                .until(60_000, () -> isMade(sent[0]))
                .then(0, () -> {
                    check("65 seconds, lying", sent[0], 60, true);
                    open(chat);
                })
                .then(1500, () -> send(chat, clips[1], cut(clips[1])))
                .until(15_000, () -> (sent[1] = newest(chat, sent[0])) != null)
                .until(40_000, () -> isMade(sent[1]))
                .then(0, () -> check("turned by 90 degrees, cut from 1.0 to 2.5", sent[1], 1.5, false))
                .run();
    }

    /** A large video with stripes of two points becomes a round one twice: with one point of it for each new one, as on a slow phone, and with all of them. */
    public static String lines() {
        final ChatActivity chat = Proof.chat();
        final File[] clip = new File[1];
        final Thread maker = maker(() -> clip[0] = clip("made_up_lines.mp4", 1920, 1080, 1, 5, 0, (plane, x, y) -> plane > 0 ? 128 : x % 4 < 2 ? 235 : 16));
        final MessageObject[] sent = new MessageObject[2];
        final Proof proof = new Proof("lines").then(0, maker::start).until(30_000, () -> !maker.isAlive());
        for (int i = 0; i < 2; i++) {
            final int n = i;
            proof.then(0, () -> {
                SharedConfig.overrideDevicePerformanceClass(n == 0 ? SharedConfig.PERFORMANCE_CLASS_AVERAGE : SharedConfig.PERFORMANCE_CLASS_HIGH);
                open(chat);
            }).then(1500, () -> send(chat, clip[0], null)).until(15_000, () -> (sent[n] = newest(chat, sent[0])) != null).until(30_000, () -> isMade(sent[n]));
        }
        return proof.then(0, () -> {
            SharedConfig.overrideDevicePerformanceClass(-1);
            final int plain = unrest(sent[0]), fine = unrest(sent[1]);
            Proof.that(plain > 20 && fine * 3 < plain * 2, "fine stripes of a large video become an even grey, not coarse stripes", "one point " + plain + ", all points " + fine);
        }).run();
    }

    /** How far the points in the middle row lie from their mean. */
    private static int unrest(MessageObject sent) throws Exception {
        final Bitmap frame = frame(sent.messageOwner.attachPath);
        final int[] row = new int[frame.getWidth() / 2];
        frame.getPixels(row, 0, row.length, row.length / 2, frame.getHeight() / 2, row.length, 1);
        int sum = 0, far = 0;
        for (int pixel : row) sum += Color.green(pixel);
        for (int pixel : row) far += Math.abs(Color.green(pixel) - sum / row.length);
        return far / row.length;
    }

    private static Bitmap frame(String path) throws Exception {
        final MediaMetadataRetriever reader = new MediaMetadataRetriever();
        reader.setDataSource(path);
        final Bitmap frame = reader.getFrameAtTime(500_000, MediaMetadataRetriever.OPTION_CLOSEST);
        reader.release();
        return frame;
    }

    private static Thread maker(Maker clips) {
        return new Thread(() -> {
            try {
                clips.make();
            } catch (Throwable e) {
                Proof.that(false, "clips are made", Log.getStackTraceString(e));
            }
        });
    }

    private static void open(ChatActivity chat) throws Exception {
        ((View) SaveTest.field(chat.getChatActivityEnterView(), "attachButton")).performClick();
    }

    /** File, rotation, own crop, cut, and what must come out. */
    private static void table() {
        fits("lying, 10 s", video(1920, 1080, 0, 10), 1080, 0, 10);
        fits("standing", video(1080, 1920, 0, 10), 1080, 0, 10);
        fits("turned by 90", video(1920, 1080, 90, 10), 1080, 0, 10);
        fits("turned by 270", video(1920, 1080, 270, 10), 1080, 0, 10);
        fits("upside down", video(1280, 720, 180, 10), 720, 0, 10);
        fits("200 s without a cut: the first minute", video(1920, 1080, 0, 200), 1080, 0, 60);
        final VideoEditedInfo cut = video(1920, 1080, 0, 200);
        cut.startTime = 5_000_000;
        cut.endTime = 20_000_000;
        fits("the user's cut", cut, 1080, 5, 15);
        cut.endTime = 150_000_000;
        fits("a cut of 145 s: its first minute", cut, 1080, 5, 60);
        final VideoEditedInfo own = video(1920, 1080, 0, 10);
        own.cropState = new MediaController.CropState();
        own.cropState.cropPw = .5f;
        fits("the user's crop", own, 960, 0, 10);
        final VideoEditedInfo quiet = video(1920, 1080, 0, 10);
        quiet.muted = true;
        Proof.that(RoundFromVideo.round(quiet).volume == 0 && RoundFromVideo.round(video(1920, 1080, 0, 10)).volume == 1, "a muted video stays muted", "sound");
        Proof.that(RoundFromVideo.round(null) == null && RoundFromVideo.round(video(0, 0, 0, 10)) == null && RoundFromVideo.round(video(1920, 1080, 0, 0)) == null, "what cannot be read is refused", "taken");
    }

    private static VideoEditedInfo video(int width, int height, int turned, int seconds) {
        final VideoEditedInfo info = new VideoEditedInfo();
        info.originalWidth = width;
        info.originalHeight = height;
        info.rotationValue = turned;
        info.originalDuration = seconds * 1_000_000L;
        info.endTime = -1;
        return info;
    }

    private static void fits(String what, VideoEditedInfo from, int square, double start, double seconds) {
        final VideoEditedInfo to = RoundFromVideo.round(from);
        final int side = SharedSettings.roundVideoOutputResolution.get().getSize();
        final boolean turned = from.rotationValue % 180 != 0;
        final float width = (turned ? from.originalHeight : from.originalWidth) * to.cropState.cropPw, height = (turned ? from.originalWidth : from.originalHeight) * to.cropState.cropPh;
        final double began = Math.max(0, to.startTime) / 1e6, length = (to.endTime > 0 ? to.endTime : to.originalDuration) / 1e6 - began;
        final boolean right = to.roundVideo && Math.abs(width - square) < 1 && Math.abs(height - square) < 1 && to.cropState.cropPx == 0 && to.cropState.cropPy == 0
                && to.cropState.transformWidth == side && to.cropState.transformHeight == side && Math.abs(began - start) < .01 && Math.abs(length - seconds) < .01;
        Proof.that(right, what + ": " + square + " x " + square + " to " + side + ", " + seconds + " s", width + " x " + height + ", from " + began + ", " + length + " s");
    }

    /** The entry in the menu of the sheet that is open. */
    private static void offers(ChatActivity chat) throws Exception {
        final MediaController.PhotoEntry video = entry(1, "made_up.mp4", true), other = entry(2, "other.mp4", true);
        offered(chat, "one video: Send as round video", true, video);
        offered(chat, "two videos: no such entry", false, video, other);
        offered(chat, "a photo: no", false, entry(3, "photo.jpg", false));
        offered(chat, "nothing chosen: no", false);
        video.starsAmount = 5;
        offered(chat, "with a price: no", false, video);
        video.starsAmount = 0;
        video.isLivePhoto = true;
        offered(chat, "a live photo: no", false, video);
        video.isLivePhoto = false;
        RoundFromVideo.on.set(0);
        offered(chat, "switched off: no", false, video);
        RoundFromVideo.on.set(1);
        final TLGen_Chat group = chat.getCurrentChat();
        final TLRPC.TL_chatBannedRights before = group.default_banned_rights;
        group.creator = false;
        group.default_banned_rights = new TLRPC.TL_chatBannedRights();
        offered(chat, "a member of a free group: yes", true, video);
        group.default_banned_rights.send_roundvideos = true;
        offered(chat, "a group that forbids round videos: no", false, video);
        group.default_banned_rights = before;
        group.creator = true;
        offered(chat, "again in the own group: yes", true, video);
    }

    private static MediaController.PhotoEntry entry(int id, String path, boolean video) {
        return new MediaController.PhotoEntry(0, id, 0, path, 0, video, 0, 0, 0);
    }

    private static void offered(ChatActivity chat, String what, boolean expected, MediaController.PhotoEntry... chosen) throws Exception {
        choose(chat, chosen);
        final boolean seen = ((ActionBarMenuItem) SaveTest.field(chat.chatAttachAlert, "selectedMenuItem")).isSubItemVisible(RoundFromVideo.ENTRY);
        Proof.that(seen == expected, what, seen);
    }

    private static void choose(ChatActivity chat, MediaController.PhotoEntry... chosen) {
        ChatAttachAlertPhotoLayout.selectedPhotos.clear();
        ChatAttachAlertPhotoLayout.selectedPhotosOrder.clear();
        for (MediaController.PhotoEntry one : chosen) {
            ChatAttachAlertPhotoLayout.selectedPhotos.put(one.imageId, one);
            ChatAttachAlertPhotoLayout.selectedPhotosOrder.add(one.imageId);
        }
        chat.chatAttachAlert.getPhotoLayout().onSelectedItemsCountChanged(chosen.length);
    }

    private static void send(ChatActivity chat, File clip, VideoEditedInfo edits) {
        final MediaController.PhotoEntry video = entry(9, clip.getPath(), true);
        video.editedInfo = edits;
        choose(chat, video);
        chat.chatAttachAlert.getPhotoLayout().onMenuItemClick(RoundFromVideo.ENTRY);
    }

    private static VideoEditedInfo cut(File clip) {
        final VideoEditedInfo info = SendMessagesHelper.createCompressionSettings(clip.getPath(), 0);
        info.startTime = 1_000_000;
        info.endTime = 2_500_000;
        return info;
    }

    /** The newest round message that waits to be sent, not that other one. */
    private static MessageObject newest(ChatActivity chat, MessageObject other) {
        for (MessageObject m : chat.messages) if (m.isRoundVideo() && m.getId() < 0) return other != null && m.getId() == other.getId() ? null : m;
        return null;
    }

    private static boolean isMade(MessageObject sent) {
        return sent == null || sent.shouldRemoveVideoEditedInfo || sent.isSendError();
    }

    /** upright: the lighter half of the clip is above; else, turned, it is on the right. Next to the square the clip is red and blue. */
    private static void check(String what, MessageObject sent, double seconds, boolean upright) throws Exception {
        final String path = sent == null ? "" : sent.messageOwner.attachPath;
        final VideoEditedInfo made = SendMessagesHelper.createCompressionSettings(path, 0);
        final int side = SharedSettings.roundVideoOutputResolution.get().getSize();
        if (made == null) {
            Proof.that(false, what + ": the round video is made", sent == null ? "no message" : "error " + sent.isSendError() + ", " + path);
            return;
        }
        Proof.that(made.originalWidth == side && made.originalHeight == side, what + ": it is " + side + " x " + side, made.originalWidth + " x " + made.originalHeight);
        Proof.that(Math.abs(made.originalDuration / 1e6 - seconds) < .5, what + ": it lasts " + seconds + " s", made.originalDuration / 1e6);
        final Bitmap frame = frame(path);
        final int[] light = new int[4];
        int colour = 0;
        for (int i = 0; i < 64; i++) {
            final int x = i % 8, y = i / 8, pixel = frame.getPixel((2 * x + 1) * frame.getWidth() / 16, (2 * y + 1) * frame.getHeight() / 16);
            final int r = Color.red(pixel), g = Color.green(pixel), b = Color.blue(pixel);
            colour = Math.max(colour, Math.max(Math.abs(r - b), Math.max(Math.abs(r - g), Math.abs(g - b))));
            light[y < 4 ? 0 : 1] += g / 32;
            light[x < 4 ? 2 : 3] += g / 32;
        }
        final int above = light[0] - light[1], right = light[3] - light[2];
        Proof.that(colour < 40, what + ": only the middle of the picture is in it", "colour " + colour);
        Proof.that(upright ? above > 60 && Math.abs(right) < 30 : right > 60 && Math.abs(above) < 30, what + ": it stands the right way up", "above " + above + ", right " + right);
    }

    private static File clip(String name, int width, int height, int seconds, int fps, int turned, Painter painter) throws Exception {
        final File file = new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), name);
        final MediaFormat format = MediaFormat.createVideoFormat("video/avc", width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        format.setInteger(MediaFormat.KEY_BIT_RATE, width * height * 4);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        final MediaCodec encoder = MediaCodec.createEncoderByType("video/avc");
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        encoder.start();
        final MediaMuxer muxer = new MediaMuxer(file.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        muxer.setOrientationHint(turned);
        final MediaCodec.BufferInfo out = new MediaCodec.BufferInfo();
        final int frames = seconds * fps;
        int given = 0, track = -1;
        while ((out.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) == 0) {
            final int in = given > frames ? -1 : encoder.dequeueInputBuffer(5_000);
            if (in >= 0) {
                final boolean end = given == frames;
                if (!end) paint(encoder.getInputImage(in), width, height, painter);
                encoder.queueInputBuffer(in, 0, end ? 0 : width * height * 3 / 2, given++ * 1_000_000L / fps, end ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
            }
            final int at = encoder.dequeueOutputBuffer(out, 5_000);
            if (at == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                track = muxer.addTrack(encoder.getOutputFormat());
                muxer.start();
            } else if (at >= 0) {
                if (out.size > 0 && (out.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) muxer.writeSampleData(track, encoder.getOutputBuffer(at), out);
                encoder.releaseOutputBuffer(at, false);
            }
        }
        encoder.stop();
        encoder.release();
        muxer.stop();
        muxer.release();
        return file;
    }

    /** Red on the left, blue on the right, the square between them grey, its upper half white. */
    private static int halves(int plane, int x, int y) {
        return PAINT[x < SQUARE ? 0 : x >= WIDTH - SQUARE ? 1 : y < HEIGHT / 2 ? 2 : 3][plane];
    }

    private static void paint(Image frame, int width, int height, Painter painter) {
        for (int plane = 0; plane < 3; plane++) {
            final Image.Plane to = frame.getPlanes()[plane];
            final ByteBuffer bytes = to.getBuffer();
            final int step = plane == 0 ? 1 : 2, row = to.getRowStride(), pixel = to.getPixelStride();
            for (int y = 0; y < height; y += step) {
                for (int x = 0; x < width; x += step) bytes.put(y / step * row + x / step * pixel, (byte) painter.at(plane, x, y));
            }
        }
    }
}
