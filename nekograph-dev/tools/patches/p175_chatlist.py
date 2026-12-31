"""The chat list and its lists: tabs above the archive with their own menu and numbers, the preview of a chat, the order of topics, the icons of cloud folders."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
M, U = P + 'messenger/', P + 'ui/'
C, D, A = M + 'MessagesController.java', U + 'DialogsActivity.java', U + 'Adapters/DialogsAdapter.java'

# ---- tabs above the archive
x.sub(D, 'org.nekograph.Hook.tabCounter(filterTabsView, currentAccount, folderId == 1 ? -1 : tabId);', 'org.nekograph.Hook.tabCounter(filterTabsView, currentAccount, tabId, folderId);')
x.sub(D, 'org.nekograph.Hook.tabCounter(filterTabsView, currentAccount, -1);', 'org.nekograph.Hook.tabCounter(filterTabsView, currentAccount, -1, folderId);')
x.sub(D, 'if (folderId == 1 && filterTabsView != null && (dialogsType', 'if (folderId == 1 && isArchive() && filterTabsView != null && (dialogsType')
# its chats are pinned in the archive, not in the folder that is open in the main list
TAB = '(viewPages[0].dialogsType == 7 || viewPages[0].dialogsType == 8)'
SELECTED = 'getMessagesController().selectedDialogFilter['
x.sub(D, 'if (viewPages[0].dialogsType == 7 || viewPages[0].dialogsType == 8) {\n                MessagesController.DialogFilter filter = ' + SELECTED, 'if (!isArchive() && ' + TAB + ') { // NEKO:RD1\n                MessagesController.DialogFilter filter = ' + SELECTED)
x.sub(D, 'MessagesController.DialogFilter dialogFilter = ' + SELECTED + 'dialogsType == DIALOGS_TYPE_FOLDER1 ? 0 : 1];\n                filterId', 'MessagesController.DialogFilter dialogFilter = isArchive() ? null /* NEKO:RD1 */ : ' + SELECTED + 'dialogsType == DIALOGS_TYPE_FOLDER1 ? 0 : 1];\n                filterId')
x.sub(D, '(containsFilter = ' + TAB, '(containsFilter = !isArchive() /* NEKO:RD1 */ && ' + TAB)
x.sub(D, 'return initialDialogsType == DIALOGS_TYPE_DEFAULT && getMessagesController().isFilterUnreadOnly(', 'return initialDialogsType == DIALOGS_TYPE_DEFAULT && !isArchive() /* NEKO:RD1 */ && getMessagesController().isFilterUnreadOnly(')
x.sub(D, 'if (page != null && (page.dialogsType', 'if (page != null && !isArchive() /* NEKO:RD1 */ && (page.dialogsType')
PINS = 'MessagesController.DialogFilter filter;\n        boolean containsFilter = '
x.sub(D, PINS + TAB, PINS + '!isArchive() /* NEKO:RD1 */ && ' + TAB, 2)
x.sub(A, 'if (dialogsType == 7 || dialogsType == 8) {\n                    MessagesController.DialogFilter filter', 'if (folderId != 1 /* NEKO:RD1 */ && (dialogsType == 7 || dialogsType == 8)) {\n                    MessagesController.DialogFilter filter')
x.sub(A, 'if (dialogsType == 7 || dialogsType == 8) {\n            MessagesController.DialogFilter filter', 'if (folderId != 1 /* NEKO:RD1 */ && (dialogsType == 7 || dialogsType == 8)) {\n            MessagesController.DialogFilter filter')
x.sub(A, 'if (dialogsType == 7 || dialogsType == 8) {\n            return MessagesController', 'if (folderId != 1 /* NEKO:RD1 */ && (dialogsType == 7 || dialogsType == 8)) {\n            return MessagesController')
x.sub(U + 'Cells/DialogCell.java', 'if (dialogsType == 7 || dialogsType == 8) {\n                            MessagesController.DialogFilter filter', 'if (folderId != 1 /* NEKO:RD1 */ && (dialogsType == 7 || dialogsType == 8)) {\n                            MessagesController.DialogFilter filter')
x.sub(U + 'Cells/DialogCell.java', 'tags.update(currentAccount, dialogsType, currentDialogId)', 'tags.update(currentAccount, folderId == 1 && (dialogsType == 7 || dialogsType == 8) ? DialogsActivity.DIALOGS_TYPE_DEFAULT : dialogsType /* NEKO:RD1 */, currentDialogId)')

# a list that is made from another one: the dragged chat has to move there too
x.after(A, '        Collections.swap(dialogs, fromIndex, toIndex);\n', '        org.nekograph.Hook.pinMoved(currentAccount, dialogs, dialogsType, folderId, fromDialog, toDialog); // NEKO:RD2\n')

# ---- the preview of a chat
x.sub(D, '&& !AndroidUtilities.isTablet() && !onlySelect && view instanceof DialogCell && !getMessagesController().isForum(((DialogCell) view)', '&& !onlySelect && view instanceof DialogCell && org.nekograph.Hook.peeks(currentAccount, view, AndroidUtilities.isTablet()) /* NEKO:RD3 */ && !getMessagesController().isForum(((DialogCell) view)')
x.after(D, """                return showChatPreview(cell);
            }
        }
