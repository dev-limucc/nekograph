"""F05: the active category filters the chat list, whatever tab is open."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); D = 'TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java'; H = 'org.nekograph.Hook.'
x.before(D, '    public ArrayList<TLRPC.Dialog> getDialogsArray(int currentAccount, int dialogsType, int folderId, boolean frozen) {\n', '''    private boolean nekoAllChats;
    private ArrayList<TLRPC.Dialog> nekoCategory(int dialogsType, int folderId) { // NEKO:K1
        nekoAllChats = true;
        try {
            return org.nekograph.Hook.categoryChats(currentAccount, getDialogsArray(currentAccount, dialogsType, folderId, false));
        } finally {
            nekoAllChats = false;
        }
    }

''')
x.after(D, '''    public ArrayList<TLRPC.Dialog> getDialogsArray(int currentAccount, int dialogsType, int folderId, boolean frozen) {
        if (frozen && frozenDialogsList != null) {
            return frozenDialogsList;
        }
''', '        if (!nekoAllChats && initialDialogsType == DIALOGS_TYPE_DEFAULT && !onlySelect && communityId == 0 && ' + H + 'inCategory(this, currentAccount, folderId)) return nekoCategory(dialogsType, folderId); // NEKO:K1b\n')
x.finish()
