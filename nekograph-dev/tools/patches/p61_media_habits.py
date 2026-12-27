"""Chat: reactions in the menu, bot button, send as, camera in the attach menu, round video camera, next music, greeting."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
R = 'TMessagesProj/src/main/java/org/telegram/'
H = 'org.nekograph.Hook.'
def after(f, a, b, n=1): x.sub(R + f, a, a + b, n)
x.sub(R + 'ui/ChatActivity.java', 'isReactionsAvailableFinal = !suggestEdit && isReactionsAvailable;', 'isReactionsAvailableFinal = !suggestEdit && isReactionsAvailable && ' + H + 'menuReactions(); // NEKO:MH1', 1)
E = 'ui/Components/ChatActivityEnterView.java'
x.sub(R + E, '        final boolean isVisible = !forceHide && defPeer != null\n', '        final boolean isVisible = !forceHide && defPeer != null && ' + H + 'showsSendAs() // NEKO:MH2\n', 1)
x.sub(R + E, '        if (hasBotWebView || hasBotCommands || hasQuickReplies || botReplyMarkup != null) {\n            if (botReplyMarkup != null) {', '        if (' + H + 'showsBotButton(dialog_id) /* NEKO:MH3 */ && (hasBotWebView || hasBotCommands || hasQuickReplies || botReplyMarkup != null)) {\n            if (botReplyMarkup != null) {', 1)
x.sub(R + 'ui/Components/ChatAttachAlert.java', 'new ChatAttachAlertPhotoLayout(this, context, forceDarkTheme, needCamera, ', 'new ChatAttachAlertPhotoLayout(this, context, forceDarkTheme, needCamera && ' + H + 'attachCamera() /* NEKO:MH4 */, ', 1)
M = 'messenger/MediaController.java'
a = 'boolean last = traversePlaylist(currentPlayList, isPlaylistOrderReversed() ? +1 : -1);'
after(M, a, ' last |= byStop && ' + H + 'stopsMusic(currentPlayList, currentPlaylistNum); // NEKO:MH5')
x.sub(R + M, '        if (!DownloadController.getInstance(currentAccount).canDownloadNextTrack()) {', '        if (' + H + 'keepsNextMusic() /* NEKO:MH6 */ || !DownloadController.getInstance(currentAccount).canDownloadNextTrack()) {', 1)
after('ui/ChatActivity.java', '            greetingsViewContainer.setListener((sticker) -> {\n', '                if (' + H + 'noGreeting()) return; // NEKO:MH7\n', 2)
x.sub(R + 'utils/recorder/round/RoundVideoSession.java', '        requestedFacing = builder.initialFacing;', '        requestedFacing = ' + H + 'roundBackCamera() ? CameraFacing.BACK : builder.initialFacing; // NEKO:MH8', 1)
x.finish()
