"""Files of a chat: what is done with a message from a list of many chats goes to the real message; select between and the
download queue in every list; one chat's files from its tabs; the switches of the music player."""
import sys
from patchlib import Patch

x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/messenger/'
U = 'TMessagesProj/src/main/java/org/telegram/ui/'


def real(hook, file, line, times=1):
    """getId() -> getRealId(): on a page with bubbles of many chats the first one is only a number of the page."""
    x.sub(file, line + '\n', line.replace('.getId()', '.getRealId()') + f' // NEKO:{hook}\n', times)


# the viewer
PV = U + 'PhotoViewer.java'
for key in 'message_id', 'reply_to':
    x.sub(PV, f'args.putInt("{key}", currentMessageObject.getId());\n', f'args.putInt("{key}", org.nekograph.Hook.numberInChat(parentChatActivity, currentMessageObject)); // NEKO:RC1\n')
real('RC1', PV, 'link = "https://" + MessagesController.getInstance(currentAccount).linkPrefix + "/" + username + "/" + msg.getId();')
real('RC1', PV, 'arr.add(obj.getId());')
x.after(PV, '''                } else if (id == gallery_menu_showall) {
''', '''                    if (currentDialogId == 0 && currentMessageObject != null) currentDialogId = currentMessageObject.getDialogId(); // NEKO:RC1
''')
x.after(PV, '''                } else if (id == gallery_menu_delete) {
                    if (parentActivity == null || placeProvider == null) {
                        return;
                    }
''', '''                    if (org.nekograph.Hook.deletesFromList(parentChatActivity, currentMessageObject, () -> closePhoto(false, false))) return; // NEKO:RC2
''')
# the pictures of a link carry the id of its message
x.sub(M + 'MessageObject.java', '        message.realId = getId();\n', '        message.realId = getRealId(); // NEKO:RC1\n')

# the players
AP = U + 'Components/AudioPlayerAlert.java'
real('RC3', AP, 'args.putInt("message_id", messageObject.getId());', 2)
real('RC3', AP, 'final int msg_id = messageObject.getId();', 2)
FV = U + 'Components/FragmentContextView.java'
real('RC3', FV, 'chatActivity.scrollToMessageId(messageObject.getId(), 0, false, 0, true, 0);')
real('RC3', FV, 'args.putInt("message_id", messageObject.getId());')
x.sub(U + 'Components/TranscribeButton.java', 'int messageId = messageObject.messageOwner.id;\n', 'int messageId = messageObject.getRealId(); // NEKO:RC3\n')
MC = M + 'MessagesController.java'
real('RC3', MC, 'getMessagesStorage().markMentionMessageAsRead(-messageObject.messageOwner.peer_id.channel_id, messageObject.getId(), messageObject.getDialogId());')
real('RC3', MC, '        arrayList.add(messageObject.getId());')
x.sub(MC, '''        if (messageObject.getId() < 0) {
            markMessageAsRead(messageObject.getDialogId(), messageObject.messageOwner.random_id, Integer.MIN_VALUE);
''', '''        if (messageObject.getRealId() < 0) { // NEKO:RC3
            markMessageAsRead(messageObject.getDialogId(), messageObject.messageOwner.random_id, Integer.MIN_VALUE);
''')
real('RC3', MC, 'req.id.add(messageObject.getId());', 2)

# forwarding and the buttons of a bot
SH = M + 'SendMessagesHelper.java'
real('RC4', SH, '                if (msgObj.getId() <= 0 || msgObj.needDrawBluredPreview()) {')
real('RC4', SH, 'newMsg.fwd_from.channel_post = msgObj.getId();')
real('RC4', SH, 'newMsg.fwd_from.saved_from_msg_id = msgObj.getId();')
real('RC4', SH, 'newMsg.params.put("fwd_id", "" + msgObj.getId());')
real('RC4', SH, 'newMsg.fwd_msg_id = msgObj.getId();')
real('RC4', SH, 'if (messages.get(i).getId() == msgObj.replyMessageObject.getId()) {')
real('RC4', SH, 'req.msg_id = messageObject.getId();', 6)
real('RC4', SH, 'inputInvoice.msg_id = messageObject.getId();')
real('RC4', SH, 'final String key = messageObject.getDialogId() + "_" + messageObject.getId() + "_" + Utilities.bytesToHex(button.getData()) + "_" + type;', 2)
real('RC4', SH, 'waitingForCallbackMap.get(messageObject.getDialogId() + "_" + messageObject.getId());')
real('RC4', SH, 'waitingForCallbackMap.put(messageObject.getDialogId() + "_" + messageObject.getId(), keys = new ArrayList<>());')

# the next steps of reactions, votes, payments and prizes
real('RC11', SH, 'final int messageId = messageObject.getId();', 2)
real('RC11', SH, 'getMessagesStorage().toggleTodo(messageObject.getDialogId(), messageObject.getId(), task.id, enabled, send_as);')
real('RC11', MC, 'req.msg_id = messageObject.getId();')
real('RC11', U + 'Stars/StarsController.java', '        int msg_id = messageObject.getId();')
real('RC11', U + 'Stars/StarsController.java', 'return new MessageId(msg.getDialogId(), msg.getId());')
real('RC11', U + 'Components/ReactedUsersListView.java', 'getList.id = message.getId();')
real('RC11', U + 'Components/PollVotesAlert.java', 'req.id = messageObject.getId();', 2)
real('RC11', U + 'PaymentFormActivity.java', 'inputInvoice.msg_id = messageObject.getId();', 3)
real('RC11', U + 'Components/Premium/boosts/BoostRepository.java', 'req.msg_id = messageObject.getId();')

