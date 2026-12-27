"""Hidden chats: pins, folder links and folder pages keep them on the server without showing them, an upgraded group stays hidden, the open section is one list of all of them, and the lists that still showed them do not any more."""
import re
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
M, U = P + 'messenger/', P + 'ui/'
C, D, F = M + 'MessagesController.java', U + 'DialogsActivity.java', U + 'FilterCreateActivity.java'


def full(text): return re.sub(r'(?<![\w.])(Locks|LockLists|LockPins|LockSearch|PhoneBook|Viewers|HiddenAccounts)\.', r'org.nekograph.feature.lock.\1.', text)
def sub(path, old, new, count=1): x.sub(path, old, full(new), count)
def after(path, anchor, new): x.after(path, anchor, full(new))
def before(path, anchor, new): x.before(path, anchor, full(new))


# ---- a group that becomes a supergroup
after(C, '''        TLRPC.Chat oldChat = chats.get(chat.id);
        if (oldChat == chat) {
            return;
        }
''', '''        if (chat.migrated_to != null) org.nekograph.Hook.groupMoved(currentAccount, chat); // NEKO:HC1
''')

# ---- pinned chats
sub(C, '''        if (taskId == 0) {
            ArrayList<TLRPC.Dialog> dialogs = getDialogs(folderId);
''', '''        if (taskId == 0) {
            ArrayList<TLRPC.Dialog> dialogs = LockPins.complete(currentAccount, folderId, getDialogs(folderId)); // NEKO:HC2
''')
sub(C, '''        dialog.pinned = pin;
        if (pin) {
            int maxPinnedNum = 0;
''', '''        dialog.pinned = pin;
        if (pin) {
            int maxPinnedNum = LockPins.first(currentAccount, folderId); // NEKO:HC2
''')
sub(C, '''                    ArrayList<TLRPC.Dialog> dialogs = getDialogs(folderId);

                    int pinnedNum = firstIsFolder ? 1 : 0;
''', '''                    ArrayList<TLRPC.Dialog> dialogs = LockPins.complete(currentAccount, folderId, getDialogs(folderId)); // NEKO:HC2

                    int pinnedNum = firstIsFolder ? 1 : 0;
''')
for one in ('dialog1', 'dialog'):
    old = '''            ArrayList<TLRPC.Dialog> dialogs = getMessagesController().getDialogs(folderId);
            for (int a = 0, N = dialogs.size(); a < N; a++) {
                TLRPC.Dialog ''' + one + ' = dialogs.get(a);\n'
    sub(D, old, old.replace('getMessagesController().getDialogs(folderId);', 'LockPins.complete(currentAccount, folderId, getMessagesController().getDialogs(folderId)); // NEKO:HC3'))
sub(D, 'getMessagesController().pinDialog(selectedDialog, pin, null, -1);', 'getMessagesController().pinDialog(selectedDialog, pin, null, LockPins.task(currentAccount, selectedDialog, folderId)); // NEKO:HC3')
sub(U + 'Components/Premium/LimitReachedBottomSheet.java', '''                int pinnedCount = 0;
                ArrayList<TLRPC.Dialog> dialogs = MessagesController.getInstance(currentAccount).getDialogs(0);
''', '''                int pinnedCount = 0;
                ArrayList<TLRPC.Dialog> dialogs = LockPins.complete(currentAccount, 0, MessagesController.getInstance(currentAccount).getDialogs(0)); // NEKO:HC4
''')

# ---- folders: links never carry them, pages do not show them, saving keeps them
for where in ('', 'getBaseFragment().'):
    old = '                    TLRPC.Chat chat = ' + where + '''getMessagesController().getChat(-did);
                    if (canAddToFolder(chat)'''
    sub(F, old + ') {', old + ' && !Locks.isHidden(currentAccount, did)) { // NEKO:HC5')
before(F, '''        items.add(ItemInner.asAnimatedHeader(''', '''        final ArrayList<Long> newAlwaysShow = LockLists.shown(currentAccount, this.newAlwaysShow, Long::longValue), newNeverShow = LockLists.shown(currentAccount, this.newNeverShow, Long::longValue); // NEKO:HC6
''')
sub(F, 'formatPluralString("FilterInviteChats", invite.peers.size())', 'formatPluralString("FilterInviteChats", LockLists.shown(currentAccount, invite.peers, DialogObject::getPeerDialogId).size() /* NEKO:HC6 */)')
L = U + 'FilterChatlistActivity.java'
after(L, '''                TLRPC.Peer peer = invite.peers.get(i);
                long did = DialogObject.getPeerDialogId(peer);
''', '''                if (Locks.sealed(currentAccount, did)) continue; // NEKO:HC7
''')
sub(L, 'canInvite = FilterCreateActivity.canAddToFolder(chat);', 'canInvite = FilterCreateActivity.canAddToFolder(chat) && !Locks.isHidden(currentAccount, dialog.id); // NEKO:HC7')
KEPT = 'final ArrayList<Long> selectedPeers = LockLists.withUnseen(currentAccount, this.selectedPeers, invite.peers, DialogObject::getPeerDialogId); // NEKO:HC7\n'
after(L, '''        if (invite != null && invite.url != null && peersChanged) {
''', '            ' + KEPT)
before(L, '''        invite.peers.clear();
''', '        ' + KEPT)
S = U + 'UsersSelectActivity.java'
after(S, '''                if (object == null) {
                    continue;
                }
''', '''                if (Locks.sealed(currentAccount, id)) continue; // NEKO:HC8
''')
before(S, '''                    if (!(object instanceof String) && (!getUserConfig().isPremium() && selectedCount >= ''', '''                    final int selectedCount = this.selectedCount + LockLists.withUnseen(currentAccount, new ArrayList<>(), initialIds, Long::longValue).size(); // NEKO:HC8
''')
sub(S, 'delegate.didSelectChats(result, filterFlags);', 'delegate.didSelectChats(LockLists.withUnseen(currentAccount, result, initialIds, Long::longValue), filterFlags); // NEKO:HC8')

