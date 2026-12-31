"""Chat list: stories, downloads icon, change tabs by swiping, "History was cleared", contacts under a short list."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
R = 'TMessagesProj/src/main/java/org/telegram/'
D = R + 'ui/DialogsActivity.java'
H = 'org.nekograph.Hook.'
x.sub(D, '        boolean newVisibility;\n        if (communityId != 0) {\n', '        boolean newVisibility;\n        if (!org.nekograph.Hook.listStories()) newVisibility = onlySelfStories = false; else // NEKO:LO1\n        if (communityId != 0) {\n', 1)
x.sub(D, '        if ((getDownloadController().hasUnviewedDownloads() || showDownloads || ', '        if (' + H + 'listDownloads() /* NEKO:LO2 */ && (getDownloadController().hasUnviewedDownloads() || showDownloads || ', 1)
x.sub(D, '!startedTracking && !maybeStartTracking && filterTabsView.getVisibility() == VISIBLE) {\n                    startedTrackingPointerId', '!startedTracking && !maybeStartTracking && filterTabsView.getVisibility() == VISIBLE && ' + H + 'tabsBySwipe() /* NEKO:LO3 */) {\n                    startedTrackingPointerId', 1)
a = '                } else if (messageOwner.action instanceof TLGen_MessageAction_messageActionHistoryClear) {\n                    messageText = '
x.sub(R + 'messenger/MessageObject.java', a + 'getString(R.string.HistoryCleared);', a + H + 'clearedText(); // NEKO:LO4', 1)
x.sub(R + 'ui/Adapters/DialogsAdapter.java', '            if (messagesController.getAllFoldersDialogsCount() <= 10 && ', '            if (' + H + 'listContacts() /* NEKO:LO5 */ && messagesController.getAllFoldersDialogsCount() <= 10 && ', 1)
x.finish()
