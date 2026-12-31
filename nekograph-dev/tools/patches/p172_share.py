"""Links and forwarding, second round: invitations of other apps, the Link Extractor, forwarding from every list, folders of the forward sheet."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
UI = P + 'ui/'

x.after(UI + 'LaunchActivity.java', '        if (org.nekograph.Hook.openPage(this, intent)) return true; // NEKO:PR7\n', '        org.nekograph.feature.links.InviteGuard.check(this, intent, openedTelegram && !restore); // NEKO:RA1\n')
x.before(UI + 'Components/JoinGroupAlert.java', '        if (chatInvite == null || chatInvite.request_needed) {\n            FrameLayout requestFrameLayout', '        org.nekograph.feature.links.InviteGuard.note(linearLayout, hash, resourcesProvider); // NEKO:RA2\n')

x.before(UI + 'ChatActivity.java', '                    if (option == org.nekograph.feature.ai.AiTools.OPTION) org.nekograph.feature.ai.AiTools.menu(', '                    org.nekograph.feature.message.MessageMenu.row(cell, option); // NEKO:RA3\n')
x.sub(P + 'messenger/MessageObject.java', '!(messageOwner instanceof TLRPC.TL_message_secret) && !needDrawBluredPreview() && !isLiveLocation() && type != MessageObject.TYPE_PHONE_CALL && !isSponsored() && !messageOwner.noforwards;\n',
      '!(messageOwner instanceof TLRPC.TL_message_secret) && (!needDrawBluredPreview() || org.nekograph.feature.kept.Protection.canSendOnce(this)) && !isLiveLocation() && type != MessageObject.TYPE_PHONE_CALL && !isSponsored() && !messageOwner.noforwards; // NEKO:RA4\n')
x.sub(UI + 'ChatActivity.java', '                    && (!selectedObject.needDrawBluredPreview() || selectedObject.hasExtendedMediaPreview())\n',
      '                    && (!selectedObject.needDrawBluredPreview() || selectedObject.hasExtendedMediaPreview() || org.nekograph.feature.kept.Protection.canSendOnce(selectedObject)) // NEKO:RA5\n')
T = UI + 'Components/FilterTabsView.java'
x.sub(T, '                if (additionalTabWidth != extraTabWidth) {\n                    additionalTabWidth = extraTabWidth;\n',
      '                final int extra = org.nekograph.Hook.tabExtra(this, extraTabWidth, width - allTabsWidth, tabs.size()); // NEKO:RA6\n                if (additionalTabWidth != extra) {\n                    additionalTabWidth = extra;\n')
F = UI + 'FiltersSetupActivity.java'
x.sub(F, 'org.nekograph.Hook.folderOptions(options, currentAccount, filter,', 'org.nekograph.Hook.folderOptions(options, FiltersSetupActivity.this, filter,')
x.sub(F, 'filter.isDefault() || filter instanceof org.nekograph.feature.tabs.LocalTab) { // NEKO:T17d', 'filter.isDefault() || org.nekograph.Hook.folderClick(this, filter, () -> updateRows(false))) { // NEKO:T17d')
A = UI + 'Components/ShareAlert.java'
x.sub(A, 'if (position == 0 || org.nekograph.Hook.forwardList(ShareAlert.this)) { // NEKO:FW9', 'if (position == 0 || org.nekograph.Hook.forwardList(ShareAlert.this) || listAdapter.getItemViewType(position) == 2) { // NEKO:FW9')
x.sub(A, '                count++;\n            }\n            return count;\n        }\n\n        public TLGen_Dialog getItem(int position) {\n            position--;\n            if (position < 0 || position >= dialogs.size()) {',
      '                count++;\n            }\n            return count == 0 && org.nekograph.Hook.isForwardSheet(ShareAlert.this) ? 2 : count; // NEKO:RA7\n        }\n\n        public TLGen_Dialog getItem(int position) {\n            position--;\n            if (position < 0 || position >= dialogs.size()) {')
x.sub(A, '                case 1:\n                default: {\n                    view = new View(context);\n                    view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, dp(headerHeight() - 2)));\n',
      '                case 2: // NEKO:RA8\n                case 3:\n                    view = org.nekograph.Hook.forwardExtra(ShareAlert.this, viewType == 3);\n                    break;\n                case 1:\n                default: {\n                    view = new View(context);\n                    view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, dp(headerHeight() - 2)));\n')
x.sub(A, '                return 1;\n            }\n            return 0;\n        }\n    }\n\n    private class ShareTopicsAdapter', '                return 1;\n            }\n            return dialogs.isEmpty() ? 2 : org.nekograph.Hook.forwardList(ShareAlert.this) && getItem(position) instanceof MyStoryDialog ? 3 : 0; // NEKO:RA9\n        }\n    }\n\n    private class ShareTopicsAdapter')
x.before(A, '                    onSend(selectedDialogs, sendingMessageObjects.size(), selectedDialogs.size() == 1 ? selectedDialogTopics.get(selectedDialogs.valueAt(0)) : null, !hadPaid);\n',
         '                    if (!org.nekograph.Hook.forwarded(this, sendingMessageObjects.size(), !hadPaid)) // NEKO:RA10\n')

# the share button beside a message and the media viewer open our sheet
x.sub(UI + 'ChatActivity.java', 'showDialog(new ShareAlert(getContext(), ChatActivity.this, arrayList, null, null, ChatObject.isChannel(currentChat), null, null, false, false, includeStory, null, themeDelegate) {\n',
      'showDialog(new org.nekograph.feature.forward.ForwardSheet(getContext(), ChatActivity.this, arrayList, null, null, ChatObject.isChannel(currentChat), null, null, false, false, includeStory, null, themeDelegate) { // NEKO:RA11\n')
V = UI + 'PhotoViewer.java'
x.sub(V, 'ShareAlert alert = new ShareAlert(parentActivity, parentChatActivity, messages, null, null, false, link, null, false, true, false, videoTimestamp, null) {\n',
      'ShareAlert alert = new org.nekograph.feature.forward.ForwardSheet(parentActivity, parentChatActivity, messages, null, null, false, link, null, false, true, false, videoTimestamp, null) { // NEKO:RA11\n')
x.sub(V, '                    if (isChannel && msgs.size() <= 1) {\n', '                    if ((isChannel || org.nekograph.feature.forward.ForwardSheet.many.on()) && msgs.size() <= 1) { // NEKO:RA12\n')
x.after(V, '        menuItem.addSubItem(gallery_menu_share, R.drawable.msg_shareout, getString(R.string.ShareFile)).setColors(0xfffafafa, 0xfffafafa);\n', '        org.nekograph.feature.viewer.ViewerMenu.addForward(menuItem); // NEKO:RA15\n')
x.sub(V, 'currentFileLocation != null && currentFileLocation == currentFileLocationVideo)); // NEKO:VM2', 'currentFileLocation != null && currentFileLocation == currentFileLocationVideo), currentMessageObject != null && sendItem.getVisibility() == View.VISIBLE); // NEKO:VM2')
x.before(V, '                } else if (org.nekograph.feature.viewer.ViewerMenu.click(id, parentActivity, containerView,', '                } else if (org.nekograph.feature.viewer.ViewerMenu.forward(id, parentActivity, currentMessageObject, () -> closePhoto(false, false))) { // NEKO:RA16\n')

# a held link, a held button with an address
L = UI + 'ChatActivity.java'
x.before(L, '        dialog.setItemOptions(options);\n        if (str != null && str.startsWith("mailto:")) {\n', '        org.nekograph.feature.links.LinkMenu.add(options, this, cell, span); // NEKO:RA18\n')
x.before(L, '                openClickableLink(null, buttonTypeUrl.url, true, cell, cell.getMessageObject(), false);\n',
         '                if (!org.nekograph.feature.links.LinkMenu.button(ChatActivity.this, cell.getMessageObject(), button.getText(), buttonTypeUrl.url, () -> openClickableLink(null, buttonTypeUrl.url, false, cell, cell.getMessageObject(), true))) // NEKO:RA19\n')

# the file page of the attach sheet: a file by its web address
W = UI + 'Components/ChatAttachAlertDocumentLayout.java'
x.after(W, '    public ArrayList<String> selectedFilesOrder = new ArrayList<>();\n', '    private final org.nekograph.feature.send.LinkFile nekoLink = new org.nekograph.feature.send.LinkFile(parentAlert, selectedFilesOrder); // NEKO:RA21\n')
x.before(W, '        if (!listAdapter.recentItems.isEmpty()) {\n            hasFiles = true;\n        }\n\n        AndroidUtilities.clearDrawableAnimation(listView);\n        scrolling = true;\n',
         '        if (!allowMusic && !isSoundPicker && nekoLink.fits()) { // NEKO:RA21\n            fs = new ListItem();\n            fs.title = LocaleController.getString(R.string.NekoWebFile);\n            fs.subtitle = LocaleController.getString(R.string.NekoWebFileInfo);\n            fs.icon = R.drawable.msg_link;\n            listAdapter.items.add(fs);\n        }\n')
x.sub(W, '                            delegate.startMusicSelectActivity();\n                        }\n                    } else {\n',
      '                            delegate.startMusicSelectActivity();\n                        }\n                    } else if (item.icon == R.drawable.msg_link) { // NEKO:RA21\n                        nekoLink.tap(view, getSelectedItemsCount(), listAdapter::notifyDataSetChanged);\n                    } else {\n')
x.sub(W, '                    } else {\n                        documentCell.setChecked(false, !scrolling);\n                    }\n                    break;\n',
      '                    } else {\n                        documentCell.setChecked(item.icon == R.drawable.msg_link && nekoLink.isChosen(), !scrolling); // NEKO:RA21\n                    }\n                    break;\n')
x.sub(W, '        return selectedFiles.size() + selectedMessages.size();\n', '        return selectedFiles.size() + selectedMessages.size() + (nekoLink.isChosen() ? 1 : 0); // NEKO:RA21\n')
x.after(W, '    public boolean sendSelectedItems(boolean notify, int scheduleDate, int scheduleRepeatPeriod, long effectId, boolean invertMedia) {\n', '        if (nekoLink.isChosen()) return nekoLink.send(notify, scheduleDate, scheduleRepeatPeriod, effectId, invertMedia); // NEKO:RA21\n')
x.after(W, '    private boolean onItemClick(View view, Object object) {\n', '        if (nekoLink.isChosen()) return false; // NEKO:RA21\n')

# the page where a chat is chosen: the button of the categories
D = UI + 'DialogsActivity.java'
x.before(D, '        fragmentSearchField = new FragmentSearchField(context, resourceProvider) {\n',
         '        if (onlySelect && initialDialogsType != DIALOGS_TYPE_ADD_USERS_TO && searchString == null && folderId == 0 && communityId == 0) org.nekograph.Hook.chooserBar(this, menu); // NEKO:RA20\n')
x.sub(D, 'if (!nekoAllChats && initialDialogsType == DIALOGS_TYPE_DEFAULT && !onlySelect && communityId == 0 && org.nekograph.Hook.inCategory(', 'if (!nekoAllChats && (onlySelect ? org.nekograph.Hook.hasMainBar(actionBar) : initialDialogsType == DIALOGS_TYPE_DEFAULT) && communityId == 0 && org.nekograph.Hook.inCategory(')

# a page with messages of several chats may have more icons than one in its header
x.sub(L, '                } else {\n                    if (avatarContainer != null && avatarContainer.getLayoutParams() != null) {\n                        ((ViewGroup.MarginLayoutParams) avatarContainer.getLayoutParams()).rightMargin = AndroidUtilities.dp(52);\n',
      '                } else {\n                    if (avatarContainer != null && avatarContainer.getLayoutParams() != null) {\n                        ((ViewGroup.MarginLayoutParams) avatarContainer.getLayoutParams()).rightMargin = AndroidUtilities.dp(org.nekograph.Hook.titleMargin(ChatActivity.this, 52)); // NEKO:RA22\n')

# our share button, held: the official quick choice of chats
C = UI + 'Cells/ChatMessageCell.java'
x.before(C, '    private boolean checkQuickShareMotionEvent(MotionEvent event) {\n', '    public void startQuickShare() { // NEKO:RA13\n        inQuickShareMode = true;\n        delegate.didQuickShareStart(this, lastTouchX, lastTouchY);\n    }\n\n')
x.sub(C, '        if (hideSideButtonByQuickShare && !fromQuickShare || drawSideButton == 0) {\n', '        if (hideSideButtonByQuickShare && !fromQuickShare && !nekoSide.isOurs() || drawSideButton == 0 && (!drawSummarizeButton || nekoSide.page() == null)) { // NEKO:RA13\n')
x.sub(C, 'if (nekoSide.draw(canvas, sideStartX, sideStartY)) return; // NEKO:SB4', 'if (nekoSide.draw(canvas, sideStartX, sideStartY, hideSideButtonByQuickShare, fromQuickShare) || drawSideButton == 0) return; // NEKO:SB4')
x.sub(C, '    public float getSideButtonStartY() {\n        return sideStartY;\n', '    public float getSideButtonStartY() {\n        return nekoSide.heldTop(sideStartY); // NEKO:RA13\n')
x.after(UI + 'Components/quickforward/QuickShareSelectorOverlayLayout.java', '        dialogs.addAll(archivedDialogs);\n', '        dialogs.removeIf(id -> !org.nekograph.feature.lock.Locks.canForward(currentAccount, id)); // NEKO:RA14\n')

# selection of shared media and of the search
x.sub(UI + 'Components/SharedMediaLayout.java', 'org.nekograph.Hook.selectionDots(createActionModeItem(context, org.nekograph.Hook.SELECTION_MORE, R.drawable.ic_ab_other, getString(R.string.AccDescrMoreOptions)), true); // NEKO:D6',
      'org.nekograph.Hook.mediaMenus(createActionModeItem(context, org.nekograph.Hook.SELECTION_MORE, R.drawable.ic_ab_other, getString(R.string.AccDescrMoreOptions)), forwardItem, id -> onActionBarItemClick(forwardItem, id)); // NEKO:D6')
x.sub(UI + 'Components/SearchViewPager.java', 'org.nekograph.Hook.selectionDots(actionMode.addItemWithWidth(org.nekograph.Hook.SELECTION_MORE, R.drawable.ic_ab_other, AndroidUtilities.dp(44), getString(R.string.AccDescrMoreOptions)), false); // NEKO:D8',
      'org.nekograph.Hook.selectionMenus(actionMode.addItemWithWidth(org.nekograph.Hook.SELECTION_MORE, R.drawable.ic_ab_other, AndroidUtilities.dp(44), getString(R.string.AccDescrMoreOptions)), forwardItem); // NEKO:D8')

# a list of proxies: opened, and the bar of the page of the proxies
M = P + 'messenger/AndroidUtilities.java'
x.after(M, '            if (org.nekograph.settings.BackupFile.ask(f, fileName, activity, resourcesProvider)) return true; // NEKO:XS14\n', '            if (org.nekograph.feature.proxy.ProxyTools.opens(f, fileName)) return true; // NEKO:RA17\n')
x.before(M, '                    if (org.nekograph.feature.files.AppCheck.opens(f, message, activity, parentFragment)) return; // NEKO:AL1\n', '                    if (org.nekograph.feature.proxy.ProxyTools.opens(f, message.getDocumentName())) return; // NEKO:RA17\n')
x.sub(UI + 'ProxyListActivity.java', 'org.nekograph.feature.proxy.ProxyTools.icons(actionMode); // NEKO:NT23', 'org.nekograph.feature.proxy.ProxyTools.icons(actionMode, shareMenuItem, MENU_SHARE); // NEKO:NT23')
x.finish()