# ---- the open section: one list of all hidden chats, those of the archive too
after(C, '''            TLRPC.Dialog d = allDialogs.get(a);
            final boolean isCommunity = d instanceof TLRPC.TL_dialogCommunity;
            if (d instanceof TLRPC.TL_dialog || isCommunity) {
''', '''                if (Locks.sealed(currentAccount, d.id)) continue; // NEKO:HC9
''')
OLD = 'if (!filterCachePreloaded || filter == null || filter.isDefault() || dialogs == null || dialogs.isEmpty()'
sub(C, OLD + ') {', OLD + ' || Locks.isOpen(currentAccount)) { // NEKO:HC9')
sub(C, 'hasArchivedChats = dialogsByFolder.get(1, null) != null;', 'if (!Locks.isOpen(currentAccount)) hasArchivedChats = dialogsByFolder.get(1, null) != null; // NEKO:HC10')
sub(C, '''        dialogsUnreadOnly.clear();
        if (isAllChatsUnreadOnly()) {
''', '''        dialogsUnreadOnly.clear();
        if (LockPins.listHidden(currentAccount, allDialogs, dialogsUnreadOnly)) return; // NEKO:HC10
        if (isAllChatsUnreadOnly()) {
''')
sub(D, 'if (folderId == 0 && isAllChatsUnreadOnlyList()) {', 'if (folderId == 0 && (isAllChatsUnreadOnlyList() || Locks.isOpen(currentAccount))) { // NEKO:HC11')
sub(D, 'communityId == 0 && getMessagesController().isAllChatsUnreadOnly();', 'communityId == 0 && getMessagesController().isAllChatsUnreadOnly() && !Locks.isOpen(currentAccount); // NEKO:HC11')
x.sub(D, 'org.nekograph.Hook.swipesChats()', 'org.nekograph.Hook.swipesChats(currentAccount)')
OTHER = ' || Locks.isOpen(currentAccount) && dialog.folder_id != folderId) { // NEKO:HC11'
OLD = 'DialogObject.isFolderDialogId(dialogId) || isPageUnreadOnly(parentPage)'
sub(D, OLD + ') {', OLD + OTHER)
OLD = '            if (dialog == null || !isDialogPinned(dialog) || DialogObject.isFolderDialogId(dialogId)'
sub(D, OLD + ') {\n                return false;\n', OLD + OTHER + '\n                return false;\n')
NEAR = 'lastVisibleItem >= getDialogsArray(currentAccount, viewPage.dialogsType, folderId, dialogsListFrozen).size() - 10'
before(D, '        if (visibleItemCount > 0 && ' + NEAR, '        if (Locks.isOpen(currentAccount) && folderId == 0 && ' + NEAR + ''') { // NEKO:HC11
            loadArchivedFromCache = !getMessagesController().isDialogsEndReached(1);
            loadArchived = loadArchivedFromCache || !getMessagesController().isServerDialogsEndReached(1);
        }
''')

# ---- stories: the lists of the controller stay complete, everybody else gets them without hidden chats
T = U + 'Stories/StoriesController.java'
for one in ('dialogListStories', 'hiddenListStories'):
    x.sub(T, f'    private ArrayList<TL_stories.PeerStories> {one} = new ArrayList<>();', f'    private org.nekograph.feature.lock.StoryList {one} = new org.nekograph.feature.lock.StoryList(); // NEKO:HC12')
