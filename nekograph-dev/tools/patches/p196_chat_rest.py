"""The rest of the chat page: the next channel is found from our own tabs too, the direct messages of a channel stay in reach without its bar, what loads by itself in one chat means files as well, the own wallpaper of a chat is seen in a secret chat and without the themes of others, a day does not stop at the top when the floating date is off, a message found in what a group was before it became a supergroup is gone to, a channel without its bar keeps no room for it. Hooks RV1 to RV8; MH3, QU4, CS1 and HB3 are older."""
import sys
from patchlib import Patch

x = Patch(sys.argv[1])
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'

x.sub(UI + 'ChatPullingDownDrawable.java', 'MessagesController.DialogFilter filter = messagesController.dialogFiltersById.get(filterId);',
      'MessagesController.DialogFilter filter = org.nekograph.Hook.folder(UserConfig.selectedAccount, filterId); // NEKO:RV1')

DIRECT = 'ChatObject.canManageMonoForum(currentAccount, -currentChat.linked_monoforum_id)'
x.sub(UI + 'ChatActivity.java', 'currentChat.linked_monoforum_id != 0 && ' + DIRECT + ');',
      'currentChat.linked_monoforum_id != 0 && (' + DIRECT + ' || org.nekograph.Hook.directInMenu(currentChat))); // NEKO:RV2', 2)

x.sub('TMessagesProj/src/main/java/org/telegram/messenger/DownloadController.java', '            return 0;\n        return canDownloadMediaInternal(messageObject);\n',
      '            return 0;\n        return org.nekograph.Hook.downloads(currentAccount, messageObject) ? 1 : canDownloadMediaInternal(messageObject); // NEKO:RV3\n')

x.sub(UI + 'Components/ChatActivityEnterView.java', 'if (org.nekograph.Hook.showsBotButton(dialog_id) /* NEKO:MH3 */ && (hasBotWebView || hasBotCommands || hasQuickReplies || botReplyMarkup != null)) {',
      'if (botReplyMarkup != null || org.nekograph.Hook.showsBotButton(dialog_id) /* NEKO:MH3 */ && (hasBotWebView || hasBotCommands || hasQuickReplies)) {')

ONLY_OWN = 'org.nekograph.Hook.onlyOwnWallpaper('
THEMES = 'TMessagesProj/src/main/java/org/telegram/messenger/ChatThemeController.java'
x.sub(THEMES, 'if (own != null) return own; // NEKO:CS1', 'if (own != null || ' + ONLY_OWN + 'dialogId)) return own; // NEKO:CS1')
x.after(THEMES, '    public EmojiThemes getDialogTheme(long dialogId) {\n', '        if (' + ONLY_OWN + 'dialogId)) return null; // NEKO:RV4\n')
x.sub(UI + 'ChatActivity.java', 'if (org.nekograph.Hook.noUserThemes()) return false; // NEKO:QU4', 'if (' + ONLY_OWN + 'dialog_id)) return !canEdit; // NEKO:QU4')
x.sub(UI + 'ChatActivity.java', '            setCurrentTheme(chatTheme, newWallpaper, animated, forceDark, false);\n',
      '            setCurrentTheme(' + ONLY_OWN + 'dialog_id) ? null : chatTheme, newWallpaper, animated, forceDark, false); // NEKO:RV4\n')

x.sub(UI + 'ChatActivity.java', '        if (minDateChild != null) {\n            boolean showFloatingView = false;\n',
      '        if (minDateChild != null && org.nekograph.Hook.showsDate()) { // NEKO:RV5\n            boolean showFloatingView = false;\n')

