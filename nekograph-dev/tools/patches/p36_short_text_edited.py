"""Long texts are cut; another mark for edited messages."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java'
A = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
C = 'TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java'
x.after(M, '    public boolean forceUpdate;\n', '    public int nekoShort; // NEKO:SH1\n')
CUT = '%sfinal CharSequence nekoText = org.nekograph.Hook.shortText(%s, text, textLayout);\n%sif (nekoText != text) textLayout = makeStaticLayout(text = nekoText, %s, %s, 1f, 0f, false); // NEKO:%s\n'
x.before(M, '''        if (isRepostPreview) {
            int maxLines = 22;
            if (type != ''', CUT % (' ' * 8, 'this', ' ' * 8, 'paint', 'maxWidth', 'SH2'))
x.before(M, '            if (messageObject != null && messageObject.isRepostPreview) {\n                int maxLines = 22;\n', CUT % (' ' * 12, 'textPaint == Theme.chat_msgTextPaint ? messageObject : null', ' ' * 12, 'textPaint', 'width', 'SH3'))
x.after(A, '    private void didPressMessageUrl(CharacterStyle url, boolean longPress, MessageObject messageObject, ChatMessageCell cell) {\n', '        if (org.nekograph.Hook.shortLink(this, url, longPress)) return; // NEKO:SH4\n')
x.sub(A, '    private void updateMessageAnimated(MessageObject message, boolean updateReactions) {\n', '    public void updateMessageAnimated(MessageObject message, boolean updateReactions) { // NEKO:SH5\n')
x.before(C, '        if (currentMessageObject.isStakedDice()) {\n            currentTimeString = TextUtils.concat(', '        if (edited) currentTimeString = org.nekograph.Hook.editedMark(currentMessageObject, currentTimeString, timeString, currentMessagesGroup != null ? currentMessagesGroup.getMaxEditDate() : messageObject.messageOwner.edit_date); // NEKO:ED1\n')
x.finish()
