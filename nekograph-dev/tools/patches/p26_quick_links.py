"""A long press on the Chats tab opens Quick Links, as in Telegraph."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java', '    private boolean openFoldersSelector(View anchor) {\n        if (getContext() == null || getParentActivity() == null) return false;\n', '        if (org.nekograph.Hook.quickLinks(this, anchor)) return true; // NEKO:QL1\n')
x.finish()
