"""Joining, next channel, mute bar, keyboard, link previews, links in text, title and member count."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
R = 'TMessagesProj/src/main/java/org/telegram/'
C = R + 'ui/ChatActivity.java'
H = 'org.nekograph.Hook.'
a = '                    if (ChatObject.isNotInChat(currentChat) && !(isNewsChannel() && currentChat.in_news)) {\n                        if (currentChat.join_request) {\n'
x.sub(C, a, a.replace('{\n', '{\n                        if (' + H + 'asksToJoin(ChatActivity.this, view)) return; // NEKO:HB1\n', 1), 1)
x.sub(C, '                if (allowPullingDownScroll && dy > 0 && scrolled == 0 && (', '                if (allowPullingDownScroll && ' + H + 'jumpsToNext() /* NEKO:HB2 */ && dy > 0 && scrolled == 0 && (', 1)
x.sub(C, '            if (isInsideContainer || forceNoBottom) {', '            if (isInsideContainer || forceNoBottom || ' + H + 'hidesMuteBar(this) /* NEKO:HB3 */) {', 1)
a = '                    } else if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {\n                        pollHintCell = null;\n'
x.sub(C, a, a + '                        ' + H + 'chatDragged(ChatActivity.this); // NEKO:HB4\n', 1)
a = '    public void searchLinks(final CharSequence charSequence, final boolean force) {\n'
x.sub(C, a, a + '        if (' + H + 'skipsLinkPreview(chatActivityEnterView, editingMessageObject)) return; // NEKO:HB5\n', 1)
a = '    public ArrayList<TLRPC.MessageEntity> getEntities(CharSequence[] message, boolean allowStrike, boolean parseMarkdown) {\n        if (message == null || message[0] == null) {\n            return null;\n        }\n'
x.sub(R + 'messenger/MediaDataController.java', a, a + '        if (parseMarkdown) message[0] = ' + H + 'linkTexts(message[0]); // NEKO:HB6\n', 1)
A = R + 'ui/Components/ChatAvatarContainer.java'
x.sub(A, '        titleTextView.setEllipsizeByGradient(true);\n', '        titleTextView.setEllipsizeByGradient(true);\n        titleTextView.setScrollNonFitText(' + H + 'scrollsTitle()); // NEKO:HB7\n', 1)
x.sub(A, 'boolean ignoreShort = AndroidUtilities.isAccessibilityScreenReaderEnabled();', 'boolean ignoreShort = AndroidUtilities.isAccessibilityScreenReaderEnabled() || ' + H + 'countsWhole(); // NEKO:HB8', 1)
M = R + 'ui/Cells/ChatMessageCell.java'
F = 'currentMessageObject.forceAvatar /* NEKO:LK7 */ || '
x.sub(M, '(isChat || currentMessageObject.isRepostPreview) && isAvatarVisible && !isPlayingRound', '(' + F + 'isChat || currentMessageObject.isRepostPreview) && isAvatarVisible && !isPlayingRound', 2)
x.sub(M, '(isChat || currentMessageObject.isRepostPreview || currentMessageObject.messageOwner.guestchat_via_from != null) && isAvatarVisible', '(' + F + 'isChat || currentMessageObject.isRepostPreview || currentMessageObject.messageOwner.guestchat_via_from != null) && isAvatarVisible', 1)
x.sub(M, '        if (currentMessageObject.forceAvatar || currentMessageObject.getDialogId() == UserObject.VERIFY && ', '        if (currentMessageObject.forceAvatar && !org.nekograph.Hook.showsAvatar(currentMessageObject) /* NEKO:LK8 */ || currentMessageObject.getDialogId() == UserObject.VERIFY && ', 1)
x.sub(R + 'ui/ActionBar/ActionBar.java', '        if (supportsHolidayImage && !titleOverlayShown && !LocaleController.isRTL && (child == titleTextView[0]', '        if (supportsHolidayImage && org.nekograph.Hook.holidayTitle() /* NEKO:HB9 */ && !titleOverlayShown && !LocaleController.isRTL && (child == titleTextView[0]', 1)
a = '    private void checkSnowflake(Canvas canvas) {\n'
x.sub(R + 'ui/Components/SizeNotifierFrameLayout.java', a, a + '        if (org.nekograph.Hook.chatEffect(this, backgroundView, canvas)) return; // NEKO:HB10\n', 1)
x.finish()
