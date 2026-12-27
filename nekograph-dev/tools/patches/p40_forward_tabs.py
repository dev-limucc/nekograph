"""Folder tabs and a category button under the search field of the forward sheet."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
S = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ShareAlert.java'
x.sub(S, 'darkTheme && linkToCopy[1] != null ? 111 : 58', 'headerHeight()', 6)
x.sub(S, 'darkTheme && linkToCopy[1] != null ? 109 : 56', 'headerHeight() - 2', 2)
x.before(S, '    private int getCurrentTop() {\n', '    private int headerHeight() { return org.nekograph.Hook.forwardHeader(this, darkTheme && linkToCopy[1] != null ? 111 : 58); } // NEKO:FW6\n\n    protected void reloadChats() { listAdapter.fetchDialogs(); }\n\n')
x.after(S, '            dialogs.addAll(archivedDialogs);\n', '            org.nekograph.Hook.forwardChats(ShareAlert.this, dialogs); // NEKO:FW7\n')
x.finish()