x.after(UI + 'ChatActivity.java', '        migrated_to = arguments.getInt("migrated_to", 0);\n', '''        if (startLoadFromMessageId != 0 && arguments.getLong("migrated_to", 0) != 0 && !isThreadChat()) { // NEKO:RV6
            // a message from before the group was upgraded: the chat opens as always and goes there as its own search does
            final int nekoId = startLoadFromMessageId;
            startLoadFromMessageId = 0;
            highlightMessageId = Integer.MAX_VALUE;
            onChatMessagesLoaded = () -> AndroidUtilities.runOnUIThread(() -> {
                mergeDialogId = arguments.getLong("migrated_to");
                scrollToMessageId(nekoId, 0, true, 1, false, 0);
            });
        }
''')

# as Telegraph does it: only the bar itself stays away, the keyboard is closed and the field comes for editing as with it
NO_BAR = 'org.nekograph.Hook.hidesMuteBar(this)'
x.sub(UI + 'ChatActivity.java', ' || forceNoBottom || ' + NO_BAR + ' /* NEKO:HB3 */) {', ' || forceNoBottom) {')
x.sub(UI + 'ChatActivity.java', '                    bottomChannelButtonsLayout.setVisibility(View.VISIBLE);\n                    // AndroidUtilities.updateViewShow(bottomChannelButtonsLayout, true,',
      '                    bottomChannelButtonsLayout.setVisibility(' + NO_BAR + ' ? View.INVISIBLE : View.VISIBLE); // NEKO:HB3\n                    // AndroidUtilities.updateViewShow(bottomChannelButtonsLayout, true,')
x.sub(UI + 'ChatActivity.java', ' * visibility, dp(44)), -dp(7), pollAddVisibility);', ' * visibility, ' + NO_BAR + ' ? 0 : dp(44)), -dp(7), pollAddVisibility); // NEKO:RV7')
x.sub(UI + 'ChatActivity.java', '(inPreviewMode || isInsideContainer ? 0 : AndroidUtilities.dp(48)) - chatListView.getTop());',
      '(inPreviewMode || isInsideContainer || ' + NO_BAR + ' ? 0 : AndroidUtilities.dp(48)) - chatListView.getTop()); // NEKO:RV7')
# elsewhere a bar that is not seen means that one may write here: the keyboard came up over a channel that has no field
SEEN = 'bottomChannelButtonsLayout.getVisibility() != View.VISIBLE)'
x.sub(UI + 'ChatActivity.java', 'return currentEncryptedChat == null && (bottomChannelButtonsLayout == null || ' + SEEN + ';',
      'return currentEncryptedChat == null && (bottomChannelButtonsLayout == null || ' + SEEN + ' && !' + NO_BAR + '; // NEKO:RV8')
HERE = NO_BAR.replace('(this)', '(ChatActivity.this)')
x.sub(UI + 'ChatActivity.java', SEEN + ' && (bottomOverlay == null || bottomOverlay.getVisibility() != View.VISIBLE);',
      SEEN + ' && (bottomOverlay == null || bottomOverlay.getVisibility() != View.VISIBLE) && !' + HERE + '; // NEKO:RV8', 2)
x.sub(UI + 'ChatActivity.java', 'bottomOverlay != null && bottomOverlay.getVisibility() == View.VISIBLE) {\n                return;\n            }\n            if (chatActivityEnterView != null && username != null',
      'bottomOverlay != null && bottomOverlay.getVisibility() == View.VISIBLE || ' + HERE + ') { // NEKO:RV8\n                return;\n            }\n            if (chatActivityEnterView != null && username != null')
STICKERS = SEEN[:-1] + ' && (currentChat == null || ChatObject.canSendStickers(currentChat))'
x.sub(UI + 'ChatActivity.java', STICKERS, STICKERS + ' && !' + HERE + ' /* NEKO:RV8 */', 3)
LIFTED = '!ApplicationLoader.mainInterfacePaused && (bottomChannelButtonsLayout == null || ' + SEEN
x.sub(UI + 'ChatActivity.java', LIFTED, LIFTED + ' && !' + NO_BAR + ' /* NEKO:RV8 */')

x.finish()
