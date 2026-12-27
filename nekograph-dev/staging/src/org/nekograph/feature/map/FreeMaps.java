package org.nekograph.feature.map;

import android.content.Context;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.IMapsProvider;
import org.telegram.messenger.R;

/** Telegram's maps without Google: MapLibre draws them, the streets come from OpenFreeMap, the pictures from above from Esri. */
public final class FreeMaps implements IMapsProvider {

    @Override public void initializeMaps(Context context) { }
    @Override public IMapView onCreateMapView(Context context) { return new MapFrame(context); }
    @Override public IMarkerOptions onCreateMarkerOptions() { return new Pin(); }
    @Override public ICircleOptions onCreateCircleOptions() { return new Ring(); }
    @Override public ILatLngBoundsBuilder onCreateLatLngBoundsBuilder() { return new Area(); }

    @Override
    public ICameraUpdate newCameraUpdateLatLng(IMapsProvider.LatLng place) {
        return (Goal) (map, edges) -> Goal.to(place);
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLngZoom(IMapsProvider.LatLng place, float zoom) {
        return (Goal) (map, edges) -> Goal.to(place).zoom(Goal.zoom(zoom));
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLngBounds(ILatLngBounds area, int padding) {
        return (Goal) (map, edges) -> ((Area) area).fit(map, edges, padding);
    }

    /** Telegram has only the style for the night. Google's file is of no use here; that there is one says enough. */
    @Override public IMapStyleOptions loadRawResourceStyle(Context context, int res) { return new IMapStyleOptions() { }; }

    /** Telegram looks whether this app is there before it opens a map, and sends the user to the store when it is not. */
    @Override public String getMapsAppPackageName() { return ApplicationLoader.applicationContext.getPackageName(); }
    @Override public int getInstallMapsString() { return R.string.InstallGoogleMaps; }
}