""", """        if (!actionBar.isActionModeShowed() && !onlySelect && !rightSlidingDialogContainer.hasFragment() && org.nekograph.Hook.peeksFound(this, view, x, y)) { // NEKO:RD3
            showChatPreview(((ProfileSearchCell) view).getDialogId());
            return false;
        }
""")
x.sub(U + 'FilteredSearchView.java', '((DialogCell) view).isPointInsideAvatar(x, y)) {', '((DialogCell) view).isPointInsideAvatar(x, y) && org.nekograph.Hook.peeks(parentFragment.getCurrentAccount(), view, false)) { // NEKO:RD3')
x.sub(D, """        for (int i = 0; i < viewPages[0].listView.getChildCount(); i++) {
            final View child = viewPages[0].listView.getChildAt(i);
            if (child instanceof DialogCell && ((DialogCell) child).getDialogId() == dialogId) {
                showChatPreview((DialogCell) child);
                return;
            }
        }
""", """        final ArrayList<Long> one = new ArrayList<>();
        one.add(dialogId);
        org.nekograph.Hook.openPreview(this, dialogId, () -> markAsRead(dialogId), action -> performSelectedDialogsAction(one, action, true, false));
""")
# the sheet vibrates by itself, or not at all
x.sub(D, 'performSelectedDialogsAction(dialogIdArray, action, true, false))) return true; // NEKO:CP1', 'performSelectedDialogsAction(dialogIdArray, action, true, false))) return false; // NEKO:CP1')

# ---- the order of topics
T = U + 'TopicsFragment.java'
x.sub(T, '        ArrayList<TLRPC.TL_forumTopic> topics = topicsController.getTopics(chatId);\n', '        ArrayList<TLRPC.TL_forumTopic> topics = org.nekograph.Hook.topics(currentAccount, -chatId, topicsController.getTopics(chatId)); // NEKO:RD4\n')
x.after(T, '        other.addSubItem(toggle_id, R.drawable.msg_discussion, getString(R.string.TopicViewAsMessages));\n', '        org.nekograph.Hook.topicsMenu(other, this, () -> updateTopicsList(true, true)); // NEKO:RD4\n')

# ---- the icons of cloud folders
FI, S = 'org.nekograph.feature.tabs.FolderIcons.', M + 'MessagesStorage.java'
x.after(S, '    public void checkLoadedRemoteFilters(ArrayList<TLGen_DialogFilter> vector, Runnable onDone) {\n', '        ' + FI + 'loaded(currentAccount, vector); // NEKO:RD5\n')
x.after(C, '                        loadRemoteFilters(false);\n', '                        ' + FI + 'check(currentAccount); // NEKO:RD5\n')
x.after(C, '        dialogFiltersById.remove(filter.id);\n', '        ' + FI + 'removed(currentAccount, filter.id); // NEKO:RD5\n')
F = U + 'FilterCreateActivity.java'
x.after(F, '        req.filter.title_noanimate = newFilterNoanimate;\n', '        ' + FI + 'send(fragment.getCurrentAccount(), req.filter, creatingNew); // NEKO:RD5\n')
x.sub(D, 'org.nekograph.Hook.tabTitle(filterTabsView, ', 'org.nekograph.Hook.tabTitle(currentAccount, filterTabsView, ', 2)
# where it is seen and chosen
x.after(F, '    private boolean nameChangedManually;\n', '    private final org.nekograph.feature.tabs.FolderIconButton icon = new org.nekograph.feature.tabs.FolderIconButton(this); // NEKO:RD6\n')
x.after(F, '''EditorInfo.IME_FLAG_NO_EXTRACT_UI);
                    view = cell;
''', '                    icon.attach(cell, filter, creatingNew, () -> checkDoneButton(true)); // NEKO:RD6\n')
x.before(F, '        if (filter.title_noanimate != (!newFilterAnimations)) {\n', '        if (icon.isChanged()) return true; // NEKO:RD6\n')
x.before(F, '        saveFilterToServer(filter, newFilterFlags, parsedTitle[0]', '        icon.save(); // NEKO:RD6\n')
x.sub(U + 'FiltersSetupActivity.java', '            valueTextView.setText(org.nekograph.Hook.folderInfo(currentAccount, filter, info)); // NEKO:T17f\n', '            valueTextView.setText(info);\n            org.nekograph.feature.tabs.FolderRow.show(this, moveImageView, textView, shareImageView, currentAccount, filter); // NEKO:RD6\n')

# ---- the switch 'AI Summary' in the editor of the buttons beside a message
x.before(M + 'TranslateController.java', '            (messageObject.messageOwner.summary_from_language != null || org.nekograph.feature.ai.', '            org.nekograph.feature.bubble.SideButtons.showsSummary(messageObject) && // NEKO:RD7\n')

# ---- what explains itself once
x.after(D, '        org.nekograph.Hook.mainBarResumed(actionBar); // NEKO:C4\n', '        if (optionsItem != null && folderId == 0 && communityId == 0) org.nekograph.design.Hint.MORE.point(this, optionsItem, true); // NEKO:RD8\n')
x.after(U + 'MainTabsActivity.java', '        checkReplacedFragments(false);\n\n        showAccountChangeHint();\n', '        org.nekograph.feature.links.QuickLinksMenu.explain(this, tabs[INDEX_CHATS]); // NEKO:RD9\n')
x.after(U + 'ChatActivity.java', '            openProfile(user, ChatObject.isForum(currentChat) || isThreadChat());\n', '            if (isAvatarPreviewerEnabled()) org.nekograph.design.Hint.PICTURE.tellNext(ChatActivity.this); // NEKO:RD10\n')
x.after(U + 'ContactsActivity.java', """    public void onResume() {
        super.onResume();
        if (listViewAdapter != null) {
            listViewAdapter.notifyDataSetChanged();
        }
""", '        if (!returnAsResult && !createSecretChat) org.nekograph.Hook.contactsShown(this); // NEKO:RD11\n')

# the title changes under the note of the connection, which stays
x.after(U + 'ActionBar/ActionBar.java', '            titleTextView[0].setVisibility(value != null && !isSearchFieldVisible ? VISIBLE : INVISIBLE);\n',
        '            if (titleOverlayShown) { lastTitle = value; lastRightDrawable = rightDrawable; return; } // NEKO:H6\n')
x.sub(U + 'ActionBar/ActionBar.java', '        if (titleTextView[0] == null || title == null) {\n            setTitle(title);\n',
      '        if (titleTextView[0] == null || title == null || titleOverlayShown /* NEKO:H6 */) {\n            setTitle(title);\n')

# above the stories the same title stands, as in Telegraph; Telegram shows its logo there
C2 = U + 'Stories/DialogStoriesCell.java'
x.before(C2, '        if (!hasOverlayText) {\n            titleView.setText(currentTitle, animated && !LocaleController.isRTL);\n',
         '        currentTitle = org.nekograph.Hook.storiesTitle(this, currentAccount, currentTitle); // NEKO:H7\n')
x.sub(C2, '        animatorHasTitleText.setValue(hasOverlayText, true);\n', '        animatorHasTitleText.setValue(hasOverlayText || !TextUtils.isEmpty(currentTitle), true); // NEKO:H7\n')
x.sub(D, 'org.nekograph.Hook.listTitleChanged(actionBar, statusDrawable,', 'org.nekograph.Hook.listTitleChanged(actionBar, dialogStoriesCell, statusDrawable,', 3)

x.finish()
