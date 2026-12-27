"""The forward sheet can show the chats as a list, like the chat list."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
S = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ShareAlert.java'
x.after(S, '    protected void reloadChats() { listAdapter.fetchDialogs(); }\n', '''
    protected RecyclerListView chatsView() { return gridView; }

    protected BlurredBackgroundDrawable createTabsGlass(View view) { return iBlur3FactoryLiquidGlass.create(view, BlurredBackgroundProviderImpl.topPanelTabs(resourcesProvider)); }
''')
x.sub(S, 'Math.max(2, (int) Math.ceil(size / 4.0f)) * dp(103) + backgroundPaddingTop;', 'org.nekograph.Hook.forwardRows(ShareAlert.this, size, Math.max(2, (int) Math.ceil(size / 4.0f)) * dp(103)) + backgroundPaddingTop; // NEKO:FW8')
x.sub(S, '                if (position == 0) {\n                    return layoutManager.getSpanCount();', '                if (position == 0 || org.nekograph.Hook.forwardList(ShareAlert.this)) { // NEKO:FW9\n                    return layoutManager.getSpanCount();')
x.after(S, '        gridView.addItemDecoration(new RecyclerView.ItemDecoration() {\n            @Override\n            public void getItemOffsets(android.graphics.Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {\n', '                if (org.nekograph.Hook.forwardList(ShareAlert.this)) return; // NEKO:FW10\n')
x.before(S, '                    view = new ShareDialogCell(context, ShareDialogCell.TYPE_SHARE, resourcesProvider) {\n', '                    if ((view = org.nekograph.Hook.forwardRow(ShareAlert.this)) != null) break; // NEKO:FW11\n')
x.before(S, '                ShareDialogCell cell = (ShareDialogCell) holder.itemView;\n                TLRPC.Dialog dialog = getItem(position);\n', '                if (org.nekograph.Hook.bindForwardRow(ShareAlert.this, holder.itemView, getItem(position))) return; // NEKO:FW12\n')
x.sub(S, '            if (child instanceof ShareDialogCell && ((ShareDialogCell) child).getCurrentDialog() == dialog.id) {\n                cell = child;', '            if (child instanceof ShareDialogCell && ((ShareDialogCell) child).getCurrentDialog() == dialog.id || org.nekograph.Hook.isForwardRow(child, dialog.id)) { // NEKO:FW13\n                cell = child;')
x.finish()
