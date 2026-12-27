"""The menu of a chat and what opens from it, second round: hooks RF1 and on."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
CHAT = P + 'ui/ChatActivity.java'
CONTROLLER = P + 'messenger/MessagesController.java'
NOTICES = P + 'messenger/NotificationsController.java'
CELL = P + 'ui/Cells/HintDialogCell.java'
GROUP_CALL = P + 'ui/GroupCallActivity.java'
CALL = P + 'ui/VoIPFragment.java'
PAINT = P + 'ui/Components/Paint/'

# a group that was left with return stays in the list
x.sub(CONTROLLER, 'if (chat != null && (chat.migrated_to != null || ChatObject.isNotInChat(chat))) {',
      'if (chat != null && (chat.migrated_to != null || org.nekograph.feature.chatmenu.LeaveGroup.isGone(currentAccount, chat))) { // NEKO:RF1', 3)
x.sub(CHAT, 'bottomOverlayChatText.setText(LocaleController.getString(R.string.DeleteThisGroup));',
      'bottomOverlayChatText.setText(LocaleController.getString(org.nekograph.feature.chatmenu.LeaveGroup.canReturn(this) ? R.string.NekoReturnGroup : R.string.DeleteThisGroup)); // NEKO:RF2')

# a secret chat has no search button, but ours
x.after(CHAT, '''            searchItemVisible = false;
        }

''', '''        if (currentEncryptedChat != null) searchIconItem = org.nekograph.Hook.secretIcon(this, menu); // NEKO:RF3
''')

# what everybody else wrote is removed from the phone the way the official code removes the messages of one person
x.sub(P + 'messenger/MessagesStorage.java', 'MessageObject.getPeerId(message.fwd_from.from_id) == fromId || MessageObject.getFromChatId(message) == fromId && message.id != 1) {',
      'MessageObject.getPeerId(message.fwd_from.from_id) == fromId || (MessageObject.getFromChatId(message) == fromId || org.nekograph.feature.chatmenu.ChatMenu.clears(message, fromId)) && message.id != 1) { // NEKO:RF4')

# no writing: every new message, the answer in the notification and the popup window
x.after(P + 'messenger/SendMessagesHelper.java', '''    public void sendMessage(SendMessageParams sendMessageParams) {
''', '''        if (org.nekograph.Hook.refuses(currentAccount, sendMessageParams)) return; // NEKO:RF5
''')
x.sub(NOTICES, 'canReply && !SharedConfig.isWaitingForPasscodeEnter && selfUserId != dialogId', 'canReply && !org.nekograph.Hook.isReadOnly(currentAccount, dialogId) /* NEKO:RF6 */ && !SharedConfig.isWaitingForPasscodeEnter && selfUserId != dialogId')
x.sub(NOTICES, '''                dialog_id == UserObject.VERIFY ||
                dialog_id == UserObject.OAUTH
            ) {
                continue;
            }
            return true;
''', '''                dialog_id == UserObject.VERIFY ||
                dialog_id == UserObject.OAUTH || org.nekograph.Hook.isReadOnly(currentAccount, dialog_id) || org.nekograph.feature.lock.Locks.isGuarded(currentAccount, dialog_id) // NEKO:RF6
            ) {
                continue;
            }
            return true;
''')
x.after(P + 'ui/PopupNotificationActivity.java', '''        chatActivityEnterView.setDialogId(dialogId, currentMessageObject.currentAccount);
''', '''        chatActivityEnterView.setVisibility(org.nekograph.Hook.isReadOnly(currentMessageObject.currentAccount, dialogId) ? View.INVISIBLE : View.VISIBLE); // NEKO:RF7
''')
x.before(P + 'messenger/ApplicationLoader.java', '''        ApplicationLoader app = (ApplicationLoader) ApplicationLoader.applicationContext;
        app.initPushServices();
''', '''        org.nekograph.core.ChatFlags.load(); // NEKO:RF8
''')

# the bars of recent chats give the official cell two lines and a grey number
x.sub(CELL, '    private TextView nameTextView;', '    public TextView nameTextView; // NEKO:RF9')
x.sub(CELL, '    CounterView counterView;', '    public CounterView counterView; // NEKO:RF9')

# the voice changer inside calls: an entry in the menu of a group call, a button on the screen of a private one
x.after(GROUP_CALL, "    private final ActionBarMenuSubItem noiseItem;\n", "    private final ActionBarMenuSubItem voiceItem; // NEKO:RF10\n")
x.after(GROUP_CALL, "        noiseItem.setItemHeight(56);\n", "        voiceItem = org.nekograph.feature.voice.CallVoice.item(otherItem); // NEKO:RF10\n")
x.after(GROUP_CALL, "getString(R.string.VoipNoiseCancellationEnabled) : getString(R.string.VoipNoiseCancellationDisabled));\n", "        org.nekograph.feature.voice.CallVoice.refresh(voiceItem, noiseItem); // NEKO:RF10\n")
x.after(GROUP_CALL, "                    noiseItem.setVisibility(View.GONE);\n", "                    voiceItem.setVisibility(View.GONE); // NEKO:RF10\n")
x.after(CALL, "    private ImageView speakerPhoneIcon;\n", "    private org.nekograph.feature.voice.CallVoiceButton voiceIcon; // NEKO:RF11\n")
x.after(CALL, "        frameLayout.addView(speakerPhoneIcon, LayoutHelper.createFrame(56, 56, Gravity.TOP | Gravity.RIGHT, 0, 56, 0, 0));\n", "        voiceIcon = new org.nekograph.feature.voice.CallVoiceButton(frameLayout, topShadow, addIcon, speakerPhoneIcon); // NEKO:RF11\n")
x.after(CALL, "        ((FrameLayout.LayoutParams) speakerPhoneIcon.getLayoutParams()).topMargin = dp(56) + lastInsets.getSystemWindowInsetTop();\n", "        voiceIcon.place(lastInsets.getSystemWindowInsetTop()); // NEKO:RF11\n")
# the voice changer sits in the Java module; Telegram's server may choose the other one, and the own voice would go out although one is chosen
x.sub(P + 'messenger/voip/CallAudioDevice.java', '        final String name = getModeName(account);', '        final String name = TextUtils.isEmpty(getDebugOverride()) ? NAME_JAVA : getModeName(account); // NEKO:RF15')

# line, curve and oval among the shapes of the painting
x.sub(PAINT + 'Brush.java', "public static List<Shape> SHAPES_LIST = Arrays.asList(", "public static List<Shape> SHAPES_LIST = org.nekograph.feature.paint.MoreShapes.behind( // NEKO:RF12")
x.sub(PAINT + 'Shape.java', "        return brush.getShapeShaderType();", "        return org.nekograph.feature.paint.MoreShapes.like(brush.getShapeShaderType()); // NEKO:RF12")
x.sub(PAINT + 'Painting.java', 'GLES20.glUniform1i(shader.getUniform("type"), shape.getType());', 'GLES20.glUniform1i(shader.getUniform("type"), ((Brush.Shape) brush).getShapeShaderType()); // NEKO:RF12')
x.after(PAINT + 'ShaderSet.java', '''        "       sdf += thickness;" +
''', '''        org.nekograph.feature.paint.MoreShapes.SHADER + // NEKO:RF12
''')
x.before(PAINT + 'ShapeInput.java', '''        if (shape.getType() == Brush.Shape.SHAPE_TYPE_CIRCLE) {
''', '''        org.nekograph.feature.paint.MoreShapes.begin(shape); // NEKO:RF12
        for (int i = 0; i < allPoints.size(); ++i) { allPoints.get(i).set(); allPoints.get(i).draw = org.nekograph.feature.paint.MoreShapes.hasPoint(shape, i); } // NEKO:RF12
''')
x.before(PAINT + 'ShapeInput.java', '''            renderView.getPainting().paintShape(shape, null);
            invalidate.run();
        } else if (action == MotionEvent.ACTION_UP''', '''            org.nekograph.feature.paint.MoreShapes.follow(shape); // NEKO:RF12
''')

GRID = P + 'ui/Components/ChatAttachAlertPhotoLayout.java'
x.before(GRID, '''        private boolean isFirstGridCell(View cell) {
''', '''        /** Our own cell stands right behind the camera. */
        private int ownCells() { // NEKO:RF13
            return this == adapter && photoEnabled && parentAlert.avatarPicker == 0 && selectedAlbumEntry != null && selectedAlbumEntry == galleryAlbumEntry && org.nekograph.Hook.offersGradient(parentAlert) ? 1 : 0;
        }

''')
x.sub(GRID, '            int position = photoPosition;', '            int position = photoPosition + ownCells(); // NEKO:RF13')
x.after(GRID, '''                if (PhotoAttachAdapter.this == cameraAttachAdapter) {
''', '''                    updateIndex += adapter.ownCells(); // NEKO:RF13
''')
x.before(GRID, '''                    if (index >= 0 && index < cameraPhotos.size()) {
''', '''                    index -= ownCells(); // NEKO:RF13
''')
x.sub(GRID, '            return getPhotoEntryAtPosition(position);', '            return getPhotoEntryAtPosition(position - ownCells()); // NEKO:RF13')
x.before(GRID, '''                    PhotoAttachPhotoCell cell = (PhotoAttachPhotoCell) holder.itemView;
''', '''                    position -= ownCells(); // NEKO:RF13
''')
x.after(GRID, '''            RecyclerListView.Holder holder;
''', '''            if (viewType == org.nekograph.feature.paint.GradientCell.TYPE) return new RecyclerListView.Holder(new org.nekograph.feature.paint.GradientCell(mContext, () -> itemSize)); // NEKO:RF13
''')
x.before(GRID, '''            if (showAvatarConstructor) {
                count++;
            }
''', '''            count += ownCells(); // NEKO:RF13
''')
x.before(GRID, '''            if (showAvatarConstructor && localPosition == 0) {
''', '''            if (localPosition == 0 && ownCells() > 0) return org.nekograph.feature.paint.GradientCell.TYPE; // NEKO:RF13
''')
x.before(GRID, '''            if (adapter.hasCameraSpaceRow && position == itemsPerRow) {
                openCameraByClick();
''', '''            if (org.nekograph.Hook.opensGradient(view, parentAlert)) return; // NEKO:RF13
''')
x.after(GRID, '''                if (selectedAlbumEntry == galleryAlbumEntry && needCamera) {
                    position--;
                }
''', '''                position -= adapter.ownCells(); // NEKO:RF13
''')
x.after(GRID, '''                int position = gridView.getChildAdapterPosition(view);
                if (adapter.hasCameraSpaceRow && position > itemsPerRow) {
                    position--;
                }
                if (adapter.needCamera && selectedAlbumEntry == galleryAlbumEntry) {
                    position--;
                }
''', '''                position -= adapter.ownCells(); // NEKO:RF13
''')
x.after(GRID, '''                    int position = gridView.getChildAdapterPosition(child);
                    if (adapter.hasCameraSpaceRow && position > itemsPerRow) {
                        position--;
                    }
                    if (adapter.needCamera && selectedAlbumEntry == galleryAlbumEntry) {
                        position--;
                    }
''', '''                    position -= adapter.ownCells(); // NEKO:RF13
''')

# a photo goes out as a sticker: the button in the photo editor, its mark on the photo and the small picture right before sending
VIEWER = P + 'ui/PhotoViewer.java'
MEDIA = P + 'messenger/MediaController.java'
SENDER = P + 'messenger/SendMessagesHelper.java'
x.after(VIEWER, "    private ImageView cropItem;\n", "    public org.nekograph.feature.paint.StickerButton stickerItem; // NEKO:RF14\n")
x.before(VIEWER, "        cropItem = new ImageView(parentActivity);\n", "        stickerItem = new org.nekograph.feature.paint.StickerButton(itemsLayout, this::isCaptionOpen, () -> { if (checkImageView.getVisibility() == View.VISIBLE && !checkImageView.isChecked()) setPhotoChecked(); }); // NEKO:RF14\n")
x.after(VIEWER, "            tuneItem.setColorFilter(isFiltered ? filter : null);\n", "            stickerItem.show(object, parentChatActivity, (sendPhotoType == 0 || sendPhotoType == 2 || sendPhotoType == SELECT_TYPE_NO_SELECT) && !sendPhotoTypeIsGif && !sendPhotoTypeIsPollMedia && !isDocumentsPicker && (placeProvider == null || placeProvider.getEditingMessageObject() == null)); // NEKO:RF14\n")
x.after(MEDIA, "        public boolean canDeleteAfter;\n        public boolean hasSpoiler;\n", "        public boolean sticker; // NEKO:RF14\n")
x.before(MEDIA, "            hasSpoiler = false;\n            starsAmount = 0;\n            super.reset();\n", "            sticker = false; // NEKO:RF14\n")
x.after(MEDIA, "            this.starsAmount = state instanceof PhotoEntry ? ((PhotoEntry) state).starsAmount : 0;\n", "            this.sticker = state instanceof PhotoEntry && ((PhotoEntry) state).sticker; // NEKO:RF14\n")
x.after(SENDER, "        public MediaController.PhotoEntry originalPhotoEntry;\n", "        public boolean sticker; // NEKO:RF14\n")
x.before(SENDER, "            boolean isEncrypted = DialogObject.isEncryptedDialog(dialogId);\n            if (!forceDocument && groupMediaFinal) {\n", "            org.nekograph.feature.paint.StickerPhoto.make(media, forceDocument || editingMessageObject != null); // NEKO:RF14\n")
x.sub(SENDER, "if (media.size() <= 1 && (!isWebP || shouldSendWebPAsSticker(tempPath, null)) && TextUtils.isEmpty(info.caption)) {", "if ((media.size() <= 1 || info.sticker) && (!isWebP || shouldSendWebPAsSticker(tempPath, null)) && TextUtils.isEmpty(info.caption)) { // NEKO:RF14")
x.after(CHAT, "                                    info.stars = photoEntry.starsAmount;\n", "                                    info.sticker = photoEntry.sticker; // NEKO:RF14\n")
x.after(CHAT, "                info.highQuality = entry.isHighQuality();\n", "                info.sticker = entry.sticker; // NEKO:RF14\n")
x.after(CHAT, "        fillEditingMediaWithCaption(photoEntry.caption, photoEntry.entities);\n        AlertsCreator.ensurePaidMessageConfirmation(currentAccount, getDialogId(), 1, payStars -> {\n", "            if (org.nekograph.feature.paint.StickerPhoto.send(this, photoEntry, videoEditedInfo, notify, scheduleDate, scheduleRepeatPeriod, forceDocument, payStars)) { afterMessageSend(); return; } // NEKO:RF14\n")
x.after(P + 'ui/Components/ChatActivityEnterView.java', "                    info.videoEditedInfo = videoEditedInfo;\n                    info.canDeleteAfter = true;\n", "                    info.sticker = photoEntry.sticker; // NEKO:RF14\n")

x.finish()
