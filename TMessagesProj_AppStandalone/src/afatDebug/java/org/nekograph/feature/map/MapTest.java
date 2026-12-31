package org.nekograph.feature.map;

import static org.nekograph.Check.same;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PointF;
import android.graphics.RectF;
import android.location.Location;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.inspector.WindowInspector;
import android.widget.TextView;

import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.http.HttpIdentifier;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.geojson.Point;
import org.maplibre.geojson.Polygon;
import org.nekograph.TestReceiver;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ILocationServiceProvider;
import org.telegram.messenger.IMapsProvider;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatAttachAlertLocationLayout;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.LocationActivity;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

/** Asks the map on the screen what it draws, makes a chat with places, and checks the sums behind the map. */
public final class MapTest {

    private static final long GROUP = -990_003L, PERSON = 880_000_001L;
    /** When a page is left again, in milliseconds after it was opened: as soon as it lets go (its map is put in just then), while the map comes, and later. */
    private static final int[] LEFT = {0, 350, 400, 450, 500, 600, 800, 1200};
    private static final int SIDE = 60;
    /** The servers that the library went to since "places". */
    private static final Set<String> asked = new ConcurrentSkipListSet<>();
    private static int opened;

    public static String run(int account, String what) throws Exception {
        switch (what) {
            case "logic":
                places();
                shapes();
                sources();
                unseen();
                break;
            case "places":
                watch();
                fill(account);
                break;
            case "quick":
                quick();
                break;
            case "twice":
                tap();
                AndroidUtilities.runOnUIThread(MapTest::tap, 120);
                break;
            case "flick":
                flick();
                break;
            case "caught":
                caught();
                break;
            case "asked":
                return asked();
            default:
                return state();
        }
        return "map " + what;
    }

    // the map on the screen

    /**
     * drawn: the pins that the renderer has on the screen. colours, light (0..255): of the picture itself. off: pixels between the middle of the camera
     * and the middle of what the edges leave free. at: that middle on the screen. sends: the place that the attach menu would send.
     */
    private static String state() throws Exception {
        final MapFrame frame = frame();
        if (frame == null) return "map none, threads " + threads();
        if (frame.map == null) return "map not ready, threads " + threads() + ", OpenGL ES " + openGl();
        final MapLibreMap map = frame.map.map;
        final double[] edges = frame.map.edges;
        final PointF middle = middle(frame);
        final double off = Math.hypot(middle.x - (edges[0] + frame.getWidth() - edges[2]) / 2, middle.y - (edges[1] + frame.getHeight() - edges[3]) / 2);
        final int[] corner = new int[2];
        frame.getLocationOnScreen(corner);
        final StringBuilder pins = new StringBuilder();
        for (Pin p : frame.map.pins) pins.append(' ').append(text(p.getPosition()));
        return String.format(Locale.US, "map style=%s loaded=%b zoom=%.1f centre=%s drawn=%d rings=%d %s off=%.0f at=%d,%d sends=%s makers=%s pins=%s", frame.map.look, map.getStyle() != null,
                frame.map.getCameraPosition().zoom, text(frame.map.getCameraPosition().target), map.queryRenderedFeatures(new RectF(0, 0, frame.getWidth(), frame.getHeight()), "neko pins").size(),
                frame.map.rings.size(), picture(frame), off, corner[0] + Math.round(middle.x), corner[1] + Math.round(middle.y), sends(frame), ((TextView) frame.getChildAt(1)).getText(), pins.toString().trim());
    }

    private static String sends(MapFrame frame) throws Exception {
        ViewParent page = frame.getParent();
        while (page != null && !(page instanceof ChatAttachAlertLocationLayout)) page = page.getParent();
        if (page == null) return "-";
        final Field chosen = ChatAttachAlertLocationLayout.class.getDeclaredField("userLocation");
        chosen.setAccessible(true);
        final Location place = (Location) chosen.get(page);
        return text(new IMapsProvider.LatLng(place.getLatitude(), place.getLongitude()));
    }

    private static String picture(MapFrame frame) {
        final Bitmap small = ((TextureView) ((MapView) frame.getChildAt(0)).getRenderView()).getBitmap(SIDE, SIDE);
        final Set<Integer> colours = new HashSet<>();
        long light = 0;
        for (int i = 0; i < SIDE * SIDE; i++) {
            final int c = small.getPixel(i % SIDE, i / SIDE);
            colours.add(c);
            light += Color.red(c) + Color.green(c) + Color.blue(c);
        }
        return "colours=" + colours.size() + " light=" + light / 3 / SIDE / SIDE;
    }

