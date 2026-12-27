"""The menu hook gets the chat it belongs to."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java', 'org.nekograph.Hook.messageMenu(selectedObject,', 'org.nekograph.Hook.messageMenu(this, selectedObject,')
x.finish()
