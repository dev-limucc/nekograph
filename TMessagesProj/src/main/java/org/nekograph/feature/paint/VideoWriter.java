package org.nekograph.feature.paint;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;

import org.telegram.messenger.FileLog;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.function.IntConsumer;

/** Turns pictures that are drawn one after the other into a silent mp4. */
final class VideoWriter {

    interface Picture {
        void draw(Canvas canvas, int frame);
    }

    static final int RATE = 30;
    private static final String TYPE = "video/avc";
    /** Microseconds. */
    private static final int WAIT = 10_000;

    final int width, height, frames;
    private final int bitsPerSecond;
    private final Picture picture;
    private int track;
    private volatile boolean stopped;

    VideoWriter(int width, int height, int bitsPerSecond, int frames, Picture picture) {
        this.width = width;
        this.height = height;
        this.bitsPerSecond = bitsPerSecond;
        this.frames = frames;
        this.picture = picture;
    }

    void stop() {
        stopped = true;
    }

    /** False when it was stopped or the phone cannot do it; no file is left then. */
    boolean write(File file, IntConsumer said) {
        boolean done = false;
        try {
            done = encode(file.getAbsolutePath(), said);
        } catch (Exception e) {
            FileLog.e(e);
        }
        if (!done) file.delete();
        return done;
    }

    private boolean encode(String path, IntConsumer said) throws IOException {
        final MediaFormat format = MediaFormat.createVideoFormat(TYPE, width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        format.setInteger(MediaFormat.KEY_BIT_RATE, bitsPerSecond);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, RATE);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        final MediaCodec codec = MediaCodec.createEncoderByType(TYPE);
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            codec.start();
            final MediaMuxer muxer = new MediaMuxer(path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            try {
                return run(codec, muxer, said);
            } finally {
                muxer.release();
            }
        } finally {
            codec.release();
        }
    }

    private boolean run(MediaCodec codec, MediaMuxer muxer, IntConsumer said) {
        final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(bitmap);
        final int[] pixels = new int[width * height];
        final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int frame = 0;
        while (!stopped) {
            final int in = frame > frames ? -1 : codec.dequeueInputBuffer(WAIT);
            if (in >= 0) {
                final long time = frame * 1_000_000L / RATE;
                if (frame == frames) {
                    codec.queueInputBuffer(in, 0, 0, time, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                } else {
                    picture.draw(canvas, frame);
                    bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
                    final int size = codec.getInputBuffer(in).capacity();
                    fill(codec.getInputImage(in), pixels);
                    codec.queueInputBuffer(in, 0, size, time, 0);
                    said.accept(frame);
                }
                frame++;
            }
            if (drain(codec, muxer, info, frame > frames ? WAIT : 0)) return true;
        }
        return false;
    }

    /** Hands on what is ready; true after the last picture. */
    private boolean drain(MediaCodec codec, MediaMuxer muxer, MediaCodec.BufferInfo info, int wait) {
        int out;
        while ((out = codec.dequeueOutputBuffer(info, wait)) != MediaCodec.INFO_TRY_AGAIN_LATER) {
            if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                track = muxer.addTrack(codec.getOutputFormat());
                muxer.start();
            }
            if (out < 0) continue;
            if (info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) muxer.writeSampleData(track, codec.getOutputBuffer(out), info);
            codec.releaseOutputBuffer(out, false);
            if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return true;
        }
        return false;
    }

    /** One plane for the brightness and two of half the size for the colour. */
    private void fill(Image image, int[] pixels) {
        for (int part = 0; part < 3; part++) {
            final Image.Plane plane = image.getPlanes()[part];
            final ByteBuffer to = plane.getBuffer();
            final int row = plane.getRowStride(), column = plane.getPixelStride(), step = part == 0 ? 1 : 2;
            for (int y = 0; y < height; y += step) {
                for (int x = 0; x < width; x += step) to.put(y / step * row + x / step * column, (byte) part(pixels[y * width + x], part));
            }
        }
    }

    /** BT.601 in its narrow range, which players expect at these sizes. */
    static int part(int color, int part) {
        final int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        if (part == 0) return (66 * r + 129 * g + 25 * b + 128 >> 8) + 16;
        if (part == 1) return (-38 * r - 74 * g + 112 * b + 128 >> 8) + 128;
        return (112 * r - 94 * g - 18 * b + 128 >> 8) + 128;
    }
}
