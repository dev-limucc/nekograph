"""Messages of protected chats are sent as new ones, in their order, however long the files take."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
S = P + 'messenger/SendMessagesHelper.java'
HOW = 'currentAccount, messages, peer, forwardFromMyName, hideCaption, notify, scheduleDate, scheduleRepeatPeriod, replyToTopMsg, payStars, monoForumPeerId'

x.sub(S, '        if (org.nekograph.Hook.resend(currentAccount, messages, peer, hideCaption, notify, scheduleDate, replyToTopMsg, payStars, monoForumPeerId)) return 0; // NEKO:KO5\n',
      f'        final Integer secretly = DialogObject.isEncryptedDialog(peer) ? org.nekograph.Hook.resend({HOW}) : null; // NEKO:KO18\n        if (secretly != null) return secretly;\n')
x.sub(S, '''                return 0;
            }
            if (DialogObject.isUserDialog(peer)) {
                TLGen_User sendToUser = getMessagesController().getUser(peer);
                if (sendToUser == null) {
                    return 0;
                }
                chat = null;
''', f'''                return 0;
            }}
            final Integer resent = org.nekograph.Hook.resend({HOW}); // NEKO:KO5
            if (resent != null) return resent;
            if (DialogObject.isUserDialog(peer)) {{
                TLGen_User sendToUser = getMessagesController().getUser(peer);
                if (sendToUser == null) {{
                    return 0;
                }}
                chat = null;
''')
x.sub(S, '''                            } else {
                                AndroidUtilities.runOnUIThread(() -> AlertsCreator.processError(currentAccount, error, null, req));
                            }
                            for (int a1 = 0; a1 < newMsgObjArr.size(); a1++) {
''', '''                            } else if (!org.nekograph.Hook.refused(currentAccount, error, req, messages, newMsgArr, newMsgObjArr, peer, scheduleRepeatPeriod, replyToTopMsg, payStars, monoForumPeerId)) { // NEKO:KO16
                                AndroidUtilities.runOnUIThread(() -> AlertsCreator.processError(currentAccount, error, null, req));
                            }
                            for (int a1 = 0; a1 < newMsgObjArr.size(); a1++) {
''')

x.after(S, '        ArrayList<DelayedMessageSendAfterRequest> requests;\n', '        private boolean flushing; // NEKO:KO17\n')
x.sub(S, '''        public void sendDelayedRequests() {
            if (requests == null || type != 4 && type != 0) {
''', '''        private boolean passOn(DelayedMessage older) { if (older == null) return false; if (older.requests == null) older.requests = requests; else older.requests.addAll(requests); requests = null; return true; } // NEKO:KO20

        public void sendDelayedRequests() {
            if (requests == null || type != 4 && type != 0 && !org.nekograph.Hook.keepsOrder(obj) || org.nekograph.Hook.keepsOrder(obj) && passOn(findMaxDelayedMessageForMessageId(obj.getId(), peer)) || !(flushing = true)) { // NEKO:KO13
''')
x.sub(S, '''            if (check) {
                DelayedMessage maxDelayedMessage = findMaxDelayedMessageForMessageId(msgObj.getId(), msgObj.getDialogId());
''', '''            if (check || org.nekograph.Hook.keepsOrder(msgObj)) { // NEKO:KO10
                DelayedMessage maxDelayedMessage = findMaxDelayedMessageForMessageId(msgObj.getId(), msgObj.getDialogId());
''')
x.sub(S, 'delayedMessage, parentMessage != null ? parentMessage.scheduled : false);', 'delayedMessage, parentMessage != null ? parentMessage.scheduled : scheduled); // NEKO:KO19')
x.sub(S, '                if ((delayedMessage.type == 4 || delayedMessage.type == 0) && delayedMessage.peer == dialogId) {', '                if ((delayedMessage.type == 4 || delayedMessage.type == 0 || org.nekograph.Hook.keepsOrder(delayedMessage.obj)) && !delayedMessage.flushing && delayedMessage.peer == dialogId) { // NEKO:KO11')
x.sub(S, '                        if (maxDelayedMessage == null && maxDalyedMessageId < mid) {', '                        if (maxDelayedMessage == null || mid < maxDalyedMessageId) { // NEKO:KO12')
x.sub(S, '''                        arr.remove(a);
                        a--;
                    } else if (encryptedFile != null && message.sendEncryptedRequest != null) {
''', '''                        arr.remove(a);
                        a--;
                        if (message.type > 0 && message.type < 4 && !org.nekograph.Hook.isIn(delayedMessages.values(), message)) message.sendDelayedRequests(); // NEKO:KO14
                    } else if (encryptedFile != null && message.sendEncryptedRequest != null) {
''')
x.sub(S, '''                    DelayedMessage message = messages.get(a);
                    if (message.type == 4) {
                        int index = -1;
''', '''                    DelayedMessage message = messages.get(a);
                    if (message.requests != null) message.requests.removeIf(r -> r.msgObj != null && r.msgObj.getId() == object.getId()); // NEKO:KO15
                    if (message.type == 4) {
                        int index = -1;
''')

x.sub(P + 'ui/Components/ShareAlert.java', 'org.nekograph.Hook.sendCopies(this, sendingMessageObjects, key, withSound, replyTopMsg, price == null ? 0 : price, monoForumPeerId) ? 0 :', 'org.nekograph.Hook.canSendCopies(this, sendingMessageObjects) ? org.nekograph.Hook.sendCopies(this, sendingMessageObjects, key, withSound, replyTopMsg, price == null ? 0 : price, monoForumPeerId) :')
x.finish()
