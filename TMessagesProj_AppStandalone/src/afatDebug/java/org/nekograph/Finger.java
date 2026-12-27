package org.nekograph;

import android.app.Activity;
import android.app.Dialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.view.KeyEvent;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.PopupWindow;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.feature.download.SaveTest;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.ProfileActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Presses and holds everything on a page, one thing after another, then everything in the menus, questions and pages of ours that came up.
 * Each press is written down first, so after a crash it goes on with the next one. No other app is opened.
 * Every place is photographed; a later run can go to all of them again only to take the pictures, for example in dark mode.
 */
public final class Finger {

    private static final int REST = 260, OPEN = 900, SETTLE = 350, DEPTH = 4, ROWS = 90, ALIKE = 3;
    /** These end the app or the login. */
    private static final List<String> NEVER = Arrays.asList("Restart", "Log Out", "Log out", "Delete Account", "App icon");

    private static File book() {
        return new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), "finger.txt");
    }

    /** Something to press. */
    private static final class Thing {
        final View view;
        /** Of a row in its list, else -1. */
        final int row;
        final boolean hold;

        Thing(View view, int row, boolean hold) {
            this.view = view;
            this.row = row;
            this.hold = hold;
        }

        View shown() {
            if (row < 0) return view;
            final RecyclerView.ViewHolder holder = ((RecyclerListView) view).findViewHolderForAdapterPosition(row);
            return holder == null ? null : holder.itemView;
        }

        String name() {
            final String text = shown() == null ? "" : Check.texts(shown()).replace('\n', ' ');
            return (hold ? "hold " : "tap ") + (shown() == null ? "nothing" : shown().getClass().getSimpleName()) + " " + text.substring(0, Math.min(text.length(), 70));
        }

        void press() {
            final View shown = shown();
            if (shown == null || !shown.isEnabled()) return;
            if (row < 0) {
                if (hold) view.performLongClick(view.getWidth() / 2f, view.getHeight() / 2f);
                else view.performClick();
                return;
            }
            final RecyclerListView list = (RecyclerListView) view;
            final RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(row);
            if (list.getAdapter() instanceof RecyclerListView.SelectionAdapter && !((RecyclerListView.SelectionAdapter) list.getAdapter()).isEnabled(holder)) return;
            if (hold) list.longClickItem(shown, row);
            else list.clickItem(shown, row);
        }
    }

    private final int account;
    private final String scene;
    private final BaseFragment base;
    private final boolean onlyLook;
    private final Set<String> tried = new HashSet<>(), seen = new HashSet<>();
    /** Places with nothing left to press. */
    private final Set<String> whole = new HashSet<>();
    /** The presses that lead from the scene to each place. */
    private final List<List<Integer>> places = new ArrayList<>();
    private int pressed;

    private Finger(int account, String scene, BaseFragment base, boolean onlyLook) {
        this.account = account;
        this.scene = scene;
        this.base = base;
        this.onlyLook = onlyLook;
    }

    static String run(int account, String scene, boolean onlyLook) throws Exception {
        if (!(LaunchActivity.getLastFragment() instanceof MainTabsActivity)) return "FAIL finger: not on the first page but " + LaunchActivity.getLastFragment();
        if (scene.equals("none")) return "finger ready";
        final Finger finger = new Finger(account, scene, LaunchActivity.getLastFragment(), onlyLook);
        finger.places.add(new ArrayList<>());
        if (book().exists()) for (String line : Files.readAllLines(book().toPath())) {
            final String[] part = line.split("\t");
            if (part[0].equals("tried")) finger.tried.add(part[1]);
            if (part[0].equals("whole")) finger.whole.add(part[1]);
            if (part[0].equals("place")) {
                finger.seen.add(part[2]);
                if (part[1].startsWith(scene + " ")) finger.places.add(way(part[1].substring(scene.length() + 1)));
            }
        }
        fence();
        finger.visit(0);
        return "finger " + scene + " places " + finger.places.size();
    }

    private static List<Integer> way(String text) {
        final List<Integer> way = new ArrayList<>();
        for (String step : text.split("\\.")) way.add(Integer.parseInt(step));
        return way;
    }

    private void write(String line) {
        try (FileWriter out = new FileWriter(book(), true)) {
            out.write(line + "\n");
        } catch (IOException e) {
            Check.say("FAIL finger: " + e);
        }
    }

    private static void later(int delay, Runnable step) {
        AndroidUtilities.runOnUIThread(step, delay);
    }

    private String key(int place, int i) {
        return key(place) + i;
    }

    private String key(int place) {
        final StringBuilder key = new StringBuilder(scene).append(' ');
        for (int step : places.get(place)) key.append(step).append('.');
        return key.toString();
    }

    // region going through the places

    private void visit(int next) {
        int at = next;
        while (!onlyLook && at < places.size() && whole.contains(key(at))) at++;
        final int place = at;
        if (place == places.size()) {
            write((onlyLook ? "looked\t" : "ended\t") + scene);
            clear(12, () -> Check.say("finger done " + scene + ", places " + places.size() + ", pressed " + pressed));
            return;
        }
        go(place, () -> {
            bar();
            if (onlyLook) later(SETTLE, () -> picture(place, () -> visit(place + 1)));
            else if (place == 0 && seen.contains(look()) && top() == main() && page() != base) {
                Log.i("NekoTest", "known already: " + look());
                visit(places.size());
            } else if (place == 0) later(SETTLE, () -> picture(0, () -> press(0, 0)));
            else press(place, 0);
        });
    }

    /** A page without a bar has no name and no way back that can be seen. */
    private void bar() {
        final BaseFragment page = page();
        if (top() != main() || page == base) return;
        final View bar = page.getSimpleActionBar() != null ? page.getSimpleActionBar() : page.getActionBar();
        if (bar == null || !bar.isShown() || !bar.isAttachedToWindow() || bar.getHeight() == 0) Log.i("NekoTest", "NO BAR " + page.getClass().getSimpleName() + " in " + scene);
    }

    private void press(int place, int from) {
        final List<Thing> things = things();
        int next = from;
        while (next < things.size() && tried.contains(key(place, next))) next++;
        if (next >= things.size()) {
            write("whole\t" + key(place));
            visit(place + 1);
            return;
        }
        final int i = next;
        final Object spot = spot();
        ready(things.get(i), () -> {
            final String name = things.get(i).name();
            write("tried\t" + key(place, i));
            Log.i("NekoTest", "press " + key(place, i) + " of " + things.size() + " " + name);
            pressed++;
            for (String never : NEVER) {
                if (name.contains(never)) {
                    press(place, i + 1);
                    return;
                }
            }
            things.get(i).press();
            later(REST, () -> {
                if (spot.equals(spot())) {
                    press(place, i + 1);
                    return;
                }
                final Runnable leave = () -> {
                    back();
                    later(REST, () -> {
                        if (spot.equals(spot())) press(place, i + 1);
                        else go(place, () -> press(place, i + 1));
                    });
                };
                final String look = look();
                if (places.get(place).size() < DEPTH && isOurs() && seen.add(look)) {
                    final List<Integer> way = new ArrayList<>(places.get(place));
                    way.add(i);
                    places.add(way);
                    write("place\t" + key(place, i) + "\t" + look);
                    Log.i("NekoTest", "new place " + key(place, i) + " " + look);
                    later(SETTLE, () -> picture(places.size() - 1, leave));
                    return;
                }
                leave.run();
            });
        });
    }

    /** From the first page to this place. */
    private void go(int place, Runnable then) {
        clear(12, () -> {
            open();
            later(OPEN, () -> step(places.get(place), 0, then));
        });
    }

    private void step(List<Integer> way, int i, Runnable then) {
        if (i == way.size()) {
            then.run();
            return;
        }
        final List<Thing> things = things();
        if (way.get(i) >= things.size()) {
            Log.i("NekoTest", "lost the way " + scene + " " + way + " at " + i);
            visit(places.indexOf(way) + 1);
            return;
        }
        ready(things.get(way.get(i)), () -> {
            things.get(way.get(i)).press();
            later(REST, () -> step(way, i + 1, then));
        });
    }

    /** A row that is not on the screen is brought there. */
    private static void ready(Thing thing, Runnable then) {
        if (thing.row < 0 || thing.shown() != null) {
            then.run();
            return;
        }
        ((RecyclerListView) thing.view).scrollToPosition(thing.row);
        later(70, then);
    }

    private void open() {
        final String[] part = scene.split(":");
        try {
            switch (part[0]) {
                case "page":
                    TestReceiver.run("page", part[1], 0);
                    break;
                case "chat":
                    TestReceiver.open(account, Long.parseLong(part[1]));
                    break;
                case "profile":
                    base.presentFragment(ProfileActivity.of(Long.parseLong(part[1])));
                    break;
                case "settings":
                    base.presentFragment(new NekoSettingsActivity());
                    break;
                case "tab":
                    ((MainTabsActivity) base).selectTab(Integer.parseInt(part[1]), false);
                    break;
            }
        } catch (Exception e) {
            Check.say("FAIL finger " + scene + ": " + e);
        }
    }

    // endregion
    // region what is on the screen

    private static View main() {
        return LaunchActivity.instance.getWindow().getDecorView();
    }

    /** What lies on top of everything: a dialog, a menu or the app itself. */
    private static View top() {
        View top = main();
        final List<View> all = AndroidUtilities.allGlobalViews();
        for (View v : all) if (v.isShown() && v.getWidth() > 0 && v.getAlpha() > 0 && all.indexOf(v) > all.indexOf(top)) top = v;
        return top;
    }

    private static BaseFragment page() {
        return LaunchActivity.getLastFragment();
    }

    private static boolean hasMenu() {
        return page().getSimpleActionBar() != null && page().getSimpleActionBar().isMenuOverlayOpened();
    }

    private static boolean isSelecting(BaseFragment page) {
        return page.getActionBar() != null && page.getActionBar().isActionModeShowed();
    }

    private static Object spot() {
        final BaseFragment shown = LaunchActivity.getLastFragmentIncludeMainTabs();
        return top() != main() ? top() : Arrays.asList(shown, hasMenu(), isSelecting(shown));
    }

    /** The same menu of another message, or the same page of another chat, is the same place. */
    private static String look() {
        final BaseFragment page = page();
        String look;
        if (top() != main()) look = Check.texts(top());
        else if (hasMenu()) look = "menu " + Check.texts(page.getSimpleActionBar().getOpenMenuOverlay());
        else look = page.getClass().getSimpleName() + (isSelecting(page) ? " selecting " : " ") + (page.getSimpleActionBar() != null ? Check.texts(page.getSimpleActionBar()) : page.getActionBar() == null ? "" : page.getActionBar().getTitle());
        look = look.replaceAll("[0-9]+", "0").replaceAll("[\n\t]", " ");
        return look.substring(0, Math.min(look.length(), 400));
    }

    private boolean isOurs() {
        return top() != main() || hasMenu() || page() == base || isSelecting(page()) || page().getClass().getName().startsWith("org.nekograph");
    }

    private static List<Thing> things() {
        final List<Thing> all = new ArrayList<>();
        collect(top() != main() ? top() : hasMenu() ? page().getSimpleActionBar().getOpenMenuOverlay() : main(), all, new ArrayList<>());
        return all;
    }

    private static void collect(View view, List<Thing> all, List<String> kinds) {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() == 0 || !view.isEnabled() || view.getWidth() == 0) return;
        if (view instanceof RecyclerListView && ((RecyclerListView) view).getAdapter() != null) {
            final int rows = Math.min(ROWS, ((RecyclerListView) view).getAdapter().getItemCount());
            for (int i = 0; i < rows; i++) {
                all.add(new Thing(view, i, false));
                all.add(new Thing(view, i, true));
            }
        } else if (view.hasOnClickListeners() && count(kinds, view) < ALIKE) all.add(new Thing(view, -1, false));
        if (view.isLongClickable() && !(view instanceof EditText) && !(view instanceof RecyclerView) && count(kinds, view) < ALIKE) all.add(new Thing(view, -1, true));
        if (view.hasOnClickListeners() || view.isLongClickable()) kinds.add(kind(view));
        if (view instanceof EditText && ((EditText) view).length() == 0 && top() != main()) ((EditText) view).setText("7");
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) collect(((ViewGroup) view).getChildAt(i), all, kinds);
    }

    /** The same button stands in every row of a list. */
    private static String kind(View view) {
        return view.getClass().getName() + (view.getParent() == null ? "" : view.getParent().getClass().getName()) + view.getContentDescription();
    }

    private static int count(List<String> kinds, View view) {
        int n = 0;
        for (String kind : kinds) if (kind.equals(kind(view))) n++;
        return n;
    }

    // endregion
    // region the way back

    private void back() {
        if (PhotoViewer.hasInstance() && PhotoViewer.getInstance().isVisible()) PhotoViewer.getInstance().closePhoto(false, false);
        else if (top() != main()) close(top());
        else if (page() != base || hasMenu() || isSelecting(LaunchActivity.getLastFragmentIncludeMainTabs())) LaunchActivity.instance.onBackPressed();
        else ((MainTabsActivity) base).selectTab(0, false);
    }

    /** As the back key does it: the test cannot send keys to the window of a dialog. */
    private static void close(View root) {
        try {
            if (root.getClass().getName().contains("PopupDecorView")) {
                ((PopupWindow) SaveTest.field(root, "this$0")).dismiss();
                return;
            }
            // a page in a window of its own, such as the camera of a story
            if (!root.getClass().getName().endsWith(".DecorView")) {
                for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP}) root.dispatchKeyEventPreIme(new KeyEvent(action, KeyEvent.KEYCODE_BACK));
                return;
            }
            final Window.Callback owner = ((Window) SaveTest.field(root, "mWindow")).getCallback();
            if (owner instanceof Dialog) ((Dialog) owner).onBackPressed();
        } catch (Exception e) {
            Log.i("NekoTest", "FAIL finger cannot close " + root + ": " + e);
        }
    }

    /** Closes one thing after another until only the first page is there. */
    private void clear(int times, Runnable then) {
        if (page() == base && spot().equals(Arrays.asList(((MainTabsActivity) base).getDialogsActivity(), false, false))) {
            then.run();
            return;
        }
        if (times == 0) {
            Check.say("FAIL finger " + scene + " is stuck at " + look());
            return;
        }
        if (times < 6 && top() == main() && page() != base) page().finishFragment(false);
        else back();
        later(times < 6 ? 400 : 160, () -> clear(times - 1, then));
    }

    // endregion
    // region pictures

    /** The screen as it looks now, a third as large: every window is asked for its own picture. */
    private void picture(int place, Runnable then) {
        Log.i("NekoTest", "picture " + scene + " " + place + " of " + places.size());
        screen(3, all -> {
            final File file = new File(ApplicationLoader.applicationContext.getExternalFilesDir("places"), scene.replace(':', '_') + String.format(Locale.US, "~%03d.jpg", place));
            try (FileOutputStream out = new FileOutputStream(file)) {
                all.compress(Bitmap.CompressFormat.JPEG, 88, out);
            } catch (IOException e) {
                Log.i("NekoTest", "no picture: " + e);
            }
            then.run();
        });
    }

    /** The screen as it looks now, 1 / part as large. */
    public static void screen(int part, Consumer<Bitmap> then) {
        final List<View> windows = new ArrayList<>();
        for (View v : AndroidUtilities.allGlobalViews()) if (v.isShown() && v.getWidth() > 0 && v.getAlpha() > 0) windows.add(v);
        final Bitmap all = Bitmap.createBitmap(main().getWidth() / part, main().getHeight() / part, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(all);
        canvas.scale(1f / part, 1f / part);
        add(windows, 0, canvas, () -> then.accept(all));
    }

    private static void add(List<View> windows, int i, Canvas canvas, Runnable then) {
        if (i == windows.size()) {
            then.run();
            return;
        }
        final View view = windows.get(i);
        final Bitmap own = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        final int[] at = new int[2];
        view.getLocationOnScreen(at);
        final WindowManager.LayoutParams window = (WindowManager.LayoutParams) view.getLayoutParams();
        try {
            // without the room for its shadow that a window has around it
            PixelCopy.request(PixelCopy.Request.Builder.ofWindow(view).setSourceRect(new Rect(0, 0, view.getWidth(), view.getHeight())).setDestinationBitmap(own).build(), ApplicationLoader.applicationContext.getMainExecutor(), result -> {
                if ((window.flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0) canvas.drawColor(Color.argb((int) (255 * window.dimAmount), 0, 0, 0));
                if (result.getStatus() == PixelCopy.SUCCESS) canvas.drawBitmap(own, at[0], at[1], null);
                add(windows, i + 1, canvas, then);
            });
        } catch (IllegalArgumentException e) {
            add(windows, i + 1, canvas, then);
        }
    }

    // endregion

    /** Stops every way out of the app. */
    private static void fence() throws Exception {
        final Object thread = Class.forName("android.app.ActivityThread").getMethod("currentActivityThread").invoke(null);
        for (Object of : new Object[]{thread, LaunchActivity.instance}) Proof.put(of, "mInstrumentation", new Fence());
    }

    /** Takes the place of the hidden methods with the same names. */
    @SuppressWarnings("unused")
    public static final class Fence extends Instrumentation {

        public ActivityResult execStartActivity(Context who, IBinder thread, IBinder token, Activity from, Intent intent, int code, Bundle options) {
            return stop(intent);
        }

        public ActivityResult execStartActivity(Context who, IBinder thread, IBinder token, String from, Intent intent, int code, Bundle options) {
            return stop(intent);
        }

        private static ActivityResult stop(Intent intent) {
            Log.i("NekoTest", "outside: " + intent);
            return null;
        }
    }
}
