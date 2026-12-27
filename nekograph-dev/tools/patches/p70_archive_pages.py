"""The archive needs the second page to change tabs."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java', 'int pagesCount = folderId == 0 && communityId == 0 &&', 'int pagesCount = (folderId == 0 || filterTabsView != null) /* NEKO:AT5 */ && communityId == 0 &&', 1)
x.finish()
