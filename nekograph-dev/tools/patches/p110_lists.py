"""No loading row in the hidden section; the chosen tab is in sight."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
x.sub(U + 'Adapters/DialogsAdapter.java', 'if (communityId == 0 && !forceShowEmptyCell && dialogsType != 7 && dialogsType != 8 && !MessagesController.getInstance(currentAccount).isDialogsEndReached(folderId)) {',
      'if (communityId == 0 && !forceShowEmptyCell && dialogsType != 7 && dialogsType != 8 && !(dialogsType == 0 && org.nekograph.feature.lock.Locks.isOpen(currentAccount)) /* NEKO:VG65 */ && !MessagesController.getInstance(currentAccount).isDialogsEndReached(folderId)) {')
x.sub(U + 'Components/FilterTabsView.java', '                currentPosition = i;\n                selectedTabId = positionToId.get(i);\n', '                currentPosition = i;\n                listView.scrollToPosition(i); // NEKO:T25\n                selectedTabId = positionToId.get(i);\n')
x.finish()
