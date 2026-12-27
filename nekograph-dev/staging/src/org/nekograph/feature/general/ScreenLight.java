package org.nekograph.feature.general;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.nekograph.core.AndroidPage;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Press;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SeekBarView;

/** A see-through color over the whole screen while the app is in front. */
public final class ScreenLight {

    private static final int USUAL = 0x33000000, NIGHT = 0x32c86400;
    /** The darkest the screen can get, so that the slider can still be found. */
    private static final int DARKEST = 230;
    private static final int[] PARTS = {R.string.NekoScreenLightBrightness, R.string.NekoScreenLightRed, R.string.NekoScreenLightGreen, R.string.NekoScreenLightBlue};

    public static final Setting page = Setting.open("screen_light_page", R.string.NekoScreenLight, ScreenLight::open).icon(R.drawable.neko_screen_light)
            .info(R.string.NekoScreenLightInfo).keywords("dimmer night brightness dark red eyes");
    /** Both are changed in the dialog only. */
    public static final Setting on = Setting.toggle("screen_light", R.string.NekoScreenLightOn, false).when(() -> false).onChange(ScreenLight::update);
    public static final Setting color = Setting.color("screen_light_color", R.string.NekoScreenLight, USUAL).when(() -> false).onChange(ScreenLight::update);

    private static boolean inFront;
    private static View filter;

    private ScreenLight() {
    }

    public static void front(boolean is) {
        inFront = is;
        update();
    }

    private static void update() {
        final Context context = ApplicationLoader.applicationContext;
        final WindowManager windows = context.getSystemService(WindowManager.class);
        final boolean shown = inFront && on.on() && Settings.canDrawOverlays(context);
        try {
            if (shown && filter == null) {
                final View view = new View(context);
                windows.addView(view, place());
                view.setAlpha(0);
                view.animate().alpha(1).setDuration(250);
                filter = view;
            } else if (!shown && filter != null) {
                final View old = filter;
                filter = null;
                windows.removeViewImmediate(old);
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        if (filter != null) filter.setBackgroundColor(color.get());
    }

    private static WindowManager.LayoutParams place() {
        final WindowManager.LayoutParams place = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 28) place.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (Build.VERSION.SDK_INT >= 30) place.setFitInsetsTypes(0);
        return place;
    }

    public static void open(BaseFragment page) {
        final Activity context = page.getParentActivity();
        if (context == null) return;
        if (!Settings.canDrawOverlays(context)) {
            Ask.confirm(page, getString(R.string.NekoScreenLight), getString(R.string.NekoScreenLightAccess), getString(R.string.PermissionOpenSettings), false,
                    () -> AndroidPage.open(context, Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            return;
        }
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        final CheckBoxCell enable = new CheckBoxCell(context, 1, page.getResourceProvider());
        Press.row(enable, page.getResourceProvider());
        enable.setPadding(dp(8), 0, dp(8), 0);
        enable.setText(getString(on.title), "", on.on(), false);
        enable.setOnClickListener(v -> {
            on.set(!on.on());
            enable.setChecked(on.on(), true);
        });
        box.addView(enable, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        final SeekBarView[] bars = new SeekBarView[PARTS.length];
        for (int i = 0; i < bars.length; i++) {
            final int part = i;
            final TextView name = new TextView(context);
            name.setText(getString(PARTS[i]));
            name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            ThemeBind.textColor(name, Theme.key_dialogTextBlack, page.getResourceProvider());
            box.addView(name, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24f, 6f, 24f, 0f));
            bars[i] = new SeekBarView(context, page.getResourceProvider());
            bars[i].setReportChanges(true);
            bars[i].setProgress(get(i));
            bars[i].setDelegate((stop, progress) -> set(part, progress));
            box.addView(bars[i], LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 38, 12f, 0f, 12f, 0f));
        }
        final AlertDialog dialog = new AlertDialog.Builder(context, page.getResourceProvider())
                .setTitle(getString(R.string.NekoScreenLight))
                .setView(box)
                .setPositiveButton(getString(R.string.Close), (d, w) -> d.dismiss())
                .setNegativeButton(getString(R.string.Reset), (d, w) -> set(bars, USUAL))
                .setNeutralButton(getString(R.string.NekoScreenLightNight), (d, w) -> set(bars, NIGHT))
                .create();
        dialog.setDismissDialogByButtons(false);
        page.showDialog(dialog);
    }

    private static float get(int part) {
        final int value = color.get() >>> 24 - 8 * part & 255;
        return part == 0 ? 1 - value / (float) DARKEST : value / 255f;
    }

    private static void set(int part, float progress) {
        final int shift = 24 - 8 * part, value = Math.round(part == 0 ? (1 - progress) * DARKEST : progress * 255);
        color.set(color.get() & ~(255 << shift) | value << shift);
    }

    private static void set(SeekBarView[] bars, int value) {
        color.set(value);
        for (int i = 0; i < bars.length; i++) bars[i].setProgress(get(i));
    }
}
