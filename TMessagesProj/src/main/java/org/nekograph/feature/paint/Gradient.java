package org.nekograph.feature.paint;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import org.telegram.messenger.Utilities;
import org.telegram.tlgen.*;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;

/** A ground of up to four colours that flow into each other, with a pattern on it if wanted; in a video it moves. */
final class Gradient {

    static final int[][] READY = {
            {0xffff9a5a, 0xffff5f7e, 0xffffc46b, 0xffd94f9b}, {0xff43c6ac, 0xff2b7fd4, 0xff7ee0b8, 0xff1f5fa8}, {0xff8fd36b, 0xff2fa36b, 0xffd9e87a, 0xff1e7f63}, {0xff8f7bff, 0xffd86bff, 0xff5a8bff, 0xffff8bd0},
            {0xffffd36b, 0xffff9f43, 0xfffff0a8, 0xffff7f50}, {0xffa8d8ff, 0xffe3d5ff, 0xffcff5ea, 0xffffe3ec}, {0xff20242e, 0xff3a4358, 0xff14161c, 0xff2c3040}, {0xffb9c0ca, 0xffe6e9ee, 0xff9aa3b0, 0xfff5f6f8}};
    static final int[][] SINGLE = {
            {0xffe53935, 0, 0, 0}, {0xffff9800, 0, 0, 0}, {0xffffd54f, 0, 0, 0}, {0xff43a047, 0, 0, 0},
            {0xff1e88e5, 0, 0, 0}, {0xff8e24aa, 0, 0, 0}, {0xff000000, 0, 0, 0}, {0xffffffff, 0, 0, 0}};

    static final int STRENGTH = 50;
    static final int SECONDS = 6;
    static final float SPEED = 4;
    /** Seconds of a full turn at speed 1, as in Telegram's own drawable. */
    private static final int ROUND = 12;

    /** A place that is not used is 0. */
    final int[] colors = READY[0].clone();
    /** Eighths of a full turn. */
    int turn;
    TLGen_WallPaper_wallPaper pattern;
    Bitmap mask;
    /** Percent; below 0 the colours only shine through the pattern on black. */
    int strength = STRENGTH;
    /** 0 for a picture that stands still. */
    int seconds;
    float speed = SPEED;
    /** Place in Painting.SHAPES. */
    int shape;

    Gradient() {
    }

    Gradient(Gradient from) {
        System.arraycopy(from.colors, 0, colors, 0, colors.length);
        turn = from.turn;
        pattern = from.pattern;
        mask = from.mask;
        strength = from.strength;
        seconds = from.seconds;
        speed = from.speed;
        shape = from.shape;
    }

    /** Everything but the turn and the movement. */
    void dress(MotionBackgroundDrawable look) {
        look.setColors(colors[0], colors[1], colors[2], colors[3]);
        look.setPatternColorFilter(look.getPatternColor());
        look.setPatternBitmap(mask == null ? 100 : strength, mask);
    }

    void draw(Canvas canvas, int width, int height) {
        final MotionBackgroundDrawable look = new MotionBackgroundDrawable();
        dress(look);
        turnTo(look, after(0));
        look.setBounds(0, 0, width, height);
        look.draw(canvas);
    }

    /** Where in the round the colours are after so many seconds, from 0 up to 1. */
    float after(float time) {
        return (turn / 8f + time * speed / ROUND) % 1;
    }

    void turnTo(MotionBackgroundDrawable look, float round) {
        final int eighth = (int) (round * 8);
        Utilities.generateGradient(look.getBitmap(), eighth, 1 - (round * 8 - eighth), points());
    }

    /** One or two colours lie on two points each. */
    int[] points() {
        if (colors[2] != 0 || colors[3] != 0) return colors;
        final int second = colors[1] != 0 ? colors[1] : colors[0];
        return new int[]{colors[0], colors[0], second, second};
    }
}
