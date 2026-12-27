package org.nekograph.feature.message;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.MotionEvent;

import androidx.core.content.ContextCompat;

import org.nekograph.core.Setting;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;

/** The button on a video in a chat that plays it in the small window. */
public final class SmallWindow {

    public static final Setting setting = Setting.toggle("video_window_button", R.string.NekoSmallWindow, true).info(R.string.NekoSmallWindowInfo);

    private static final int SIZE = 40, LEAST_VIDEO = 120;
    /** So much time a video has to start, later it stays in the viewer. */
    private static final long WAIT = 15000;

    private static long wantedUntil;

    private final ChatMessageCell cell;
    private Drawable icon;
    private boolean pressed;

    public SmallWindow(ChatMessageCell cell) {
        this.cell = cell;
    }

    private boolean isShown() {
        final MessageObject m = cell.getMessageObject();
        final ImageReceiver image = cell.getPhotoImage();
        return m != null && m.type == MessageObject.TYPE_VIDEO && setting.on() && !m.isSecretMedia() && !m.hasMediaSpoilers() && m.isSent() && cell.drawPhotoImage
                && image.getVisible() && image.getImageWidth() >= dp(LEAST_VIDEO) && (m.mediaExists || m.attachPathExists || m.canStreamVideo());
    }

    private float left() {
        return cell.getPhotoImage().getImageX() + dp(10);
    }

    private float top() {
        return cell.getPhotoImage().getImageY2() - dp(SIZE + 10);
    }

    public void draw(Canvas canvas) {
        if (!isShown()) return;
        if (icon == null) icon = ContextCompat.getDrawable(cell.getContext(), R.drawable.menu_video_pip).mutate();
        final int x = (int) left() + dp(SIZE / 2), y = (int) top() + dp(SIZE / 2);
        canvas.drawCircle(x, y, dp(SIZE / 2), cell.getThemedPaint(Theme.key_paint_chatTimeBackground));
        icon.setBounds(x - dp(11), y - dp(11), x + dp(11), y + dp(11));
        icon.draw(canvas);
    }

    public boolean touch(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            // the viewer is closed again, and what comes next is to stay in it
            wantedUntil = 0;
            pressed = isShown() && cell.getDelegate() != null && cell.getDelegate().canPerformActions()
                    && e.getX() >= left() && e.getX() <= left() + dp(SIZE) && e.getY() >= top() && e.getY() <= top() + dp(SIZE);
            return pressed;
        }
        if (!pressed) return false;
        if (e.getAction() == MotionEvent.ACTION_UP) {
            wantedUntil = SystemClock.elapsedRealtime() + WAIT;
            cell.getDelegate().didPressImage(cell, e.getX(), e.getY(), false);
        }
        pressed = e.getAction() == MotionEvent.ACTION_MOVE;
        return true;
    }

    static boolean isWanted() {
        return SystemClock.elapsedRealtime() < wantedUntil;
    }

    /** Asked once the first picture of a video is there. */
    public static boolean take() {
        final boolean wanted = isWanted();
        wantedUntil = 0;
        return wanted;
    }
}
