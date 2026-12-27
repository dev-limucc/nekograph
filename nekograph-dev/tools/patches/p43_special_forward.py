"""Special forward: the input edits a copy, a tap opens it, the send button sends the copies."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
E = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java'
x.sub(C, 'return dp(org.nekograph.Hook.MULTI_CHAT_BAR); // NEKO:M5', 'return org.nekograph.Hook.multiChatBarHeight(this, target); // NEKO:M5')
x.sub(C, 'boolean searchGroup, boolean longpress, boolean suggestEdit) {\n        if (actionBar.isActionModeShowed() || isReport()) {\n            return false;\n        }\n', 'boolean searchGroup, boolean longpress, boolean suggestEdit) {\n        if (actionBar.isActionModeShowed() || isReport()) {\n            return false;\n        }\n        if (single && org.nekograph.Hook.messageTapped(this, v)) return true; // NEKO:SF2\n')
x.after(E, '    protected boolean sendMessageInternal(boolean notify, int scheduleDate, int scheduleRepeatPeriod, long payStars, boolean allowConfirm) {\n', '        if (org.nekograph.Hook.sendTyped(parentFragment)) return true; // NEKO:SF1\n')
x.finish()
