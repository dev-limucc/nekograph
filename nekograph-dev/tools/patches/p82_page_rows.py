"""Timeline and Hashtags+ between the chats and on the home screen, direction of hashtag results."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
A, D, L, T = U + 'Adapters/DialogsAdapter.java', U + 'DialogsActivity.java', U + 'LaunchActivity.java', U + 'Components/HashtagActivity.java'
H = 'org.nekograph.Hook.'
a = '                if (dialogsType == DialogsActivity.DIALOGS_TYPE_ADD_USERS_TO && array.get(k) instanceof DialogsActivity.DialogsHeader) {'
x.sub(A, a, '                for (int type : ' + H + 'pageRows(this, array, k)) itemInternals.add(new ItemInternal(type, "neko" + type)); // NEKO:PR1\n' + a, 1)
a = '    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup viewGroup, int viewType) {\n'
x.sub(A, a, a + '        if (' + H + 'isPageRow(viewType)) return new RecyclerListView.Holder(' + H + 'pageRow(mContext, viewType)); // NEKO:PR2\n', 1)
a = '    public int fixPosition(int position) {\n'
x.sub(A, a, '    public boolean isMainList() { return folderId == 0 && communityId == 0; } // NEKO:PR3\n\n' + a + '        position = ' + H + 'withoutPageRows(this, position); // NEKO:PR4\n', 1)
a = '    private void onItemClick(View view, int position, RecyclerListView.Adapter adapter, float x, float y) {\n        if (getParentActivity() == null) {'
x.sub(D, a, a.replace('getParentActivity() == null) {', 'getParentActivity() == null || ' + H + 'openPage(this, view)) { // NEKO:PR5'), 1)
x.sub(D, 'if (getParentActivity() == null || view instanceof DialogsHintCell) {', 'if (getParentActivity() == null || view instanceof DialogsHintCell || ' + H + 'isPageRow(view)) { // NEKO:PR6', 1)
a = '        if (GiftRecipientSheet.handleIntent(intent, progress)) {'
x.sub(L, a, '        if (' + H + 'openPage(this, intent)) return true; // NEKO:PR7\n' + a, 1)
a = '        contentView.addView(chatContainer, '
x.sub(T, a, '        chatContainer.chatActivity.reversed = ' + H + 'hashtagsFromTop(); // NEKO:PR8\n' + a, 1)
x.finish()
