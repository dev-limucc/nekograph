package org.nekograph.design;

import android.view.View;

import org.telegram.messenger.ImageReceiver;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.PhotoViewer;

/** Where the photo viewer opens from and closes to. */
public final class PhotoPlace {

    private PhotoPlace() {
    }

    /** holder is the view that draws the image. */
    public static PhotoViewer.PlaceProviderObject of(RecyclerListView list, View holder, ImageReceiver image) {
        final int[] at = new int[2];
        holder.getLocationInWindow(at);
        final PhotoViewer.PlaceProviderObject place = new PhotoViewer.PlaceProviderObject();
        place.viewX = at[0] + Math.round(image.getImageX());
        place.viewY = at[1] + Math.round(image.getImageY());
        place.parentView = list;
        place.imageReceiver = image;
        place.thumb = image.getBitmapSafe();
        place.radius = image.getRoundRadius(true);
        return place;
    }
}
