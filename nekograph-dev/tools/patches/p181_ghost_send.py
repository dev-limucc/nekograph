"""Ghost mode and the questions before sending, second round: hooks RJ1 to RJ7."""
import sys
from patchlib import Patch

x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
ENTER = P + 'ui/Components/ChatActivityEnterView.java'

# a message that the app has written by itself says nothing about what its user has read
x.sub(P + 'messenger/SendMessagesHelper.java',
      '            newMsg.params = params;\n            if (retryMessageObject == null || !retryMessageObject.resendAsIs) {\n',
      '            newMsg.params = params;\n            org.nekograph.feature.ghost.Ghost.sending(newMsg); // NEKO:RJ1\n            if (retryMessageObject == null || !retryMessageObject.resendAsIs) {\n')

# with a question a recording is kept when the finger is lifted: not one that is too short, and in the page of planned messages the panel asks for the date
DICTATED = '                        if (dictHoldMode && dictation != null && dictation.isEmbedded()) { // [DICT-VOICE]\n'
x.sub(ENTER, '                    if (alpha < 0.45) {\n' + DICTATED,
      '                    if (alpha < 0.45 || recordingAudioVideo && !recordAudioVideoRunnableStarted && (isInVideoMode() || !dictHoldMode) && org.nekograph.feature.send.SendConfirm.tooShort(currentAccount, ChatActivityEnterView.this)) { // NEKO:RJ2\n' + DICTATED)
ENDED = '                    } else {\n                        if (recordAudioVideoRunnableStarted) {\n'
x.sub(ENTER, '                        updateRecordInterface(RECORD_STATE_CANCEL_BY_GESTURE, true);\n' + ENDED,
      '                        updateRecordInterface(alpha < 0.45 ? RECORD_STATE_CANCEL_BY_GESTURE : RECORD_STATE_CANCEL_BY_TIME, true); // NEKO:RJ2\n' + ENDED)
SENT = '                                sendButton.setEffect(effectId = 0);\n                            } else {\n'
x.sub(ENTER, SENT + '                                if (recordingAudioVideo && isInScheduleMode()) {\n',
      SENT + '                                if (recordingAudioVideo && isInScheduleMode() && !org.nekograph.Hook.keepsRecording(isInVideoMode())) { // NEKO:RJ3\n')

# the page to choose a person for a call closes at once, and a question on it with it
CALL = 'VoIPHelper.startCall(user, videoCall, userFull != null && userFull.video_calls_available, LaunchActivity.this, userFull, AccountInstance.getInstance(intentAccount[0]))'
x.sub(P + 'ui/LaunchActivity.java', CALL + ';', 'org.nekograph.feature.send.SendConfirm.pass(() -> ' + CALL + '); // NEKO:RJ4')

# the sticker of an empty chat asks like every other one
x.after(P + 'ui/ChatActivity.java', '                if (org.nekograph.Hook.noGreeting()) return; // NEKO:MH7\n',
        '''                if (org.nekograph.Hook.askMedia(ChatActivity.this, sticker, null, null, (notify, date, repeat) -> { // NEKO:RJ5
                    if (date == 0) animatingDocuments.put(sticker, 0);
                    SendMessagesHelper.getInstance(currentAccount).sendSticker(sticker, null, dialog_id, null, null, null, replyingQuote, null, notify, date, repeat, false, null, getMessageChatSendParams(), 0, getSendMonoForumPeerId(), getSendMessageSuggestionParams());
                })) return;
''', 2)

# a poll without files that waits in the queue has one message, not a list of them
x.sub(P + 'messenger/SendMessagesHelper.java', '((TLRPC.TL_messages_sendMedia) request.request).media instanceof TLRPC.TL_inputMediaPoll) {\n                    performSendMessageRequestMulti(',
      '((TLRPC.TL_messages_sendMedia) request.request).media instanceof TLRPC.TL_inputMediaPoll && request.msgObjs != null) { // NEKO:KO29\n                    performSendMessageRequestMulti(')

# the menu under a GIF comes as fast as the one under a sticker
x.sub(P + 'ui/ContentPreviewViewer.java', 'AndroidUtilities.runOnUIThread(showSheetRunnable, 2000);',
      'AndroidUtilities.runOnUIThread(showSheetRunnable, menuOpenDelay > 0 ? menuOpenDelay : 2000); // NEKO:RJ6')

# a round video from the gallery is made much smaller, so it needs the better filter; a recorded one is not cut and has its size
x.sub(P + 'messenger/video/MediaCodecVideoConvertor.java', '} else if (!isRound && Math.max(resultHeight, resultHeight)',
      '} else if ((!isRound || cropState != null) /* NEKO:RJ7 */ && Math.max(resultHeight, resultHeight)')

x.finish()
