package org.nekograph.feature.map;

import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.utils.ColorUtils;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.Point;
import org.maplibre.geojson.Polygon;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.IMapsProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A circle on the ground: Telegram's order for it, and then itself on the map. */
final class Ring implements IMapsProvider.ICircleOptions, IMapsProvider.ICircle {

    private static final int EARTH = 6_371_009, CORNERS = 128;

    FreeMap map;
    private IMapsProvider.LatLng middle;
    private double radius;
    private int fill, stroke, width, dash, gap;

    @Override public Ring center(IMapsProvider.LatLng at) { setCenter(at); return this; }
    @Override public Ring radius(double metres) { setRadius(metres); return this; }
    @Override public Ring strokeColor(int color) { setStrokeColor(color); return this; }
    @Override public Ring fillColor(int color) { setFillColor(color); return this; }
    @Override public Ring strokeWidth(int pixels) { width = pixels; return this; }

    @Override
    public Ring strokePattern(List<IMapsProvider.PatternItem> pattern) {
        for (IMapsProvider.PatternItem item : pattern) {
            if (item instanceof IMapsProvider.PatternItem.Dash) dash = ((IMapsProvider.PatternItem.Dash) item).length;
            else if (item instanceof IMapsProvider.PatternItem.Gap) gap = ((IMapsProvider.PatternItem.Gap) item).length;
        }
        return this;
    }

    @Override public double getRadius() { return radius; }
    @Override public void setCenter(IMapsProvider.LatLng to) { middle = to; changed(); }
    @Override public void setRadius(double metres) { radius = metres; changed(); }
    @Override public void setStrokeColor(int color) { stroke = color; changed(); }
    @Override public void setFillColor(int color) { fill = color; changed(); }
    @Override public void remove() { map.rings.remove(this); changed(); }

    private void changed() {
        if (map != null) map.draw();
    }

    /** Dash and gap, counted in widths of the line; null when the line is whole. */
    Float[] dashes() {
        return width == 0 || dash == 0 ? null : new Float[]{(float) dash / width, (float) gap / width};
    }

    Feature shape() {
        final LatLng at = Goal.place(middle);
        final double lat = Math.toRadians(at.getLatitude()), far = radius / EARTH;
        final List<Point> line = new ArrayList<>();
        for (int i = 0; i <= CORNERS; i++) {
            final double way = 2 * Math.PI * i / CORNERS;
            final double y = Math.asin(Math.sin(lat) * Math.cos(far) + Math.cos(lat) * Math.sin(far) * Math.cos(way));
            final double x = Math.atan2(Math.sin(way) * Math.sin(far) * Math.cos(lat), Math.cos(far) - Math.sin(lat) * Math.sin(y));
            line.add(Point.fromLngLat(at.getLongitude() + Math.toDegrees(x), Math.toDegrees(y)));
        }
        final Feature shape = Feature.fromGeometry(Polygon.fromLngLats(Collections.singletonList(line)));
        shape.addStringProperty("fill", ColorUtils.colorToRgbaString(fill));
        if (width == 0) return shape;
        shape.addStringProperty("stroke", ColorUtils.colorToRgbaString(stroke));
        shape.addNumberProperty("width", width / AndroidUtilities.density);
        return shape;
    }
}
