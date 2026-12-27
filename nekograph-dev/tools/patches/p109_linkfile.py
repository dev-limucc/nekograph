"""The file behind a link, in the menu of the send button."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java', '        org.nekograph.feature.ai.AiTools.sendMenu(options, this, parentFragment); // NEKO:AI15\n', '        org.nekograph.feature.send.LinkFile.item(options, this, parentFragment); // NEKO:SF6\n')
x.finish()
