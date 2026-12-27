package org.nekograph.feature.map;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import androidx.core.util.Consumer;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.ILocationServiceProvider;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/** Where this phone is, for Telegram's pages and for the blue dot: Android itself is asked, nothing of Google. */
@SuppressLint("MissingPermission")
public final class FreeLocation implements ILocationServiceProvider, ILocationServiceProvider.ILocationRequest, ILocationServiceProvider.IMapApiClient, LocationListener {

    private static final String[] SOURCES = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};
    private static final int PAUSE = 1000;
    private static final long FRESH = 10_000_000_000L;

    private final Set<ILocationListener> listeners = new CopyOnWriteArraySet<>();
    private LocationManager manager;
    private Location here;

    @Override public void init(Context app) { manager = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE); }

    /** LocationController then asks Android by itself, as on every phone without Google. */
    @Override public boolean checkServices() { return false; }

    @Override
    public void getLastLocation(Consumer<Location> callback) {
        each(source -> {
            final Location last = manager.getLastKnownLocation(source);
            if (last != null && isBetter(last, here)) here = last;
        });
        if (here != null) callback.accept(here);
    }

    /** Begins anew each time, because the permission may have come in between. */
    @Override
    public void requestLocationUpdates(ILocationRequest request, ILocationListener listener) {
        if (manager == null) return;
        listeners.add(listener);
        manager.removeUpdates(this);
        each(source -> manager.requestLocationUpdates(source, PAUSE, 0, this, Looper.getMainLooper()));
    }

    @Override
    public void removeLocationUpdates(ILocationListener listener) {
        if (listeners.remove(listener) && listeners.isEmpty()) manager.removeUpdates(this);
    }

    /** Not every phone has every source, and it may be forbidden. */
    private static void each(Consumer<String> what) {
        for (String source : SOURCES) {
            try {
                what.accept(source);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }

    @Override
    public void onLocationChanged(Location now) {
        if (!isBetter(now, here)) return;
        here = now;
        for (ILocationListener listener : listeners) listener.onLocationChanged(now);
    }

    /** A rough answer of the other source does not push away a good one that is still fresh. */
    static boolean isBetter(Location now, Location before) {
        if (before == null) return true;
        final long later = now.getElapsedRealtimeNanos() - before.getElapsedRealtimeNanos();
        return later > FRESH || later >= 0 && (Objects.equals(now.getProvider(), before.getProvider()) || now.getAccuracy() <= before.getAccuracy());
    }

    // before Android 11 these three have no body of their own
    @Override public void onStatusChanged(String source, int status, Bundle extras) { }
    @Override public void onProviderEnabled(String source) { }
    @Override public void onProviderDisabled(String source) { }

    // Google wants an order and a connection first, Android does not
    @Override public ILocationRequest onCreateLocationRequest() { return this; }
    @Override public void setPriority(int priority) { }
    @Override public void setInterval(long interval) { }
    @Override public void setFastestInterval(long interval) { }
    @Override public void checkLocationSettings(ILocationRequest request, Consumer<Integer> callback) { callback.accept(STATUS_SUCCESS); }
    @Override public IMapApiClient onCreateLocationServicesAPI(Context context, IAPIConnectionCallbacks connected, IAPIOnConnectionFailedListener failed) { return this; }
    @Override public void connect() { }
    @Override public void disconnect() { }
}
