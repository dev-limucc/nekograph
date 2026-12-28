package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenuOverlay;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.PopupSwipeBackLayout;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProviderThemed;
import org.telegram.utils.glass.source.GlassSourceColor;

/** The one look of every menu, that of MaterialGlass: the colour of its theme with a little of what is behind it, no strokes, light only on the rim. */
public final class GlassMenu {

    static final int DIM = 0x33;

    private GlassMenu() {
    }

    /** A menu over the page: glass like those of the header. */
    public static ItemOptions popup(ItemOptions menu, Theme.ResourcesProvider theme) {
        return Glass.on() ? menu.setMenuGlassLook(new BlurredBackgroundColorProviderThemed(theme, Theme.key_actionBarDefaultSubmenuBackground)) : menu;
    }

    /** How dark the page gets behind a menu. */
    public static int dim(int telegram) {
        return Glass.on() ? DIM : telegram;
    }

    /** What is between the edge of the sheet and its rows. */
    public static int edge(int telegram) {
        return telegram > 0 && Glass.on() ? dp(GlassPour.EDGE) : telegram;
    }

    /** A menu with Telegram's picture of a card behind it becomes glass of the same colour. */
    public static void plain(ActionBarPopupWindowLayout menu, int picture) {
        if (!GlassMelt.works() || picture != R.drawable.popup_fixed_alert && picture != R.drawable.popup_fixed_alert2 && picture != R.drawable.popup_fixed_alert3 && picture != R.drawable.popup_fixed_alert4) return;
        menu.setBackgroundDrawable(new BlurredBackgroundDrawable(new GlassSourceColor()).setColorProvider(new Look(null)).setRadius(dp(GlassPour.CORNER)).setPadding(dp(8)).setHasPadding(true));
    }

    /** @return false: it is not such a menu */
    public static boolean color(Drawable glass, int color) {
        final BlurredBackgroundColorProvider look = glass instanceof BlurredBackgroundDrawable ? ((BlurredBackgroundDrawable) glass).getColorProvider() : null;
        if (!(look instanceof Look)) return false;
        ((Look) look).color = color;
        ((BlurredBackgroundDrawable) glass).updateColors();
        return true;
    }

    static void look(BlurredBackgroundDrawable glass) {
        if (!(glass.getColorProvider() instanceof Look)) glass.setColorProvider(new Look(glass.getColorProvider())).setRadius(dp(GlassPour.CORNER));
    }

    /** Once its rows are there, before it is measured. */
    public static void look(ActionBarPopupWindowLayout menu) {
        if (!Glass.on() || !(menu.getBackgroundDrawable() instanceof BlurredBackgroundDrawable)) return;
        final BlurredBackgroundDrawable glass = (BlurredBackgroundDrawable) menu.getBackgroundDrawable();
        look(glass);
        above(menu);
        menu.setEdgeRowsInset(dp(GlassPour.EDGE));
        rows(menu, glass);
        final PopupSwipeBackLayout pages = menu.getSwipeBack();
        if (pages == null) return;
        pages.setForegroundOnGlass(true);
        for (int i = 1; i < pages.getChildCount(); i++) {
            if (!(pages.getChildAt(i) instanceof ActionBarPopupWindowLayout) || ((ActionBarPopupWindowLayout) pages.getChildAt(i)).getBackgroundDrawable() == null) continue;
            ((ActionBarPopupWindowLayout) pages.getChildAt(i)).setBackgroundDrawable(null);
            pages.getChildAt(i).setPadding(0, 0, 0, 0);
        }
    }

    /** The rows of a menu that lies on this glass, which has its look already. */
    static void rows(ActionBarPopupWindowLayout menu, BlurredBackgroundDrawable glass) {
        GlassRows.plainAll(menu);
        lines(menu, ((Look) glass.getColorProvider()).dark() ? 0x24FFFFFF : 0x1F000000);
    }

