"""Forward opens the share sheet with the switches Quote and Caption."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
S = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ShareAlert.java'
x.before(A, '        Bundle args = new Bundle();\n        args.putBoolean("onlySelect", true);\n        args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);\n        args.putInt("messagesCount", canForwardMessagesCount);\n', '        if (org.nekograph.Hook.forward(this, selectedMessagesIds)) return; // NEKO:FW1\n')
x.after(A, '                forwardingMessage = selectedObject;\n                forwardingMessageGroup = selectedObjectGroup;\n', '                if (org.nekograph.Hook.forward(this, forwardingMessage, forwardingMessageGroup)) { forwardingMessage = null; forwardingMessageGroup = null; break; } // NEKO:FW2\n')
x.after(S, '        frameLayout.addView(searchView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 40, Gravity.BOTTOM | Gravity.LEFT, 11, 7, 11, 11));\n', '        org.nekograph.Hook.forwardSwitches(this, frameLayout, searchView); // NEKO:FW3\n')
x.sub(S, 'sendMessage(sendingMessageObjects, key, !showSendersName,false, withSound, 0, 0, replyTopMsg, video_timestamp, price == null ? 0 : price, monoForumPeerId, null);', 'sendMessage(sendingMessageObjects, key, org.nekograph.Hook.hideSender(this, !showSendersName), org.nekograph.Hook.hideCaption(this), withSound, 0, 0, replyTopMsg, video_timestamp, price == null ? 0 : price, monoForumPeerId, null); // NEKO:FW4')
x.sub(S, '        layout.setOrientation(LinearLayout.VERTICAL);\n        if (sendingMessageObjects != null) {\n', '        layout.setOrientation(LinearLayout.VERTICAL);\n        if (sendingMessageObjects != null && !org.nekograph.Hook.isForwardSheet(this)) { // NEKO:FW5\n')
x.finish()
