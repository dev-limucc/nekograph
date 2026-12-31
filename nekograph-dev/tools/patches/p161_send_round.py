"""Questions before sending, round videos, bot accounts and three small switches: hooks SX1 and on."""
import sys
from patchlib import Patch

x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
ENTER = P + 'ui/Components/ChatActivityEnterView.java'
CHAT = P + 'ui/ChatActivity.java'
SENDER = P + 'messenger/SendMessagesHelper.java'
GALLERY = P + 'ui/Components/ChatAttachAlertPhotoLayout.java'
LOADER = P + 'messenger/DownloadController.java'
UPDATES = P + 'messenger/MessagesController.java'
CELL = P + 'ui/Cells/ChatMessageCell.java'

# one question before a call, a message and what a bot or the keyboard offers
x.before(P + 'ui/Components/voip/VoIPHelper.java', 'activity.requestPermissions(permissions.toArray(new String[0]), videoCall ? 102 : 101);\n',
         'org.nekograph.feature.send.SendConfirm.callWaits(user); // NEKO:SX1\n\t\t\t\t')
x.sub(P + 'ui/Components/AlertsCreator.java',
      'VoIPHelper.startCall(user, videoCall, userFull != null && userFull.video_calls_available, fragment.getParentActivity(), userFull, fragment.getAccountInstance());',
      'org.nekograph.feature.send.SendConfirm.pass(() -> VoIPHelper.startCall(user, videoCall, userFull != null && userFull.video_calls_available, fragment.getParentActivity(), userFull, fragment.getAccountInstance())); // NEKO:SX2')
x.sub(ENTER, 'if (allowConfirmFinal && !recordingAudioVideo && audioToSend == null && videoToSendMessageObject == null && org.nekograph.Hook.askText(',
      'if (allowConfirmFinal && scheduleDate == 0 && !recordingAudioVideo && audioToSend == null && videoToSendMessageObject == null && org.nekograph.Hook.askText(')
x.before(ENTER, '                            send(inputContentInfo, true, 0, 0);\n',
         '                            if (org.nekograph.feature.send.SendConfirm.picture(parentFragment, inputContentInfo.getDescription().hasMimeType("image/gif"), () -> send(inputContentInfo, true, 0, 0))) return true; // NEKO:SX3\n')
x.after(CHAT, '''                    PhotoViewer.getInstance().openPhotoForSelect(arrayList, mentionContainer.getAdapter().getItemPosition(position), 3, false, botContextProvider, ChatActivity.this);
                } else {
''', '''                    if (org.nekograph.feature.send.SendConfirm.inline(this, result, (notify, date, repeat) -> AlertsCreator.ensurePaidMessageConfirmation(currentAccount, getDialogId(), 1, price -> sendBotInlineResult(result, notify, date, price)))) return; // NEKO:SX4
''')

# without a sound: games, and the bell of a channel says so
x.before(SENDER, '        request.random_id = random_id != 0 ? random_id : getNextRandomId();\n',
         '        if (org.nekograph.feature.send.SendConfirm.silent.on()) request.silent = true; // NEKO:SX5\n')
x.sub(ENTER, 'silent = MessagesController.getNotificationsSettings(currentAccount).getBoolean("silent_" + dialog_id, false);',
      'silent = org.nekograph.feature.send.SendConfirm.silent.on() || MessagesController.getNotificationsSettings(currentAccount).getBoolean("silent_" + dialog_id, false); // NEKO:SX6')
x.before(ENTER, '                        silent = !silent;\n',
         '                        if (org.nekograph.feature.send.SendConfirm.bell(fragment)) return; // NEKO:SX7\n')

# round videos: which camera, one from the gallery, and loading like voice messages
x.sub(P + 'utils/recorder/round/RoundVideoSession.java', 'requestedFacing = org.nekograph.Hook.roundBackCamera() ? CameraFacing.BACK : builder.initialFacing; // NEKO:MH8',
      'requestedFacing = org.nekograph.Hook.roundCamera(builder.initialFacing); // NEKO:MH8')
SWITCH = '''                                delegate.onSwitchRecordMode(!isInVideoMode());
                                setRecordVideoButtonVisible(!isInVideoMode(), true);
'''
x.sub(ENTER, SWITCH, '                                if (!isInVideoMode() && !dictHoldMode && org.nekograph.Hook.asksCamera(sizeNotifierLayout != null ? sizeNotifierLayout : ChatActivityEnterView.this, resourcesProvider, audioVideoSendButton)) delegate.onPreAudioVideoRecord(); else // NEKO:SX8\n' + SWITCH)
x.after(GALLERY, 'starsItem = parentAlert.selectedMenuItem.addSubItem(stars, R.drawable.menu_feature_paid, getString(R.string.PaidMediaButton));\n',
        '        parentAlert.selectedMenuItem.addSubItem(org.nekograph.feature.send.RoundFromVideo.ENTRY, R.drawable.neko_media_round, getString(R.string.NekoRoundFromSend)); // NEKO:SX9\n')
x.after(GALLERY, '    public void onMenuItemClick(int id) {\n',
        '        if (org.nekograph.feature.send.RoundFromVideo.clicked(parentAlert, id, cameraPhotos)) return; // NEKO:SX10\n')
