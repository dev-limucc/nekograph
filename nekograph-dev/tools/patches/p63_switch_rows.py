"""Our switches have no line before them."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
a = '                checkCell1.setTextAndValueAndCheck(item.text, item.subtext, item.checked, 0, multiline, divider);\n'
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/UniversalAdapter.java', a, a + '                checkCell1.setDrawLine(item.object != org.nekograph.Hook.WRAP); // NEKO:U2\n', 1)
x.finish()
