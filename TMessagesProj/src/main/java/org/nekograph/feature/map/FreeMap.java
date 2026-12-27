package org.nekograph.feature.map;

import static org.maplibre.android.style.expressions.Expression.get;
import static org.maplibre.android.style.expressions.Expression.has;
import static org.maplibre.android.style.layers.PropertyFactory.fillColor;
import static org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap;
import static org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement;
import static org.maplibre.android.style.layers.PropertyFactory.iconImage;
import static org.maplibre.android.style.layers.PropertyFactory.iconOffset;
import static org.maplibre.android.style.layers.PropertyFactory.iconRotate;
import static org.maplibre.android.style.layers.PropertyFactory.lineColor;
import static org.maplibre.android.style.layers.PropertyFactory.lineDasharray;
import static org.maplibre.android.style.layers.PropertyFactory.lineWidth;
import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Point;
import android.graphics.PointF;
import android.location.Location;
import android.widget.TextView;

import androidx.core.util.Consumer;

import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdate;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.constants.MapLibreConstants;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.FillLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.RasterLayer;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.android.style.sources.RasterSource;
import org.maplibre.android.style.sources.TileSet;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.telegram.messenger.IMapsProvider;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** One open map: Telegram's calls in the words of the library, which is left alone once the page is closed. */
final class FreeMap implements IMapsProvider.IMap, IMapsProvider.IUISettings {

    /** Zoom, as Google counts it. */
    static final int MIN = 2, MAX = 20;
    private static final String STREETS = "https://tiles.openfreemap.org/styles/", PHOTOS = "https://server.arcgisonline.com/ArcGIS/rest/services/";
    private static final String SHAPES = "neko", FILLS = "neko fills", LINES = "neko lines", PINS = "neko pins";

    final MapLibreMap map;
    final List<Pin> pins = new ArrayList<>();
    final List<Ring> rings = new ArrayList<>();
    final OwnPlace own = new OwnPlace(this);
    private final MapView view;
    private final TextView makers;
    private final Runnable put = this::put, settle = this::settle;
    /** What the style on screen has of ours: the shapes, the line around circles, the pictures of the pins. */
    private GeoJsonSource shapes;
    private LineLayer lines;
    private final Set<String> pictures = new HashSet<>();
    private int type, flights;
    private boolean dark, closed;
    /** The style that was asked for last. */
    String look;
    /** What Telegram has over the map: left, top, right, bottom, in pixels. */
    double[] edges = new double[4];

    FreeMap(MapView view, MapLibreMap map, TextView makers) {
        this.view = view;
        this.map = map;
        this.makers = makers;
        view.addOnDidFinishLoadingStyleListener(this::dress);
    }

    void close() {
        closed = true;
    }

    @Override public float getMaxZoomLevel() { return MAX; }
    @Override public float getMinZoomLevel() { return MIN; }
    @Override public void setMyLocationEnabled(boolean on) { own.want(on); }
    @Override public void setMapType(int to) { type = to; show(); }
    @Override public void setMapStyle(IMapsProvider.IMapStyleOptions night) { dark = night != null; show(); }

    // this map has no buttons
    @Override public IMapsProvider.IUISettings getUiSettings() { return this; }
    @Override public void setZoomControlsEnabled(boolean on) { }
    @Override public void setMyLocationButtonEnabled(boolean on) { }
    @Override public void setCompassEnabled(boolean on) { }

    // Telegram sets each listener once, as soon as it has the map
    @Override public void setOnMyLocationChangeListener(Consumer<Location> listener) { own.listener = listener; }
    @Override public void setOnMapLoadedCallback(Runnable listener) { view.addOnDidFinishLoadingMapListener(listener::run); }
    @Override public void setOnCameraMoveListener(Runnable listener) { map.addOnCameraMoveListener(listener::run); }
    @Override public void setOnCameraIdleListener(Runnable listener) { map.addOnCameraIdleListener(listener::run); }

    @Override
    public void setOnCameraMoveStartedListener(IMapsProvider.OnCameraMoveStartedListener listener) {
        map.addOnCameraMoveStartedListener(reason -> listener.onCameraMoveStarted(reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE
                ? IMapsProvider.OnCameraMoveStartedListener.REASON_GESTURE : IMapsProvider.OnCameraMoveStartedListener.REASON_DEVELOPER_ANIMATION));
    }

    /** Telegram listens only to keep Google's map from answering a tap on a pin. This one does not answer. */
    @Override public void setOnMarkerClickListener(IMapsProvider.OnMarkerClickListener listener) { }

    /** Loads the style that is wanted now, if it is another one than before. */
    void show() {
        final boolean streets = type == IMapsProvider.MAP_TYPE_NORMAL, light = streets && !dark;
        final String wanted = light ? "liberty" : streets ? "dark" : type == IMapsProvider.MAP_TYPE_SATELLITE ? "satellite" : "hybrid";
        if (closed || wanted.equals(look)) return;
        look = wanted;
        makers.setText(streets ? "© OpenStreetMap, OpenFreeMap" : "© Esri");
        makers.setTextColor(light ? 0x99000000 : 0xb3ffffff);
        makers.setShadowLayer(dp(1), 0, 0, light ? 0x99ffffff : 0x99000000);
        if (streets) map.setStyle(STREETS + look);
        else if (type == IMapsProvider.MAP_TYPE_SATELLITE) map.setStyle(photos("World_Imagery"));
        else map.setStyle(photos("World_Imagery", "Reference/World_Boundaries_and_Places"));
    }

