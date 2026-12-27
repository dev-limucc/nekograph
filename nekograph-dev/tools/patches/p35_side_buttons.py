"""Our buttons beside a bubble in place of the one official share button."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java'
A = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
x.after(C, '    int drawSideButton;\n', '    public final org.nekograph.feature.bubble.SideButtons nekoSide = new org.nekograph.feature.bubble.SideButtons(this); // NEKO:SB1\n')
x.sub(C, '        return messageObject.needDrawShareButton();\n', '        return messageObject.needDrawShareButton() || !isCompactMode() && nekoSide.wants(messageObject); // NEKO:SB2\n')
x.after(C, '                drawSummarizeButton = false;\n            }\n', '            drawSideButton = nekoSide.prepare(messageObject, drawSideButton); // NEKO:SB3\n')
x.after(C, '        sideButtonVisible = true;\n        if (drawSideButton == 3) {\n'[:36], '        if (nekoSide.draw(canvas, sideStartX, sideStartY)) return; // NEKO:SB4\n')
x.sub(C, 'sideStartY - dp(42)), summarizeButtonY);', 'nekoSide.above(sideStartY - dp(42))), summarizeButtonY); // NEKO:SB5')
x.after(C, '        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) lastTouchDownTime = event.getDownTime();\n', '        if (nekoSide.touch(event)) return true; // NEKO:SB6\n')
x.after(C, '        this.childPosition = position;\n', '        nekoSide.scrolled(); // NEKO:SB7\n')
x.after(A, '                chatMessageCell.setDelegate(getChatMessageCellDelegate());\n', '                org.nekograph.Hook.chatCell(ChatActivity.this, chatMessageCell); // NEKO:SB8\n')
x.sub(A, '    private void startEditingMessageObject(MessageObject messageObject) {\n', '    public void startEditingMessageObject(MessageObject messageObject) { // NEKO:SB9\n')
x.finish()
