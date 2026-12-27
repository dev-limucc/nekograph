"""When tabs come or go, the open tab stays open."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
D = U + 'DialogsActivity.java'
x.sub(U + 'Components/FilterTabsView.java', 'if (!TextUtils.equals(currentTab.title, currentText)) {', 'if (currentTab.title != currentText) { // NEKO:T24')
x.sub(D, '                if (stableId >= 0) {\n                    if (selectWithStableId) {\n',
      '                if (stableId >= 0) {\n'
      '                    if (filterTabsView.selectTabWithStableId(stableId) && viewPages[0].selectedType != filterTabsView.getCurrentTabId()) { // NEKO:T23\n'
      '                        viewPages[0].selectedType = filterTabsView.getCurrentTabId();\n'
      '                        updateCurrentTab = true;\n'
      '                    }\n'
      '                    if (selectWithStableId) {\n')
x.sub(D, '                if (updateCurrentTab) {\n                    switchToCurrentSelectedMode(false);\n                }\n',
      '                if (updateCurrentTab) {\n                    switchToCurrentSelectedMode(false);\n                }\n'
      '                if (statusDrawable != null) org.nekograph.Hook.listTitleChanged(actionBar, statusDrawable, currentAccount, filterTabsView.getCurrentTabId()); // NEKO:H5\n')
x.finish()
