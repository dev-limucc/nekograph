"""AI tools: official requests answered by Claude, tools in the message and send menus, answers in the bubble."""
import sys, pathlib
here = pathlib.Path(__file__).resolve()
sys.path[:0] = [str(here.parent), str(here.parents[2] / 'tools/patches')]
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
A = 'org.nekograph.feature.ai.'

C = J + 'tgnet/ConnectionsManager.java'
x.after(C, '        if (org.nekograph.Hook.blockReport(object, onComplete, onCompleteTimestamp)) return; // NEKO:R1\n',
        f'        if ({A}AiRequests.answer(currentAccount, requestToken, object, onComplete, onCompleteTimestamp)) return; // NEKO:AI1\n')
x.before(C, '            native_cancelRequest(currentAccount, token, notifyServer);', f'            {A}AiRequests.cancel(currentAccount, token); // NEKO:AI2\n')

T = J + 'messenger/TranslateController.java'
x.sub(T, '            messageObject.messageOwner.summary_from_language != null &&\n',
      f'            (messageObject.messageOwner.summary_from_language != null || {A}AiRequests.summarizes(messageObject)) && // NEKO:AI3\n')
x.after(T, '    public boolean isTranslating(MessageObject messageObject) {\n', '        if (messageObject != null && messageObject.nekoAi != null) return messageObject.nekoAi.text == null; // NEKO:AI4\n')

M = J + 'messenger/MessageObject.java'
x.after(M, '    public boolean summarized = false;\n', f'    public {A}AiText nekoAi; // NEKO:AI5\n')
x.after(M, '        boolean replyUpdated = replyMessageObject != null && replyMessageObject != this && replyMessageObject.updateTranslation(force);\n',
        '        if (nekoAi != null && nekoAi.text != null) return nekoAi.apply(this) || replyUpdated; // NEKO:AI6\n')
x.before(M, '        if (summarized) {\n            if (translated && messageOwner.translatedSummaryText != null) {\n                return',
         '        if (nekoAi != null && nekoAi.text != null) return nekoAi.text.entities; // NEKO:AI7\n')
x.before(M, '        if (messageOwner.translatedSummaryText != null && summarized && translated) {\n',
         '        if (nekoAi != null && nekoAi.text != null) { captionSummarized = true; captionTranslated = false; text = nekoAi.text.text; entities = nekoAi.text.entities; } else // NEKO:AI8\n')

B = J + 'ui/Cells/ChatMessageCell.java'
x.sub(B, '        final boolean shouldSummarize = currentMessageObject != null && currentMessageObject.messageOwner.summarizedOpen;\n',
      '        final boolean shouldSummarize = currentMessageObject != null && (currentMessageObject.messageOwner.summarizedOpen || currentMessageObject.nekoAi != null); // NEKO:AI9\n')
x.before(B, '            summaryTitle.multiline(3).setMaxWidth(getMaxNameWidth() - dp(25));\n',
         '            summaryTitle.setText(getString(messageObject.nekoAi != null ? messageObject.nekoAi.title() : R.string.SummaryTitle)); // NEKO:AI10\n')

U = J + 'ui/ChatActivity.java'
x.sub(U, '            if (isReactionsViewAvailable || showMessageSeen || showSponsorInfo) {\n                flags |=',
      f'            if (isReactionsViewAvailable || showMessageSeen || showSponsorInfo || options.contains({A}AiTools.OPTION)) {{ // NEKO:AI11\n                flags |=')
x.before(U, '                    if (option == OPTION_TRANSLATE) {\n                        final boolean translateEnabled',
         f'                    if (option == {A}AiTools.OPTION) {A}AiTools.menu(this, cell, popupLayout, message, groupedMessages, themeDelegate); // NEKO:AI12\n')
x.after(U, '        public void didPressSummarize(ChatMessageCell cell, boolean byReply) {\n            final MessageObject msg = cell.getMessageObject();\n',
        f'            if ({A}AiTools.back(msg)) return; // NEKO:AI13\n')

E = J + 'ui/Components/ChatActivityEnterView.java'
x.sub(E, '\n        ItemOptions options = ItemOptions.makeOptions(this, resourcesProvider, sendButton);\n',
      '\n        ItemOptions options = ItemOptions.makeOptions(this, resourcesProvider, sendButton, true); // NEKO:AI14\n')
x.before(E, '        options.setupSelectors();\n        if (sendWhenOnlineButton != null) {', f'        {A}AiTools.sendMenu(options, this, parentFragment); // NEKO:AI15\n')
x.finish()
