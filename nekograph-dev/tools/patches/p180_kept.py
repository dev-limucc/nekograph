"""A kept message behaves everywhere like one that is no longer on the server, and the chat around it goes on as if it was gone."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
MC, TC, MO = P + 'messenger/MessagesController.java', P + 'messenger/TranslateController.java', P + 'messenger/MessageObject.java'
CA, AC = P + 'ui/ChatActivity.java', P + 'ui/Components/AlertsCreator.java'
KEPT = 'org.nekograph.feature.kept.Kept.'

# ---- nothing takes its place
x.sub(MC, '''            Integer mid = mids.get(a);
            if (arrayList != null && arrayList.contains(mid)) {
''', f'''            Integer mid = mids.get(a);
            if (arrayList != null && arrayList.contains(mid) || {KEPT}isGone(currentAccount, dialogId, mid, mode)) {{ // NEKO:RI1
''')
x.after(MC, '''            req.id = getInputMessages(result);
            request = req;
        }
        getConnectionsManager().sendRequest(request, (response, error) -> {
            if (error == null) {
                TLGen_messages_Messages messagesRes = (TLGen_messages_Messages) response;
''', f'''                {KEPT}onReload(currentAccount, messagesRes.messages, dialogId, mode); // NEKO:RI2
''')

# ---- he deletes it
x.sub(MC, '''                    Integer mid = messages.get(a);
                    if (mid > 0) {
                        toSend.add(mid);
''', f'''                    Integer mid = messages.get(a);
                    if (mid > 0 && !{KEPT}isGone(currentAccount, dialogId, mid, mode)) {{ // NEKO:RI3
                        toSend.add(mid);
''')
# 0: the server has ended the session; 1 and 2: he did it himself
x.after(MC, '    public void performLogout(int type) {\n', f'        if (type != 0) {KEPT}forgetAccount(currentAccount); // NEKO:RI4\n')
x.sub(MO, 'eventId == 0 && sponsoredId == null && canDeleteMessage(currentAccount, inScheduleMode, messageOwner, chat) || isEphemeral()\n', f'eventId == 0 && sponsoredId == null && (canDeleteMessage(currentAccount, inScheduleMode, messageOwner, chat) || {KEPT}isDeleted(this)) || isEphemeral() // NEKO:RI7\n')
x.sub(AC, '                    .filter(a -> !a.isEphemeral())\n', f'                    .filter(a -> !a.isEphemeral() && (!{KEPT}isDeleted(a) || ChatObject.canUserDoAdminAction(chat, ChatObject.ACTION_DELETE_MESSAGES))) // NEKO:RI8\n')
x.before(AC, '''        final boolean[] deleteForAll = new boolean[1];
        boolean canRevokeInbox = user != null && MessagesController.getInstance(currentAccount).canRevokePmInbox;
''', f'''        final boolean onlyHere = {KEPT}areAllDeleted(selectedMessage, selectedGroup, selectedMessages); // NEKO:RI9
''')
x.sub(AC, '} else if (!scheduled && !isSavedMessages && !ChatObject.isChannel(chat) && encryptedChat == null) {\n', '} else if (!scheduled && !isSavedMessages && !ChatObject.isChannel(chat) && encryptedChat == null && !onlyHere) { // NEKO:RI9\n')
x.sub(AC, '} else if (!hasNotOut && myMessagesCount > 0 && hasNonDiceMessages) {\n', '} else if (!hasNotOut && myMessagesCount > 0 && hasNonDiceMessages && !onlyHere) { // NEKO:RI9\n')
x.sub(AC, '''            if (chat != null && chat.megagroup && !scheduled) {
                if (count == 1) {
''', '''            if (chat != null && chat.megagroup && !scheduled && !onlyHere) { // NEKO:RI9
                if (count == 1) {
''')

x.sub(CA, 'createDeleteMessagesAlert(selectedObject, selectedObjectGroup, true);\n', f'createDeleteMessagesAlert(selectedObject, {KEPT}deletable(selectedObject, selectedObjectGroup, currentChat), true); // NEKO:RI16\n')
# a saved chat, a topic, the direct messages of one person
x.after(P + 'messenger/MessagesStorage.java', '                    markMessagesAsDeletedInternal(selfId, mids, true, 0, 0);\n', f'                    {KEPT}forget(currentAccount, selfId, mids); // NEKO:RI17\n')
x.sub(P + 'messenger/TopicsController.java', '        if (offset == 0) {\n            getMessagesStorage().removeTopic(-chatId, topicId);\n', f'        if (offset == 0) {{\n            {KEPT}forgetTopic(currentAccount, -chatId, topicId); // NEKO:RI17\n            getMessagesStorage().removeTopic(-chatId, topicId);\n')
x.before(CA, '                    getMessagesStorage().removeTopic(-currentChat.id, threadId);\n', f'                    {KEPT}forgetTopic(currentAccount, -currentChat.id, threadId); // NEKO:RI17\n')

# ---- the whole chat is translated
x.sub(TC, '''MAX_SYMBOLS_PER_REQUEST ||
                pendingTranslation.messageIds.size() + 1 >= MAX_MESSAGES_PER_REQUEST) {
''', f'''MAX_SYMBOLS_PER_REQUEST || {KEPT}isOtherKind(message, pendingTranslation.messageIds) || // NEKO:RI5
                pendingTranslation.messageIds.size() + 1 >= MAX_MESSAGES_PER_REQUEST) {{
''')
x.sub(TC, '''                if (isTranscription) {
                    req.flags |= 2;
                    req.text.addAll(pendingTranslation1.messageTexts);
''', f'''                if (isTranscription || {KEPT}isAnyDeleted(currentAccount, dialogId, pendingTranslation1.messageIds)) {{ // NEKO:RI5
                    req.flags |= 2;
                    req.text.addAll(pendingTranslation1.messageTexts);
''')
x.sub(TC, '        if (message.messageOwner.rich_message == null) {\n            return;\n', f'        if (message.messageOwner.rich_message == null || {KEPT}isDeleted(message)) {{ // NEKO:RI6\n            return;\n')

# ---- what was begun with it ends
x.sub(CA, 'if (draftReplyMessage != null && !(threadMessageObject != null && threadMessageObject.getId() == draftReplyMessage.id)) {\n', f'if (draftReplyMessage != null && !(threadMessageObject != null && threadMessageObject.getId() == draftReplyMessage.id) && !{KEPT}isDeleted(currentAccount, MessageObject.getDialogId(draftReplyMessage), draftReplyMessage.id)) {{ // NEKO:RI10\n')
x.before(CA, '    public void fallbackFieldPanel() {\n', '''    /** These messages are no longer on the server: what was begun with them ends. */
    public void nekoGone(java.util.function.Predicate<MessageObject> gone) { // NEKO:RI11
        boolean menu = selectedObject != null && gone.test(selectedObject);
        if (selectedObjectGroup != null) {
            for (MessageObject m : selectedObjectGroup.messages) menu |= gone.test(m);
        }
        if (menu) closeMenu();
        if (editingMessageObject != null && gone.test(editingMessageObject)) hideFieldPanel(true);
        if (replyingMessageObject != null && replyingMessageObject != threadMessageObject && gone.test(replyingMessageObject)) {
            replyingMessageObject = threadMessageObject;
            replyingQuote = null;
            if (messagePreviewParams != null && forwardingPreviewView == null) messagePreviewParams.updateReply(null, null, dialog_id, null);
            if (chatActivityEnterView != null) chatActivityEnterView.setReplyingMessageObject(threadMessageObject, null);
            fallbackFieldPanel();
        }
        if (actionBar == null || !actionBar.isActionModeShowed() || isReport()) return;
        final ArrayList<MessageObject> selected = org.nekograph.feature.select.ChatSelection.all(selectedMessagesIds);
        if (selected.stream().noneMatch(gone)) return;
        canEditMessagesCount = cantDeleteMessagesCount = 0;
        for (MessageObject m : selected) {
            if (m.canEditMessage(currentChat)) canEditMessagesCount++;
            if (!m.canDeleteMessage(chatMode == MODE_SCHEDULED, currentChat)) cantDeleteMessagesCount++;
        }
        addToSelectedMessages(null, false, true);
    }

''')

# ---- its menu: nothing that the server is asked for by its number
x.sub(CA, '            final boolean isEphemeral = message != null && message.isEphemeral();\n            final boolean isReactionsViewAvailable = !isEphemeral && ', f'            final boolean isEphemeral = message != null && (message.isEphemeral() || {KEPT}isDeleted(message)); // NEKO:RI12\n            final boolean isReactionsViewAvailable = !isEphemeral && /* NEKO:RI12 */ !{KEPT}isDeleted(primaryMessage) && ')
x.sub(CA, '            final boolean showPrivateMessageEdit = !suggestEdit && !isEphemeral && (', f'            final boolean showPrivateMessageEdit = !suggestEdit && /* NEKO:RI12 */ (!isEphemeral || {KEPT}isDeleted(message)) && (')
for media, number in ('ToDo', 13), ('Poll', 14):
    x.sub(CA, f'''            if (messageObject == null) return false;
            if (!(_media instanceof TLRPC.TL_messageMedia{media})) return false;
''', f'''            if (messageObject == null || org.nekograph.Hook.isMultiChat(ChatActivity.this) || {KEPT}isDeleted(messageObject)) return false; // NEKO:RI{number}
            if (!(_media instanceof TLRPC.TL_messageMedia{media})) return false;
''')
x.sub(CA, '''        if (messageObject == null) return;
        if (getUserConfig().getClientUserId() == getDialogId() && messageObject.areTags() && !getUserConfig().isPremium()) {
''', f'''        if (messageObject == null || !messageObject.areTags() && {KEPT}isDeleted(messageObject)) return; // NEKO:RI15
        if (getUserConfig().getClientUserId() == getDialogId() && messageObject.areTags() && !getUserConfig().isPremium()) {{
''')

# ---- what can be seen once is saved with one tap while it is open
x.before(P + 'ui/SecretMediaViewer.java', '''        toggleActionBar(true, false);
        showPlayButton(false, false);
''', '''        actionBar.setTitleRightMargin(dp(org.nekograph.feature.kept.OnceSave.inBar(secretDeleteTimer, messageObject) ? 118 : 70)); // NEKO:KO30
''')
x.after(P + 'ui/SecretVoicePlayer.java', '''        containerView.addView(closeButton, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER, 0, 0, 0, 18));
''', '''        org.nekograph.feature.kept.OnceSave.after(closeButton, messageObject, resourcesProvider); // NEKO:KO31
''')
x.finish()
