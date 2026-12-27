"""A flick up on a bottom tab is the same as holding it; holding Settings opens ours, as in Telegraph."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java', "        tabsView.addTabToIgnoreClick(tabs[INDEX_PROFILE]);\n", "        org.nekograph.feature.tabs.TabGestures.add(this, tabsView, tabs, tabs[INDEX_SETTINGS]); // NEKO:QL3\n")
x.finish()
