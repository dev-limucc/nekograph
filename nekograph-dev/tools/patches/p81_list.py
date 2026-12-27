"""Archive in every tab, swiping of chats, groups with topics."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/'
M, D = U + 'messenger/MessagesController.java', U + 'ui/DialogsActivity.java'
H = 'org.nekograph.Hook.'
a = '        dialogsUnreadOnly.clear();\n        if (isAllChatsUnreadOnly()) {'
x.sub(M, a, '        ' + H + 'archiveInTabs(this, selectedDialogFilter); // NEKO:AB1\n' + a, 1)
a = '            if (!onlySelect && parentPage.isDefaultDialogType() && slidingView == null && viewHolder.itemView instanceof DialogCell) {'
x.sub(D, a, '            if (!' + H + 'swipesChats() && !actionBar.isActionModeShowed(null)) return 0; // NEKO:AB2\n' + a, 1)
x.sub(D, 'boolean needOpenChatActivity = dialog != null && dialog.view_forum_as_messages;', 'boolean needOpenChatActivity = dialog != null && dialog.view_forum_as_messages || ' + H + 'topicsAsMessages(); // NEKO:AB3', 1)
x.sub(D, '} else if (!LiteMode.isEnabled(LiteMode.FLAG_CHAT_FORUM_TWOCOLUMN) || TMP_DISABLE_TOPICS_TWO_COLUMNS || communityId != 0) {', '} else if (!LiteMode.isEnabled(LiteMode.FLAG_CHAT_FORUM_TWOCOLUMN) || !' + H + 'topicsBeside() || TMP_DISABLE_TOPICS_TWO_COLUMNS || communityId != 0) { // NEKO:AB4', 1)
x.finish()