    /** The newest one, also in a window of its own as the attach menu is. */
    private static MapFrame frame() {
        MapFrame found = null;
        for (View root : WindowInspector.getGlobalWindowViews()) {
            final MapFrame here = frame(root);
            if (here != null) found = here;
        }
        return found;
    }

    private static MapFrame frame(View v) {
        if (v instanceof MapFrame) return (MapFrame) v;
        for (int i = 0; v instanceof ViewGroup && i < ((ViewGroup) v).getChildCount(); i++) {
            final MapFrame found = frame(((ViewGroup) v).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    /** Below 3.0 there is no map. */
    private static String openGl() {
        return ((ActivityManager) ApplicationLoader.applicationContext.getSystemService(Context.ACTIVITY_SERVICE)).getDeviceConfigurationInfo().getGlEsVersion();
    }

    /** How many maps are being drawn, also those that nobody sees any more. */
    private static int threads() {
        int running = 0;
        for (Thread t : Thread.getAllStackTraces().keySet()) if ("TextureViewRenderer".equals(t.getName())) running++;
        return running;
    }

    /** The shell is too slow to tap twice. */
    private static void tap() {
        final MapFrame frame = frame();
        final PointF at = middle(frame);
        final long now = SystemClock.uptimeMillis();
        touch(frame, at, 0, now, now, MotionEvent.ACTION_DOWN);
        touch(frame, at, 0, now, now, MotionEvent.ACTION_UP);
    }

    /** A drag that ends while the finger still moves, and before a new picture is drawn. */
    private static void flick() {
        final MapFrame frame = frame();
        final IMapsProvider.LatLng[] read = new IMapsProvider.LatLng[1];
        frame.map.setOnCameraIdleListener(() -> read[0] = frame.map.getCameraPosition().target);
        drag(frame, middle(frame), 5);
        AndroidUtilities.runOnUIThread(() -> {
            final float away = read[0] == null ? Float.MAX_VALUE : metres(read[0], frame.map.getCameraPosition().target);
            same("what Telegram reads when a quick drag ends is the place that stays in the middle, " + away + " metres away", true, away < 3);
        }, 600);
    }

    /** A finger that is put on the map while it glides, and stays there. */
    private static void caught() {
        final MapFrame frame = frame();
        final PointF at = middle(frame);
        drag(frame, at, 40);
        final IMapsProvider.LatLng released = frame.map.getCameraPosition().target;
        AndroidUtilities.runOnUIThread(() -> {
            final long now = SystemClock.uptimeMillis();
            touch(frame, at, 0, now, now, MotionEvent.ACTION_DOWN);
            final IMapsProvider.LatLng touched = frame.map.getCameraPosition().target;
            AndroidUtilities.runOnUIThread(() -> {
                final float before = metres(released, touched), after = metres(touched, frame.map.getCameraPosition().target);
                same("a finger stops the map while it glides, " + before + " metres before the touch and " + after + " after it", true, before > 20 && after < 3);
                touch(frame, at, 0, now, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP);
            }, 500);
        }, 120);
    }

    /** step: pixels in 8 milliseconds. With more than about 25 the map glides on. */
    private static void drag(MapFrame frame, PointF at, int step) {
        final long now = SystemClock.uptimeMillis();
        touch(frame, at, 0, now, now, MotionEvent.ACTION_DOWN);
        for (int i = 1; i <= 12; i++) touch(frame, at, i * step, now, now + i * 8, MotionEvent.ACTION_MOVE);
        touch(frame, at, 12 * step, now, now + 100, MotionEvent.ACTION_UP);
    }

    private static float metres(IMapsProvider.LatLng a, IMapsProvider.LatLng b) {
        final float[] metres = new float[1];
        Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, metres);
        return metres[0];
    }

    private static PointF middle(MapFrame frame) {
        return frame.map.map.getProjection().toScreenLocation(frame.map.map.getCameraPosition().target);
    }

    /** A finger on the map, through the whole page. */
    private static void touch(MapFrame frame, PointF at, int lower, long down, long now, int action) {
        final int[] corner = new int[2];
        frame.getLocationInWindow(corner);
        final MotionEvent e = MotionEvent.obtain(down, now, action, corner[0] + at.x, corner[1] + at.y + lower, 0);
        frame.getRootView().dispatchTouchEvent(e);
        e.recycle();
    }

    // pages that are left soon

    private static void quick() {
        final ChatActivity chat = (ChatActivity) LaunchActivity.getLastFragment();
        for (MessageObject m : chat.messages) {
            if (m.type != MessageObject.TYPE_GEO || m.isLiveLocation()) continue;
            opened = 0;
            quick(chat, m, 0);
            return;
        }
    }

    private static void quick(ChatActivity chat, MessageObject place, int i) {
        final LocationActivity page = open(chat, place);
        if (i < LEFT.length) {
            AndroidUtilities.runOnUIThread(() -> leave(page, () -> quick(chat, place, i + 1)), LEFT[i]);
            return;
        }
        // and two at once
        AndroidUtilities.runOnUIThread(() -> {
            final LocationActivity above = open(page, place);
            AndroidUtilities.runOnUIThread(() -> leave(above, () -> leave(page,
                    () -> same("pages left with the back button before, while and after their map came; none goes on drawing", "10, 0", opened + ", " + threads()))), 800);
        }, 800);
    }

    private static LocationActivity open(BaseFragment from, MessageObject place) {
        final LocationActivity page = new LocationActivity(3);
        page.setMessageObject(place);
        if (from.presentFragment(page)) opened++;
        return page;
    }

    /** Again and again, because the button does nothing while a page still slides. */
    private static void leave(BaseFragment page, Runnable then) {
        if (LaunchActivity.getLastFragment() != page) {
            then.run();
            return;
        }
        LaunchActivity.instance.onBackPressed();
        AndroidUtilities.runOnUIThread(() -> leave(page, then), 50);
    }

    // a chat with a place, and with the place where a person is now

    private static void fill(int account) {
        TestReceiver.fill(account, GROUP, 2);
        final TLRPC.TL_messageMediaGeoLive live = new TLRPC.TL_messageMediaGeoLive();
        live.flags = 1;
        live.heading = 90;
        live.period = 3600;
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        list.messages.add(message(account, 2, live, 41.31, 69.21));
        list.messages.add(message(account, 1, new TLRPC.TL_messageMediaGeo(), 41.3, 69.2));
        MessagesStorage.getInstance(account).putMessages(list, GROUP, -1, 0, false, 0, 0);
    }

    private static TLRPC.Message message(int account, int id, TLRPC.MessageMedia media, double latitude, double longitude) {
        final TLRPC.Message m = TestReceiver.message(account, id).messageOwner;
        m.date = ConnectionsManager.getInstance(account).getCurrentTime() - 300 + id * 60;
        m.dialog_id = GROUP;
        m.peer_id = MessagesController.getInstance(account).getPeer(GROUP);
        m.from_id = m.peer_id;
        if (media instanceof TLRPC.TL_messageMediaGeoLive) {
            m.from_id = new TLGen_Peer_peerUser();
            m.from_id.user_id = PERSON;
        }
        m.media = media;
        media.geo = new TLGen_GeoPoint_geoPoint();
        media.geo.lat = latitude;
        media.geo._long = longitude;
        return m;
    }

    // the sums

    private static void places() {
        same("zoom, as the library counts it", "15.0 1.0 0.0", Goal.zoom(16) + " " + Goal.zoom(2) + " " + Goal.zoom(.5f));
        same("a place and three that are none", "41.3000,69.2000 85.0000,-179.0000 -85.0000,0.0000 0.0000,0.0000",
                text(at(41.3, 69.2)) + " " + text(at(91, 181)) + " " + text(at(-100, 720)) + " " + text(at(Double.NaN, 5)));
        final Area area = new Area();
        area.include(new IMapsProvider.LatLng(0, 10)).include(new IMapsProvider.LatLng(60, 30));
        same("the middle of an area, in the picture and in degrees", "35.2644,20.0000 30.0000,20.0000", text(area.middle()) + " " + text(area.getCenter()));
        same("there is no area around no place, as with Google", true, fails(() -> new Area().build()));
    }

    private static boolean fails(Runnable what) {
        try {
            what.run();
            return false;
        } catch (IllegalStateException e) {
            return true;
        }
    }

    private static void shapes() {
        final IMapsProvider.LatLng place = new IMapsProvider.LatLng(41.3, 69.2);
        final Ring ring = new Ring().center(place).radius(1000).strokeWidth(2)
                .strokePattern(Arrays.asList(new IMapsProvider.PatternItem.Gap(20), new IMapsProvider.PatternItem.Dash(20)));
        float near = Float.MAX_VALUE, far = 0;
        for (Point p : ((Polygon) ring.shape().geometry()).coordinates().get(0)) {
            final float away = metres(place, new IMapsProvider.LatLng(p.latitude(), p.longitude()));
            near = Math.min(near, away);
            far = Math.max(far, away);
        }
        same("a circle of 1000 metres, by Android's own measure: " + near + " to " + far, true, near > 995 && far < 1005);
        same("its dashes, in widths of the line; a circle without a line has none", "[10.0, 10.0] null", Arrays.toString(ring.dashes()) + " " + Arrays.toString(new Ring().dashes()));

        final Bitmap picture = Bitmap.createBitmap(100, 120, Bitmap.Config.ALPHA_8);
        picture.setDensity(320);
        final Pin pin = new Pin().position(place).icon(picture);
        pin.setRotation(12.4f);
        same("the tip of a pin stands on the place, turned in whole degrees", "[0.0,-30.0] 12", pin.shape().getProperty("offset") + " " + pin.shape().getNumberProperty("turn"));
    }

    /** What pushes away a good answer of the satellites that came at second 100, and who hears of it. */
    private static void sources() {
        final Location good = found("gps", 5, 100);
        same("own place: rough and soon, rough and late, the same source, too old, better, the first", "false true true false true true", FreeLocation.isBetter(found("network", 900, 103), good)
                + " " + FreeLocation.isBetter(found("network", 900, 111), good) + " " + FreeLocation.isBetter(found("gps", 30, 101), good) + " " + FreeLocation.isBetter(found("gps", 5, 99), good)
                + " " + FreeLocation.isBetter(found("network", 4, 101), good) + " " + FreeLocation.isBetter(good, null));
        final int[] heard = new int[2];
        final ILocationServiceProvider.ILocationListener one = place -> heard[0]++, other = place -> heard[1]++;
        final FreeLocation phone = new FreeLocation();
        phone.init(ApplicationLoader.applicationContext);
        phone.requestLocationUpdates(phone.onCreateLocationRequest(), one);
        phone.requestLocationUpdates(phone.onCreateLocationRequest(), other);
        phone.onLocationChanged(good);
        phone.removeLocationUpdates(one);
        phone.onLocationChanged(found("gps", 5, 101));
        phone.removeLocationUpdates(other);
        phone.onLocationChanged(found("gps", 5, 102));
        same("two pages ask where this phone is, each hears it until it stops", "1 2", heard[0] + " " + heard[1]);
        same("Telegram asks Android for it, not Google", true, ApplicationLoader.getLocationServiceProvider() instanceof FreeLocation);
    }

    private static Location found(String source, float metres, long second) {
        final Location l = new Location(source);
        l.setAccuracy(metres);
        l.setElapsedRealtimeNanos(second * 1_000_000_000L);
        return l;
    }

    /** A map whose page is gone before it was ever on the screen. */
    private static void unseen() {
        final IMapsProvider.IMapView frame = ApplicationLoader.getMapsProvider().onCreateMapView(LaunchActivity.instance);
        same("the map is ours", true, frame instanceof MapFrame);
        final int[] answers = {0};
        frame.onCreate(null);
        frame.getMapAsync(map -> answers[0]++);
        frame.onResume();
        frame.onDestroy();
        frame.getMapAsync(map -> answers[0]++);
        frame.onResume();
        frame.onLowMemory();
        AndroidUtilities.runOnUIThread(() -> same("a page that is gone gets no map, and nothing goes on drawing", "0, 0", answers[0] + ", " + threads()), 300);
        same("the library does not know which app it is in", "", HttpIdentifier.getIdentifier());
        same("nobody is sent to the store for Google Maps", true, AndroidUtilities.isMapsInstalled(LaunchActivity.getLastFragment()));
    }

    private static LatLng at(double latitude, double longitude) {
        return Goal.place(new IMapsProvider.LatLng(latitude, longitude));
    }

    private static String text(LatLng p) {
        return text(new IMapsProvider.LatLng(p.getLatitude(), p.getLongitude()));
    }

    private static String text(IMapsProvider.LatLng p) {
        return String.format(Locale.US, "%.4f,%.4f", p.latitude, p.longitude);
    }

    // who was asked

    /** The library names its threads after the address, and asks for a proxy before it opens a connection. */
    private static void watch() {
        final ProxySelector before = ProxySelector.getDefault();
        ProxySelector.setDefault(new ProxySelector() {
            @Override
            public List<Proxy> select(URI uri) {
                if (Thread.currentThread().getName().startsWith("OkHttp")) asked.add(uri.getHost());
                return before.select(uri);
            }

            @Override
            public void connectFailed(URI uri, SocketAddress address, IOException e) {
                before.connectFailed(uri, address, e);
            }
        });
    }

    private static String asked() throws Exception {
        boolean google = false;
        // the map and the location of Google run from the app of its services, which would then be among the files of this process
        for (String file : Files.readAllLines(new File("/proc/self/maps").toPath())) google |= file.contains("com.google.android.gms") || file.contains("dynamite");
        return "map asked " + asked + ", Google started: " + google + ", kept " + new File(ApplicationLoader.applicationContext.getCacheDir(), "mbgl-offline.db").length() / 1024 + " KB";
    }
}