x.sub(T, 'if (user != null && (!isContactOrService(user) || org.nekograph.feature.lock.Locks.sealed(currentAccount, dialogId))) { // NEKO:VG63', 'if (user != null && !isContactOrService(user)) {')
x.sub(T, 'return (dialogListStories != null && dialogListStories.size() > 0) || hasSelfStories();', 'return (dialogListStories != null && dialogListStories.shown(currentAccount).size() > 0) || hasSelfStories(); // NEKO:HC12')
x.sub(T, '        return dialogListStories;\n', '        return dialogListStories.shown(currentAccount); // NEKO:HC12\n')
x.sub(T, '        return hiddenListStories;\n', '        return hiddenListStories.shown(currentAccount); // NEKO:HC12\n')
x.sub(T, 'return hasMoreHidden ? Math.max(1, totalStoriesCountHidden) : hiddenListStories.size();', 'return (hasMoreHidden ? Math.max(1, totalStoriesCountHidden) : hiddenListStories.size()) - hiddenListStories.unseen(currentAccount); // NEKO:HC12')
x.sub(T, 'return hasMore ? Math.max(1, totalStoriesCount) : dialogListStories.size();', 'return (hasMore ? Math.max(1, totalStoriesCount) : dialogListStories.size()) - dialogListStories.unseen(currentAccount); // NEKO:HC12')
x.sub(T, 'return !hiddenListStories.isEmpty();', 'return !hiddenListStories.shown(currentAccount).isEmpty(); // NEKO:HC12')
# those that a hashtag or a place finds; the number of all of them holds until the last ones have come
after(T, '                    for (TL_stories.TL_foundStory s : r.stories) {\n', '                        if (Locks.sealed(currentAccount, DialogObject.getPeerDialogId(s.peer))) continue; // NEKO:HC12\n')
after(T, '                    last_offset = messageObjects.size() >= r.count || r.stories.isEmpty() ? null : r.next_offset;\n', '                    if (last_offset == null) this.count = messageObjects.size(); // NEKO:HC12\n')
x.after(U + 'Stories/StoryViewer.java', '''        } else if (id == NotificationCenter.storiesUpdated) {
''', '''            if (org.nekograph.feature.lock.StoryList.mustClose(currentAccount, storiesViewPager)) { instantClose(); return; } // NEKO:HC13
''')

# ---- outside the app: the browser for cars and watches, the car screen
A = M + 'TelegramMediaSession.java'
sub(A, '        ArrayList<Long> sorted = new ArrayList<>(dialogs);', '        ArrayList<Long> sorted = LockLists.outside(currentAccount, dialogs); // NEKO:HC14')
after(A, '                long dialogId = dialogs.get(a);\n', '                if (Locks.isGuarded(currentAccount, dialogId)) continue; // NEKO:HC14\n')
after(A, '                long did = dialogs.get(a);\n', '                if (Locks.isGuarded(currentAccount, did)) continue; // NEKO:HC14\n')
after(A, '                long did = Long.parseLong(args[0]);\n', '                if (Locks.isGuarded(currentAccount, did)) return; // NEKO:HC14\n')
OLD = """            ArrayList<MessageObject> arrayList = musicObjects.get(did);
            if (arrayList != null"""
sub(A, OLD + ') {', OLD + ' && !Locks.isGuarded(currentAccount, did)) { // NEKO:HC14')
sub(A, '        if (did == 0) return;', '        if (did == 0 || Locks.isGuarded(currentAccount, did)) return; // NEKO:HC14')
after(M + 'car/HomeScreen.java', '            if (UserObject.isReplyUser(dialogId)) continue;\n', '            if (Locks.isHidden(currentAccount, dialogId)) continue; // NEKO:HC15\n')

# ---- pages and sheets that name chats; what they save stays complete
before(U + 'CallLogActivity.java', '\t\tfinal boolean hasActiveCalls = !activeGroupCalls.isEmpty();', """\t\tfinal ArrayList<Long> activeGroupCalls = LockLists.shown(currentAccount, this.activeGroupCalls, id -> -id); // NEKO:HC16
\t\tfinal ArrayList<CallLogRow> calls = new ArrayList<>(this.calls); // NEKO:HC16
\t\tcalls.removeIf(this::nekoSealed); // NEKO:HC16
""")
before(U + 'CallLogActivity.java', '\tprivate void fillItems(', """\t/** A call with a hidden person: it is not shown, and not deleted together with those that are. */
\tprivate boolean nekoSealed(CallLogRow row) { // NEKO:HC16
\t\treturn row.users.stream().anyMatch(user -> Locks.sealed(currentAccount, user.id));
\t}

""")
for page, mark in ('NotificationsSettingsActivity', 'HC17'), ('NotificationsCustomSettingsActivity', 'HC18'):
    for deep in 20, 24:
        OLD = 'long did = Utilities.parseLong(key);\n' + ' ' * deep + 'if (did != 0 && did != selfId'
        sub(U + page + '.java', OLD + ') {', OLD + ' && !Locks.sealed(currentAccount, did)) { // NEKO:' + mark)
