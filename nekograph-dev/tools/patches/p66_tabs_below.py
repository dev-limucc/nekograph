"""The tab bar above the bottom bar instead of below the header."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
D = 'TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java'
B = 'org.nekograph.Hook.bottomTabs(filterTabsView)'
x.sub(D, '            final float filterTabsVisibility = getFilterTabsVisibilityFactor(false);\n            final float topPanelsVisibility', '            final float filterTabsVisibility = org.nekograph.Hook.tabsBelow(filterTabsView) ? 0 : getFilterTabsVisibilityFactor(false); // NEKO:BT1\n            final float topPanelsVisibility', 1)
x.sub(D, '            return navigationBarHeight + additionNavigationBarHeight;\n        }\n    }', '            return navigationBarHeight + additionNavigationBarHeight + ' + B + '; // NEKO:BT2\n        }\n    }', 1)
a = '        if (filterTabsView != null) {\n            filterTabsView.setTranslationY(totalOffset - searchOffset);'
x.sub(D, a, '        if (org.nekograph.Hook.placeTabs(filterTabsView, navigationBarHeight + additionNavigationBarHeight, tabsYOffset)) updateFloatingButtonOffset(); else // NEKO:BT3\n' + a, 1)
x.sub(D, 'Math.max(0, offset - navigationBarHeight - additionFloatingButtonOffset);', 'Math.max(0, offset - navigationBarHeight - additionFloatingButtonOffset - ' + B + '); // NEKO:BT4', 1)
x.sub(D, '-navigationBarHeight - additionFloatingButtonOffset - additionalFloatingTranslation;', '-navigationBarHeight - additionFloatingButtonOffset - additionalFloatingTranslation - ' + B + '; // NEKO:BT5', 1)
x.sub(D, 'mainTabTop = mainTabBottom - dp(DialogsActivity.MAIN_TABS_HEIGHT);', 'mainTabTop = mainTabBottom - dp(DialogsActivity.MAIN_TABS_HEIGHT) - ' + B + '; // NEKO:BT6', 1)
x.sub(D, '            if (hasMainTabs) {\n                iBlur3PositionMainTabs.set(0, mainTabTop', '            if (hasMainTabs || ' + B + ' > 0) { // NEKO:BT7\n                iBlur3PositionMainTabs.set(0, mainTabTop', 1)
a = '            filterTabsView.setPadding(0, dp(7), 0, dp(7));\n'
x.sub(D, a, a + '            if (initialDialogsType != DIALOGS_TYPE_FORWARD) org.nekograph.Hook.tabCounter(filterTabsView, currentAccount, -1); // NEKO:BT8\n', 1)
x.finish()
