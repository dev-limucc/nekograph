package org.nekograph.feature.map;

import android.location.Location;

import androidx.core.util.Consumer;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ILocationServiceProvider;
import org.telegram.messenger.IMapsProvider;
import org.telegram.messenger.R;

/** The blue dot of this phone. The place is asked for only while the map is in front. */
final class OwnPlace implements ILocationServiceProvider.ILocationListener {

    private final ILocationServiceProvider phone = ApplicationLoader.getLocationServiceProvider();
    private final FreeMap map;
    private boolean wanted, front;
    private IMapsProvider.IMarker dot;
    private IMapsProvider.ICircle around;
    Consumer<Location> listener;

    OwnPlace(FreeMap map) {
        this.map = map;
    }

    void want(boolean now) {
        wanted = now;
        ask();
    }

    void front(boolean now) {
        front = now;
        ask();
    }

    private void ask() {
        if (!wanted && dot != null) {
            dot.remove();
            around.remove();
            dot = null;
        }
        if (wanted && front) {
            phone.getLastLocation(this::show);
            phone.requestLocationUpdates(phone.onCreateLocationRequest(), this);
        } else {
            phone.removeLocationUpdates(this);
        }
    }

    private void show(Location now) {
        final IMapsProvider.LatLng at = new IMapsProvider.LatLng(now.getLatitude(), now.getLongitude());
        if (dot == null) {
            dot = map.addMarker(new Pin().position(at).anchor(.5f, .5f).icon(R.drawable.map_pin_circle));
            around = map.addCircle(new Ring().center(at).fillColor(0x1c4286f5));
        }
        dot.setPosition(at);
        around.setCenter(at);
        around.setRadius(now.getAccuracy());
    }

    @Override
    public void onLocationChanged(Location now) {
        show(now);
        if (listener != null) listener.accept(now);
    }
}
