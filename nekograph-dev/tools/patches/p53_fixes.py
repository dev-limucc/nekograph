"""Leaving a painting closes the viewer for good; instant delete also works on files."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
x.sub(U + 'PhotoViewer.java', 'leavesPainting()) closePhoto(true, false);', 'leavesPainting()) closePhoto(true, true);', 1)
x.before(U + 'Cells/ChatMessageCell.java', '        if (nekoSide.touch(event)) return true; // NEKO:SB6\n', '        if (org.nekograph.Hook.deletesNow(nekoSide.page())) return false; // NEKO:ID3\n')
x.finish()