before(U + 'CacheControlActivity.java', '                    DialogFileEntities unknownChatsEntity = null;', '                    entities.removeIf(one -> Locks.sealed(currentAccount, one.dialogId)); // NEKO:HC19\n')
sub(U + 'CacheControlActivity.java', 'if (cacheModel != null && addToType != TYPE_OTHER) {', 'if (cacheModel != null && addToType != TYPE_OTHER && !Locks.sealed(currentAccount, fileInfo.dialogId)) { // NEKO:HC19')
sub(U + 'CacheControlActivity.java', 'cacheByChatsController.getKeepMediaExceptions(itemInners.get(position).keepMediaType).size();', 'LockLists.shown(currentAccount, cacheByChatsController.getKeepMediaExceptions(itemInners.get(position).keepMediaType), one -> one.dialogId).size(); // NEKO:HC19')
after(U + 'Components/SearchDownloadsContainer.java', 'private void updateListInternal(boolean animated, ArrayList<MessageObject> currentLoadingFilesTmp, ArrayList<MessageObject> recentLoadingFilesTmp) {\n', """        LockSearch.dropCovered(currentAccount, currentLoadingFilesTmp); // NEKO:HC20
        LockSearch.dropCovered(currentAccount, recentLoadingFilesTmp); // NEKO:HC20
""")
sub(M + 'BirthdayController.java', '            return null;\n        return state;', '            return null;\n        return LockLists.birthdays(currentAccount, state); // NEKO:HC21')
B = U + 'PrivacyUsersActivity.java'
after(B, '    private ArrayList<Long> uidArray;\n', '    private ArrayList<Long> nekoShown; // NEKO:HC22\n')
before(B, """            if (count != 0) {
                if (currentType == TYPE_BLOCKED) {
                    usersHeaderRow""", """            nekoShown = currentType == TYPE_BLOCKED ? LockLists.blocked(currentAccount) : LockLists.shown(currentAccount, uidArray, Long::longValue); // NEKO:HC22
            count = nekoShown.size(); // NEKO:HC22
""")
for one in 'getMessagesController().blockePeers.keyAt(', 'uidArray.get(':
    sub(B, one + 'position - usersStartRow)', 'nekoShown.get(position - usersStartRow) /* NEKO:HC22 */', 3)

# ---- choosing people and chats
K = 'ContactsController.getInstance(currentAccount).'
sub(U + 'ChatUsersActivity.java', 'new ArrayList<>(getContactsController().contacts)', 'new ArrayList<>(LockLists.people(currentAccount) /* NEKO:HC23 */)')
B = U + 'Components/ChatAttachAlertContactsLayout.java'
before(B, '        private Context mContext;\n\n        public ShareAdapter(', '        private final org.nekograph.feature.lock.PhoneBook book = new org.nekograph.feature.lock.PhoneBook(currentAccount); // NEKO:HC24\n')
sub(B, K + 'phoneBookSectionsDict;', 'book.sections(); // NEKO:HC24', 3)
sub(B, K + 'phoneBookSectionsArray;', 'book.letters(); // NEKO:HC24', 4)
before(B, """            super.notifyDataSetChanged();
            updateEmptyView();
        }
    }

    public class ShareSearchAdapter""", '            book.changed(); // NEKO:HC24\n')
sub(B, 'new ArrayList<>(' + K + 'contacts);', 'new ArrayList<>(LockLists.people(currentAccount)); // NEKO:HC24')
after(B, K + 'contactsBook.values());\n', '                contactsCopy.removeIf(contact -> Locks.sealed(currentAccount, PhoneBook.id(contact))); // NEKO:HC24\n')
B = U + 'Stories/recorder/StoryPrivacyBottomSheet.java'
sub(B, '                if (!contains.containsKey(id)) {', '                if (!contains.containsKey(id) && !Locks.sealed(currentAccount, id)) { // NEKO:HC25')
sub(B, '            for (long id : userIds) {\n                boolean found = false;', '            for (long id : userIds) {\n                boolean found = Locks.sealed(currentAccount, id); // NEKO:HC25')
sub(B, 'userCell.setType(item.type, item.typeCount, item.user);', 'userCell.setType(item.type, item.typeCount, item.user != null && Locks.sealed(currentAccount, item.user.id) ? null : item.user); // NEKO:HC25')
sub(U + 'Components/GroupVoipInviteAlert.java', 'contacts.addAll(' + K + 'contacts);', 'contacts.addAll(LockLists.people(currentAccount)); // NEKO:HC26')
sub(U + 'Components/InviteMembersBottomSheet.java', 'ArrayList<TLRPC.TL_contact> arrayList = ContactsController.getInstance(account).contacts;', 'ArrayList<TLRPC.TL_contact> arrayList = LockLists.people(account); // NEKO:HC27')
OLD = '    private boolean filter(TLRPC.User user) {\n        if (user == null'
sub(U + 'MultiContactsSelectorBottomSheet.java', OLD + ')', OLD + ' || Locks.sealed(currentAccount, user.id)) // NEKO:HC28')
B = U + 'Components/Premium/boosts/'
OLD = """BoostRepository.searchChats(currentChat.id, 0, query, 50, peers -> {
                    if (!isSearching()) {
                        return;
                    }
                    this.peers.clear();
                    this.peers.addAll("""
