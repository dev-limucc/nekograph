"""T18 alone, for the source that already has the rest of p21. A fresh source gets it from p21."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
F18 = 'TMessagesProj/src/main/java/org/telegram/ui/Components/FilterTabsView.java'
x.after(F18, '            title = MessageObject.replaceAnimatedEmoji(title, newEntities, textPaint.getFontMetricsInt());\n            this.noanimate = noanimate;\n', '            if (isDefault) title = org.nekograph.Hook.firstTab(FilterTabsView.this, id, title); // NEKO:T18\n')
x.finish()
