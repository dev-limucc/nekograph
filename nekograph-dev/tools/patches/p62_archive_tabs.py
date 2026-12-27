"""Tabs above the archived chats. They never touch the shared filters: each tab filters the archive itself."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
D = 'TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java'
H = 'org.nekograph.Hook.'
x.sub(D, '            folderId == 0 && communityId == 0 && TextUtils.isEmpty(searchString)\n        ) {\n            filterTabsView = ', '            (folderId == 0 || ' + H + 'archiveTabs(initialDialogsType, folderId)) /* NEKO:AT1 */ && communityId == 0 && TextUtils.isEmpty(searchString)\n        ) {\n            filterTabsView = ', 1)
a = '            getMessagesController().selectDialogFilter(filter, viewPages[a].dialogsType == 8 ? 1 : 0);'
x.sub(D, a, '            if (folderId != 1) /* NEKO:AT2 */' + a[11:], 1)
a = '        if (!nekoAllChats && initialDialogsType == DIALOGS_TYPE_DEFAULT && !onlySelect && communityId == 0 && org.nekograph.Hook.inCategory('
x.sub(D, a, '        if (folderId == 1 && filterTabsView != null && (dialogsType == DIALOGS_TYPE_FOLDER1 || dialogsType == DIALOGS_TYPE_FOLDER2)) return ' + H + 'archiveTab(currentAccount, viewPages[viewPages.length > 1 && viewPages[1].dialogsType == dialogsType ? 1 : 0].selectedType); // NEKO:AT3\n' + a, 1)
x.sub(D, '        if (filterTabsView != null && viewPages[0] != null && viewPages[0].dialogsAdapter != null) {\n            int dialogsType = viewPages[0].dialogsAdapter.getDialogsType();', '        if (folderId != 1 /* NEKO:AT4 */ && filterTabsView != null && viewPages[0] != null && viewPages[0].dialogsAdapter != null) {\n            int dialogsType = viewPages[0].dialogsAdapter.getDialogsType();', 1)
x.sub(D, 'nekoFirst && initialDialogsType == DIALOGS_TYPE_DEFAULT ? org.nekograph.Hook.startTab(', 'nekoFirst && folderId == 0 && initialDialogsType == DIALOGS_TYPE_DEFAULT ? org.nekograph.Hook.startTab(', 1)
x.sub(D, 'if (filterTabsView != null && initialDialogsType == DIALOGS_TYPE_DEFAULT) org.nekograph.Hook.tabLeft(', 'if (filterTabsView != null && folderId == 0 && initialDialogsType == DIALOGS_TYPE_DEFAULT) org.nekograph.Hook.tabLeft(', 1)
x.sub(D, 'return org.nekograph.Hook.tabCounter(filterTabsView, currentAccount, tabId);', 'return org.nekograph.Hook.tabCounter(filterTabsView, currentAccount, folderId == 1 ? -1 : tabId);', 1)
x.finish()