sub(B + 'SelectorBottomSheet.java', OLD + 'peers);', OLD + 'LockLists.shown(currentAccount, new ArrayList<>(peers), DialogObject::getPeerDialogId)); // NEKO:HC29')
after(B + 'UserSelectorBottomSheet.java', '                final TLRPC.TL_contacts_found r = (TLRPC.TL_contacts_found) res;\n', '                Locks.drop(currentAccount, r); // NEKO:HC30\n')
after(U + 'Gifts/GiftRecipientSheet.java', '                final TLRPC.TL_contacts_found found = (TLRPC.TL_contacts_found) res;\n', '                Locks.drop(currentAccount, found); // NEKO:HC31\n')
after(M + 'MediaDataController.java', '        hints = org.nekograph.feature.lock.Locks.hints(currentAccount, hints); // NEKO:VG45\n', ''.join(f'        {one} = LockLists.shown(currentAccount, {one}, bot -> DialogObject.getPeerDialogId(bot.peer)); // NEKO:HC32\n' for one in ('inlineBots', 'guestBots', 'webapps')))

# ---- searching: messages of hidden and locked chats, hidden chats themselves
FOUND = 'final ArrayList<MessageObject> {0} = LockSearch.found(currentAccount, this.{0}, message -> message.getDialogId()); // NEKO:{1}\n'
SEND, OURS = 'ConnectionsManager.getInstance(currentAccount).sendRequest(', 'LockSearch.send(currentAccount, '
B = M + 'HashtagSearchController.java'
sub(B, SEND + 'request, (res, err) -> {\n', OURS + 'request, 0, () -> reqId[0] == search.reqId, (res, err) -> { // NEKO:HC33\n')
after(B, '                    search.lastOffsetRate = messages.next_rate;\n', '                    LockSearch.dropCovered(currentAccount, messageObjects); // NEKO:HC33\n')
sub(B, 'search.lastOffsetId = lastMsg.realId;', 'search.lastOffsetId = lastMsg.realId != 0 ? lastMsg.realId : lastMsg.id; // NEKO:HC33')
FILL = '    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {\n'
after(U + 'Components/HashtagsSearchAdapter.java', FILL, '        ' + FOUND.format('messages', 'HC34'))
B, OLD = U + 'Adapters/DialogsSearchAdapter.java', ') -> {\n            final ArrayList<MessageObject> messageObjects'
sub(B, ' reqId = ' + SEND + 'req, (response, error' + OLD, ' reqId = ' + OURS + 'req, ConnectionsManager.RequestFlagFailOnServerErrors, () -> currentReqId == lastReqId, (response, error' + OLD.replace('{', '{ // NEKO:HC35'))
OLD = '\n    }\n\n    public boolean hasRecentSearch() {'
sub(B, '        }, ConnectionsManager.RequestFlagFailOnServerErrors);' + OLD, '        }); // NEKO:HC35' + OLD)
after(B, '                                TLRPC.Message msg = msgs.messages.get(i);\n', '                                if (Locks.covers(currentAccount, MessageObject.getDialogId(msg))) continue; // NEKO:HC35\n')
ANSWER = '(res, err) -> AndroidUtilities.runOnUIThread(() -> {'
for page, found, answer, mark in ('Channels', 'messages', '(TLRPC.TL_contacts_found) res', 'HC36'), ('Bots', 'searchMessages', 'res', 'HC37'):
    B, OLD = U + 'Components/Dialogs' + page + 'Adapter.java', '\n                if (searchId != search' + page + 'Id'
    sub(B, SEND + 'req, ' + ANSWER + OLD, OURS + 'req, 0, () -> searchId == search' + page + 'Id, ' + ANSWER + ' // NEKO:' + mark + OLD)
    after(B, FILL, '        ' + FOUND.format(found, mark))
    after(B, '                    response = ' + answer + ';\n', '                    Locks.drop(currentAccount, response); // NEKO:' + mark + '\n')
