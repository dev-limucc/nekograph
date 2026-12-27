"""Tab width of both bars, swiping between tabs in the forward sheet."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
R = 'TMessagesProj/src/main/java/org/telegram/ui/Components/'
a = 'additionalTabWidth = trueTabsWidth < width ? (width - trueTabsWidth) / tabs.size() : 0;'
x.sub(R + 'FilterTabsView.java', a, a + ' additionalTabWidth = org.nekograph.Hook.tabExtra(this, additionalTabWidth, width - trueTabsWidth, tabs.size()); // NEKO:T22', 1)
a = '        gridView.setOnItemClickListener('
x.sub(R + 'ShareAlert.java', a, '        org.nekograph.Hook.forwardSwipes(this, gridView); // NEKO:FW17\n' + a, 1)
x.finish()
