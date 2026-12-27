"""The chat list, what was left. H5 moves: the title follows the tabs also when they go away. Hooks RT1 and on."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'
LIST = UI + 'DialogsActivity.java'
STORAGE = 'TMessagesProj/src/main/java/org/telegram/messenger/MessagesStorage.java'

TITLE = 'if (statusDrawable != null) org.nekograph.Hook.listTitleChanged(actionBar, dialogStoriesCell, statusDrawable, currentAccount, filterTabsView.getCurrentTabId()); // NEKO:H5\n'
x.sub(LIST, '                ' + TITLE, '')
x.before(LIST, '        updateCounters(false);\n\n        final int currentDialogsType = viewPages[0].dialogsType;\n', '        ' + TITLE)

x.sub(LIST, '                private void showDeleteAlert(MessagesController.DialogFilter dialogFilter) {\n                    if (dialogFilter.isChatlist()) {\n',
      '                private void showDeleteAlert(MessagesController.DialogFilter dialogFilter) {\n'
      '                    if (org.nekograph.Hook.hidesTab(DialogsActivity.this, filterTabsView, dialogFilter)) return; // NEKO:RT2\n'
      '                    if (dialogFilter.isChatlist()) {\n')
x.sub(UI + 'Components/FilterTabsView.java', '                if (position != 0) {\n                    int side = dp(6);\n',
      '                if (!tabView.currentTab.isDefault) { // NEKO:RT3\n                    int side = dp(6);\n')

CELL = UI + 'Cells/DialogCell.java'
x.sub(CELL, '            return x >= 0 && x < dp(60);\n', '            return x >= 0 && x < dp(org.nekograph.Hook.avatarEnd(this)); // NEKO:RT4\n')
x.sub(CELL, '            return x >= getMeasuredWidth() - dp(60) && x < getMeasuredWidth();\n',
      '            return x >= getMeasuredWidth() - dp(org.nekograph.Hook.avatarEnd(this)) && x < getMeasuredWidth(); // NEKO:RT4\n')

x.sub(STORAGE, '    public void readAllDialogs(int folderId) {\n',
      '    public void readAllDialogs(int folderId) { readAllDialogs(folderId, null); } // NEKO:RT1\n'
      '    public void readAllDialogs(int folderId, java.util.function.LongPredicate only) { // NEKO:RT1\n')
x.before(STORAGE, '                    ReadDialog dialog = new ReadDialog();\n                    dialog.lastMid = cursor.intValue(1);\n',
         '                    if (only != null && !only.test(did)) continue; // NEKO:RT1\n')
x.after(STORAGE, '                    updateFiltersReadCounter(dialogsToUpdate, null, true);\n                }\n                updateWidgets(dialogId);\n',
        '                org.nekograph.Hook.chatRead(currentAccount); // NEKO:RT1\n')

x.finish()
