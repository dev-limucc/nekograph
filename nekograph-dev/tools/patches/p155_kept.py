"""Deleted messages are kept in every case and behave honestly, and no edit is missing in the history."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
MC, MS, MO, CA = P + 'messenger/MessagesController.java', P + 'messenger/MessagesStorage.java', P + 'messenger/MessageObject.java', P + 'ui/ChatActivity.java'
KEPT = 'org.nekograph.feature.kept.Kept.'

# ---- others delete
x.after(P + 'messenger/ApplicationLoader.java', '''        org.nekograph.feature.account.Accounts.start(); // NEKO:NT14
''', f'''        {KEPT}start(); // NEKO:KE1
''')
x.sub(P + 'messenger/PushListenerController.java', 'NotificationsController.getInstance(currentAccount).removeDeletedMessagesFromNotifications(deletedMessages, false);', f'if (!{KEPT}deleted.on()) NotificationsController.getInstance(currentAccount).removeDeletedMessagesFromNotifications(deletedMessages, false); // NEKO:KE2')
x.after(MC, '''    protected void deleteMessagesByPush(long dialogId, ArrayList<Integer> ids, long channelId) {
''', f'''        if ({KEPT}onPushDelete(currentAccount, ids, channelId)) return; // NEKO:KE3
''')

# ---- he deletes
x.after(MC, '''                getMessagesStorage().markMessagesAsDeleted(dialogId, messages, true, forAll, 0, topicId);
''', f'''                if (!cacheOnly) {KEPT}forget(currentAccount, dialogId, messages); // NEKO:KE4
''')
x.before(MC, '''        deleteDialog(did, 1, onlyHistory, 0, revoke, null, 0);
''', f'''        if (onlyHistory < 2) {KEPT}forgetChat(currentAccount, did); // NEKO:KE5
''')
x.sub(MC, 'deleteDialog(did, onlyHistory, false);', 'deleteDialog(did, 1, onlyHistory, 0, false, null, 0); // NEKO:KE6')
x.sub(P + 'ui/Components/AlertsCreator.java', 'accountInstance.getMessagesController().deleteDialog(dialog_id, 0);', 'accountInstance.getMessagesController().deleteDialog(dialog_id, 0, false); // NEKO:KE7', 2)
x.after(MC, '''                    getMessagesStorage().markMessagesAsDeleted(dialogId, dbMessages, false, true, 0, 0);
''', f'''                    {KEPT}forget(currentAccount, dialogId, dbMessages); // NEKO:KE8
''')
x.after(MS, '''                markMessagesAsDeletedInternal(dialogId, mids, false, 0, 0);
''', f'''                {KEPT}forget(currentAccount, dialogId, mids); // NEKO:KE9
''')

# ---- a page of the history, an own edit
x.after(MS, '''                if (mode == 0) org.nekograph.feature.kept.Protection.keepMedia(currentAccount, messages.messages); // NEKO:PV6
''', f'''                if (mode == 0) {KEPT}onHistory(currentAccount, messages.messages, dialogId, load_type, max_id, threadMessageId); // NEKO:KE10
''')
x.after(P + 'messenger/SendMessagesHelper.java', '''            } else if (req instanceof TLMethod_messages_editMessage) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (error == null) {
''', f'''                        {KEPT}onOwnEdit(msgObj); // NEKO:KE11
''')

# ---- what the server refuses
x.sub(MO, '''    public boolean canSetReaction() {
        if (isEphemeral()) {
''', f'''    public boolean canSetReaction() {{
        if (isEphemeral() || {KEPT}isDeleted(this)) {{ // NEKO:KE12
''')
x.sub(MO, 'return !isEphemeralAndNotWelcome() && canEditMessage(currentAccount, messageOwner, chat, scheduled);', f'return !isEphemeralAndNotWelcome() && !{KEPT}isDeleted(this) && canEditMessage(currentAccount, messageOwner, chat, scheduled); // NEKO:KE13')
x.sub(CA, '''                            message.isEphemeral() && message.isOut()
                        ) {
                            slidingViewSetOffset(0);
''', f'''                            message.isEphemeral() && message.isOut() || {KEPT}isDeleted(message) // NEKO:KE14
                        ) {{
                            slidingViewSetOffset(0);
''')
x.sub(CA, '            return !isFactCheck && (\n', f'            return !isFactCheck && (selectedView == null || selectedView.getMessageObject() == null || !{KEPT}isDeleted(selectedView.getMessageObject())) && ( // NEKO:KE15\n')
x.sub(CA, 'actionsButtonsLayout.showReplyButton(newVisibility == View.VISIBLE, true);', f'actionsButtonsLayout.showReplyButton(newVisibility == View.VISIBLE && !{KEPT}isAnyDeleted(org.nekograph.feature.select.ChatSelection.all(selectedMessagesIds)), true); // NEKO:KE16')
x.sub(CA, '                        TLGen_InputPeer inputPeer = selectedObject != null && (', f'                        TLGen_InputPeer inputPeer = /* NEKO:KE17 */ {KEPT}isAnyDeleted(org.nekograph.feature.message.MessageMenu.messages(message, groupedMessages)) || selectedObject != null && (')
x.sub(CA, 'if (isInScheduleMode() || primaryMessage == null) {', f'if (isInScheduleMode() || primaryMessage == null || {KEPT}isDeleted(primaryMessage)) {{ // NEKO:KE18')

# ---- how many of an album
x.sub(P + 'ui/Cells/ChatMessageCell.java', 'org.nekograph.Hook.timeMarks(currentMessageObject, currentTimeString', 'org.nekograph.Hook.timeMarks(currentMessageObject, currentMessagesGroup, currentTimeString')
x.finish()
