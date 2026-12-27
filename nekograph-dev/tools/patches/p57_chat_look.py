"""Floating date, @username, avatar of the contact, reply by swipe, names in copied messages."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
R = 'TMessagesProj/src/main/java/org/telegram/'
C = R + 'ui/ChatActivity.java'
x.sub(C, '        if (floatingDateView == null || isQuickRepliesOrWelcomeMessagesMode()) {\n            return;\n        }\n        if (floatingDateView.getTag() == null) {\n', '        if (floatingDateView == null || isQuickRepliesOrWelcomeMessagesMode() || !org.nekograph.Hook.showsDate() /* NEKO:LK1 */) {\n            return;\n        }\n        if (floatingDateView.getTag() == null) {\n', 1)
x.sub(C, '&& slidingView == null && !inPreviewMode) {\n                    View view = getPressedChildView();\n', '&& slidingView == null && !inPreviewMode && org.nekograph.Hook.repliesBySwipe() /* NEKO:LK2 */) {\n                    View view = getPressedChildView();\n', 1)
x.sub(C, '                            if (!wasTrackingVibrate) {\n', '                            if (!wasTrackingVibrate && org.nekograph.Hook.vibratesOnSwipe() /* NEKO:LK3 */) {\n', 1)
x.sub(C, 'getMessageContent(messageObject, previousUid, ids.size() != 1 && (', 'getMessageContent(messageObject, previousUid, org.nekograph.Hook.copiesName() /* NEKO:LK4 */ && ids.size() != 1 && (', 1)
x.sub(R + 'ui/Cells/ChatMessageCell.java', '        if (currentUser != null) {\n            return UserObject.getUserName(currentUser);\n        } else if (currentChat != null) {\n            if (currentMessageObject != null && (', '        if (currentUser != null) {\n            return org.nekograph.Hook.authorName(currentUser); // NEKO:LK5\n        } else if (currentChat != null) {\n            if (currentMessageObject != null && (', 1)
x.sub(R + 'messenger/MessageObject.java', '        wasUnread = !messageOwner.out && messageOwner.unread;\n', '        wasUnread = !messageOwner.out && messageOwner.unread;\n        forceAvatar = org.nekograph.Hook.showsAvatar(this); // NEKO:LK6\n', 1)
x.finish()
