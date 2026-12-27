"""Holding the picture of a chat opens our preview sheet, Telegram's own preview or nothing."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java', '        final ArrayList<Long> dialogIdArray = new ArrayList<>();\n        dialogIdArray.add(dialogId);\n', '        if (!isCommunityCell && org.nekograph.Hook.chatPreview(this, dialogId, cell.getHasUnread(), args, () -> markAsRead(dialogId), action -> performSelectedDialogsAction(dialogIdArray, action, true, false))) return true; // NEKO:CP1\n')
x.finish()
