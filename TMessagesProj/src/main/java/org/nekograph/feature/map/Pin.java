package org.nekograph.feature.map;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.DisplayMetrics;

import org.maplibre.android.geometry.LatLng;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.Point;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.IMapsProvider;

import com.google.gson.JsonArray;

/** A marker: Telegram's order for it, and then itself on the map. */
final class Pin implements IMapsProvider.IMarkerOptions, IMapsProvider.IMarker {

    FreeMap map;
    Bitmap picture;
    private int resource, turn;
    private IMapsProvider.LatLng place;
    /** The point of the picture that stands on the place, 0..1 from the left and from the top. */
    private float x = .5f, y = 1;
    private Object tag;

    @Override public Pin position(IMapsProvider.LatLng to) { setPosition(to); return this; }
    @Override public Pin icon(Bitmap to) { setIcon(to); return this; }
    @Override public Pin icon(int res) { setIcon(res); return this; }
    @Override public Pin anchor(float x, float y) { this.x = x; this.y = y; return this; }
    @Override public Pin title(String title) { return this; }
    @Override public Pin snippet(String text) { return this; }
    @Override public Pin flat(boolean flat) { return this; }

    @Override public Object getTag() { return tag; }
    @Override public void setTag(Object to) { tag = to; }
    @Override public IMapsProvider.LatLng getPosition() { return place; }
    @Override public void setPosition(IMapsProvider.LatLng to) { place = to; changed(); }
    @Override public void setIcon(Bitmap to) { picture = to; resource = 0; changed(); }
    @Override public void remove() { map.pins.remove(this); changed(); }

    @Override
    public void setIcon(int res) {
        if (res == resource) return;
        setIcon(BitmapFactory.decodeResource(ApplicationLoader.applicationContext.getResources(), res));
        resource = res;
    }

    /** In whole degrees, because a compass trembles many times a second. */
    @Override
    public void setRotation(float degrees) {
        if (Math.round(degrees) == turn) return;
        turn = Math.round(degrees);
        changed();
    }

    private void changed() {
        if (map != null) map.draw();
    }

    String name() {
        return "pin" + picture.getGenerationId();
    }

    /** The library puts the middle of a picture on the place, so it is told how far away the middle belongs. */
    Feature shape() {
        final LatLng at = Goal.place(place);
        final Feature shape = Feature.fromGeometry(Point.fromLngLat(at.getLongitude(), at.getLatitude()));
        final JsonArray offset = new JsonArray();
        offset.add((.5f - x) * picture.getScaledWidth(DisplayMetrics.DENSITY_DEFAULT));
        offset.add((.5f - y) * picture.getScaledHeight(DisplayMetrics.DENSITY_DEFAULT));
        shape.addProperty("offset", offset);
        shape.addStringProperty("icon", name());
        shape.addNumberProperty("turn", turn);
        return shape;
    }
}
