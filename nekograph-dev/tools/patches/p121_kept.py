"""Ghost mode, deleted messages and earlier texts."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
x.sub(J + 'tgnet/ConnectionsManager.java', 'org.nekograph.Hook.blockReport(object,', 'org.nekograph.Hook.blockReport(currentAccount, object,')
x.sub(J + 'messenger/MessagesController.java', '        if (editingMessages != null) {\n            for (int b = 0, size = editingMessages.size(); b < size; b++) {\n                TLGen_messages_Messages_messages messagesRes',
      '        org.nekograph.feature.kept.Kept.onEdit(currentAccount, editingMessages); // NEKO:KP1\n        deletedMessages = org.nekograph.feature.kept.Kept.onDelete(currentAccount, deletedMessages); // NEKO:KP2\n        if (editingMessages != null) {\n            for (int b = 0, size = editingMessages.size(); b < size; b++) {\n                TLGen_messages_Messages_messages messagesRes')
M = J + 'messenger/MessagesController.java'
x.sub(M, 'public boolean isChatNoForwards(TLGen_Chat chat) {\n        if (chat == null) {', 'public boolean isChatNoForwards(TLGen_Chat chat) {\n        if (chat == null || org.nekograph.feature.kept.Protection.saving.on()) { // NEKO:KO1')
x.sub(M, 'public boolean isUserNoForwards(TLGen_UserFull userFull) {\n        if (userFull == null) {', 'public boolean isUserNoForwards(TLGen_UserFull userFull) {\n        if (userFull == null || org.nekograph.feature.kept.Protection.saving.on()) { // NEKO:KO2')
O = J + 'messenger/MessageObject.java'
x.sub(O, '        messageOwner = message;\n        replyMessageObject = replyToMessage;', '        messageOwner = message;\n        wasProtected = org.nekograph.feature.kept.Protection.lift(message); // NEKO:KO3\n        replyMessageObject = replyToMessage;')
x.sub(O, '    public MessageObject(int accountNum, TLRPC.Message message, String formattedMessage,', '    public boolean wasProtected; // NEKO:KO4\n    public MessageObject(int accountNum, TLRPC.Message message, String formattedMessage,')
C = J + 'ui/ChatActivity.java'
x.sub(C, '                SecretMediaViewer.getInstance().openMedia(message, photoViewerProvider, openAction, closeAction);', '                org.nekograph.feature.kept.Protection.opened(message); // NEKO:KO6\n                SecretMediaViewer.getInstance().openMedia(message, photoViewerProvider, openAction, closeAction);')
x.sub(C, '                secretVoicePlayer = new SecretVoicePlayer(getContext());', '                org.nekograph.feature.kept.Protection.opened(cell.getMessageObject()); // NEKO:KO7\n                secretVoicePlayer = new SecretVoicePlayer(getContext());')
A = '        if (org.nekograph.Hook.isReadOnly(currentAccount, peer)) return 0; // NEKO:CS6\n'
x.after(J + 'messenger/SendMessagesHelper.java', A, '        if (org.nekograph.Hook.resend(currentAccount, messages, peer, hideCaption, notify, scheduleDate, replyToTopMsg, payStars, monoForumPeerId)) return 0; // NEKO:KO5\n')
x.finish()
