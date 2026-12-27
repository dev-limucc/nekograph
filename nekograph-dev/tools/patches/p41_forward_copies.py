"""Albums and messages without a link preview are sent as copies."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
S = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ShareAlert.java'
x.sub(S, 'result = SendMessagesHelper.getInstance(currentAccount).sendMessage(sendingMessageObjects, key, org.nekograph.Hook.hideSender(', 'result = org.nekograph.Hook.sendCopies(this, sendingMessageObjects, key, withSound, replyTopMsg, price == null ? 0 : price, monoForumPeerId) ? 0 : SendMessagesHelper.getInstance(currentAccount).sendMessage(sendingMessageObjects, key, org.nekograph.Hook.hideSender(')
x.finish()
