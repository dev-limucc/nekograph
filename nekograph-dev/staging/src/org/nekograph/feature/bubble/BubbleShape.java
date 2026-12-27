package org.nekograph.feature.bubble;

import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

import org.nekograph.core.Setting;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/**
 * The outlines a message bubble can have. Drawn for an outgoing one, an incoming one is its mirror image.
 * The official code stretches a picture of 50 x 40 dp around its middle, so everything special stays within 19 dp of a corner.
 * Every part runs clockwise: with the other fill type the path is the whole area of the bubble.
 */
public final class BubbleShape {

    private static final int TELEGRAM = 0, X = 1, TOP_TAIL = 2, SQUARE_TAIL = 3, NOTEPAD = 4, ONE_CORNER = 5, OUTLINE = 6, IOS = 7, OLD = 8, ROUND = 9, SQUARE = 10, LINE = 11, DOUBLE = 12, FRAME = 13;

    private static final int[] NAMES = {R.string.NekoShapeTelegram, R.string.NekoShapeX, R.string.NekoShapeTop, R.string.NekoShapeHangouts, R.string.NekoShapeNotepad, R.string.NekoShapeCorner, R.string.NekoShapeOutline,
            R.string.NekoShapeIos, R.string.NekoShapeOld, R.string.NekoShapeRound, R.string.NekoShapeSquare, R.string.NekoShapeLine, R.string.NekoShapeDouble, R.string.NekoShapeFrame};

    public static final Setting style = Setting.pick("bubble_style", R.string.NekoShape, TELEGRAM, NAMES).page(f -> f.presentFragment(new StylePage(BubbleShape.style))).keywords("message corners tail outline");

    private static int shown = -1;

    private static final float TAIL = 6, LIMIT = 19;

    private final Path path;
    private final boolean grouped;
    private final float left, top, right, bottom, r, near;

    private BubbleShape(Path path, Rect b, boolean grouped, int radius, int nearRadius) {
        this.path = path;
        this.grouped = grouped;
        final float edge = dp(2), side = grouped ? edge : edge + dp(TAIL);
        left = b.left + edge;
        top = b.top + edge;
        right = b.right - side;
        bottom = b.bottom - edge;
        r = Math.min(Math.min(radius, dp(LIMIT)), (bottom - top) / 2);
        near = Math.min(nearRadius, r);
    }

    /** Whatever is drawn meanwhile has this shape. */
    static void show(int style, Runnable draw) {
        shown = style;
        draw.run();
        shown = -1;
    }

    private static int current() {
        return shown >= 0 ? shown : style.get();
    }

    /** Tells the pictures of one shape from those of another. */
    public static int key(int radius) {
        return radius + current() * 10000;
    }

    /** False: the official shape. grouped: another bubble of the same person follows, so there is no tail. radius belongs to the free corners, near to those beside a neighbour. */
    public static boolean build(Path path, Rect bounds, boolean out, boolean grouped, boolean above, boolean below, int radius, int near) {
        final int style = current();
        if (style == TELEGRAM) return false;
        path.rewind();
        path.setFillType(Path.FillType.WINDING);
        final BubbleShape s = new BubbleShape(path, bounds, grouped, radius, near);
        s.draw(style, above ? s.near : s.r, below ? s.near : s.r, out);
        if (!out) {
            final Matrix mirror = new Matrix();
            mirror.setScale(-1, 1, bounds.exactCenterX(), 0);
            path.transform(mirror);
        }
        return true;
    }

    private void draw(int style, float above, float below, boolean out) {
        switch (style) {
            case X:
                body(0, r, dp(4), dp(4), r);
                break;
            case TOP_TAIL:
                body(0, r, out || grouped ? above : 0, out && !grouped ? 0 : below, r);
                tail(!out);
                break;
            case SQUARE_TAIL:
                body(0, 0, 0, 0, 0);
                tail(!out);
                break;
            case NOTEPAD:
                notepad();
                break;
            case ONE_CORNER:
                oneCorner(0, above, below, out);
                break;
            case OUTLINE:
                path.setFillType(Path.FillType.EVEN_ODD);
                oneCorner(0, above, below, out);
                oneCorner(dp(1.3f), above, below, out);
                break;
            case IOS:
                body(0, r, above, below, r);
                if (!grouped) iosTail();
                break;
            case OLD:
                body(0, dp(3), dp(3), dp(3), dp(3));
                if (!grouped) triangle(right, bottom - dp(15), right + dp(5), bottom - dp(10), right, bottom - dp(5));
                break;
            case ROUND:
                body(0, r, above, below, r);
                break;
            case SQUARE:
                body(0, 0, 0, 0, 0);
                break;
            case LINE:
                path.setFillType(Path.FillType.EVEN_ODD);
                path.addRect(left, top, right, bottom, Path.Direction.CW);
                path.addRect(left, top, right - dp(1.3f), bottom, Path.Direction.CW);
                break;
            case DOUBLE:
                path.setFillType(Path.FillType.EVEN_ODD);
                for (float inset : new float[]{0, .8f, 1.8f}) body(dp(inset), r, above, below, r);
                break;
            case FRAME:
                path.setFillType(Path.FillType.EVEN_ODD);
                for (float inset : new float[]{0, .8f, 1.8f}) frame(dp(inset));
                break;
        }
    }

