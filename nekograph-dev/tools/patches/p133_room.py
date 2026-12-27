"""A menu that pours out of a header button stays under it and scrolls when the keyboard leaves little room."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/ActionBar/SimpleActionBarMenuOverlay.java', "        roomBottom = Math.min(height, root.getHeight() - bottomInset - windowLocation[1]) - dp(16);\n", "        if (pour != null) roomTop = pour.room(startRect, roomTop, roomBottom); // NEKO:GC69\n")
x.finish()
