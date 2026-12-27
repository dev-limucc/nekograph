"""Forwarding, sharing and choosing many, third round: what was lost or left out on the way."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
UI = P + 'ui/'

# a picture alone and pictures as files: Telegram forgets that they come again
M = P + 'messenger/SendMessagesHelper.java'
x.sub(M, 'notify, scheduleDate, 0, mode, false, inputContent, sendMessageChatArguments, effectId, false,', 'notify, scheduleDate, /* NEKO:RO1 */ scheduleRepeatPeriod, mode, false, inputContent, sendMessageChatArguments, effectId, false,')
x.sub(M, 'sendAsDocumentsCaptions.get(a), notify, scheduleDate, 0, null, forceDocument,', 'sendAsDocumentsCaptions.get(a), notify, scheduleDate, /* NEKO:RO1 */ scheduleRepeatPeriod, null, forceDocument,')

# the forward sheet: a planned message that comes again, chats that are not loaded yet
A = UI + 'Components/ShareAlert.java'
x.after(A, '                        params.scheduleDate = org.nekograph.Hook.forwardDate(this); // NEKO:FW16\n', '                        params.scheduleRepeatPeriod = org.nekograph.Hook.forwardRepeat(this); // NEKO:RO1\n')
x.sub(A, 'withSound, org.nekograph.Hook.forwardDate(this), 0, replyTopMsg, video_timestamp,', 'withSound, org.nekograph.Hook.forwardDate(this), org.nekograph.Hook.forwardRepeat(this), replyTopMsg, video_timestamp,')
x.sub(A, '        if (listAdapter.dialogs.isEmpty()) {\n            NotificationCenter', '        if (listAdapter.dialogs.isEmpty() || org.nekograph.Hook.isForwardSheet(this)) { // NEKO:RO2\n            NotificationCenter')
x.after(A, '    public void didReceivedNotification(int id, int account, Object... args) {\n        if (id == NotificationCenter.dialogsNeedReload) {\n', '            if (org.nekograph.Hook.forwardLoaded(this)) return; // NEKO:RO2\n')
x.after(A, '            org.nekograph.Hook.forwardChats(ShareAlert.this, dialogs); // NEKO:FW7\n', '            for (TLRPC.Dialog d : dialogs) dialogsMap.put(d.id, d); // NEKO:RO2\n')
x.sub(A, '    private int hasPoll;\n', '    protected int hasPoll; // NEKO:RO3\n    protected boolean hasInvoice;\n')
x.sub(A, 'DialogObject.isEncryptedDialog(dialog.id) && (hasPoll != 0)) {', 'DialogObject.isEncryptedDialog(dialog.id) && (hasPoll != 0 || hasInvoice)) { // NEKO:RO3')
# the topics of a group: our header is higher and shows more, and the row of the group need not be there any more
x.sub(A, 'RecyclerView.LayoutParams.MATCH_PARENT, ActionBar.getCurrentActionBarHeight()));', 'RecyclerView.LayoutParams.MATCH_PARENT, ActionBar.getCurrentActionBarHeight() + dp(org.nekograph.Hook.forwardHeader(ShareAlert.this, 0)))); // NEKO:RO10')
x.after(A, '        searchView.setAlpha(1f - value);\n', '        org.nekograph.Hook.forwardTopics(this, 1f - value); // NEKO:RO10\n')
x.sub(A, '        if (cell == null) {\n            return;\n        }\n\n        if (topicsAnimation != null) {', '        if (cell == null) cell = getMainGridView(); // NEKO:RO10\n\n        if (topicsAnimation != null) {')

# the official list of chats, opened by the viewer, the music player and the list of wallpapers: without a sound, planned and repeated is what it says
PLAYER, WALLS = UI + 'Components/AudioPlayerAlert.java', UI + 'WallpapersListActivity.java'
for F in (UI + 'PhotoViewer.java', PLAYER, WALLS):
    x.sub(F, 'dids.get(0).dialogId == UserConfig.getInstance(currentAccount).getClientUserId() || message != null', 'dids.get(0).dialogId == UserConfig.getInstance(currentAccount).getClientUserId() || message != null || /* NEKO:RO4 */ scheduleDate != 0 || !notify')
    x.sub(F, 'of(message.toString(), did, null, null, null, true, null, null, null, true, 0, 0, null, false));', 'of(message.toString(), did, null, null, null, true, null, null, null, notify, scheduleDate, scheduleRepeatPeriod, null, false)); // NEKO:RO4')
    if F != WALLS: x.sub(F, 'sendMessage(fmessages, did, false, false, true, 0, 0);', 'sendMessage(fmessages, did, false, false, notify, scheduleDate, scheduleRepeatPeriod, null, -1, 0, 0, null); // NEKO:RO4')
LINKS = 'if (!TextUtils.isEmpty(fmessage)) {\n                                    SendMessagesHelper.getInstance(currentAccount).sendMessage(SendMessagesHelper.SendMessageParams.of(fmessage.toString(), did, null, null, null, true, null, null, null, '
x.sub(WALLS, LINKS + 'true, 0, 0, null, false));', LINKS + 'notify, scheduleDate, scheduleRepeatPeriod, null, false)); // NEKO:RO4')
x.sub(PLAYER, 'notify, scheduleDate, 0, 0, savedMusicList,', 'notify, scheduleDate, /* NEKO:RO4 */ scheduleRepeatPeriod, 0, savedMusicList,')
# the same for the link of a gift, and its comment is not dropped; for the comment to what a mini app shares: the request for the message itself has no place for a repetition
for F, PAGE in ((UI + 'Components/Premium/boosts/adapters/GiftInfoAdapter.java', 'baseFragment'), (UI + 'Components/Premium/boosts/PremiumPreviewGiftLinkBottomSheet.java', 'getBaseFragment()')):
    SEND, PLAN = PAGE + '.getSendMessagesHelper().sendMessage(SendMessagesHelper.SendMessageParams.of(', ', did, null, null, null, true, null, null, null, notify, scheduleDate, scheduleRepeatPeriod, null, false)); // NEKO:RO4'
    x.sub(F, SEND + 'slugLink, did, null, null, null, true, null, null, null, true, 0, 0, null, false));', 'if (message != null) ' + SEND + 'message.toString()' + PLAN + '\n                ' + SEND + 'slugLink' + PLAN)
x.sub(UI + 'bots/BotShareSheet.java', 'of(_message.toString(), dialogId, replyToMsg, replyToMsg, null, true, null, null, null, true, 0, 0, null, false));', 'of(_message.toString(), dialogId, replyToMsg, replyToMsg, null, true, null, null, null, notify, scheduleDate, 0, null, false)); // NEKO:RO4')
# a contact shared from its profile goes to every chosen chat
x.sub(UI + 'ProfileActivity.java', """        getSendMessagesHelper().sendMessage(SendMessagesHelper.SendMessageParams.of(user, did, null, null, null, null, notify, scheduleDate, scheduleRepeatPeriod));
        if (!TextUtils.isEmpty(message)) {
            AccountInstance accountInstance = AccountInstance.getInstance(currentAccount);
            SendMessagesHelper.prepareSendingText(accountInstance, message, did, notify, scheduleDate, scheduleRepeatPeriod, 0);
        }
