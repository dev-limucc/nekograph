"""What the button before the three dots of a chat is."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
H = 'org.nekograph.Hook.'
a = '            searchIconItem.setContentDescription(LocaleController.getString(R.string.Search));\n'
x.sub(C, a, a + '            ' + H + 'extraIcon(this, searchIconItem); // NEKO:XI2\n', 1)
a = '                    if (headerItem != null) {\n                        headerItem.hideSubItem(search);'
x.sub(C, a, a.replace('headerItem != null', 'headerItem != null && ' + H + 'isExtraSearch()').replace(' {\n', ' { // NEKO:XI3\n'), 1)
s = x.load(C); n = s.count('showAudioCallAsIcon = !inPreviewMode;'); assert n == 2, n
x.sub(C, 'showAudioCallAsIcon = !inPreviewMode;', 'showAudioCallAsIcon = !inPreviewMode && ' + H + 'isExtraSearch(); // NEKO:XI4', 2)
x.sub(C, 'org.nekograph.Hook.calls() && !inPreviewMode; // NEKO:CL6', 'org.nekograph.Hook.calls() && ' + H + 'isExtraSearch() && !inPreviewMode; // NEKO:CL6', 1)
x.finish()
