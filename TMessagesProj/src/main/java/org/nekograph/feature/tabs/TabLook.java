package org.nekograph.feature.tabs;

import org.nekograph.core.Setting;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.Components.FilterTabsView;

/** How a bar of tabs looks and moves: one set of options for the chat list, one for the forward sheet. */
public final class TabLook {

    private static final int FIT = 0, CONTENT = 1;

    public static final TabLook LIST = new TabLook("tabs_", 24), FORWARD = new TabLook("forward_tabs_", 5);

    public final Setting hideLocal, style, width, margin, swipe, infinite, invert;

    private TabLook(String key, int gap) {
        hideLocal = Setting.toggle(key + "hide_local", R.string.NekoTabsHideLocal, false).onChange(Tabs::changed).keywords("folders");
        style = Setting.pick(key + "style", R.string.NekoTabsStyle, TabTitle.ICON, R.string.NekoTabsStyleIcon, R.string.NekoTabsStyleName, R.string.NekoTabsStyleBoth).onChange(Tabs::changed);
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

    /** All tabs share the width of the bar. */
    public boolean fits() {
        return width.get() == FIT;
    }

    /** Telegraph counts the space on each side of a tab in the forward sheet, both together in the chat list. */
    public int gap() {
        return fits() ? 5 : this == FORWARD ? 2 * margin.get() : margin.get();
    }
}
