package org.nekograph.design;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.WrappedResourceProvider;
import org.telegram.utils.glass.fade.GlassFadeBlurredDrawable;

/**
 * What is written in a title bar. A theme makes these colours for its own bar, but many pages have a bar in the colour of the page, or one of glass:
 * with a strong bar in the theme that is white on white. Nothing changes where a colour can be read, as in every theme of Telegram.
 */
public final class BarColors implements Theme.ResourcesProvider {

    private static final int[] WRITTEN = {Theme.key_actionBarDefaultTitle, Theme.key_actionBarDefaultSubtitle, Theme.key_actionBarDefaultIcon, Theme.key_actionBarDefaultArchivedTitle, Theme.key_actionBarDefaultArchivedIcon,
            Theme.key_telegram_color_dialogsLogo, Theme.key_actionBarActionModeDefaultIcon, Theme.key_actionBarDefaultSearch};

    /** A subtitle and the name of the app are paler than a title: with some accents of Telegram as pale as 2.73 on a page. */
    private static final float PALE = 2.7f;
    /** A bar that is further away from the window than this is a strong one: those of Telegram's dark themes have up to 1.3. */
    private static final float BAR = 1.5f;
    /** The place of the binding in a menu; Telegram uses numbers of its own from 0 on. */
    private static final int MENU = 187;

    /** For what is written on a page without a title bar. */
    public static final Theme.ResourcesProvider PAGE = key -> onPage(key, null);

    private final ActionBar bar;
    private final Theme.ResourcesProvider page;
    private boolean glass, plain, looking;
    /** Something in this bar was given another colour than the one of the theme. */
    private boolean foreign;

    private BarColors(ActionBar bar, Theme.ResourcesProvider page) {
        this.bar = bar;
        this.page = page;
    }

    /** For everything in this bar. The bar keeps it: a binding does not. */
    public static BarColors of(ActionBar bar, Theme.ResourcesProvider page) {
        final Object old = bar.getTag(R.id.neko_bar_colors);
        if (old instanceof BarColors) return (BarColors) old;
        final BarColors colors = new BarColors(bar, page);
        bar.setTag(R.id.neko_bar_colors, colors);
        return colors;
    }

    /** Pages also have an older way to renew their colours, which writes into the title bar. */
    public static int of(ThemeDescription part) {
        return part.viewToInvalidate instanceof ActionBar ? of((ActionBar) part.viewToInvalidate, part.resourcesProvider).getColor(part.getCurrentKey()) : part.getSetColor();
    }

    /** For a page that gives its colour to the bar of a selection as well. */
    public static BarColors plain(ActionBar bar, Theme.ResourcesProvider page) {
        final BarColors colors = of(bar, page);
        colors.plain = true;
        return colors;
    }

    /** The files found on such a page are selected in the bar of the theme: with other signs it needs the colour of the page too. */
    public void selecting() {
        if (getColor(Theme.key_actionBarActionModeDefaultIcon) != Theme.getColor(Theme.key_actionBarActionModeDefaultIcon, page)) bar.setActionModeOverrideColor(Theme.getColor(Theme.key_windowBackgroundWhite, page));
    }

    /** What is typed in the bar. */
    public static void typed(EditTextBoldCursor field, ActionBar bar, Theme.ResourcesProvider page) {
        ThemeBind.textColor(field, Theme.key_actionBarDefaultSearch, of(bar, page));
        ThemeBind.cursorColor(field, Theme.key_actionBarDefaultSearch, of(bar, page));
    }

    /** For the glass above a chat, which the text of the bar lies on. */
    public static Theme.ResourcesProvider glass(ActionBar bar, Theme.ResourcesProvider page) {
        of(bar, page).glass = true;
        return new Glass(page);
    }

    /** A page gives its bar another background after it was made, some again and again while their list moves. */
    public static void shown(ActionBar bar) {
        final Object colors = bar.getTag(R.id.neko_bar_colors);
        if (colors instanceof BarColors) ((BarColors) colors).look();
    }

    private void look() {
        if (looking) return;
        final boolean was = foreign;
        foreign = false;
        for (int key : WRITTEN) getColor(key);
        final boolean now = foreign;
        if (!was && !now) return;
        // some bars paint themselves again when their colours are renewed
        looking = true;
        ThemeBind.updateTree(bar, false);
        looking = false;
        if (was != now) NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
    }

    @Override
    public int getColor(int key) {
        final int shown = plain && key == Theme.key_actionBarActionModeDefaultIcon ? onPage(key, page) : inBar(key);
        foreign |= shown != Theme.getColor(key, page);
        return shown;
    }

    private int inBar(int key) {
        final int home = home(key);
        // the bar of a selection has a colour of its own, except on glass
        if (home < 0 || home == Theme.key_actionBarActionModeDefault && !glass) return Theme.getColor(key, page);
        final boolean sign = key == Theme.key_actionBarDefaultIcon || key == Theme.key_actionBarDefaultArchivedIcon || key == Theme.key_actionBarActionModeDefaultIcon;
        final boolean quiet = key == Theme.key_actionBarDefaultSubtitle;
        final int ground = ground(!sign);
        return first(ground, least(key, ground == Theme.getColor(home, page)), page, key, quiet ? Theme.key_windowBackgroundWhiteGrayText : Theme.key_windowBackgroundWhiteBlackText, Theme.key_actionBarDefaultIcon);
    }

