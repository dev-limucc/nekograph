"""Messages of blocked people take no room in groups."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
B = 'org.nekograph.feature.message.BlockedPeople.'
x.sub(C, '                return messages.get(position - messagesStartRow).contentType;\n            } else if (position == botInfoRow) {', f'                return {B}type(ChatActivity.this, messages.get(position - messagesStartRow)); // NEKO:BL1\n            }} else if (position == botInfoRow) {{')
x.after(C, '                cell.setDelegate(getChatMessageCellDelegate());\n                view = cell;\n            }\n', f'            view = {B}row(mContext, viewType, view, themeDelegate); // NEKO:BL2\n')
x.after(C, '        } else if (id == NotificationCenter.blockedUsersDidLoad) {\n', f'            if (chatAdapter != null) {B}loaded(this, () -> chatAdapter.notifyDataSetChanged(false)); // NEKO:BL3\n')
x.finish()