    /** What Telegram puts above a menu, such as "Attach" while a text is typed, is a piece of the same glass. */
    private static void above(ActionBarPopupWindowLayout menu) {
        final View top = menu.getParent() instanceof LinearLayout ? ((LinearLayout) menu.getParent()).getChildAt(0) : null;
        if (top == null || top.getClass() != FrameLayout.class || !(top.getBackground() instanceof BlurredBackgroundDrawable)) return;
        final BlurredBackgroundDrawable glass = (BlurredBackgroundDrawable) top.getBackground();
        look(glass);
        GlassMelt.piece(top, glass);
    }

    /** A fine line parts the groups of a menu, where Telegram has a grey band. */
    private static void lines(ViewGroup menu, int color) {
        for (int i = 0; i < menu.getChildCount(); i++) {
            final View v = menu.getChildAt(i);
            if (v instanceof ActionBarPopupWindow.GapView) v.setBackground(new Line(color));
            else if (v instanceof ViewGroup) lines((ViewGroup) v, color);
        }
    }

    public static boolean isLine(View gap) {
        return gap.getBackground() instanceof Line;
    }

    private static final class Line extends ColorDrawable {

        Line(int color) {
            super(color);
        }

        @Override
        public void setBounds(int left, int top, int right, int bottom) {
            final int middle = (top + bottom) / 2, side = Math.min(dp(18), (right - left) / 4);
            super.setBounds(left + side, middle, right - side, middle + Math.max(1, dp(.66f)));
        }
    }

    private static final class Look implements BlurredBackgroundColorProvider {

        /** null: the menu has one colour */
        private final BlurredBackgroundColorProvider theme;
        private int color = 0xFFFFFFFF;

        Look(BlurredBackgroundColorProvider theme) {
            this.theme = theme;
        }

        private int telegram() {
            return theme == null ? color : theme.getBackgroundColor();
        }

        boolean dark() {
            return ColorUtils.calculateLuminance(telegram()) < .4;
        }

        /** Where there is nothing behind it, Telegram's colour has no alpha. */
        @Override
        public int getBackgroundColor() {
            return Color.alpha(telegram()) == 255 ? telegram() : ColorUtils.setAlphaComponent(telegram(), dark() ? 0xE6 : 0xD9);
        }

        @Override
        public int getShadowColor() {
            return dark() ? 0 : 0x24000000;
        }

        @Override
        public float getShadowRadiusOverride() {
            return dpf2(6);
        }

        @Override
        public float getShadowDyOverride() {
            return dpf2(1);
        }

        @Override
        public int getStrokeColorTop() {
            return 0;
        }

        @Override
        public int getStrokeColorBottom() {
            return 0;
        }
    }

    /** null: the menu opens in a window as before */
    public static SimpleActionBarMenuOverlay overlay(BaseFragment page) {
        final SimpleActionBarMenuOverlay menu = Glass.on() && page != null ? page.getSimpleMenuOverlay() : null;
        if (menu != null && menu.getTag(R.id.neko_glass_placed) == null) {
            menu.setTag(R.id.neko_glass_placed, true);
            ((View) menu.getParent()).addOnLayoutChangeListener((root, l, t, r, b, oldL, oldT, oldR, oldB) -> place(menu, r - l, b - t));
        }
        return menu;
    }

    /** Some pages place what is on them one by one and leave the menu out. */
    private static void place(View menu, int width, int height) {
        if (!menu.isLayoutRequested()) return;
        menu.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        menu.layout(0, 0, width, height);
    }

    public static BlurredBackgroundColorProviderThemed colors(Theme.ResourcesProvider theme) {
        return Glass.on() ? new BlurredBackgroundColorProviderThemed(theme, Theme.key_actionBarDefaultSubmenuBackground, 1) : null;
    }

    /** For a header without glass of its own. */
    public static BlurredBackgroundDrawable glass() {
        return Glass.on() ? new BlurredBackgroundDrawable(new GlassSourceColor()).setRadius(dp(GlassPour.CORNER)).setPadding(dp(6)) : null;
    }
}