    private static Style.Builder photos(String... folders) {
        final Style.Builder style = new Style.Builder();
        for (String folder : folders) {
            final TileSet tiles = new TileSet("2.2.0", PHOTOS + folder + "/MapServer/tile/{z}/{y}/{x}");
            tiles.setMaxZoom(19);
            style.withSource(new RasterSource(folder, tiles, 256)).withLayer(new RasterLayer(folder, folder));
        }
        return style;
    }

    /** A new style knows nothing of ours. */
    private void dress() {
        final Style style = map.getStyle();
        if (style == null || style.getSource(SHAPES) != null) return;
        shapes = new GeoJsonSource(SHAPES);
        lines = new LineLayer(LINES, SHAPES);
        pictures.clear();
        style.addSource(shapes);
        style.addLayer(new FillLayer(FILLS, SHAPES).withProperties(fillColor(get("fill"))).withFilter(has("fill")));
        style.addLayer(lines.withProperties(lineColor(get("stroke")), lineWidth(get("width"))).withFilter(has("stroke")));
        style.addLayer(new SymbolLayer(PINS, SHAPES).withProperties(iconImage(get("icon")), iconRotate(get("turn")), iconOffset(get("offset")),
                iconAllowOverlap(true), iconIgnorePlacement(true)).withFilter(has("icon")));
        put();
    }

    /** Many changes at once are drawn once. */
    void draw() {
        view.removeCallbacks(put);
        view.postOnAnimation(put);
    }

    /** Waits for the style. Without a network one that was never loaded before does not come, and until it does no pin is put on or moved. */
    private void put() {
        final Style style = map.getStyle();
        if (style == null) return;
        final List<Feature> all = new ArrayList<>();
        for (Ring r : rings) {
            all.add(r.shape());
            if (r.dashes() != null) lines.setProperties(lineDasharray(r.dashes()));
        }
        for (Pin p : pins) {
            if (p.picture == null) continue;
            if (pictures.add(p.name())) style.addImage(p.name(), p.picture);
            all.add(p.shape());
        }
        shapes.setGeoJson(FeatureCollection.fromFeatures(all));
    }

    @Override
    public IMapsProvider.IMarker addMarker(IMapsProvider.IMarkerOptions order) {
        final Pin pin = (Pin) order;
        pin.map = this;
        pins.add(pin);
        draw();
        return pin;
    }

    @Override
    public IMapsProvider.ICircle addCircle(IMapsProvider.ICircleOptions order) {
        final Ring ring = (Ring) order;
        ring.map = this;
        rings.add(ring);
        draw();
        return ring;
    }

    @Override
    public IMapsProvider.IProjection getProjection() {
        return place -> {
            final PointF p = map.getProjection().toScreenLocation(Goal.place(place));
            return new Point(Math.round(p.x), Math.round(p.y));
        };
    }

    /** The library remembers the camera of the last picture. After a quick drag that is not the place under Telegram's pin, which will be sent. */
    @Override
    public IMapsProvider.CameraPosition getCameraPosition() {
        if (closed) return new IMapsProvider.CameraPosition(new IMapsProvider.LatLng(0, 0), MIN);
        final CameraPosition last = map.getCameraPosition();
        final PointF middle = new PointF((float) (last.padding[0] + view.getWidth() - last.padding[2]) / 2, (float) (last.padding[1] + view.getHeight() - last.padding[3]) / 2);
        final PointF was = map.getProjection().toScreenLocation(last.target);
        final boolean moved = flights == 0 && Math.hypot(was.x - middle.x, was.y - middle.y) > dp(1);
        final LatLng at = moved ? map.getProjection().fromScreenLocation(middle).wrap() : last.target;
        return new IMapsProvider.CameraPosition(new IMapsProvider.LatLng(at.getLatitude(), at.getLongitude()), (float) last.zoom + 1);
    }

    /** The place in the middle stays in the middle. */
    @Override
    public void setPadding(int left, int top, int right, int bottom) {
        edges = new double[]{left, top, right, bottom};
        makers.setTranslationX((left - right) / 2f);
        makers.setTranslationY(-bottom);
        view.removeCallbacks(settle);
        view.postOnAnimation(settle);
    }

    /** For new edges that no move has taken along to the end. A flight is not stopped for them, they are put right when it is over. */
    private void settle() {
        if (closed || flights > 0) return;
        final double[] has = map.getCameraPosition().padding;
        if (Math.abs(edges[0] - edges[2] - has[0] + has[2]) + Math.abs(edges[1] - edges[3] - has[1] + has[3]) < 1) return;
        moveCamera((Goal) (map, edges) -> Goal.to(getCameraPosition().target));
    }

    private CameraUpdate update(IMapsProvider.ICameraUpdate to) {
        return CameraUpdateFactory.newCameraPosition(((Goal) to).on(map, edges).padding(edges).build());
    }

    @Override public void moveCamera(IMapsProvider.ICameraUpdate to) { if (!closed) map.moveCamera(update(to)); }
    @Override public void animateCamera(IMapsProvider.ICameraUpdate to) { animateCamera(to, null); }

    @Override
    public void animateCamera(IMapsProvider.ICameraUpdate to, IMapsProvider.ICancelableCallback done) {
        animateCamera(to, MapLibreConstants.ANIMATION_DURATION, done);
    }

    @Override
    public void animateCamera(IMapsProvider.ICameraUpdate to, int duration, IMapsProvider.ICancelableCallback done) {
        if (closed) return;
        final CameraUpdate update = update(to);
        flights++;
        map.animateCamera(update, Math.max(1, duration), new MapLibreMap.CancelableCallback() {
            @Override
            public void onFinish() {
                landed();
                if (done != null) done.onFinish();
            }

            @Override
            public void onCancel() {
                landed();
                if (done != null) done.onCancel();
            }
        });
    }

    private void landed() {
        flights--;
        settle();
    }
}
