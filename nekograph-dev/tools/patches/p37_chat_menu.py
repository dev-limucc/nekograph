"""Our entries in the chat menu; bookmark and edited mark before the time."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
C = 'TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java'
x.before(A, '            if (!isTopic && !ChatObject.isMonoForum(currentChat)) {\n                clearHistoryItem = headerItem.lazilyAddSubItem(', '            org.nekograph.Hook.chatMenu(this, headerItem); // NEKO:CM1\n')
x.before(A, "                // the chat's menu is also opened from the sidebar", '                if (org.nekograph.Hook.chatMenuClick(ChatActivity.this, id)) return; // NEKO:CM2\n')
x.sub(C, '        if (edited) currentTimeString = org.nekograph.Hook.editedMark(currentMessageObject, currentTimeString, timeString, ', '        currentTimeString = org.nekograph.Hook.timeMarks(currentMessageObject, currentTimeString, timeString, edited, ')
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Cells/HintDialogCell.java', '    private BackupImageView imageView;', '    public BackupImageView imageView;')
x.finish()
