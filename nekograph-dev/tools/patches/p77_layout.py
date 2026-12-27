"""Direction of the screen; names of tabs that are only pictures."""
import re, sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
L = 'TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java'
s = x.load(L); a = s.index('        isRTL = lang.length() == 2'); b = s.index(';', a) + 1
x.files[L] = s[:b] + ' isRTL = org.nekograph.Hook.isRightToLeft(isRTL); // NEKO:SL1' + s[b:]
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/ViewPagerFixed.java', 'setContentDescription(tab.title);', 'setContentDescription(org.nekograph.Hook.tabName(tab.title)); // NEKO:SL2', 1)
x.finish()
