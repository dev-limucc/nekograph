"""Second round of the messages: long texts, side buttons, menus of messages, stickers, translation, sizes of media."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
CELL, CHAT = J + 'ui/Cells/ChatMessageCell.java', J + 'ui/ChatActivity.java'

# region long texts and the buttons beside a bubble
x.sub(CELL, '''                drawSideButton = 0;
                if (isPinnedChat && !isRepliesChat && !messageObject.isSponsored()) {
''', '''                drawSideButton = !isRepliesChat && nekoSide.wants(messageObject) && checkNeedDrawShareButton(messageObject) ? 1 : 0; // NEKO:RE1
                if (isPinnedChat && !isRepliesChat && !messageObject.isSponsored()) {
''')
x.sub(CELL, '''        highlightCaptionToSetStart = highlightCaptionToSetEnd = -1;

        updateFlagSecure();
''', '''        highlightCaptionToSetStart = highlightCaptionToSetEnd = -1;

        updateFlagSecure();
        drawSideButton = nekoSide.finish(messageObject, drawSideButton); // NEKO:RE2
''')
x.after(CELL, '''        default void didPressUrl(ChatMessageCell cell, CharacterStyle url, boolean longPress) {
''', '''            org.nekograph.Hook.shortLink(cell, url, longPress); // NEKO:RE3
''')
x.sub(J + 'ui/ChannelAdminLogActivity.java', '''                    public void didPressUrl(ChatMessageCell cell, final CharacterStyle url, boolean longPress) {
                        if (url == null) {
''', '''                    public void didPressUrl(ChatMessageCell cell, final CharacterStyle url, boolean longPress) {
                        if (url == null || org.nekograph.Hook.shortLink(cell, url, longPress) /* NEKO:RE4 */) {
''')
x.before(CHAT, '''            int index = chatAdapter.getMessages().indexOf(object);
            if (index != -1) {
                if (scrollFromIndex > 0) {
''', '''            final int nekoId = id; // NEKO:RE5
            if (select && org.nekograph.Hook.opensText(this, object, () -> scrollToMessageId(nekoId, fromMessageId, true, loadIndex, forceScroll, forcePinnedMessageId, taskId, pollOptionId, inCaseLoading))) return;
''')
x.sub(CHAT, '''                    int k = messages.indexOf(object);
                    if (k >= 0) {
                        int fromPosition = chatLayoutManager.findFirstVisibleItemPosition();
''', '''                    int k = messages.indexOf(object);
                    if (k >= 0) {
                        if (needSelectFromMessageId) org.nekograph.Hook.opensText(this, object, null); // NEKO:RE6
                        int fromPosition = chatLayoutManager.findFirstVisibleItemPosition();
''')
x.after(CHAT, '''                    highlightMessageId = messageId;
                    highlightTaskId = taskId;
                    highlightPollOptionId = pollOptionId;
''', '''                    org.nekograph.Hook.opensText(this, obj, null); // NEKO:RE7
''')
# endregion
# region numbers and sizes
AVATAR = J + 'ui/Components/ChatAvatarContainer.java'
x.sub(AVATAR, ' || org.nekograph.Hook.countsWhole(); // NEKO:HB8', ';')
x.after(AVATAR, """            if (info != null && info.participants_count != 0) {
""", """                if (!AndroidUtilities.isAccessibilityScreenReaderEnabled()) return org.nekograph.Hook.members(chat.megagroup, info.participants_count, onlineCount); // NEKO:HB8
""")
x.sub(CELL, 'currentViewsString = String.format("%s", LocaleController.formatShortNumber(Math.max(1, messageObject.messageOwner.views), null));', 'currentViewsString = org.nekograph.Hook.count(Math.max(1, messageObject.messageOwner.views)); // NEKO:RE8')
x.sub(CELL, """                                ) && currentPhotoObject.w >= currentPhotoObject.h
""", """                                ) && currentPhotoObject.w >= currentPhotoObject.h && org.nekograph.Hook.widensMedia() // NEKO:RE9
""")
x.sub(CELL, """                if (imageW >= imageH) {
                    photoWidth = Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y) - dp(64);
