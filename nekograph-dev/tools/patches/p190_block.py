"""Writing is blocked: the bar stands wherever the text field would, as in Telegraph, and under stories too. CS4 moves, hooks RU1 to RU3."""
import sys
from patchlib import Patch

x = Patch(sys.argv[1])
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'
CHAT, STORY = UI + 'ChatActivity.java', UI + 'Stories/PeerStoriesView.java'
BAR = ('showGiftButton = false; bottomOverlayChatText.setVisibility(View.VISIBLE); showBottomOverlayProgress(false, false); '
       'bottomOverlayChatText.setText(LocaleController.getString(R.string.NekoNoWritingBar)); bottomOverlayChatText.setEnabled(true); ')
x.sub(CHAT, '        if (chatMode == MODE_DEFAULT && !searchItemVisible && org.nekograph.Hook.isReadOnly(this)) { forceVisible = true; ' + BAR + 'chatActivityEnterView.closeKeyboard(); } // NEKO:CS4\n', '')
FIELD = """                } else {
                    bottomChannelButtonsLayout.setVisibility(View.INVISIBLE);
                    chatActivityEnterView.setVisibility(View.VISIBLE);
                }
            }
            if (topViewWasVisible == 1) {
"""
x.sub(CHAT, FIELD, '                } else if (org.nekograph.Hook.isReadOnly(this) && !chatActivityEnterView.isEditingMessage()) { accentTextButton = showSuggestButton = ' + BAR
      + 'bottomChannelButtonsLayout.setVisibility(View.VISIBLE); chatActivityEnterView.setVisibility(View.INVISIBLE); chatActivityEnterView.closeKeyboard(); // NEKO:CS4\n' + FIELD)

# an answer to a story goes to the chat as well
BLOCKED = 'org.nekograph.feature.chatmenu.ChatSettings.blocksAnswer(currentAccount, dialogId)'
x.sub(STORY, 'chatActivityEnterView.setVisibility(!isBotsPreview() && !UserObject.isService(dialogId) ? View.VISIBLE : View.GONE);',
      'chatActivityEnterView.setVisibility(!isBotsPreview() && !UserObject.isService(dialogId) && (currentStory.isLive || !' + BLOCKED + ') ? View.VISIBLE : View.GONE); // NEKO:RU1')
x.sub(STORY, '} else if ((UserObject.isService(dialogId) || isBotsPreview()) && chatActivityEnterView != null) {',
      '} else if ((UserObject.isService(dialogId) || isBotsPreview() || ' + BLOCKED + ') && chatActivityEnterView != null) { // NEKO:RU2')
x.sub(STORY, '            if (UserObject.isService(dialogId)) {\n                createReplyDisabledView();\n',
      '            if (UserObject.isService(dialogId) || chatActivityEnterView != null && !currentStory.isLive && ' + BLOCKED + ') { // NEKO:RU3\n                createReplyDisabledView();\n')

x.finish()
