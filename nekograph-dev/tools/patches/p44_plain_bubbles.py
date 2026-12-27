"""Special forward shows only the messages, without names and photos."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java', '                    messageCell.isChat = currentChat != null || UserObject.isUserSelf(currentUser) || UserObject.isReplyUser(currentUser) || (chatMode == MODE_SEARCH);\n', '                    if (org.nekograph.Hook.plainBubbles(ChatActivity.this)) messageCell.isChat = false; // NEKO:SF3\n')
x.finish()
