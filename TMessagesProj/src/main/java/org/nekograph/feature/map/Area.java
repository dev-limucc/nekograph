package org.nekograph.feature.map;

import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.telegram.messenger.IMapsProvider;

/** The smallest rectangle around some places; it is its own builder. */
final class Area implements IMapsProvider.ILatLngBoundsBuilder, IMapsProvider.ILatLngBounds {

    private double north = -90, south = 90, west = 180, east = -180;

    @Override
    public IMapsProvider.ILatLngBoundsBuilder include(IMapsProvider.LatLng place) {
        final LatLng p = Goal.place(place);
        north = Math.max(north, p.getLatitude());
        south = Math.min(south, p.getLatitude());
        west = Math.min(west, p.getLongitude());
        east = Math.max(east, p.getLongitude());
        return this;
    }

    /** There is none around no place: Google throws then as well, and Telegram leaves its map where it is. */
    @Override
    public IMapsProvider.ILatLngBounds build() {
        if (north < south) throw new IllegalStateException("no places");
        return this;
    }

    @Override public IMapsProvider.LatLng getCenter() { return new IMapsProvider.LatLng((north + south) / 2, (west + east) / 2); }

    /** All of it between the edges, with some room around. */
    CameraPosition.Builder fit(MapLibreMap map, double[] edges, int room) {
        final int[] around = new int[4];
        for (int i = 0; i < 4; i++) around[i] = (int) edges[i] + room;
        final CameraPosition fit = map.getCameraForLatLngBounds(LatLngBounds.from(north, east, south, west), around);
        final CameraPosition.Builder to = new CameraPosition.Builder().target(middle());
        return fit == null ? to : to.zoom(fit.zoom);
    }

    /** The middle of the picture. That is not the middle of the degrees, because the map stretches towards the poles. */
    LatLng middle() {
        return new LatLng(Math.toDegrees(2 * Math.atan(Math.exp((height(north) + height(south)) / 2)) - Math.PI / 2), (west + east) / 2);
    }

    private static double height(double latitude) {
        return Math.log(Math.tan(Math.PI / 4 + Math.toRadians(latitude) / 2));
    }
}
