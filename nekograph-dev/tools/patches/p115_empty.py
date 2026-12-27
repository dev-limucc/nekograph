"""An empty hidden section says so."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/Adapters/DialogsAdapter.java'
C = 'TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogsEmptyCell.java'
x.sub(A, '    public int dialogsEmptyType() {\n', '    public int dialogsEmptyType() {\n        if (dialogsType == 0 && org.nekograph.feature.lock.Locks.isOpen(currentAccount)) return DialogsEmptyCell.TYPE_FILTER_NO_CHATS_TO_DISPLAY; // NEKO:VG73\n')
x.sub(A, '                cell.setType(lastDialogsEmptyType = dialogsEmptyType(), isOnlySelect);\n', '                cell.setType(lastDialogsEmptyType = dialogsEmptyType(), isOnlySelect);\n                if (lastDialogsEmptyType == DialogsEmptyCell.TYPE_FILTER_NO_CHATS_TO_DISPLAY && !isOnlySelect) cell.setHidden(dialogsType == 0 && org.nekograph.feature.lock.Locks.isOpen(currentAccount)); // NEKO:VG73b\n')
x.sub(C, '    public void setType(@EmptyType int value, boolean forward) {\n', """    public void setHidden(boolean hidden) { // NEKO:VG73c
        titleView.setText(LocaleController.getString(hidden ? R.string.NekoNoHidden : R.string.FilterNoChatsToDisplay));
        subtitleView.setText(LocaleController.getString(hidden ? R.string.NekoNoHiddenInfo : R.string.FilterNoChatsToDisplayInfo), false);
    }

    public void setType(@EmptyType int value, boolean forward) {
""")
x.finish()
