package org.nekograph.feature.chatlist;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewParent;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatBackgroundDrawable;
import org.telegram.ui.Components.WallpaperParallaxEffect;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;

/** The picture of the chat list on one page. The page draws it before everything else, its header lies over it. */
public final class ListPicture implements View.OnAttachStateChangeListener {

    private final View page;
    private final Runnable recolor;
    private TLRPC.WallPaper wallpaper;
    private Drawable picture;
    private int ground;
    private WallpaperParallaxEffect motion;
    private float x, y;

    /** recolor: the page gives its glass and fades the ground they lie on. */
    public ListPicture(View page, Runnable recolor) {
        this.page = page;
        this.recolor = recolor;
        page.addOnAttachStateChangeListener(this);
    }

    public void draw(Canvas canvas) {
        final TLRPC.WallPaper now = ListBackground.wallpaper();
        if (now != wallpaper) show(now);
        if (picture != null && ListBackground.mean() == 0) measure();
        if (ground != ListBackground.mean()) {
            ground = ListBackground.mean();
            AndroidUtilities.runOnUIThread(this::recolor);
        }
        if (picture == null) return;
        final int width = page.getWidth(), height = page.getHeight();
        if (width == 0 || height == 0) return;
        final float ownWidth = picture instanceof BitmapDrawable ? picture.getIntrinsicWidth() : width, ownHeight = picture instanceof BitmapDrawable ? picture.getIntrinsicHeight() : height;
        final float scale = Math.max(width / ownWidth, height / ownHeight) * (wallpaper.settings.motion ? follow(width, height) : 1f);
        final float left = (width - ownWidth * scale) / 2f + x, top = (height - ownHeight * scale) / 2f + y;
        picture.setBounds((int) left, (int) top, (int) Math.ceil(left + ownWidth * scale), (int) Math.ceil(top + ownHeight * scale));
        picture.draw(canvas);
    }

    private void recolor() {
        recolor.run();
        // the tabs under the list ask for its ground when they are drawn
        for (ViewParent parent = page.getParent(); parent instanceof View; parent = parent.getParent()) ((View) parent).invalidate();
    }

    private void show(TLRPC.WallPaper now) {
        attach(false);
        if (motion != null) motion.setEnabled(false);
        motion = null;
        x = y = 0;
        wallpaper = now;
        picture = null;
        if (now == null) return;
        final boolean ofTheme = Theme.THEME_BACKGROUND_SLUG.equals(now.slug);
        if (!ofTheme && !Theme.DEFAULT_BACKGROUND_SLUG.equals(now.slug)) {
            take(new ChatBackgroundDrawable(now));
            return;
        }
        Utilities.themeQueue.postRunnable(() -> {
            final Drawable made = ofTheme ? Theme.getThemedWallpaper(false, null) : Theme.createDefaultWallpaper();
            AndroidUtilities.runOnUIThread(() -> {
                if (wallpaper == now) take(made);
            });
        });
    }

    private void take(Drawable made) {
        picture = made;
        if (made instanceof ChatBackgroundDrawable) ((ChatBackgroundDrawable) made).setParent(page);
        if (made instanceof MotionBackgroundDrawable) ((MotionBackgroundDrawable) made).setParentView(page);
        if (page.isAttachedToWindow()) attach(true);
        page.invalidate();
    }

    private void attach(boolean on) {
        if (!(picture instanceof ChatBackgroundDrawable)) return;
        if (on) ((ChatBackgroundDrawable) picture).onAttachedToWindow(page);
        else ((ChatBackgroundDrawable) picture).onDetachedFromWindow(page);
    }

    @Override
    public void onViewAttachedToWindow(View view) {
        ListBackground.setShown(page, true);
        attach(true);
    }

    @Override
    public void onViewDetachedFromWindow(View view) {
        ListBackground.setShown(page, false);
        attach(false);
        if (motion != null) motion.setEnabled(false);
    }

    private void measure() {
        final Drawable seen = picture instanceof ChatBackgroundDrawable ? ((ChatBackgroundDrawable) picture).getDrawable(false) : picture;
        // a dark pattern is drawn on black
        if (wallpaper.pattern && wallpaper.settings.intensity < 0) ListBackground.setMean(Color.BLACK);
        else if (seen instanceof ColorDrawable) ListBackground.setMean(((ColorDrawable) seen).getColor());
        else if (seen instanceof MotionBackgroundDrawable) measure(((MotionBackgroundDrawable) seen).getBitmap());
        else if (seen instanceof BitmapDrawable && (wallpaper.uploadingImage == null || seen != wallpaper.thumbDrawable)) measure(((BitmapDrawable) seen).getBitmap());
    }

    private static void measure(Bitmap bitmap) {
        if (bitmap != null && !bitmap.isRecycled()) ListBackground.setMean(AndroidUtilities.getDominantColor(bitmap));
    }

    /** The picture goes along with the phone while the page is seen. Returns how much larger it has to be for that. */
    private float follow(int width, int height) {
        if (motion == null) {
            final WallpaperParallaxEffect started = motion = new WallpaperParallaxEffect(page.getContext());
            started.setCallback((offsetX, offsetY, angle) -> {
                if (!page.isShown() || page.getWindowVisibility() != View.VISIBLE) started.setEnabled(false);
                else if ((int) offsetX != (int) x || (int) offsetY != (int) y) page.invalidate();
                x = offsetX;
                y = offsetY;
            });
        }
        motion.setEnabled(true);
        return motion.getScale(width, height);
    }
}