# a poll or a list in a preview is not voted on: the tap belongs to the page
x.after(U + 'Cells/ChatMessageCell.java', '    public boolean isBotForum;\n', '    public boolean nekoPreview; // NEKO:RC12\n')
x.after(U + 'ChatActivity.java', 'messageCell.isChat = false; // NEKO:SF3\n', '                    messageCell.nekoPreview = org.nekograph.Hook.plainBubbles(ChatActivity.this); // NEKO:RC12\n')
x.sub(U + 'Cells/ChatMessagePoll.java', '    boolean checkPollButtonMotionEvent(MotionEvent event) {\n        if (cell.', '    boolean checkPollButtonMotionEvent(MotionEvent event) {\n        if (cell.nekoPreview /* NEKO:RC12 */ || cell.')

# half a file and the list of its missing parts go or stay together
x.sub(U + 'CacheControlActivity.java', 'namelc.endsWith(".temp") || namelc.endsWith(".preload");\n', 'namelc.endsWith(".temp") || namelc.endsWith(".preload") || namelc.endsWith(".pt") || namelc.endsWith(".iv"); // NEKO:RC13\n', 2)

# the selection bar of the search: in Telegraph's order, with the download queue as an icon; its downloads are a list too
SP = U + 'Components/SearchViewPager.java'
between = "            org.nekograph.Hook.betweenIcon(actionMode.addItemWithWidth(org.nekograph.Hook.SELECT_BETWEEN, R.drawable.neko_between, AndroidUtilities.dp(44), getString(R.string.NekoSelectBetween))); // NEKO:S8\n"
x.sub(SP, between, '')
x.before(SP, '            speedItem = actionMode.addItemWithWidth(speedItemId, ', between)
x.after(SP, '            gotoItem = actionMode.addItemWithWidth(gotoItemId, R.drawable.msg_message, AndroidUtilities.dp(54), getString(R.string.AccDescrGoToMessage));\n',
        '            org.nekograph.Hook.selectionIcon(actionMode.addItemWithWidth(org.nekograph.Hook.SELECTION_QUEUE, R.drawable.neko_download_manager, AndroidUtilities.dp(44), getString(R.string.NekoDmAdd)), org.nekograph.Hook.SELECTION_QUEUE); // NEKO:RC5\n')
x.before(SP, '        if (found != null && org.nekograph.Hook.listClick(id, found.messages, ',
         '        final SearchDownloadsContainer loads = found == null && getCurrentView() instanceof SearchDownloadsContainer ? (SearchDownloadsContainer) getCurrentView() : null; // NEKO:RC6\n')
x.sub(SP, 'if (found != null && org.nekograph.Hook.listClick(id, found.messages, ', 'if ((found != null || loads != null) && org.nekograph.Hook.listClick(id, found != null ? found.messages : org.nekograph.Hook.joined(loads.currentLoadingFiles, loads.recentLoadingFiles), ')
x.sub(SP, '{ found.update(); return; } // NEKO:S8d', '{ if (found != null) found.update(); else loads.update(true); return; } // NEKO:S8d')

# shared media: select between in secret chats too, details of one message, and a held tab
SM = U + 'Components/SharedMediaLayout.java'
between = '                org.nekograph.Hook.betweenIcon(createActionModeItem(context, org.nekograph.Hook.SELECT_BETWEEN, R.drawable.neko_between, getString(R.string.NekoSelectBetween))); // NEKO:S8\n'
x.sub(SM, between, '                org.nekograph.Hook.selectionIcon(createActionModeItem(context, org.nekograph.Hook.SELECTION_DETAILS, R.drawable.msg_info, getString(R.string.NekoDetails)), org.nekograph.Hook.SELECTION_DETAILS); // NEKO:RC7\n')
x.before(SM, """        if (!DialogObject.isEncryptedDialog(dialog_id)) {
            if (!isStoriesView()) {
""", '        if (!isStoriesView()) ' + between.strip() + '\n')
x.sub(SM, """            public boolean showOptions(int page, View view) {
                if (profileActivity == null) return false;
""", """            public boolean showOptions(int page, View view) {
                return nekoOptions(page, view) || org.nekograph.feature.profile.ProfileTabs.open(profileActivity, dialog_id, page, info); // NEKO:RC8
            }

            private boolean nekoOptions(int page, View view) { // NEKO:RC8
                if (profileActivity == null) return false;
""")
x.before(SM, """                o.show();
                return true;
            }
        });
        return scrollSlidingTextTabStrip;
""", '                o.addIf(org.nekograph.feature.files.FilesPage.hasTab(page), R.drawable.msg_media, getString(R.string.Open), () -> org.nekograph.feature.files.FilesPage.open(profileActivity, dialog_id, page)); // NEKO:RC8\n')

# the last rows in the menus of the music player
x.before(AP, """        o.setTranslationY(dp(64));
        o.show();
""", '        org.nekograph.feature.message.MediaHabits.musicRows(o, messageObject, !noforwards, BulletinFactory.of((FrameLayout) containerView, resourcesProvider), () -> forward(messageObject, UserConfig.getInstance(currentAccount).getClientUserId()), parentActivity, resourcesProvider); // NEKO:RC9\n')
x.after(AP, """                    setVisibleInProfile(false);
                    BulletinFactory.of((FrameLayout) containerView, resourcesProvider)
                        .createSimpleBulletin(R.raw.ic_delete, getString(R.string.AudioSaveToMyProfileUnsaved))
                        .show();
                }, false);
            });
""", '            org.nekograph.feature.message.MediaHabits.musicRows(o, messageObject, !noforwards, BulletinFactory.of((FrameLayout) containerView, resourcesProvider), () -> forward(messageObject, UserConfig.getInstance(currentAccount).getClientUserId()), parentActivity, resourcesProvider); // NEKO:RC10\n')
x.finish()
