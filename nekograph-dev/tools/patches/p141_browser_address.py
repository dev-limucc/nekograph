"""The entry "In-app browser" has no address yet: it starts with the field for one."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.before('TMessagesProj/src/main/java/org/telegram/ui/ArticleViewer.java', "    private WebActionBar actionBar;\n", "    public boolean askAddress() { if (actionBar == null) return false; if (actionBar.isAddressing()) return true; actionBar.performClick(); return false; } // NEKO:BR1\n")
x.finish()
