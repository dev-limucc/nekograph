"""A tab with only an icon is as wide as the icon, not as its hidden name."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/Components/FilterTabsView.java', '            int width = titleWidth = (int) Math.ceil(HintView2.measureCorrectly(title, textPaint));\n', '            width = titleWidth = org.nekograph.Hook.tabTitleWidth(title, width); // NEKO:T21\n')
x.finish()