""", """                if (imageW >= imageH && org.nekograph.Hook.widensMedia()) { // NEKO:RE10
                    photoWidth = Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y) - dp(64);
""")
# endregion
# region stickers as files
VIEWER, SET, EMOJI = J + 'ui/ContentPreviewViewer.java', J + 'ui/Components/StickersAlert.java', J + 'ui/Components/EmojiPacksAlert.java'
SAVE = 'org.nekograph.feature.download.StickerSave.'
x.before(VIEWER, """                if (delegate != null) {
                    if (currentStickerSet != null && !(currentStickerSet instanceof TLRPC.TL_inputStickerSetEmpty) && delegate.needOpen()) {
""", """                if (currentDocument != null) { items.add(LocaleController.getString(R.string.SaveToDownloads)); icons.add(R.drawable.msg_download); actions.add(9); } // NEKO:RE11
""")
x.after(VIEWER, """                            delegate.deleteSticker(currentDocument);
""", """                        } else if (actions.get(which) == 9) { %ssave(currentAccount, currentDocument, currentStickerSet != null ? currentStickerSet : parentObject); // NEKO:RE12
""" % SAVE)
x.before(VIEWER, """                if (delegate.needCopy(currentDocument)) {
""", """                if (currentDocument != null) { items.add(LocaleController.getString(R.string.SaveToDownloads)); icons.add(R.drawable.msg_download); actions.add(9); } // NEKO:RE13
""")
x.before(VIEWER, """                    } else if (action == 4) {
                        delegate.removeFromRecent(currentDocument);
""", """                    } else if (action == 9) { %ssaveOwn(currentAccount, currentDocument, parentObject); // NEKO:RE14
""" % SAVE)
x.after(SET, """        optionsButton.addSubItem(2, R.drawable.msg_link, LocaleController.getString(R.string.CopyLink));
""", """        %saddItems(optionsButton); // NEKO:RE15
""" % SAVE)
x.after(SET, """    private void checkOptions() {
""", """        %sshowItems(optionsButton, stickerSet); // NEKO:RE16
""" % SAVE)
x.after(SET, """    private void onSubItemClick(int id) {
""", """        if (%sclick(id, currentAccount, stickerSet)) return; // NEKO:RE17
""" % SAVE)
x.after(EMOJI, """                optionsButton.addSubItem(2, R.drawable.msg_link, LocaleController.getString(R.string.CopyLink));
""", """                %saddItems(optionsButton); // NEKO:RE18
""" % SAVE)
x.sub(EMOJI, """                optionsButton.setOnClickListener(v -> optionsButton.toggleSubMenu());
""", """                optionsButton.setOnClickListener(v -> { %sshowItems(optionsButton, set); optionsButton.toggleSubMenu(); }); // NEKO:RE19
""" % SAVE)
x.after(EMOJI, """        TLRPC.TL_messages_stickerSet stickerSet = customEmojiPacks.stickerSets.get(0);
""", """        if (%sclick(id, currentAccount, stickerSet)) return; // NEKO:RE20
""" % SAVE)
# endregion
# region holds and the ticks about files
MEDIA, ALERTS, SHEET = J + 'ui/Components/SharedMediaLayout.java', J + 'ui/Components/AlertsCreator.java', J + 'ui/Components/DeleteMessagesBottomSheet.java'
TICK = 'org.nekograph.feature.select.FileTick'
x.after(MEDIA, """        deleteItem = createActionModeItem(context, delete, R.drawable.msg_delete, getString("Delete", R.string.Delete));
""", """        org.nekograph.Hook.deleteIcon(deleteItem); // NEKO:RE21
""")
x.before(J + 'ui/ActionBar/AlertDialog.java', """        public Builder setMessageTextViewClickable(boolean value) {
""", """        public void nekoAdd(java.util.function.UnaryOperator<View> view, java.util.function.UnaryOperator<OnButtonClickListener> yes) { // NEKO:RE23
            setView(view.apply(alertDialog.customView));
            if (alertDialog.positiveButtonListener != null) alertDialog.positiveButtonListener = yes.apply(alertDialog.positiveButtonListener);
            if (alertDialog.neutralButtonListener != null) alertDialog.neutralButtonListener = yes.apply(alertDialog.neutralButtonListener);
        }

""")
x.before(ALERTS, """        AlertDialog dialog = builder.create();
        fragment.showDialog(dialog);
        TextView positiveButton""", """        %s.messages(fragment, builder, resourcesProvider, selectedMessage, selectedGroup, selectedMessages, onDelete); // NEKO:RE24
""" % TICK)
x.before(ALERTS, """        final AlertDialog alertDialog = builder.create();
        fragment.showDialog(alertDialog);
        TextView button = (TextView) alertDialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (button != null) {
            ThemeBind.textColor(button, Theme.key_text_RedBold);
        }
    }

    public static void showLeaveGroupWithFutureOwner(""", """        %s.chat(fragment, builder, resourcesProvider, chat, user, secret, clear); // NEKO:RE25
""" % TICK)
x.after(ALERTS, """        builder.setPositiveButton(deleteText, (dialogInterface, i) -> {
            onProcessRunnable.run(deleteForAll[0]);
        });
""", """        if (days == -1) %s.chat(fragment, builder, resourcesProvider, chat, user, false, true); // NEKO:RE26
""" % TICK)
x.before(J + 'messenger/MessagesController.java', """        if (onlyHistory == 2) {
            if (did == getUserConfig().getClientUserId()) {
                getSavedMessagesController().deleteAllDialogs();
            }
            getMessagesStorage().deleteDialog(did, onlyHistory);
            return;
""", """        if (first == 1) %s.gone(currentAccount, did); // NEKO:RE27
""" % TICK)
x.before(J + 'ui/PhotoViewer.java', """                    AlertDialog alertDialog = builder.create();
                    showAlertDialog(builder);
""", """                    %s.viewed(parentActivity, builder, PhotoViewer.this.resourcesProvider, currentMessageObject, () -> closePhoto(false, false)); // NEKO:RE28
""" % TICK)
x.after(SHEET, """    private Runnable onDelete;

""", """    private final %s.Row nekoFile = new %s.Row(); // NEKO:RE29
""" % (TICK, TICK))
x.after(SHEET, """        fillAction(items, banOrRestrict);
""", """        if (!isReactionOnlyMode) nekoFile.add(items, messages, adapter); // NEKO:RE30
""")
x.after(SHEET, """    private void onClick(UItem item, View view, int position, float x, float y) {
""", """        if (nekoFile.click(item, adapter)) return; // NEKO:RE31
""")
x.after(SHEET, """    private void performDelete() {
""", """        nekoFile.done(getBaseFragment(), messages); // NEKO:RE32
""")
# endregion
# region what is written
x.after(CHAT, """            menu.removeItem(android.R.id.shareText);
        }
        int order = 6;
""", """        order = org.nekograph.feature.input.Translator.mark(menu, encryptedChat, order); // NEKO:RE33
""")
x.before(J + 'ui/Components/EditTextCaption.java', """        final CharSequence text = getText().subSequence(start, end);

        final BaseFragment lastFragment""", """        if (org.nekograph.feature.input.Translator.translate(this, start, end)) return; // NEKO:RE34
""")
PREVIEW = 'org.nekograph.feature.input.SendPreview'
PAGE = J + 'ui/Components/MessagePreviewView.java'
x.sub(CHAT, """    private void openForwardingPreview(int startTab) {
""", """    public void openForwardingPreview(int startTab) { // NEKO:RE47
""")
x.sub(CHAT, """        if (messagePreviewParams.isEmpty()) {
            return;
        }

//        if (chatActivityEnterView != null) {
""", """        if (startTab != %s.TAB && messagePreviewParams.isEmpty()) { // NEKO:RE48
            return;
        }

//        if (chatActivityEnterView != null) {
""" % PREVIEW)
x.before(PAGE, """        viewPager.setAdapter(new ViewPagerFixed.Adapter() {
""", """        if (startTab == %s.TAB) p = %s.tab(tabsView); // NEKO:RE49
""" % (PREVIEW, PREVIEW))
x.before(PAGE, """            textSelectionOverlay = textSelectionHelper.getOverlayView(context);
""", """            if (currentTab == %s.TAB) messages = %s.fill(menu, chatActivity, messagePreviewParams, MessagePreviewView.this); // NEKO:RE50
""" % (PREVIEW, PREVIEW))
x.before(PAGE, """            if (currentTab == TAB_FORWARD) {
                actionBar.setTitle(LocaleController.formatPluralString("PreviewForwardMessagesCount\"""", """            if (currentTab == %s.TAB) actionBar.setTitle(LocaleController.getString(R.string.NekoMessagePreview), animated); // NEKO:RE51
""" % PREVIEW)
FIELD = J + 'ui/Components/ChatActivityEnterView.java'
x.after(FIELD, """        org.nekograph.feature.input.Translator.item(options, this); // NEKO:GI7
""", """        %s.item(options, this, parentFragment); // NEKO:RE52
""" % PREVIEW)
x.before(FIELD, """    protected boolean sendMessageInternal(boolean notify, int scheduleDate, int scheduleRepeatPeriod, long payStars, boolean allowConfirm) {
""", """    public void nekoSend(boolean notify, int date, int repeat) { sendMessageInternal(notify, date, repeat, 0, true); } // NEKO:RE53
""")
WHOLE = 'org.nekograph.feature.input.Translator.whole(currentAccount)'
CHATS = J + 'messenger/TranslateController.java'
x.sub(CHATS, """        return isChatTranslateEnabled() && UserConfig.getInstance(currentAccount).isPremium();
""", """        return isChatTranslateEnabled() && %s; // NEKO:RE35
""" % WHOLE)
x.sub(CHATS, """        return (
            UserConfig.getInstance(currentAccount).isPremium() ||
            chat != null && chat.autotranslation
""", """        return (
            %s || // NEKO:RE36
            chat != null && chat.autotranslation
""" % WHOLE)
x.before(CHATS, """                    } else if (err != null && "TRANSLATIONS_DISABLED_ALT".equalsIgnoreCase(err.text)) {
""", """                    } else if (org.nekograph.feature.input.Translator.refused(currentAccount, dialogId, err)) { // NEKO:RE37
""")
x.after(CHATS, """                            callbacks.get(j).run(ids.get(j), result.get(j), pendingTranslation1.language);
                        }
""", """                    } else if (org.nekograph.feature.input.Translator.refused(currentAccount, dialogId, err)) { // NEKO:RE38
""")
x.after(CHATS, """                            callbacks.get(i).run(ids.get(i), translated.get(i), pendingTranslation1.language);
                        }
""", """                    } else if (org.nekograph.feature.input.Translator.refused(currentAccount, dialogId, err)) { // NEKO:RE39
""")
x.sub(CHAT, """                if (getUserConfig().isPremium() || currentChat != null && currentChat.autotranslation) {
                    getMessagesController().getTranslateController().toggle""", """                if (%s || currentChat != null && currentChat.autotranslation) { // NEKO:RE40
                    getMessagesController().getTranslateController().toggle""" % WHOLE)
x.sub(CHAT, """            getUserConfig().isPremium() || currentChat != null && currentChat.autotranslation ?
""", """            %s || currentChat != null && currentChat.autotranslation ? // NEKO:RE41
""" % WHOLE)
BAR = J + 'ui/Components/TranslateButton.java'
x.sub(BAR, """            if (UserConfig.getInstance(currentAccount).isPremium() || chat != null && chat.autotranslation) {
""", """            if (%s || chat != null && chat.autotranslation) { // NEKO:RE42
""" % WHOLE)
x.sub(BAR, """        if (UserConfig.getInstance(currentAccount).isPremium() && detectedLanguageNameAccusative != null) {
""", """        if (%s && detectedLanguageNameAccusative != null) { // NEKO:RE43
""" % WHOLE)
x.sub(BAR, """        menuView.setImageResource(UserConfig.getInstance(currentAccount).isPremium() || chat != null && chat.autotranslation ? R.drawable.msg_mini_customize : R.drawable.msg_close);
""", """        menuView.setImageResource(%s || chat != null && chat.autotranslation ? R.drawable.msg_mini_customize : R.drawable.msg_close); // NEKO:RE44
""" % WHOLE)
LANG = J + 'ui/LanguageSelectActivity.java'
x.sub(LANG, """                        if (value && !getUserConfig().isPremium()) {
""", """                        if (value && !%s) { // NEKO:RE45
""" % WHOLE)
x.sub(LANG, """                        cell.setCheckBoxIcon(!getUserConfig().isPremium() ? R.drawable.permission_locked : 0);
""", """                        cell.setCheckBoxIcon(!%s ? R.drawable.permission_locked : 0); // NEKO:RE46
""" % WHOLE)
# endregion
# region small looks
x.before(CELL, """        if ((!drawTime || groupPhotoInvisible) && shouldDrawTimeOnMedia() || timeLayout == null""", """        if (shouldDrawTimeOnMedia() && org.nekograph.feature.message.ChatLook.hidesTime(currentMessageObject)) return; // NEKO:RE54
""")
# a tap on a font file, before Telegram gives it to another app
x.before(CHAT, """                boolean handled = false;
                if (message.canPreviewDocument()) {
                    PhotoViewer.getInstance().setParentActivity(ChatActivity.this, themeDelegate);
""", """                if (org.nekograph.feature.general.FontFile.open(ChatActivity.this, message)) return; // NEKO:RE55
""")
# endregion

# region the panel with emojis, GIFs and stickers
PANEL = J + 'ui/Components/EmojiView.java'
x.after(PANEL, """            stickerTabView.setContentDescription(getString(R.string.FavoriteStickers));
""", """            org.nekograph.feature.emoji.PanelHolds.favoriteStickers(stickerTabView, currentAccount, fragment, resourcesProvider); // NEKO:RE56
""")
x.after(PANEL, """            stickerTabView.setContentDescription(getString(R.string.RecentStickers));
""", """            org.nekograph.feature.emoji.PanelHolds.recentStickers(stickerTabView, currentAccount, resourcesProvider); // NEKO:RE57
""")
# the panel shows as many recent stickers as are kept, not always 20
x.sub(J + 'messenger/MediaDataController.java', """        ArrayList<TLRPC.Document> result = new ArrayList<>(arrayList.subList(0, Math.min(arrayList.size(), 20)));
""", """        ArrayList<TLRPC.Document> result = new ArrayList<>(arrayList.subList(0, Math.min(arrayList.size(), type == TYPE_IMAGE ? org.nekograph.feature.message.EmojiHabits.recentStickers.get() : 20))); // NEKO:RE59
""")
# the tabs are made anew whenever their number changes
x.sub(PANEL, """            typeTabs = new PagerSlidingTabStrip(context, resourcesProvider);
""", """            typeTabs = new PagerSlidingTabStrip(context, resourcesProvider) { @Override public void notifyDataSetChanged() { super.notifyDataSetChanged(); for (int i = 0; i < currentTabs.size(); i++) if (currentTabs.get(i).type == TAB_GIFS) org.nekograph.feature.emoji.PanelHolds.gifs(getTab(i), currentAccount, resourcesProvider); } }; // NEKO:RE58
""")
# endregion
x.finish()
