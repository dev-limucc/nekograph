package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;

import org.nekograph.core.Setting;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.Components.FilterTabsView;

/** How a bar of tabs looks and moves: one set of options for the chat list, one for the forward sheet. */
public final class TabLook {

    private static final int FIT = 0, CONTENT = 1;

    public static final TabLook LIST = new TabLook("tabs_", 24), FORWARD = new TabLook("forward_tabs_", 5);

    public final Setting local, style, width, margin, swipe, infinite, invert;

    private TabLook(String key, int gap) {
        local = Setting.toggle(key + "local", R.string.NekoTabsBuiltIn, true).was(key + "hide_local", hidden -> hidden == 0 ? 1 : 0).info(R.string.NekoTabsBuiltInInfo).onChange(Tabs::changed).keywords("folders local hide");
        style = Setting.pick(key + "style", R.string.NekoTabsStyle, TabTitle.MIXED, R.string.NekoTabsStyleIcon, R.string.NekoTabsStyleName, R.string.NekoTabsStyleBoth, R.string.NekoTabsStyleMixed).onChange(Tabs::changed);
        width = Setting.pick(key + "width", R.string.NekoTabsWidth, CONTENT, R.string.NekoTabsWidthFit, R.string.NekoTabsWidthContent).onChange(Tabs::changed);
        margin = Setting.slider(key + "margin", R.string.NekoTabsMargin, gap, 5, 50).when(() -> width.get() == CONTENT).onChange(Tabs::changed);
        swipe = Setting.toggle(key + "swipe", R.string.NekoTabsSwipe, true).info(R.string.NekoTabsSwipeInfo);
        infinite = Setting.toggle(key + "infinite", R.string.NekoTabsInfinite, true).info(R.string.NekoTabsInfiniteInfo);
        invert = Setting.toggle(key + "invert", R.string.NekoTabsInvert, false).info(R.string.NekoTabsInvertInfo).onChange(Tabs::changed);
    }

    /** null: one of Telegram's other bars. */
    public static TabLook of(FilterTabsView bar) {
        return bar == null ? null : bar.getTag() == FORWARD ? FORWARD : TabCounters.knows(bar) ? LIST : null;
    }

    /** The first tab stands on the right: in a language that is written from there, or by the switch, not by both. */
    boolean isTurned() {
        return invert.on() != LocaleController.isRTL;
    }

    /** The place of "All chats", or of the tab that stands first without it. */
    public int first(int count) {
        return isTurned() ? count - 1 : 0;
    }

    /** All tabs share the width of the bar. */
    public boolean fits() {
        return width.get() == FIT;
    }

    /** What the marker of the chosen tab has on each side of its name or icon. With little space between the tabs it takes less, so that it stays clear of its neighbours and of the end of the bar. */
    public static float around(float width, float gap) {
        return Math.max(Math.min(dp(12.5f), dp(gap / 2 + 1)), (dp(28) - width) / 2);
    }

    /** Telegraph counts the space on each side of a tab in the forward sheet, both together in the chat list. */
    public int gap() {
        return fits() ? 5 : this == FORWARD ? 2 * margin.get() : margin.get();
    }
}
