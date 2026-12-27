"""The News page only for those who want it; Contacts takes its place."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java', '    public boolean newsFeedAllowed() {\n', '        if (!org.nekograph.Hook.newsWanted()) return false; // NEKO:NW1\n')
x.finish()
