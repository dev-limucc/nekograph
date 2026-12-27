"""The three-dot menu of the chat list can hold our "More" page."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java', '        ItemOptions io = ItemOptions.makeOptions(this, optionsItem);\n', '        ItemOptions io = ItemOptions.makeOptions(this, optionsItem, true); // NEKO:C1b\n')
x.finish()