    private static float dp(float value) {
        return AndroidUtilities.dpf2(value);
    }

    /** Corners clockwise from the top left one. */
    private void body(float inset, float topLeft, float topRight, float bottomRight, float bottomLeft) {
        final float[] radii = {topLeft, topLeft, topRight, topRight, bottomRight, bottomRight, bottomLeft, bottomLeft};
        for (int i = 0; i < 8; i++) radii[i] = Math.max(0, radii[i] - inset);
        path.addRoundRect(new RectF(left + inset, top + inset, right - inset, bottom - inset), radii, Path.Direction.CW);
    }

    private void oneCorner(float inset, float above, float below, boolean out) {
        body(inset, r, out ? above : 0, out ? 0 : below, r);
    }

    private void tail(boolean up) {
        if (grouped) return;
        if (up) triangle(right - dp(1), top, right + dp(TAIL - .6f), top, right - dp(1), top + dp(7));
        else triangle(right - dp(1), bottom - dp(7), right + dp(TAIL - .6f), bottom, right - dp(1), bottom);
    }

    private void triangle(float x1, float y1, float x2, float y2, float x3, float y3) {
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
    }

    private void iosTail() {
        path.moveTo(right - dp(7), bottom - dp(13));
        path.lineTo(right, bottom - dp(13));
        path.lineTo(right, bottom - dp(8));
        path.cubicTo(right, bottom - dp(4), right + dp(2), bottom - dp(1.2f), right + dp(5.4f), bottom);
        path.cubicTo(right + dp(1.5f), bottom + dp(.2f), right - dp(2), bottom - dp(1.4f), right - dp(4.5f), bottom - dp(3.8f));
        path.close();
    }

    /** Holes along one side and a folded corner on the other. */
    private void notepad() {
        final float end = grouped ? right : right + dp(TAIL - 1), fold = dp(7);
        path.setFillType(Path.FillType.EVEN_ODD);
        path.moveTo(left, top);
        path.lineTo(end, top);
        path.lineTo(end, bottom);
        path.lineTo(left + fold, bottom);
        path.lineTo(left, bottom - fold);
        path.close();
        triangle(left, bottom - fold, left + fold, bottom - fold, left + fold, bottom);
        triangle(left + dp(1.6f), bottom - fold + dp(.8f), left + fold - dp(.8f), bottom - fold + dp(.8f), left + fold - dp(.8f), bottom - dp(1.6f));
        for (float y : new float[]{top + dp(5), top + dp(13), bottom - dp(13), bottom - dp(5)}) {
            path.addCircle(end - dp(3.4f), y, dp(1.5f), Path.Direction.CW);
            path.addRect(end - dp(1.9f), y - dp(.5f), end, y + dp(.5f), Path.Direction.CW);
        }
    }

    /** A rectangle whose corners step inwards. */
    private void frame(float inset) {
        final float step = dp(3), l = left + inset, t = top + inset, e = right - inset, b = bottom - inset;
        path.moveTo(l + step, t);
        path.lineTo(e - step, t);
        path.rLineTo(0, step);
        path.rLineTo(step, 0);
        path.lineTo(e, b - step);
        path.rLineTo(-step, 0);
        path.rLineTo(0, step);
        path.lineTo(l + step, b);
        path.rLineTo(0, -step);
        path.rLineTo(-step, 0);
        path.lineTo(l, t + step);
        path.rLineTo(step, 0);
        path.close();
    }

    /** The official slider for round corners starts from what suits the shape; photos follow it as well. */
    static int radius(int style) {
        switch (style) {
            case SQUARE_TAIL:
            case NOTEPAD:
            case SQUARE:
            case LINE:
            case FRAME:
                return 0;
            case OLD:
                return 3;
            default:
                return 17;
        }
    }
}
