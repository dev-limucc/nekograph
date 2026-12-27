"""Settings of one chat: blocked writing, own wallpaper, downloads."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
R = 'TMessagesProj/src/main/java/org/telegram/'
x.after(R + 'messenger/ChatThemeController.java', '    public TLRPC.WallPaper getDialogWallpaper(long dialogId) {\n', '        final TLRPC.WallPaper own = org.nekograph.Hook.ownWallpaper(currentAccount, dialogId); if (own != null) return own; // NEKO:CS1\n')
x.before(R + 'ui/ThemePreviewActivity.java', '        MessagesController.getInstance(currentAccount).saveWallpaperToServer(path, wallpaperInfo, slug != null && dialogId == 0, 0);\n', '        if (org.nekograph.Hook.keepsWallpaper(currentAccount, path != null ? toFile : null, wallpaperInfo, tlwallPaper != null ? tlwallPaper : selectedPattern)) { if (delegate != null) delegate.didSetNewBackground(tlwallPaper); finishFragment(); return; } // NEKO:CS2\n')
C = R + 'ui/ChatActivity.java'
x.after(C, '        activityResumeTime = System.currentTimeMillis();\n', '        if (org.nekograph.Hook.chatSettingsChanged(dialog_id)) { checkThemeEmoticonOrWallpaper(); updateBottomOverlay(); updateVisibleRows(); } // NEKO:CS3\n')
x.sub(C, '            showSuggestButton = false;\n        }\n        if (inPreviewMode) {\n', '            showSuggestButton = false;\n        }\n        if (chatMode == MODE_DEFAULT && !searchItemVisible && org.nekograph.Hook.isReadOnly(this)) { forceVisible = true; showGiftButton = false; bottomOverlayChatText.setVisibility(View.VISIBLE); showBottomOverlayProgress(false, false); bottomOverlayChatText.setText(LocaleController.getString(R.string.NekoNoWritingBar)); bottomOverlayChatText.setEnabled(true); chatActivityEnterView.closeKeyboard(); } // NEKO:CS4\n        if (inPreviewMode) {\n', 1)
x.sub(C, '''        bottomOverlayChatText.setOnClickListener(view -> {
            if (getParentActivity() == null || pullingDownOffset != 0) {
                return;
            }
''', '''        bottomOverlayChatText.setOnClickListener(view -> {
            if (getParentActivity() == null || pullingDownOffset != 0) {
                return;
            }
            if (org.nekograph.Hook.asksToWrite(ChatActivity.this)) return; // NEKO:CS5
''', 1)
x.sub(R + 'messenger/SendMessagesHelper.java', '        if (messages == null || messages.isEmpty()) {\n            return 0;\n        }\n        int sendResult = 0;\n', '        if (messages == null || messages.isEmpty()) {\n            return 0;\n        }\n        if (org.nekograph.Hook.isReadOnly(currentAccount, peer)) return 0; // NEKO:CS6\n        int sendResult = 0;\n', 1)
x.sub(R + 'messenger/DownloadController.java', '            return false;\n        return canDownloadMediaInternal(messageObject) == 1;\n', '            return false;\n        if (org.nekograph.Hook.downloads(currentAccount, messageObject)) return true; // NEKO:CS7\n        return canDownloadMediaInternal(messageObject) == 1;\n', 1)
x.finish()
