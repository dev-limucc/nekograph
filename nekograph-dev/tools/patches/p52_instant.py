"""Instant delete: a tap on a message."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
x.before(C, '            wasManualScroll = true;\n            boolean result = true;\n            boolean showMenu = true;\n', '            if (org.nekograph.Hook.deletesAt(ChatActivity.this, view)) return true; // NEKO:ID1\n')
x.sub(C, '            if (inPreviewMode) {\n                return;\n            }\n            wasManualScroll = true;\n            if (view instanceof ChatActionCell) {\n', '            if (inPreviewMode) {\n                return;\n            }\n            if (org.nekograph.Hook.deletesAt(ChatActivity.this, view)) return; // NEKO:ID2\n            wasManualScroll = true;\n            if (view instanceof ChatActionCell) {\n', 1)
x.finish()
