package org.nekograph.feature.paint;

import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Bitmap;
import android.provider.MediaStore;

import org.nekograph.design.Progress;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.PhotoViewer;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;

/** A short video of moving colours: it is written, looked at in Telegram's own viewer and sent. */
final class GradientVideo extends PhotoViewer.EmptyPhotoViewerProvider {

    /** Width, height and bits per second, for each of Painting.SHAPES. */
    private static final int[][] SIZES = {{512, 512, 2_000_000}, {480, 640, 2_500_000}, {640, 480, 2_500_000}};

    private final ChatActivity chat;
    private final File file;
    private final MediaController.PhotoEntry entry;
    private final Bitmap thumb;
    private boolean sent;

    private GradientVideo(ChatActivity chat, File file, VideoWriter writer, Bitmap thumb) {
        this.chat = chat;
        this.file = file;
        this.thumb = thumb;
        entry = new MediaController.PhotoEntry(0, 0, 0, file.getAbsolutePath(), writer.frames / VideoWriter.RATE, true, writer.width, writer.height, file.length());
    }

    static void start(ChatActivity chat, Gradient gradient) {
        final File file = AndroidUtilities.generateVideoPath(chat.isSecretChat());
        if (file == null) return;
        final VideoWriter writer = writer(gradient);
        final Progress progress = new Progress(chat, writer::stop);
        progress.say(getString(R.string.PreparingVideo));
        new Thread(() -> {
            final boolean done = writer.write(file, frame -> {
                if (frame % 6 == 0) AndroidUtilities.runOnUIThread(() -> progress.say(getString(R.string.PreparingVideo), frame, writer.frames));
            });
            final Bitmap thumb = done ? SendMessagesHelper.createVideoThumbnail(file.getAbsolutePath(), MediaStore.Video.Thumbnails.MINI_KIND) : null;
            AndroidUtilities.runOnUIThread(() -> {
                progress.hide();
                if (progress.stopped || chat.getParentActivity() == null) file.delete();
                else if (done) new GradientVideo(chat, file, writer, thumb).show();
                else BulletinFactory.of(chat).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
            });
        }, "gradient video").start();
    }

    static VideoWriter writer(Gradient gradient) {
        final int[] size = SIZES[gradient.shape];
        final MotionBackgroundDrawable look = new MotionBackgroundDrawable();
        gradient.dress(look);
        look.setBounds(0, 0, size[0], size[1]);
        return new VideoWriter(size[0], size[1], size[2], gradient.seconds * VideoWriter.RATE, (canvas, frame) -> {
            gradient.turnTo(look, gradient.after((float) frame / VideoWriter.RATE));
            look.draw(canvas);
        });
    }

    private void show() {
        final PhotoViewer viewer = PhotoViewer.getInstance();
        viewer.setParentActivity(chat, chat.getResourceProvider());
        if (!viewer.openPhotoForSelect(new ArrayList<>(Collections.singletonList(entry)), 0, Painting.ONE_PICTURE, false, this, chat)) onClose();
    }

    @Override
    public ImageReceiver.BitmapHolder getThumbForPhoto(MessageObject message, TLRPC.FileLocation location, int index) {
        return new ImageReceiver.BitmapHolder(thumb, null, 0);
    }

    @Override
    public void sendButtonPressed(int index, VideoEditedInfo info, boolean notify, int date, int repeat, boolean asFile) {
        sent = true;
        if (!chat.isSecretChat()) AndroidUtilities.addMediaToGallery(file);
        chat.sendMedia(entry, info, notify, date, repeat, asFile, 0);
    }

    @Override
    public void onClose() {
        if (!sent) MediaFile.disk.postRunnable(file::delete);
    }

    @Override
    public boolean canScrollAway() {
        return false;
    }

    @Override
    public boolean canCaptureMorePhotos() {
        return false;
    }
}
