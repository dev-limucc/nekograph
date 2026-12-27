"""An empty tab of the archive is an empty list, not the introduction to the archive."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Adapters/DialogsAdapter.java', 'if (dialogsCount == 0 && parentFragment.isArchive()) {', 'if (dialogsCount == 0 && parentFragment.isArchive() && dialogsType != 7 && dialogsType != 8) { // NEKO:AT6', 1)
x.finish()