B, ANSWER, OLD = M + 'MediaController.java', '(response, error) -> AndroidUtilities.runOnUIThread(() -> {', '\n                    if (playlistClassGuid != finalPlaylistGuid'
sub(B, SEND + 'request, ' + ANSWER + OLD, OURS + 'request, 0, () -> playlistClassGuid == finalPlaylistGuid, ' + ANSWER + ' // NEKO:HC38' + OLD)
OLD = '\n                        if (playlistMap.containsKey('
sub(B, 'if (messageObject.isVoiceOnce()) continue;' + OLD, 'if (messageObject.isVoiceOnce() || Locks.covers(currentAccount, messageObject.getDialogId())) continue; // NEKO:HC38' + OLD)
OLD = 'playlistGlobalSearchParams.endReached = playlist.size() == playlistGlobalSearchParams.totalCount'
sub(B, OLD + ';', OLD + ' || res.messages.isEmpty(); // NEKO:HC38')
B = U + 'Components/ChatAttachAlertAudioLayout.java'
after(B, FILL.replace('public', 'private'), '        final ArrayList<MediaController.AudioEntry> foundInChats = LockSearch.found(parentAlert.currentAccount, this.foundInChats, entry -> entry.messageObject.getDialogId()); // NEKO:HC39\n')
sub(B, 'if (foundInChats != null && (!foundInChats.isEmpty() || ', 'if (foundInChats != null && (!(searchChatsHasMore ? this.foundInChats : foundInChats).isEmpty() /* NEKO:HC39 */ || ', 2)
B = U + 'Stories/recorder/SelectAudioAlert.java'
after(B, '        for (final MessageObject messageObject : messageObjects) {\n', '            if (showMoreId == 3 && Locks.covers(currentAccount, messageObject.getDialogId())) continue; // NEKO:HC40\n')
sub(B, 'if (filtered.isEmpty() && !loading) {', 'if (filtered.isEmpty() && !loading && !(showMoreId == 3 && showMore)) { // NEKO:HC40')
B, ANSWER, OLD = U + 'Components/ChatAttachAlertDocumentLayout.java', '(response, error) -> {', '\n                    ArrayList<MessageObject> messageObjects'
sub(B, 'accountInstance.getConnectionsManager().sendRequest(request, ' + ANSWER + OLD, 'LockSearch.send(accountInstance.getCurrentAccount(), request, 0, () -> requestId == requestIndex, ' + ANSWER + ' // NEKO:HC41' + OLD)
before(B, '                            MessageObject messageObject = new MessageObject(accountInstance.getCurrentAccount(), res.messages.get(i), false, true);', '                            if (Locks.covers(accountInstance.getCurrentAccount(), MessageObject.getDialogId(res.messages.get(i)))) continue; // NEKO:HC41\n')
END = 'endReached = messages.size() >= totalCount'
sub(B, END + ';', END + ' || res.messages.isEmpty(); // NEKO:HC41')
B = U + 'FilteredSearchView.java'
sub(B, 'ConnectionsManager.getInstance(currentAccount).sendRequestTyped(request, ' + ANSWER, OURS + 'request, 0, () -> requestId == requestIndex, ' + ANSWER + ' // NEKO:HC42')
sub(B, END + ';', END + ' || res.messages.isEmpty(); // NEKO:HC42')

# ---- chats that are named elsewhere: common groups, communities, folder sheets, News, settings, boosts, the live location
B = U + 'Components/SharedMediaLayout.java'
OLD = """                    endReached = res.chats.isEmpty() || res.chats.size() != count;
                    chats.addAll("""
