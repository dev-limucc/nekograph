"""Height of the tab bar and size of its counters."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); U = 'TMessagesProj/src/main/java/org/telegram/ui/'
F = U + 'Components/FilterTabsView.java'; D = U + 'DialogsActivity.java'
x.sub(F, '    private static final float TAB_COUNTER_HEIGHT = 17.333f;\n', '    private float TAB_COUNTER_HEIGHT = 17.333f; // NEKO:T19\n')
x.sub(F, 'countTop + dp(12.5f), textCounterPaint', 'countTop + dp(12.5f * TAB_COUNTER_HEIGHT / 17.333f), textCounterPaint')
x.after(F, '        TAB_PADDING_WIDTH = org.nekograph.Hook.tabMargin(this); // NEKO:T5b\n', '        TAB_COUNTER_HEIGHT = org.nekograph.Hook.tabsResize(this, listView, textCounterPaint); // NEKO:T19b\n')
x.sub(F, 'getPaddingTop() + dp(TABS_HEIGHT_DP) + getPaddingBottom() + (int) getUnreadOnlyBannerHeight();\n', 'getPaddingTop() + dp(org.nekograph.Hook.tabHeight(this)) + getPaddingBottom() + (int) getUnreadOnlyBannerHeight(); // NEKO:T20\n')
x.sub(D, 'dp(36 + 14) + (filterTabsView != null ? filterTabsView.getUnreadOnlyBannerHeight() : 0);\n', 'dp(org.nekograph.Hook.tabHeight(filterTabsView) + 14) + (filterTabsView != null ? filterTabsView.getUnreadOnlyBannerHeight() : 0); // NEKO:T20b\n')
x.sub(D, 'filtersTabHeight = (dp(36 + 7) + filterTabsView.getUnreadOnlyBannerHeight()) * filtersTabVisibility;\n', 'filtersTabHeight = (dp(org.nekograph.Hook.tabHeight(filterTabsView) + 7) + filterTabsView.getUnreadOnlyBannerHeight()) * filtersTabVisibility; // NEKO:T20c\n')
x.finish()