x.after(GALLERY, '''            parentAlert.selectedMenuItem.showSubItem(stars);
        } else {
            parentAlert.selectedMenuItem.hideSubItem(stars);
        }
''', '        parentAlert.selectedMenuItem.setSubItemShown(org.nekograph.feature.send.RoundFromVideo.ENTRY, org.nekograph.feature.send.RoundFromVideo.isOffered(parentAlert)); // NEKO:SX11\n')
x.sub(SENDER, '    private static VideoEditedInfo createCompressionSettings(String videoPath, long videoOffset) {',
      '    public /* NEKO:SX12 */ static VideoEditedInfo createCompressionSettings(String videoPath, long videoOffset) {')
RULE = '''        if (isVideo && preset.preloadVideo && size > maxSize && maxSize > 2 * 1024 * 1024) {
            return (mask & type) != 0 ? 2 : 0;
        } else {
            return (type == AUTODOWNLOAD_TYPE_PHOTO || size != 0 && size <= maxSize) && (type == AUTODOWNLOAD_TYPE_AUDIO || (mask & type) != 0'''
for size, message in (('            size = MessageObject.getMessageSize(msg);\n        }\n', 'msg'), ('        final long size = overrideSize;\n', 'msg'), ('        long size = MessageObject.getMessageSize(message);\n', 'message')):
    x.sub(LOADER, size + RULE, size + RULE + ' || org.nekograph.Hook.loadsRound(%s) /* NEKO:SX13 */' % message)
x.sub(CHAT, '        if (videoEditedInfo != null && videoEditedInfo.roundVideo) {\n            AndroidUtilities.runOnUIThread(closeInstantCameraAnimation = () -> {',
      '        if (videoEditedInfo != null && videoEditedInfo.roundVideo && !org.nekograph.feature.send.RoundFromVideo.isFromGallery(videoEditedInfo)) { // NEKO:SX25\n            AndroidUtilities.runOnUIThread(closeInstantCameraAnimation = () -> {')
x.sub(CHAT, 'if (message.type == MessageObject.TYPE_ROUND_VIDEO && instantCameraView != null && instantCameraView.getTextureView() != null) {',
      'if (message.type == MessageObject.TYPE_ROUND_VIDEO && !org.nekograph.feature.send.RoundFromVideo.isFromGallery(message.videoEditedInfo) /* NEKO:SX26 */ && instantCameraView != null && instantCameraView.getTextureView() != null) {')

# a bot account goes on when Telegram's answer cannot be used, and does not ask for what bots may not have
x.after(UPDATES, '''            } else {
                gettingDifference = false;
                getConnectionsManager().setIsUpdating(false);
                FileLog.d("received: isUpdating = false");
''', '                org.nekograph.feature.login.BotAccount.goOn(currentAccount); // NEKO:SX14\n')
x.after(P + 'tgnet/ConnectionsManager.java', '''                            resp = object.deserializeResponseT(buff, magic, true);
                        } catch (Exception e2) {
''', '                            org.nekograph.feature.login.BotAccount.unreadable(currentAccount, object); // NEKO:SX15\n')
x.after(UPDATES, '    private void resetDialogs(boolean query, int seq, int newPts, int date, int qts) {\n',
        '        if (org.nekograph.feature.login.BotAccount.skipsReset(currentAccount)) return; // NEKO:SX16\n')
x.after(P + 'messenger/MediaDataController.java', '    public void loadFeaturedStickers(boolean emoji, boolean cache) {\n',
        '        if (org.nekograph.feature.login.BotAccount.isBot(currentAccount)) return; // NEKO:SX17\n')

# own messages without ticks, and without the long way out of the text field
x.before(P + 'ui/Cells/ChatMessageTransitionParams.java', '            if (cell.currentMessageObject.notime || cell.currentMessageObject.isQuickReply()) {\n',
         '            if (org.nekograph.feature.bubble.Tick.hidden.on()) drawCheck1 = drawCheck2 = false; // NEKO:SX18\n')
x.after(CELL, '    public int timeWidth;\n', '    private int nekoTicks; // NEKO:SX19\n')
x.after(CELL, '            signWidth = 0;\n        }\n', '        timeWidth -= nekoTicks = org.nekograph.feature.bubble.Tick.room(this, messageObject, nekoTicks); // NEKO:SX19\n')
for width in ('this.timeWidth', 'timeWidth'):
    x.after(CELL, '                additionalX += %s - timeLayout.getLineWidth(0);\n' % width, '                additionalX += nekoTicks; // NEKO:SX20\n')
x.before(P + 'ui/recyclerview/ChatListItemAnimator.java', '                if (chatMessageCell.getMessageObject().isVoice()) {\n',
         '                if (!org.nekograph.feature.message.ChatLook.fastSend.on()) // NEKO:SX21\n')

# a start from the icon goes on in the chat used last
x.before(P + 'ui/LaunchActivity.java', '        handleIntent(getIntent(), false, savedInstanceState != null, false, null, true, true);\n',
         '        org.nekograph.feature.chatlist.LastChat.lead(currentAccount, getIntent(), savedInstanceState); // NEKO:SX22\n')
x.after(CHAT, '        org.nekograph.feature.people.SpecialNotice.hide(currentAccount, dialog_id); // NEKO:PE3\n',
        '        org.nekograph.feature.chatlist.LastChat.seen(this); // NEKO:SX23\n')
x.after(UPDATES, '    protected void deleteDialog(long did, int first, int onlyHistory, int max_id, boolean revoke, TLGen_InputPeer peer, long taskId) {\n',
        '        if (onlyHistory == 0) org.nekograph.feature.chatlist.LastChat.forget(currentAccount, did); // NEKO:SX24\n')

x.finish()
