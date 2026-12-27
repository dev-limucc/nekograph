package org.nekograph.feature.map;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.annotation.SuppressLint;
import android.app.ActivityManager;
import android.content.Context;
import android.content.res.Resources;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.core.util.Consumer;

import org.maplibre.android.MapLibre;
import org.maplibre.android.log.Logger;
import org.maplibre.android.maps.MapLibreMapOptions;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.offline.OfflineManager;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.IMapsProvider;
import org.telegram.ui.Components.LayoutHelper;

/** The map as a view of Telegram's pages: the library's own view and, over its lower edge, the names of those who made the map. */
@SuppressLint("ViewConstructor")
final class MapFrame extends FrameLayout implements IMapsProvider.IMapView {

    private static final long CACHE = 15 << 20;

    private final TextView makers;
    /** Null when this phone cannot draw it, and when the page is gone. */
    private MapView view = create();
    FreeMap map;
    private boolean running;
    private IMapsProvider.ITouchInterceptor touches, claims;
    private Runnable laidOut;

    MapFrame(Context context) {
        super(context);
        if (view != null) addView(view, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        makers = new TextView(context);
        makers.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10);
        makers.setPadding(0, 0, 0, dp(3));
        addView(makers, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    }

    /** Drawn as a texture, because Telegram fades, cuts and moves the map and shows it through its glass. */
    private static MapView create() {
        try {
            final Context app = ApplicationLoader.applicationContext;
            final ActivityManager phone = (ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE);
            if (phone.getDeviceConfigurationInfo().reqGlEsVersion < 0x30000) return null; // the library draws with OpenGL ES 3
            final Resources real = app.getResources();
            final Context space = new MapSpace(app, new Resources(real.getAssets(), real.getDisplayMetrics(), real.getConfiguration()) {
                // the phone build has no Android texts, and the library wants one for the screen reader
                @Override public CharSequence getText(int id) { return ""; }
            });
            if (!MapLibre.hasInstance()) {
                if (!BuildVars.LOGS_ENABLED) Logger.setVerbosity(Logger.NONE);
                MapLibre.getInstance(space);
                OfflineManager.getInstance(space).setMaximumAmbientCacheSize(CACHE, null);
            }
            return new MapView(space, new MapLibreMapOptions().textureMode(true).translucentTextureSurface(true)
                    .logoEnabled(false).attributionEnabled(false).compassEnabled(false).rotateGesturesEnabled(false).tiltGesturesEnabled(false)
                    .localIdeographFontFamily("sans-serif").minZoomPreference(Goal.zoom(FreeMap.MIN)).maxZoomPreference(Goal.zoom(FreeMap.MAX)));
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
    }

    @Override public View getView() { return this; }
    @Override public void setOnDispatchTouchEventInterceptor(IMapsProvider.ITouchInterceptor to) { touches = to; }
    @Override public void setOnInterceptTouchEventInterceptor(IMapsProvider.ITouchInterceptor to) { claims = to; }
    @Override public void setOnLayoutListener(Runnable to) { laidOut = to; }

    @Override
    public void getMapAsync(Consumer<IMapsProvider.IMap> ready) {
        if (view == null) return;
        view.getMapAsync(found -> {
            if (map == null) map = new FreeMap(view, found, makers);
            ready.accept(map);
            map.show();
            map.own.front(running);
        });
    }

    @Override public void onCreate(Bundle state) { }
    @Override public void onResume() { run(true); }
    @Override public void onPause() { run(false); }
    @Override public void onLowMemory() { if (view != null) view.onLowMemory(); }

    private void run(boolean now) {
        if (view == null || running == now) return;
        running = now;
        if (now) {
            view.onStart();
            view.onResume();
        } else {
            view.onPause();
            view.onStop();
        }
        if (map != null) map.own.front(now);
    }

    @Override
    public void onDestroy() {
        run(false);
        if (map != null) map.close();
        if (view != null) view.onDestroy();
        view = null;
    }

    /** A touch stops the map, as with Google. The library only says so and glides on, and Telegram would send the place of the touch. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (view != null && map != null && e.getActionMasked() == MotionEvent.ACTION_DOWN) map.map.cancelTransitions();
        return touches == null ? super.dispatchTouchEvent(e) : touches.onInterceptTouchEvent(e, super::dispatchTouchEvent);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        return claims == null ? super.onInterceptTouchEvent(e) : claims.onInterceptTouchEvent(e, super::onInterceptTouchEvent);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (laidOut != null) laidOut.run();
    }
}