    /** The bar that a theme makes this colour for, -1 for a colour that is not ours to change. */
    private static int home(int key) {
        if (key == Theme.key_actionBarDefaultTitle || key == Theme.key_actionBarDefaultSubtitle || key == Theme.key_actionBarDefaultIcon || key == Theme.key_actionBarDefaultSearch || key == Theme.key_telegram_color_dialogsLogo) return Theme.key_actionBarDefault;
        if (key == Theme.key_actionBarDefaultArchivedTitle || key == Theme.key_actionBarDefaultArchivedIcon) return Theme.key_actionBarDefaultArchived;
        return key == Theme.key_actionBarActionModeDefaultIcon ? Theme.key_actionBarActionModeDefault : -1;
    }

    /** What is behind the text of the bar, or behind its signs. */
    private int ground(boolean text) {
        if (glass) return Theme.getColor(panel(page), page);
        final Drawable back = bar.getBackground();
        // where a list fades out under the bar, only the signs have a glass
        if (back instanceof GlassFadeBlurredDrawable) return Theme.getColor(text ? Theme.key_windowBackgroundGray : Theme.key_windowBackgroundWhite, page);
        final int own = bar.blurredBackground ? bar.getBackgroundColor() : back instanceof ColorDrawable ? ((ColorDrawable) back).getColor() : 0;
        return Color.alpha(own) < 255 ? Theme.getColor(Theme.key_windowBackgroundWhite, page) : own;
    }

    private static int panel(Theme.ResourcesProvider page) {
        return Readable.contrast(Theme.getColor(Theme.key_actionBarDefaultTitle, page), Theme.getColor(Theme.key_chat_topPanelBackground, page)) >= Readable.READ ? Theme.key_chat_topPanelBackground : Theme.key_actionBarDefault;
    }

    /** own: on the bar that the theme made this colour for. */
    private static float least(int key, boolean own) {
        return own ? Readable.SEEN : key == Theme.key_actionBarDefaultSubtitle || key == Theme.key_telegram_color_dialogsLogo ? PALE : Readable.READ;
    }

    /** The themes of Telegraph look as they do there; only one from a file may need help. */
    private static boolean isBuiltIn() {
        return Theme.getActiveTheme().assetName != null;
    }

    /** least: contrast of the first key; the others were not made for this place either. */
    private static int first(int ground, float least, Theme.ResourcesProvider page, int... keys) {
        if (isBuiltIn()) return Theme.getColor(keys[0], page);
        for (int key : keys) {
            final int color = Theme.getColor(key, page);
            if (Readable.contrast(color, ground) >= least) return color;
            least = Readable.READ;
        }
        return Readable.far(ground);
    }

    /** A colour of the bar that a page writes with on itself. */
    public static int onPage(int key, Theme.ResourcesProvider page) {
        final int ground = Theme.getColor(Theme.key_windowBackgroundWhite, page), home = home(key);
        return first(ground, least(key, home >= 0 && ground == Theme.getColor(home, page)), page, key, Theme.key_windowBackgroundWhiteBlackText);
    }

    /** A profile without an own colour is its own title bar: a strong bar of the theme is not seen there. @return the colour of the theme for this key, or of the page */
    public static int inProfile(int key, Theme.ResourcesProvider page) {
        if (key == Theme.key_actionBarDefaultIcon || key == Theme.key_actionBarDefaultSubtitle) return onPage(key, page);
        final int color = Theme.getColor(key, page);
        if (key != Theme.key_actionBarDefault) return color;
        final int window = Theme.getColor(Theme.key_windowBackgroundWhite, page);
        return Readable.contrast(color, window) < BAR ? color : window;
    }

    /** The menus of the main page are written in the colour of its title, also one that is open while the theme changes. */
    public static void menu(ItemOptions menu, Theme.ResourcesProvider page) {
        final Theme.ResourcesProvider rows = key -> inMenu(page);
        final int[] now = new int[1];
        menu.getLayout().setTag(R.id.neko_bar_colors, rows);
        ThemeBind.custom(menu.getLayout(), MENU, Theme.key_actionBarDefaultTitle, rows, () -> now[0], color -> menu.setColors(now[0] = color, color));
    }

    public static int inMenu(Theme.ResourcesProvider page) {
        return first(Theme.getColor(Theme.key_actionBarDefaultSubmenuBackground, page), Readable.READ, page, Theme.key_actionBarDefaultTitle, Theme.key_actionBarDefaultSubmenuItem);
    }

    /** color: of the bar of the theme, with which Telegram decides on the icons of the status bar. @return what really is behind them */
    public static int behind(ActionBar bar, int color, Theme.ResourcesProvider page) {
        if (bar == null || isBuiltIn()) return color;
        final BarColors colors = of(bar, page);
        return colors.glass ? color : colors.ground(true);
    }

    /** A theme with a strong bar has it here as well: its title, its icons and what is typed are made for it. */
    private static final class Glass extends WrappedResourceProvider {

        private final Theme.ResourcesProvider page;

        Glass(Theme.ResourcesProvider page) {
            super(page);
            this.page = page;
        }

        @Override
        public int getColor(int key) {
            return Theme.getColor(key == Theme.key_chat_topPanelBackground ? panel(page) : key, page);
        }

        @Override
        public boolean isDark() {
            return page == null ? Theme.isCurrentThemeDark() : page.isDark();
        }

        @Override
        public boolean isCompactMode() {
            return Theme.isCompactMode(page);
        }
    }
}
