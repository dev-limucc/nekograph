"""The voice-to-text button stays above our side buttons."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageAudio.java'
x.sub(A, '                cell.sideStartY - dp(32 + 8),\n', '                cell.nekoSide.above(cell.sideStartY - dp(32 + 8)), // NEKO:SB10\n', 1)
x.finish()
