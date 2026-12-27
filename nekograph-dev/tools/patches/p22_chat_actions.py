"""F05: the bar of selected chats: Telegraph's entries, arranged by the user."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); D = 'TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java'; H = 'org.nekograph.Hook.'
x.sub(D, '        ' + H + 'listIcons(actionMode, actionModeViews); // NEKO:S1\n', '        final ActionBarMenu nekoModel = ' + H + 'chatActions(actionMode, actionModeViews, actionBar, () -> performSelectedDialogsAction(selectedDialogs, mute, true, true)); // NEKO:S1\n')
for a in ('pinItem = ', 'muteItem = ', 'archive2Item = ', 'deleteItem = ', 'ActionBarMenuItem otherItem = '):
    x.sub(D, '        ' + a + 'actionMode.addItemWithWidth(', '        ' + a + 'nekoModel.addItemWithWidth(')
x.sub(D, '                pin2Item.setText(LocaleController.getString(R.string.DialogUnpin));\n            }\n        }\n    }\n', '                pin2Item.setText(LocaleController.getString(R.string.DialogUnpin));\n            }\n        }\n        ' + H + 'chatActionsUpdate(this, actionBar.getActionMode(), selectedDialogs, new int[]{canPinCount, canUnmuteCount, canUnarchiveCount, canReadCount, canClearCacheCount}, pinItem, pin2Item, archiveItem, archive2Item, deleteItem, readItem, clearItem, blockItem, addToFolderItem, removeFromFolderItem); // NEKO:S16\n    }\n')
x.before(D, '                if ((id == SearchViewPager.forwardItemId || id == SearchViewPager.gotoItemId ||', '                if (' + H + 'chatActionClick(DialogsActivity.this, id, selectedDialogs, () -> hideActionMode(true), DialogsActivity.this::showChatPreview)) return; // NEKO:S16b\n')
x.before(D, '    public boolean showChatPreview(DialogCell cell) {\n', '''    private void showChatPreview(long dialogId) { // NEKO:S16c
        for (int i = 0; i < viewPages[0].listView.getChildCount(); i++) {
            final View child = viewPages[0].listView.getChildAt(i);
            if (child instanceof DialogCell && ((DialogCell) child).getDialogId() == dialogId) {
                showChatPreview((DialogCell) child);
                return;
            }
        }
    }

''')
x.finish()