sub(B, OLD + 'res.chats);', OLD + 'LockLists.shown(profileActivity.getCurrentAccount(), res.chats, chat -> -chat.id)); // NEKO:HC43')
after(C, '                    MessagesController.getInstance(currentAccount).putChats(rez.chats, false);\n', '                    rez.chats = LockLists.shown(currentAccount, rez.chats, chat -> -chat.id); // NEKO:HC44\n')
OLD = '                final TLRPC.User user = getUser(dialogId);\n                if (chat == null && user == null'
sub(C, OLD + ') {', OLD + ' || Locks.sealed(currentAccount, dialogId)) { // NEKO:HC44')
before(U + 'Components/FolderBottomSheet.java', """        if (peers != null) {
            for (int i = 0; i < peers.size(); ++i) {
                TLRPC.Peer peer = peers.get(i);
                if (peer == null) {""", """        peers = LockLists.shown(currentAccount, peers, DialogObject::getPeerDialogId); // NEKO:HC45
        alreadyPeers = LockLists.shown(currentAccount, alreadyPeers, DialogObject::getPeerDialogId); // NEKO:HC45
        selectedPeers.removeIf(id -> Locks.sealed(currentAccount, id)); // NEKO:HC45
""")
after(U + 'NewsActivity.java', '                    if (hiddenChannels != null && hiddenChannels.contains(-message.getDialogId())) continue;\n', '                    if (Locks.covers(currentAccount, message.getDialogId())) continue; // NEKO:HC46\n')
sub(U + 'NewsHiddenChannelsActivity.java', 'for (Long chatId : hidden) items.add(ChannelRow.of(chatId, this::showRowMenu));', 'for (Long chatId : LockLists.shown(currentAccount, hidden, id -> -id)) items.add(ChannelRow.of(chatId, this::showRowMenu)); // NEKO:HC47')
sub(U + 'CacheChatsExceptionsFragment.java', 'for (CacheByChatsController.KeepMediaException exception : exceptionsDialogs) {', 'for (CacheByChatsController.KeepMediaException exception : LockLists.shown(currentAccount, exceptionsDialogs, one -> one.dialogId)) { // NEKO:HC48')
B, SHOWN = U + 'KeepMediaPopupView.java', 'final ArrayList<CacheByChatsController.KeepMediaException> exceptions = LockLists.shown(parentFragment.getCurrentAccount(), this.exceptions, one -> one.dialogId); // NEKO:HC49\n'
after(B, '        exceptions = cacheByChatsController.getKeepMediaExceptions(type);\n', '        ' + SHOWN)
before(B, '            exceptionsView.avatarsImageView.setTranslationX(', '            ' + SHOWN)
before(U + 'SaveToGallerySettingsActivity.java', '                items.add(new Item(VIEW_TYPE_CHAT, exceptionsDialogs.valueAt(i)));', '                if (Locks.sealed(currentAccount, exceptionsDialogs.keyAt(i))) continue; // NEKO:HC50\n')
sub(U + 'ChooseChannelFragment.java', 'if (chat == null || ChatObject.isMegagroup(chat)) continue;', 'if (chat == null || ChatObject.isMegagroup(chat) || Locks.sealed(currentAccount, -chat.id)) continue; // NEKO:HC51')
sub(U + 'ChatLinkActivity.java', '                chats = res.chats;', '                chats = LockLists.shown(currentAccount, res.chats, chat -> -chat.id); // NEKO:HC52')
after(U + 'community/CommunityEditActivity.java', '                final long peerId = DialogObject.getPeerDialogId(communityPeer.peer);\n', '                if (Locks.sealed(currentAccount, peerId)) continue; // NEKO:HC53\n')
sub(U + 'community/CommunitySheet.java', 'for (TLRPC.Chat chat : chatsToAddToCommunity) {', 'for (TLRPC.Chat chat : LockLists.shown(currentAccount, chatsToAddToCommunity, chat -> -chat.id)) { // NEKO:HC54')
after(U + 'community/CommunityCreateActivity.java', '    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {\n', '        final ArrayList<TLRPC.Chat> joinedCommunities = LockLists.shown(currentAccount, this.joinedCommunities, chat -> -chat.id); // NEKO:HC55\n')
OLD = 'if (myBoost.peer != null && DialogObject.getPeerDialogId(myBoost.peer) != -currentChat.id'
sub(U + 'Components/Premium/boosts/ReassignBoostBottomSheet.java', OLD + ') {', OLD + ' && !Locks.sealed(currentAccount, DialogObject.getPeerDialogId(myBoost.peer))) { // NEKO:HC56')
OLD = 'if (infos.size() == 1'
sub(M + 'LocationSharingService.java', OLD + ') {', OLD + ' && !Locks.isGuarded(infos.get(0).account, infos.get(0).did) && !HiddenAccounts.isHidden(infos.get(0).account)) { // NEKO:HC57')
sub(M + 'LocationSharingService.java', '        String param;\n        ArrayList<LocationController.SharingLocationInfo> infos = getInfos();', '        String param;\n        ArrayList<LocationController.SharingLocationInfo> infos = LockLists.told(getInfos()); // NEKO:HC57')
B = U + 'Components/FragmentContextView.java'
sub(B, OLD + ') {', OLD + ' && !Locks.sealed(infos.get(0).account, infos.get(0).did)) { // NEKO:HC58')
OLD = """arrayList = LocationController.getInstance(a).sharingLocationsUI;
                        if (!arrayList.isEmpty()"""
sub(B, OLD + ') {', OLD.replace('LocationController.getInstance(a).sharingLocationsUI', 'LockLists.sharing(a)') + ' && !Locks.sealed(a, arrayList.get(0).did)) { // NEKO:HC58')
sub(B, 'infos.addAll(LocationController.getInstance(a).sharingLocationsUI);', 'infos.addAll(LockLists.sharing(a)); // NEKO:HC58')
B = U + 'Components/SharingLocationsAlert.java'
sub(B, 'infos = LocationController.getInstance(a).sharingLocationsUI;', 'infos = LockLists.shown(a, LockLists.sharing(a), info -> info.did); // NEKO:HC59')
sub(B, '            return LocationController.getLocationsCount() + 1;', '            int count = 1; while (getLocation(count - 1) != null) count++; return count; // NEKO:HC59')

# ---- what reads, counts or names them all the same: "Mark all as read", the player, the row of a community, the numbers of unread chats, the menu of the back button, apps of bots in the menus, the address book of the phone
B = M + 'MessagesStorage.java'
after(B, '    public void readAllDialogs(int folderId) {\n', '        final boolean hidden = Locks.isOpen(currentAccount); // NEKO:HC60\n')
OLD = '\n                    cursor = database.queryFinalized(String.format(Locale.US, "SELECT did, last_mid, unread_count, date FROM dialogs'
sub(B, 'if (folderId >= 0) {' + OLD, 'if (folderId >= 0 && !hidden) { // NEKO:HC60' + OLD)
OLD = '''
                        continue;
                    }
                    ReadDialog dialog'''