""", """        for (MessagesStorage.TopicKey chosen : dids) { // NEKO:RO11
            getSendMessagesHelper().sendMessage(SendMessagesHelper.SendMessageParams.of(user, chosen.dialogId, null, null, null, null, notify, scheduleDate, scheduleRepeatPeriod));
            if (!TextUtils.isEmpty(message)) SendMessagesHelper.prepareSendingText(getAccountInstance(), message, chosen.dialogId, notify, scheduleDate, scheduleRepeatPeriod, 0);
        }
""")

# what another app gives: its text stays in the field of the list of chats, and what stands there is what every chosen chat gets
L, G = UI + 'DialogsActivity.java', UI + 'LaunchActivity.java'
x.sub(L, 'if (!hasSharedMediaEntries() && sharedLink == null) {', 'if (!hasSharedMediaEntries() && !hasSharedTextOrLink()) { // NEKO:RO5')
x.sub(L, '    private boolean hasSharedTextOrLink() {', '    public boolean hasSharedTextOrLink() { // NEKO:RO6')
x.after(L, '                    dialogsFragment.parentForwardDialogFragment = this;\n', '''                    dialogsFragment.setSharedMedia(sharedMediaEntries, getSharedMediaCaption()); // NEKO:RO8
                    dialogsFragment.setSharedLink(sharedLink, getSharedMediaCaption());
                    dialogsFragment.setSharedText(sharedTextSeed, getSharedMediaCaption());
''')
# who goes back from it has not answered yet: the list before it stays, as it does after a swipe
x.sub(L, '        return super.onBackPressed(invoked);\n', '''        if (!super.onBackPressed(invoked)) return false;
        if (invoked) parentForwardDialogFragment = null; // NEKO:RO9
        return true;
''')
x.after(L, '                    } else if (onlySelect || folderId != 0 || communityId != 0) {\n', '                        parentForwardDialogFragment = null; // NEKO:RO9\n')
x.sub(G, '                    sendingText = message;\n                    message = null;\n                }\n', '''                    sendingText = message;
                    message = null;
                } else {
                    sendingText = org.nekograph.Hook.sharedText(dialogsFragment, sendingText, videoPath == null && voicePath == null && photoPathsArray == null && documentsPathsArray == null && documentsUrisArray == null); // NEKO:RO6
                }
''')
x.before(G, '                        final CharSequence[] m = new CharSequence[]{ sendingText == null ? "" : sendingText };\n', '''                        if (sendingText != null && sendingText.length() > MessagesController.getInstance(account).getCaptionMaxLengthLimit()) { // NEKO:RO6
                            message = sendingText;
                            sendingText = null;
                        }
''')
x.sub(G, 'final CharSequence[] cs = new CharSequence[] { sendingText };', 'final CharSequence[] cs = new CharSequence[] { captionToSend = sendingText != null ? sendingText : captionToSend }; // NEKO:RO6')
x.sub(G, 'dialogsFragment == null || dialogsFragment.notify || _notify;', 'dialogsFragment == null || _notify; // NEKO:RO7')
x.sub(G, '                        SendMessagesHelper.prepareSendingDocuments(accountInstance, documentsPathsArray, documentsOriginalPathsArray, documentsUrisArray, captionToSend, documentsMimeType, did, replyToMsg, replyToMsg, null, null, null, notify, scheduleDate, null, null, 0, false, 0);', '''                        final CharSequence[] caption = { captionToSend };
                        final ArrayList<TLRPC.MessageEntity> styles = accountInstance.getMediaDataController().getEntities(caption, true);
                        SendMessagesHelper.prepareSendingDocuments(accountInstance, documentsPathsArray, documentsOriginalPathsArray, documentsUrisArray, caption[0] == null ? null : caption[0].toString(), styles, documentsMimeType, did, replyToMsg, replyToMsg, null, null, null, notify, scheduleDate, scheduleRepeatPeriod, null, null, 0, false, 0, 0, null); // NEKO:RO7''')

x.finish()
