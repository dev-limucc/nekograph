package org.nekograph.feature.map;

import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.telegram.messenger.IMapsProvider;

/** Where the camera shall go. Worked out when it starts, with the edges that the map has then. */
interface Goal extends IMapsProvider.ICameraUpdate {

    CameraPosition.Builder on(MapLibreMap map, double[] edges);

    static CameraPosition.Builder to(IMapsProvider.LatLng place) {
        return new CameraPosition.Builder().target(place(place));
    }

    /** The library throws at numbers that are no place on a map, and they can come from anybody. */
    static LatLng place(IMapsProvider.LatLng p) {
        final double lat = Math.max(-85, Math.min(85, p.latitude)), lng = Math.IEEEremainder(p.longitude, 360);
        return Double.isNaN(lat + lng) ? new LatLng() : new LatLng(lat, lng);
    }

    /** At zoom 0 Google's world is 256 dp wide, the library's 512. */
    static double zoom(float google) {
        return Math.max(0, google - 1);
    }
}
