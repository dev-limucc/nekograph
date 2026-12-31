"""F02: selecting many entries in every list, up to 1000 messages, deleting in parts of 100."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); J = 'TMessagesProj/src/main/java/org/telegram/'; H = 'org.nekograph.Hook.'
C = J + 'ui/ChatActivity.java'; S = J + 'ui/Components/SharedMediaLayout.java'; V = J + 'ui/Components/SearchViewPager.java'; D = J + 'ui/DialogsActivity.java'
T = J + 'ui/TopicsFragment.java'; P = J + 'ui/ProxyListActivity.java'; M = J + 'messenger/MessagesController.java'
# chat list
x.before(D, '        pinItem = actionMode.addItemWithWidth(pin, R.drawable.msg_pin, dp(48));\n', '        ' + H + 'listIcons(actionMode, actionModeViews); // NEKO:S1\n')
x.after(D, '        selectedDialogsCountTextView.setNumber(selectedDialogs.size(), updateAnimated);\n', '        ' + H + 'listCount(actionBar.getActionMode(), selectedDialogs.size()); // NEKO:S2\n')
first = '                if ((id == SearchViewPager.forwardItemId || id == SearchViewPager.gotoItemId'
x.before(D, first, '                if (' + H + 'isSelectionClick(id) && searchViewPager != null && searchViewPager.actionModeShowing()) { searchViewPager.onActionBarItemClick(id); return; } // NEKO:S9\n'
  '                if (viewPages != null && ' + H + 'listClick(id, getDialogsArray(currentAccount, viewPages[0].dialogsType, folderId, false), d -> selectedDialogs.contains(d.id), d -> { if (!(d instanceof TLGen_Dialog_dialogFolder)) showOrUpdateActionMode(d.id, null); })) { updateVisibleRows(MessagesController.UPDATE_MASK_SELECT_DIALOG | MessagesController.UPDATE_MASK_CHECK); return; } // NEKO:S3\n')
# topics
x.before(T, '        pinItem = actionMode.addItemWithWidth(pin_id, R.drawable.msg_pin, AndroidUtilities.dp(54));\n', '        ' + H + 'listIcons(actionMode, null); // NEKO:S4\n')
x.after(T, '            selectedDialogsCountTextView.setNumber(selectedTopics.size(), true);\n', '            ' + H + 'listCount(actionBar.getActionMode(), selectedTopics.size()); // NEKO:S5\n')
x.sub(T, '                TLRPC.TL_forumTopic topic;\n                switch (id) {\n                    case toggle_id:', '                if (' + H + 'listClick(id, forumTopics, t -> t.topic != null && selectedTopics.contains(t.topic.id), t -> { if (t.topic != null) selectedTopics.add(t.topic.id); })) { afterSelectMany(); return; } // NEKO:S6\n                TLRPC.TL_forumTopic topic;\n                switch (id) {\n                    case toggle_id:')
x.before(T, '    private void toggleSelection(View view) {\n', '''    private void afterSelectMany() { // NEKO:S6b the official code counts what is selected only when a row is toggled
        for (int i = 0; i < recyclerListView.getChildCount(); i++) {
            final View row = recyclerListView.getChildAt(i);
            if (!(row instanceof TopicDialogCell) || ((TopicDialogCell) row).forumTopic == null) continue;
            final int id = ((TopicDialogCell) row).forumTopic.id;
            if (!selectedTopics.remove(id)) selectedTopics.add(id);
            toggleSelection(row);
            break;
        }
        AndroidUtilities.updateVisibleRows(recyclerListView);
    }

''')
# proxies
x.before(P, '        shareMenuItem = actionMode.addItemWithWidth(MENU_SHARE, R.drawable.msg_share, AndroidUtilities.dp(54));\n', '        ' + H + 'listIcons(actionMode); // NEKO:S7\n')
x.sub(P, '            public void onItemClick(int id) {\n                switch (id) {\n', '            public void onItemClick(int id) {\n                if (' + H + 'listClick(id, proxyList, p -> selectedItems.contains(p), p -> listAdapter.toggleSelected(proxyStartRow + proxyList.indexOf(p)))) return; // NEKO:S7b\n                switch (id) {\n')
x.after(P, '            int selectedCount = selectedItems.size();\n', '            ' + H + 'listCount(simpleActionBar.createActionMode(), selectedCount); // NEKO:S7c\n')
# shared media
x.sub(S, '                gotoItem = createActionModeItem(context, gotochat,', '                ' + H + 'betweenIcon(createActionModeItem(context, ' + H + 'SELECT_BETWEEN, R.drawable.neko_between, getString(R.string.NekoSelectBetween))); // NEKO:S8\n                gotoItem = createActionModeItem(context, gotochat,')
x.after(S, '        if (simpleActionBar != null) {\n            simpleActionBar.setActionModeCount(count, animated);\n        }\n', '        ' + H + 'selectionChanged(profileActivity, simpleActionBar != null ? simpleActionBar.createActionMode() : actionModeLayout, selectedFiles); // NEKO:S10\n')
x.after(S, '    public void onActionBarItemClick(View v, int id) {\n', '        if (getClosestTab() >= 0 && getClosestTab() < sharedMediaData.length && ' + H + 'listClick(id, sharedMediaData[getClosestTab()].messages, m -> selectedFiles[m.getDialogId() == dialog_id ? 0 : 1].indexOfKey(m.getId()) >= 0, m -> onItemClick(0, null, m, 0, getClosestTab()))) { if (mediaPages[0].listView.getAdapter() != null) mediaPages[0].listView.getAdapter().notifyDataSetChanged(); return; } // NEKO:S8b\n')
x.sub(S, 'if (selectedFiles[0].size() + selectedFiles[1].size() >= 100) {', 'if (selectedFiles[0].size() + selectedFiles[1].size() >= ' + H + 'SELECT_LIMIT) { // NEKO:S12', 2)
# search
x.before(V, '            gotoItem = actionMode.addItemWithWidth(gotoItemId, R.drawable.msg_message,', '            ' + H + 'betweenIcon(actionMode.addItemWithWidth(' + H + 'SELECT_BETWEEN, R.drawable.neko_between, AndroidUtilities.dp(44), getString(R.string.NekoSelectBetween))); // NEKO:S8\n')
x.after(V, '            selectedMessagesCountTextView.setNumber(selectedFiles.size(), true);\n            if (gotoItem != null) {\n                gotoItem.setVisibility(selectedFiles.size() == 1 ? View.VISIBLE : View.GONE);\n            }\n', '            ' + H + 'selectionChanged(parent, actionMode, selectedFiles.values()); // NEKO:S11\n')
x.after(V, '    public void onActionBarItemClick(int id) {\n', '        final FilteredSearchView found = noMediaFiltersSearchView.getVisibility() == View.VISIBLE && getCurrentPosition() == 0 ? noMediaFiltersSearchView : getCurrentView() instanceof FilteredSearchView ? (FilteredSearchView) getCurrentView() : null; // NEKO:S8c\n        if (found != null && ' + H + 'listClick(id, found.messages, m -> selectedFiles.containsKey(new FilteredSearchView.MessageHashId(m.getId(), m.getDialogId())), m -> toggleItemSelection(m, null, 0))) { found.update(); return; } // NEKO:S8d\n')
x.sub(V, '            if (selectedFiles.size() >= 100) {', '            if (selectedFiles.size() >= ' + H + 'SELECT_LIMIT) { // NEKO:S12')
# chat
x.sub(C, 'if (selected && selectedMessagesIds[0].size() + selectedMessagesIds[1].size() >= 100) {', 'if (selected && selectedMessagesIds[0].size() + selectedMessagesIds[1].size() >= ' + H + 'SELECT_LIMIT) { // NEKO:S12')
x.sub(C, '                if (selectedMessagesIds[0].size() + selectedMessagesIds[1].size() >= 100) {', '                if (selectedMessagesIds[0].size() + selectedMessagesIds[1].size() >= ' + H + 'SELECT_LIMIT) { // NEKO:S12')
x.after(M, 'int topicId, boolean movedToScheduled, int movedToScheduledMessageId) {\n', '''        if (encryptedChat == null && taskId == 0 && taskRequest == null && messages != null && messages.size() > 100) { // NEKO:S13 the server takes 100 ids
            for (int i = 0; i < messages.size(); i += 100) deleteMessages(new ArrayList<>(messages.subList(i, Math.min(messages.size(), i + 100))), randoms, null, dialogId, forAll, mode, cacheOnly, 0, null, topicId, movedToScheduled, movedToScheduledMessageId);
            return;
        }
''')
x.finish()