sub(B, 'if (DialogObject.isFolderDialogId(did)) {' + OLD, 'if (DialogObject.isFolderDialogId(did) || Locks.isHidden(currentAccount, did) != hidden) { // NEKO:HC60' + OLD)
sub(M + 'MusicPlayerService.java', '            if (messageObject.isFromUser()) {', '            if (Viewers.staysInside(messageObject)) { // NEKO:HC61 only the time\n            } else if (messageObject.isFromUser()) {')
OLD = '\n                if (owner.peer_id instanceof TLRPC.TL_peerUser) {\n                    intent.setData('
sub(M + 'MusicPlayerService.java', '            if (fromId != 0) {' + OLD, '            if (fromId != 0 && !HiddenAccounts.isHidden(messageObject.currentAccount)) { // NEKO:HC61' + OLD)
B = U + 'Components/FragmentContextView.java'
sub(B, '                .add(NotificationCenter.groupCallVisibilityChanged);\n', '''                .add(NotificationCenter.groupCallVisibilityChanged)
                .add(NotificationCenter.didSetPasscode); // NEKO:HC62
            lastMessageObject = null; // NEKO:HC62
''')
after(B, '    public void didReceivedNotification(int id, int account, Object... args) {\n', '''        if (id == NotificationCenter.didSetPasscode && currentStyle == STYLE_AUDIO_PLAYER && !isMusic) { // NEKO:HC62
            lastMessageObject = null;
            checkPlayer(false);
        }
''')
sub(B, 'String.format("%s %s", messageObject.getMusicAuthor(), messageObject.getMusicTitle()));', 'String.format("%s %s", LockLists.speaker(messageObject), messageObject.getMusicTitle())); // NEKO:HC62')
sub(B, 'stringBuilder.setSpan(span, 0, messageObject.getMusicAuthor().length(), Spanned.SPAN_INCLUSIVE_INCLUSIVE);', 'stringBuilder.setSpan(span, 0, LockLists.speaker(messageObject).length(), Spanned.SPAN_INCLUSIVE_INCLUSIVE); // NEKO:HC62')
OLD = '\n                        long dialogId = 0;\n                        if (chatActivity != null) {\n                            dialogId = chatActivity.getDialogId();'
sub(B, '                    } else {' + OLD, '                    } else if (!HiddenAccounts.isUnseen(messageObject.currentAccount)) { // NEKO:HC62' + OLD)
after(C, '                dialogsCommunityFoundCommunities.put(communityId, d);\n', '                d.unread_count = 0; d.unread_mark = false; // NEKO:HC63 counted below, unless all its chats are hidden\n')
for old in ('if (ChatObject.isChatCollapsedInCommunity(currentAccount, chat)', 'if (ChatObject.isUserCollapsedInCommunity(currentAccount, user)'):
    OLD = '\n                    final long communityId'
    sub(C, old + ') {' + OLD, old + ' && !Locks.isHidden(currentAccount, d.id)) { // NEKO:HC63' + OLD)
sub(C, 'if (addDialogToItsCommunity(d)) {', 'if (!Locks.sealed(currentAccount, d.id) && addDialogToItsCommunity(d)) { // NEKO:HC63')
sub(C, 'if (ChatObject.isCollapsedInCommunity(currentAccount, d.id)) {', 'if (ChatObject.isCollapsedInCommunity(currentAccount, d.id) && !Locks.isOpen(currentAccount)) { // NEKO:HC63')
B, SKIP = M + 'MessagesStorage.java', '                if (Locks.isHidden(currentAccount, did)) continue; // NEKO:HC64\n'
after(B, '''                int folderId = cursor.intValue(1);
                long did = cursor.longValue(0);
''', SKIP)
before(B, '''                if (read) {
                    if (b == 0) {
                        dialogsWithUnread.remove(did);
''', SKIP)
B = U + 'Components/BackButtonMenu.java'
OLD = '        return dialogs;\n    }\n\n    public static void addToPulledDialogs('
sub(B, OLD, OLD.replace('return dialogs;', 'return LockLists.shown(thisFragment.getCurrentAccount(), dialogs, one -> one.dialogId); // NEKO:HC65'))
sub(U + 'Components/ChatAttachAlert.java', 'if (bot.show_in_attach_menu && MediaDataController', 'if (bot.show_in_attach_menu && (!Locks.sealed(currentAccount, bot.bot_id) || bot.bot_id == chatActivity.getDialogId()) /* NEKO:HC66 */ && MediaDataController')
sub(U + 'DialogsActivity.java', 'if (attachMenuBot.show_in_side_menu) {', 'if (attachMenuBot.show_in_side_menu && !Locks.sealed(currentAccount, attachMenuBot.bot_id)) { // NEKO:HC67')
B = M + 'ContactsController.java'
sub(B, 'if (forceUpdate || ownContacts.indexOfKey(userId) >= 0) {', 'if (forceUpdate || ownContacts.indexOfKey(userId) >= 0 || LockLists.isUnwritten(currentAccount, userId)) { // NEKO:HC68')
OLD = '    private void performWriteContactsToPhoneBook() {\n        final ArrayList<TLRPC.TL_contact> contactsArray = new ArrayList<>(contacts);'
sub(B, OLD, '    public void performWriteContactsToPhoneBook() { // NEKO:HC68\n        final ArrayList<TLRPC.TL_contact> contactsArray = LockLists.written(currentAccount); // NEKO:HC68')
sub(B, 'if (systemAccount == null || user == null) {', 'if (systemAccount == null || user == null || LockLists.isUnwritten(currentAccount, user.id)) { // NEKO:HC68')

x.finish()
