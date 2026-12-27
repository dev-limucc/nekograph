"""What the review of saving and forwarding found: order of albums, stop buttons, drafts, refusals, opened view-once media."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
S, U = P + 'messenger/SendMessagesHelper.java', P + 'ui/'
KEPT = 'org.nekograph.feature.kept.Protection.'
ORDER = 'org.nekograph.Hook.keepsOrder('

# ---- order of what is sent
x.sub(S, 'private DelayedMessage findMaxDelayedMessageForMessageId(int messageId, long dialogId) {', 'private DelayedMessage findMaxDelayedMessageForMessageId(int messageId, long dialogId, boolean marked) {')
x.sub(S, f'delayedMessage.type == 0 || {ORDER}delayedMessage.obj)) &&', f'delayedMessage.type == 0 || marked && {ORDER}delayedMessage.obj)) &&')
x.sub(S, 'passOn(findMaxDelayedMessageForMessageId(obj.getId(), peer))', 'passOn(findMaxDelayedMessageForMessageId(obj.getId(), peer, true))')
x.sub(S, 'findMaxDelayedMessageForMessageId(message.finalGroupMessage, message.peer);', f'findMaxDelayedMessageForMessageId(message.finalGroupMessage, message.peer, {ORDER}message.messageObjects.get(0)));', 3)
x.sub(S, 'findMaxDelayedMessageForMessageId(msgObj.getId(), msgObj.getDialogId());', f'findMaxDelayedMessageForMessageId(msgObj.getId(), msgObj.getDialogId(), {ORDER}msgObj));')
x.sub(S, '''        public void markAsError() {
            if (type == 4) {
''', '''        public void markAsError() {
            flushing = true; // NEKO:KO17
            if (type == 4) {
''')
x.sub(S, '''            getConnectionsManager().sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
                TLRPC.InputMedia newInputMedia = null;
''', f'''            final String turning = !message.messageObjects.isEmpty() && {ORDER}message.messageObjects.get(0)) ? "neko_turning_" + message.groupId : null; // NEKO:KO24
            if (turning != null) putToDelayedMessages(turning, message);
            getConnectionsManager().sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {{
                if (turning != null && !turned(turning, message, inputMedia)) return;
                TLRPC.InputMedia newInputMedia = null;
''')
x.sub(S, '''                            FileLog.d("cover media not ready");
                        }
                        return;
                    }
                }
            }

            if (check) {
''', f'''                            FileLog.d("cover media not ready");
                        }}
                        return;
                    }}
                }}
            }}

            if ({ORDER}message.messageObjects.get(0))) message.flushing = true; // NEKO:KO24
            if (check) {{
''')
x.before(S, '''    protected ArrayList<DelayedMessage> getDelayedMessages(String location) {
''', '''    private boolean turned(String key, DelayedMessage message, TLRPC.InputMedia media) { // NEKO:KO24
        final ArrayList<DelayedMessage> turning = delayedMessages.get(key);
        if (turning != null && turning.remove(message) && turning.isEmpty()) delayedMessages.remove(key);
        for (TLRPC.TL_inputSingleMedia one : ((TLRPC.TL_messages_sendMultiMedia) message.sendRequest).multi_media) if (one.media == media) return true;
        return false;
    }

''')
x.after(S, '''    protected void performSendMessageRequestMulti(final TLObject request, final ArrayList<MessageObject> msgObjs, final ArrayList<String> originalPaths, final ArrayList<Object> parentObjects, DelayedMessage delayedMessage, boolean scheduled) {
''', f'''        final DelayedMessage older = !msgObjs.isEmpty() && {ORDER}msgObjs.get(0)) ? findMaxDelayedMessageForMessageId(msgObjs.get(msgObjs.size() - 1).getId(), msgObjs.get(0).getDialogId(), true) : null; // NEKO:KO25
        if (older != null) {{
            older.addDelayedRequest(request, msgObjs, originalPaths, parentObjects, delayedMessage, scheduled);
            return;
        }}
''')

# ---- taking back
x.after(S, '''            TLRPC.Message sendingMessage = removeFromSendingMessages(object.getId(), object.scheduled);
''', '''            removeFromUploadingMessages(object.getId(), object.scheduled); // NEKO:KO15
''')
x.sub(S, 'message.requests.removeIf(r -> r.msgObj != null && r.msgObj.getId() == object.getId()); // NEKO:KO15',
      'message.requests.removeIf(r -> r.msgObj != null ? r.msgObj.getId() == object.getId() : org.nekograph.Hook.withdraw(currentAccount, object.getId(), r.msgObjs, r.originalPaths, r.parentObjects, r.request)); // NEKO:KO15')
x.sub(S, '''                            String keyToRemove = (String) message.extraHashMap.get(messageObject);
                            if (keyToRemove != null) {
''', '''                            String keyToRemove = (String) message.extraHashMap.get(messageObject);
                            final ArrayList<DelayedMessage> same = keyToRemove == null ? null : delayedMessages.get(keyToRemove); // NEKO:KO28
                            if (same != null && same.remove(message) && same.isEmpty()) {
''')
x.sub(S, '''                        break;
                    } else if (message.obj.getId() == object.getId()) {
''', '''                        if (index >= 0) break; // NEKO:KO28
                    } else if (message.obj.getId() == object.getId()) {
''')

# ---- the draft of the chat stays
x.after(S, '        public boolean invert_media;\n', '        public boolean keepDraft; // NEKO:KO27\n')
x.sub(S, 'reqSend.clear_draft = retryMessageObject == null;', 'reqSend.clear_draft = retryMessageObject == null && !sendMessageParams.keepDraft; // NEKO:KO27', 3)
for deep, times in ((28, 2), (24, 2), (20, 1)):
    x.sub(S, 'if (retryMessageObject == null) {\n' + ' ' * deep + 'getMediaDataController().cleanDraft(peer, ', 'if (retryMessageObject == null && !sendMessageParams.keepDraft) { // NEKO:KO27\n' + ' ' * deep + 'getMediaDataController().cleanDraft(peer, ', times)

# ---- loading
x.sub(P + 'messenger/FileLoadOperation.java', 'return isStory && priority < FileLoader.PRIORITY_HIGH;', 'return isStory && priority < FileLoader.PRIORITY_HIGH && !org.nekograph.Hook.keepsLoading(currentAccount, getFileName()); // NEKO:FD7')
x.after(P + 'messenger/FileLoader.java', '''        for (String fileName : loadOperationPathsUI.keySet()) {
            LoadOperationUIObject uiObject = loadOperationPathsUI.get(fileName);
''', '            loadOperationPathsUI.remove(fileName); // NEKO:FD8\n')
def stops(file, line, message, times=1):
    text = line.lstrip(' ')
    x.sub(P + file, line + '\n', ' ' * (len(line) - len(text)) + f'org.nekograph.Hook.stopsLoading({message}); // NEKO:FD9\n' + line + '\n', times)
x.sub(U + 'Cells/ChatMessageCell.java', 'currentMessageObject.loadingCancelled = true;', 'currentMessageObject.loadingCancelled = true; org.nekograph.Hook.stopsLoading(currentMessageObject); // NEKO:FD9', 3)
MINE, LIST = 'FileLoader.getInstance(currentAccount).cancelLoadFile(currentMessageObject.getDocument());', 'AccountInstance.getInstance(UserConfig.selectedAccount).getFileLoader().cancelLoadFile('
for cell in ('ui/Cells/AudioPlayerCell.java', 'ui/Cells/SharedAudioCell.java'): stops(cell, ' ' * 12 + MINE, 'currentMessageObject', 2)
stops('ui/Components/PopupAudioView.java', ' ' * 12 + MINE, 'currentMessageObject')
stops('ui/Components/SharedMediaLayout.java', ' ' * 24 + 'profileActivity.getFileLoader().cancelLoadFile(document);', 'cell.getMessage()')
stops('ui/Components/SearchDownloadsContainer.java', ' ' * 20 + LIST + 'document);', 'cell.getMessage()')
stops('ui/Components/SearchDownloadsContainer.java', ' ' * 40 + LIST + 'messageObject.getDocument());', 'messageObject')
stops('ui/FilteredSearchView.java', ' ' * 20 + LIST + 'document);', 'cell.getMessage()')
stops('messenger/DownloadController.java', ' ' * 12 + 'FileLoader.getInstance(currentAccount).cancelLoadFile(messageObjects.get(i).getDocument(), true);', 'messageObjects.get(i)')
x.sub(U + 'PhotoViewer.java', '''                } else if (id == gallery_menu_cancel_loading) {
                    if (currentMessageObject == null) {
                        return;
                    }
''', '''                } else if (id == gallery_menu_cancel_loading) {
                    if (currentMessageObject == null) {
                        return;
                    }
                    org.nekograph.Hook.stopsLoading(currentMessageObject); // NEKO:FD9
''')
x.sub(U + 'PhotoViewer.java', f'''                    }} else {{
                        {MINE}
                    }}
                }} else if (currentBotInlineResult != null) {{
''', f'''                    }} else {{
                        org.nekograph.Hook.stopsLoading(currentMessageObject); // NEKO:FD9
                        {MINE}
                    }}
                }} else if (currentBotInlineResult != null) {{
''')

# ---- choosing messages and chats
x.sub(U + 'ChatActivity.java', 'm -> { if (m != null) { addToSelectedMessages(m, false); } else { updateActionModeTitle(); updateVisibleRows(); } })) return; // NEKO:D5',
      'm -> { addToSelectedMessages(m, false, m == null); if (m == null) { updateActionModeTitle(); updateVisibleRows(); } })) return; // NEKO:D5')
x.sub(U + 'ChatActivity.java', '''        if (!checkSlowModeAlert()) {
            return;
        }
        if ((scheduleDate != 0) == (chatMode == MODE_SCHEDULED)) {
            waitingForSendingMessageLoad = true;
            if (chatAdapter != null) {
                chatAdapter.checkRemoveBotForumRowsStartThreadRow(true);
            }
        }
        int result = getSendMessagesHelper().sendMessage(arrayList, dialog_id,''', f'''        if (!checkSlowModeAlert()) {{
            return;
        }}
        if ((scheduleDate != 0) == (chatMode == MODE_SCHEDULED)) {{
            waitingForSendingMessageLoad = !{KEPT}any(arrayList); // NEKO:KO26
            if (chatAdapter != null) {{
                chatAdapter.checkRemoveBotForumRowsStartThreadRow(true);
            }}
        }}
        int result = getSendMessagesHelper().sendMessage(arrayList, dialog_id,''')
x.before(P + 'messenger/MessagesController.java', '''        if (DialogObject.isEncryptedDialog(d.id)) {
            return true;
        }
        boolean canAddToForward = true;
''', '        if (org.nekograph.Hook.isReadOnly(currentAccount, d.id)) return false; // NEKO:FW18\n')
x.sub(U + 'Components/ShareAlert.java', 'cell instanceof ProfileSearchCell && ((ProfileSearchCell) cell).isBlocked())) {', 'cell instanceof ProfileSearchCell && ((ProfileSearchCell) cell).isBlocked() || cell instanceof org.telegram.ui.Cells.DialogCell && ((org.telegram.ui.Cells.DialogCell) cell).isBlocked())) { // NEKO:FW19')
x.after(P + 'messenger/MessagesController.java', '''    public boolean updateInterfaceWithMessages(long dialogId, ArrayList<MessageObject> messages, int mode) {
        if (messages == null || messages.isEmpty()) {
            return false;
        }
''', '        if (mode == 0) org.nekograph.Hook.arrived(currentAccount, dialogId, messages); // NEKO:AS1\n')

# ---- opened view-once media stay when the user wants it
D = P + 'messenger/MessagesStorage.java'
x.after(D, '    public void emptyMessagesMedia(long dialogId, ArrayList<Integer> mids) {\n', f'        if ({KEPT}keepsOpened(dialogId)) return; // NEKO:PV1\n')
x.after(U + 'ChatActivity.java', '    private Runnable sendSecretMediaDelete(MessageObject messageObject) {\n', f'        if ({KEPT}keepsOpened(dialog_id)) return null; // NEKO:PV2\n')
x.after(P + 'messenger/MessagesController.java', '''                        long dialogId = taskMedia.keyAt(a);
                        ArrayList<Integer> mids = taskMedia.valueAt(a);
''', f'                        if ({KEPT}keepsOpened(dialogId)) continue; // NEKO:PV3\n')
x.sub(U + 'SecretVoicePlayer.java', 'if (!dismissing && messageObject != null && !messageObject.isOutOwner()) {', 'if (!dismissing && messageObject != null && !messageObject.isOutOwner() && closeAction != null) { // NEKO:PV4')
x.sub(D, '''boolean ifNoLastMessage, int mode, long threadMessageId) {
        if (messages != null) {
            ArrayList<TL_ephemeral.EphemeralMessage> ephemeralMessages = null;
''', f'''boolean ifNoLastMessage, int mode, long threadMessageId) {{
        if (mode == 0) {KEPT}keepMedia(currentAccount, messages); // NEKO:PV5
        if (messages != null) {{
            ArrayList<TL_ephemeral.EphemeralMessage> ephemeralMessages = null;
''')
x.sub(D, '''            try {
                final long selfId = getUserConfig().getClientUserId();
                final boolean scheduled = mode == ChatActivity.MODE_SCHEDULED;
                final boolean quickReplies = mode == ChatActivity.MODE_QUICK_REPLIES;
                final boolean welcomeMessages = mode == ChatActivity.MODE_WELCOME_MESSAGES;
                if (welcomeMessages) {
                    state_messages = database.executeFast("REPLACE INTO welcome_messages''', f'''            try {{
                if (mode == 0) {KEPT}keepMedia(currentAccount, messages.messages); // NEKO:PV6
                final long selfId = getUserConfig().getClientUserId();
                final boolean scheduled = mode == ChatActivity.MODE_SCHEDULED;
                final boolean quickReplies = mode == ChatActivity.MODE_QUICK_REPLIES;
                final boolean welcomeMessages = mode == ChatActivity.MODE_WELCOME_MESSAGES;
                if (welcomeMessages) {{
                    state_messages = database.executeFast("REPLACE INTO welcome_messages''')
x.finish()
