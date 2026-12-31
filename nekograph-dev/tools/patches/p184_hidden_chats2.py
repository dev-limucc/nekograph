"""Hidden chats, second round: a search and a selection end with the section, "all" on a page means those that it shows, a chat that has the name of a hidden one is hidden with it, and the places that still named one do not any more:
choices as whom the user writes, payments, viewers of stories, saved messages, bots, gifts, calls. What stays over the pages closes when the app is left or becomes a small window, and what opens beside them asks for the code first."""
import re
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
M, U = P + 'messenger/', P + 'ui/'
C, D, G, K = M + 'MessagesController.java', U + 'DialogsActivity.java', U + 'GroupCreateActivity.java', U + 'CallLogActivity.java'
E, S, W = U + 'Stories/recorder/StoryPrivacyBottomSheet.java', U + 'Cells/SessionCell.java', U + 'SessionsActivity.java'


def full(text): return re.sub(r'(?<![\w.])(Gate|Locks|LockLists|LockPins|Caller|Viewers)\.', r'org.nekograph.feature.lock.\1.', text)
def sub(path, old, new, count=1): x.sub(path, old, full(new), count)
def after(path, anchor, new): x.after(path, anchor, full(new))
def before(path, anchor, new): x.before(path, anchor, full(new))


# ---- a search and a selection end with the open section
before(D, '        } else if (id == NotificationCenter.closeSearchByActiveAction) {\n', '''        } else if (id == NotificationCenter.closeSearchByActiveAction && args.length > 0) { // NEKO:HE6
            nekoLeave((int) args[0]);
''')
before(D, '    private void hideActionMode(boolean animateCheck) {\n', '''    /** Chats of this account are hidden now: a selection and a search would go on naming them. While nobody looks nothing fades. */
    private void nekoLeave(int account) { // NEKO:HE6
        if (fragmentView == null || account != currentAccount) return;
        if (actionBar.isActionModeShowed()) {
            if (searchViewPager != null) searchViewPager.hideActionMode();
            hideActionMode(false);
        }
        actionBar.closeSearchField();
        if (searchAnimator != null && org.telegram.ui.Components.ForegroundDetector.getInstance().isBackground()) searchAnimator.end();
    }

''')
sub(U + 'ContactsActivity.java', '''        if (id == NotificationCenter.contactsDidLoad) {
            if (listViewAdapter != null) {
''', '''        if (id == NotificationCenter.contactsDidLoad) {
            if (LockLists.holdsUnseen(currentAccount, selectedContacts)) hideActionMode(); // NEKO:HE6
            if (listViewAdapter != null) {
''')
after(U + 'NewsActivity.java', '''            update(feeds[0]);
            update(feeds[1]);
''', '            update(feeds[SEARCH]); // NEKO:HE13\n')

# ---- "all" are those that the page shows
sub(G, '''            if (obj == null) continue;
            GroupCreateSpan span = new GroupCreateSpan(getContext(), obj);
''', '''            if (obj == null || Locks.sealed(currentAccount, id)) continue; // NEKO:HE1
            GroupCreateSpan span = new GroupCreateSpan(getContext(), obj);
''')
before(G, '        boolean hasChanges = initialPremium == (selectedPremium == null)', '        for (long id : initialIds) if (Locks.sealed(currentAccount, id)) current.add(id); // NEKO:HE1\n')
sub(G, 'delegate.didSelectUsers(selectedPremium != null, selectedMiniApps != null, result);', 'delegate.didSelectUsers(selectedPremium != null, selectedMiniApps != null, LockLists.withUnseen(currentAccount, result, new ArrayList<>(initialIds), Long::longValue)); // NEKO:HE1')
before(E, '        private void updateSectionCell(boolean animated) {\n', '''        /** Hidden people who were chosen and are not shown. They stay when all are taken out, but for those that a group brought which is shown. */
        private HashSet<Long> nekoUnseen() { // NEKO:HE3
            final HashSet<Long> people = new HashSet<>(selectedUsers);
            selectedUsersByGroup.forEach((chat, users) -> {
                if (Locks.sealed(currentAccount, -chat)) people.addAll(users);
            });
            people.removeIf(id -> !Locks.sealed(currentAccount, id));
            return people;
        }

''')
sub(E, '''            if (mergeUsers(selectedUsers, selectedUsersByGroup).size() > 0) {
                sectionCell.setRightText(getString(R.string.UsersDeselectAll), true, v -> {
''', '''            if (mergeUsers(selectedUsers, selectedUsersByGroup).size() > nekoUnseen().size()) { // NEKO:HE3
                sectionCell.setRightText(getString(R.string.UsersDeselectAll), true, v -> {
                    final HashSet<Long> nekoUnseen = nekoUnseen(); // NEKO:HE3
''')
after(E, '''                    selectedUsers.clear();
                    selectedUsersByGroup.clear();
''', '''                    selectedUsers.addAll(nekoUnseen); // NEKO:HE3
                    nekoUnseen.forEach(changelog::remove); // NEKO:HE3
''')
sub(U + 'CacheChatsExceptionsFragment.java', '                            exceptionsDialogs.clear();\n', '                            exceptionsDialogs.removeIf(one -> !Locks.sealed(currentAccount, one.dialogId)); // NEKO:HE4\n')
sub(U + 'SaveToGallerySettingsActivity.java', '                            exceptionsDialogs.clear();\n', '''                            for (int i = exceptionsDialogs.size() - 1; i >= 0; i--) { // NEKO:HE4
                                if (!Locks.sealed(currentAccount, exceptionsDialogs.keyAt(i))) exceptionsDialogs.removeAt(i);
                            }
''')

# ---- calls
sub(K, 'otherItem.setVisibility(calls.isEmpty() ? View.GONE : View.VISIBLE);', 'otherItem.setVisibility(calls.stream().allMatch(this::nekoSealed) ? View.GONE : View.VISIBLE); // NEKO:HE5', 2)
before(K, '\t\tfinal boolean hasActiveCalls = !activeGroupCalls.isEmpty();', '\t\tif (firstLoaded && !this.calls.isEmpty()) otherItem.setVisibility(calls.isEmpty() ? View.GONE : View.VISIBLE); // NEKO:HE5\n')
sub(K, '''\t\t\tactiveGroupCalls = getMessagesController().getActiveGroupCalls();
\t\t\tif (listView != null) {
''', '''\t\t\tactiveGroupCalls = getMessagesController().getActiveGroupCalls();
\t\t\tif (listView != null) {
\t\t\t\tif (calls.stream().anyMatch(row -> isSelected(row.calls) && nekoSealed(row))) hideActionMode(false); // NEKO:HE5
''')
sub(K, '''\t\t\t\tdeleteAllMessages(checks[0]);
\t\t\t\tcalls.clear();
\t\t\t\tloading = false;
\t\t\t\tendReached = true;
''', '''\t\t\t\tif (!LockLists.deleteCalls(currentAccount, checks[0])) deleteAllMessages(checks[0]); // NEKO:HE5
\t\t\t\tcalls.removeIf(row -> !nekoSealed(row)); // NEKO:HE5
\t\t\t\tloading = false;
\t\t\t\tendReached = LockLists.isComplete(currentAccount); // NEKO:HE5
''')
after(K, '''\t\t\t\tif (currentRow != null && !currentRow.calls.isEmpty() && !calls.contains(currentRow)) {
\t\t\t\t\tcalls.add(currentRow);
\t\t\t\t}
''', '''\t\t\t\tif (!endReached && !calls.isEmpty() && calls.stream().allMatch(this::nekoSealed)) { // NEKO:HE5
\t\t\t\t\tfinal int nekoLast = msgs.messages.get(msgs.messages.size() - 1).id; // an empty page is not scrolled, so nothing else would ask for more
\t\t\t\t\tAndroidUtilities.runOnUIThread(() -> {
\t\t\t\t\t\tif (!isFinished) getCalls(nekoLast, 100);
\t\t\t\t\t});
\t\t\t\t}
''')

# ---- a secret chat has the name of its person, the direct messages of a channel have that of the channel
after(C, '        if (chat.migrated_to != null) org.nekograph.Hook.groupMoved(currentAccount, chat); // NEKO:HC1\n', '        if (chat.monoforum) Locks.follow(currentAccount, -chat.id, -chat.linked_monoforum_id); // NEKO:HE7\n')
before(C, '''        if (fromCache) {
            encryptedChats.putIfAbsent(''', '        Locks.follow(currentAccount, DialogObject.makeEncryptedDialogId(encryptedChat.id), encryptedChat.user_id); // NEKO:HE7\n')

# ---- the editor of a widget does not show them, and they stay in it
sub(M + 'MessagesStorage.java', '''    public void putWidgetDialogs(int widgetId, ArrayList<TopicKey> dids) {
        storageQueue.postRunnable(() -> {
            try {
''', '''    public void putWidgetDialogs(int widgetId, ArrayList<TopicKey> chosen) { // NEKO:HE8
        storageQueue.postRunnable(() -> {
            try {
                final ArrayList<TopicKey> dids = LockLists.ofWidget(currentAccount, widgetId, chosen); // NEKO:HE8
''')

# ---- places that named them
sub(U + 'ChatPullingDownDrawable.java', '!chat.megagroup && !messagesController.isPromoDialog(dialog.id, false)) {', '!chat.megagroup && !messagesController.isPromoDialog(dialog.id, false) && !Locks.sealed(UserConfig.selectedAccount, dialog.id)) { // NEKO:HE2')
sub(D, '!messagesController.dialogs_dict.containsKey(user.id) && meetRequestPeerRequirements(user)) {', '!messagesController.dialogs_dict.containsKey(user.id) && meetRequestPeerRequirements(user) && !Locks.sealed(currentAccount, user.id)) { // NEKO:HE9')
sub(D, '!messagesController.dialogs_dict.containsKey(-chat.id) && meetRequestPeerRequirements(bot, chat)) {', '!messagesController.dialogs_dict.containsKey(-chat.id) && meetRequestPeerRequirements(bot, chat) && !Locks.sealed(currentAccount, -chat.id)) { // NEKO:HE9')
for page in 'bots/BotBiometrySettings', 'PrivacySettingsActivity':
    sub(U + page + '.java', 'biometryBots.addAll(bots);', 'biometryBots.addAll(LockLists.shown(currentAccount, bots, bot -> bot.user.id)); // NEKO:HE11')
sub(S, 'TLGen_User user = MessagesController.getInstance(currentAccount).getUser(session.bot_id);', 'TLGen_User user = Locks.sealed(currentAccount, session.bot_id) ? null : MessagesController.getInstance(currentAccount).getUser(session.bot_id); // NEKO:HE11')
sub(S, '''            } else {
                name = "";
            }
''', '''            } else {
                name = "";
                avatarDrawable.setInfo(session.hash, session.domain, null); // NEKO:HE11
                imageView.setImageDrawable(avatarDrawable); // NEKO:HE11
            }
''')
sub(W, 'TLGen_User user = MessagesController.getInstance(currentAccount).getUser(authorization.bot_id);', 'TLGen_User user = Locks.sealed(currentAccount, authorization.bot_id) ? null : MessagesController.getInstance(currentAccount).getUser(authorization.bot_id); // NEKO:HE11')
sub(U + 'ChatEditActivity.java', '                    TLGen_Chat chat = getMessagesController().getChat(info.linked_chat_id);\n', '                    TLGen_Chat chat = Locks.sealed(currentAccount, -info.linked_chat_id) ? null : getMessagesController().getChat(info.linked_chat_id); // NEKO:HE12\n')

# ---- the row of a locked chat says to TalkBack what it shows
R = U + 'Cells/DialogCell.java'
before(R, '''        if (message == null || currentDialogFolderId != 0) {
            event.setContentDescription(sb);
''', '''        final String nekoLocked = isDialogCell && !isTopic ? Locks.preview(currentAccount, currentDialogId) : null; // NEKO:HE10
        if (!TextUtils.isEmpty(nekoLocked)) sb.append(nekoLocked).append(". "); // NEKO:HE10
''')
sub(R, '        if (chat != null && !message.isOut() && message.isFromUser() && message.messageOwner.action == null) {\n', '        if (nekoLocked == null /* NEKO:HE10 */ && chat != null && !message.isOut() && message.isFromUser() && message.messageOwner.action == null) {\n')
sub(R, '''        if (encryptedChat == null) {
            StringBuilder messageString = new StringBuilder();
''', '''        if (encryptedChat == null && nekoLocked == null /* NEKO:HE10 */) {
            StringBuilder messageString = new StringBuilder();
''')

# ---- as whom the user writes, speaks and posts: no hidden channel is offered, and the one that he does it as already has no name
MESSAGES = 'MessagesController.getInstance(currentAccount)'
V, J, B = U + 'Components/ChatActivityEnterView.java', U + 'Components/JoinCallAlert.java', U + 'Stars/StarsReactionsSheet.java'
sub(V, 'isChannel, defPeer, delegate.getSendAsPeers(), (recyclerView, senderView, peer) -> {', 'isChannel, defPeer, LockLists.senders(currentAccount, delegate.getSendAsPeers(), defPeer) /* NEKO:HE14 */, (recyclerView, senderView, peer) -> {')
sub(V, 'TLGen_Chat chat = controller.getChat(peer.channel_id);', 'TLGen_Chat chat = LockLists.sender(currentAccount, controller.getChat(peer.channel_id)); // NEKO:HE14')
sub(V, '|| delegate.getSendAsPeers().peers.size() > 1)\n', '|| LockLists.senders(currentAccount, delegate.getSendAsPeers(), defPeer).peers.size() > 1) // NEKO:HE14\n')
sub(V, f'TLGen_Chat ch = {MESSAGES}.getChat(defPeer.channel_id);', f'TLGen_Chat ch = LockLists.sender(currentAccount, {MESSAGES}.getChat(defPeer.channel_id)); // NEKO:HE14')
sub(U + 'Components/SenderSelectPopup.java', '                    TLGen_Chat chat = messagesController.getChat(-peerId);\n', '                    TLGen_Chat chat = LockLists.sender(currentAccount, messagesController.getChat(-peerId)); // NEKO:HE14\n')
before(U + 'Components/SenderSelectPopup.java', '''                        senderView.avatar.setAvatar(chat);
''', '                        if (LockLists.isUnseen(currentAccount, peerId)) senderView.subtitle.setText(""); // NEKO:HE14\n')
sub(J, 'TLGen_phone_JoinAsPeers res = (TLGen_phone_JoinAsPeers) response;', 'TLGen_phone_JoinAsPeers res = (TLGen_phone_JoinAsPeers) response; res.peers = LockLists.speakers(accountInstance.getCurrentAccount(), did, res.peers); // NEKO:HE14', 2)
sub(J, f'TLGen_Chat peerChat = {MESSAGES}.getChat(-did);', f'TLGen_Chat peerChat = LockLists.sender(currentAccount, {MESSAGES}.getChat(-did)); // NEKO:HE14')
for sheet in J, U + 'Components/CreateGroupCallBottomSheet.java':
    sub(sheet, f'object = {MESSAGES}.getChat(-did);', f'object = LockLists.sender(currentAccount, {MESSAGES}.getChat(-did)); // NEKO:HE14')
    sub(sheet, 'status = null;', 'status = LockLists.isUnseen(currentAccount, did) ? "" : null; // NEKO:HE14')
sub(U + 'GroupCallActivity.java', '''getChat(-peerId);
            }
            accountSelectCell.setObject(object);
''', '''getChat(-peerId);
            }
            accountSelectCell.setObject(LockLists.sender(accountInstance.getCurrentAccount(), object)); // NEKO:HE14
''')
STORIES = f'{MESSAGES}.getStoriesController().sendAs'
for peers, chosen in ('List<TLGen_InputPeer> sendAs = ', 'selectedPeer'), ('this.peers = ', 'selected'), ('                peers = ', 'selectedPeer'):
    sub(E, f'{peers}{STORIES};', f'{peers}LockLists.senders(currentAccount, {STORIES}, DialogObject::getPeerDialogId, DialogObject.getPeerDialogId({chosen})); // NEKO:HE14')
sub(E, 'items.add(ItemInner.asChat(chat, false).asSendAs());', 'items.add(ItemInner.asChat(LockLists.sender(currentAccount, chat), false).asSendAs()); // NEKO:HE14', 2)
for peer in 'chat_id', 'channel_id':
    sub(E, f'cell.setChat({MESSAGES}.getChat(peer.{peer}), 0);', f'cell.setChat(LockLists.sender(currentAccount, {MESSAGES}.getChat(peer.{peer})), 0); // NEKO:HE14')
OWN = 'BotStarsController.getInstance(currentAccount).getAdminedChannels()'
for chats in 'chats', 'objects':
    sub(B, f'final ArrayList<TLObject> {chats} = {OWN};', f'final ArrayList<TLObject> {chats} = LockLists.senders(currentAccount, {OWN}, DialogObject::getDialogId, peer); // NEKO:HE14')
sub(B, 'i.addChat(obj, did == peer', 'i.addChat(LockLists.sender(currentAccount, obj) /* NEKO:HE14 */, did == peer')
sub(B, f'TLGen_Chat _chat = {MESSAGES}.getChat(-peer);', f'TLGen_Chat _chat = LockLists.sender(currentAccount, {MESSAGES}.getChat(-peer)); // NEKO:HE14')
sub(B, f'TLGen_Chat chat = {MESSAGES}.getChat(-did);', f'TLGen_Chat chat = LockLists.sender(currentAccount, {MESSAGES}.getChat(-did)); // NEKO:HE14', 2)
sub(U + 'Stories/LiveCommentsView.java', f'final TLGen_Chat chat = {MESSAGES}.getChat(-message.dialogId);', f'final TLGen_Chat chat = LockLists.sender(currentAccount, {MESSAGES}.getChat(-message.dialogId)); // NEKO:HE14')
sub(U + 'Stories/LiveCommentsView.java', 'name.append(DialogObject.getName(currentAccount, message.dialogId));', 'name.append(LockLists.isUnseen(currentAccount, message.dialogId) ? Locks.shownName(currentAccount, message.dialogId, null) : DialogObject.getName(currentAccount, message.dialogId)); // NEKO:HE14')
sub(U + 'Cells/ChatMessageCell.java', f'TLGen_Chat chat = {MESSAGES}.getChat(messageObject.sendAsPeer.channel_id);', f'TLGen_Chat chat = LockLists.sender(currentAccount, {MESSAGES}.getChat(messageObject.sendAsPeer.channel_id)); // NEKO:HE14')

# ---- lists of all channels, and of groups to leave
sub(U + 'Stars/BotStarsController.java', '''            list.addAll(adminedChannels);
        }
        return list;
    }

    public ArrayList<TLObject> getAdminedChannels() {
''', '''            list.addAll(adminedChannels);
        }
        return LockLists.senders(currentAccount, list, DialogObject::getDialogId, 0); // NEKO:HE14
    }

    public ArrayList<TLObject> getAdminedChannels() {
''')
sub(U + 'Components/Premium/LimitReachedBottomSheet.java', 'chats.addAll(res.chats);', 'chats.addAll(LockLists.shown(currentAccount, res.chats, one -> -one.id)); // NEKO:HE14')
for page in 'ChatEditTypeActivity', 'ChannelCreateActivity':
    sub(U + page + '.java', 'TLGen_messages_Chats_chats res = (TLGen_messages_Chats_chats) response;', 'TLGen_messages_Chats_chats res = (TLGen_messages_Chats_chats) response; res.chats = LockLists.shown(currentAccount, res.chats, one -> -one.id); // NEKO:HE14')
for page in 'Components/Premium/LimitReachedBottomSheet', 'TooManyCommunitiesActivity':
    after(U + page + '.java', '                final TLGen_messages_InactiveChats chats = (TLGen_messages_InactiveChats) response;\n', '                LockLists.dropInactive(currentAccount, chats); // NEKO:HE14\n')

# ---- the channel that a person shows in his profile
I = U + 'UserInfoActivity.java'
sub(I, '''        channelRow = items.size();
        if (channel == null) {
''', '''        channelRow = items.size();
        if (channel == null || Locks.sealed(currentAccount, -channel.id)) { // NEKO:HE14
''')
sub(I, '''            presentFragment(new ChooseChannelFragment(
                channels,
                (channel == null ? 0 : channel.id), chat -> {
''', '''            presentFragment(new ChooseChannelFragment(
                channels,
                (channel == null || Locks.sealed(currentAccount, -channel.id) ? 0 : channel.id), chat -> { // NEKO:HE14
''')
sub(U + 'ProfileActivity.java', 'if (channel != null && (ChatObject.isPublic(channel) || !ChatObject.isNotInChat(channel))) {', 'if (channel != null && !Locks.sealed(currentAccount, -channel.id) /* NEKO:HE14 */ && (ChatObject.isPublic(channel) || !ChatObject.isNotInChat(channel))) {')
after(U + 'ProfileActivity.java', '        } else if (id == NotificationCenter.contactsDidLoad || id == NotificationCenter.channelRightsUpdated) {\n', '            if (channelRow > 0 && userInfo != null && Locks.sealed(currentAccount, -userInfo.personal_channel_id)) updateListAnimated(false); // NEKO:HE14\n')

# ---- payments with stars name whom they went to
Q, STARS = U + 'Stars/StarsIntroActivity.java', U + 'Stars/StarsController.java'
sub(Q, '''        if (c.hasSubscriptions()) {
            items.add(UItem.asHeader(getString(R.string.StarMySubscriptions)));
            for (int i = 0; i < c.subscriptions.size(); ++i) {
                items.add(StarsSubscriptionView.Factory.asSubscription(c.subscriptions.get(i)));
            }
''', '''        final ArrayList<TLGen_StarsSubscription> nekoSubscriptions = LockLists.shown(currentAccount, c.subscriptions, one -> DialogObject.getPeerDialogId(one.peer)); // NEKO:HE15
        if (nekoSubscriptions.isEmpty() && c.hasSubscriptions()) c.loadSubscriptions(); // NEKO:HE15
        if (c.hasSubscriptions() && !nekoSubscriptions.isEmpty()) { // NEKO:HE15
            items.add(UItem.asHeader(getString(R.string.StarMySubscriptions)));
            for (TLGen_StarsSubscription one : nekoSubscriptions) { // NEKO:HE15
                items.add(StarsSubscriptionView.Factory.asSubscription(one)); // NEKO:HE15
            }
''')
sub(Q, 'for (TL_stars.StarsTransaction t : c.getTransactions(bot_id, type)) {', 'for (TL_stars.StarsTransaction t : LockLists.payments(currentAccount, c.getTransactions(bot_id, type))) { // NEKO:HE15')
sub(Q, 'for (TL_stars.StarsTransaction t : c.transactions[type]) {', 'for (TL_stars.StarsTransaction t : LockLists.payments(currentAccount, c.transactions[type])) { // NEKO:HE15')
sub(Q, 'fillHistory(currentAccount, type, c.transactions[type], items, walletAddressFormatter);', 'fillHistory(currentAccount, type, LockLists.payments(currentAccount, c.transactions[type]), items, walletAddressFormatter); // NEKO:HE15')
sub(Q, '''                    if ((long) args[0] == bot_id) {
                        listView.adapter.update(true);
''', '''                    if ((long) args[0] == bot_id) {
                        listView.adapter.update(true);
                        if (!LockLists.isComplete(currentAccount) && isLoadingVisible()) loadTransactionsRunnable.run(); // NEKO:HE15
''')
sub(STARS, 'return balanceAvailable() && !transactions[type].isEmpty();', 'return balanceAvailable() && LockLists.hasPayments(currentAccount, transactions[type], endReached[type]); // NEKO:HE15')
sub(U + 'Stars/BotStarsController.java', 'return !state.transactions[type].isEmpty();', 'return LockLists.hasPayments(currentAccount, state.transactions[type], state.endReached[type]); // NEKO:HE15')
sub(U + 'ChannelMonetizationLayout.java', 'for (TL_stars.StarsTransaction transaction : source) {', 'for (TL_stars.StarsTransaction transaction : LockLists.payments(currentAccount, source)) { // NEKO:HE15')
sub(D, '                    final long did = DialogObject.getPeerDialogId(sub.peer);\n', '                    final long did = DialogObject.getPeerDialogId(sub.peer);\n                    if (Locks.sealed(currentAccount, did)) continue; // NEKO:HE15\n', 2)

# ---- who has seen an own story
Y = U + 'Stories/SelfStoryViewsPage.java'
sub(Y, 'return isChannel ? reactions.size() : views.size();', 'return isChannel ? LockLists.reactors(currentAccount, reactions).size() : LockLists.viewers(currentAccount, views).size(); // NEKO:HE16')
sub(Y, 'if (currentModel.getCount() < 20 && currentModel.getCount() < serverItem.views.views_count && !currentModel.loading && !currentModel.hasNext) {',
    'if (currentModel.views.size() + currentModel.reactions.size() < Math.min(20, serverItem.views.views_count) && !currentModel.loading && !currentModel.hasNext) { // NEKO:HE16')
for kind, all, who in ('TL_stories.StoryReaction', 'reactions', 'reactors'), ('TLGen_StoryView', 'views', 'viewers'):
    sub(Y, f'''                            for (int i = 0; i < model.{all}.size(); i++) {{
                                items.add(new Item(USER_ITEM, model.{all}.get(i)));
''', f'''                            for ({kind} one : LockLists.{who}(currentAccount, model.{all})) {{ // NEKO:HE16
                                items.add(new Item(USER_ITEM, one)); // NEKO:HE16
''')
for deep in ' ' * 28, ' ' * 16:
    sub(Y, f'\n{deep}story.dialogId = DialogObject.getPeerDialogId(repost.peer_id);\n', f'\n{deep}story.dialogId = DialogObject.getPeerDialogId(repost.peer_id);\n{deep}if (Locks.sealed(currentAccount, story.dialogId)) continue; // NEKO:HE16\n')
sub(U + 'Stories/PeerStoriesView.java', '''                        if (object != null) {
                            selfAvatarsView.setObject(avatarsCount, currentAccount, object);
''', '''                        if (object != null && !Locks.sealed(currentAccount, storyItem.views.recent_viewers.get(i))) { // NEKO:HE16
                            selfAvatarsView.setObject(avatarsCount, currentAccount, object);
''')

# ---- "Saved Messages" lists the chats that something was saved from
L, T = U + 'Components/SharedMediaLayout.java', U + 'Components/TopicsSidePanel.java'
sub(L, 'dialogs.addAll(controller.allDialogs);', 'dialogs.addAll(LockLists.saved(profileActivity.getCurrentAccount(), controller.allDialogs)); // NEKO:HE17\n            if (selectedDialogs.stream().anyMatch(id -> LockLists.isUnseen(profileActivity.getCurrentAccount(), id))) closeActionMode(); // NEKO:HE17')
sub(L, 'getSavedMessagesController().updatePinnedOrder(pinnedOrder);', 'getSavedMessagesController().updatePinnedOrder(LockPins.complete(profileActivity.getCurrentAccount(), pinnedOrder)); // NEKO:HE17')
after(L, '''            if (dialog_id == 0 || dialog_id == profileActivity.getUserConfig().getClientUserId()) {
                savedDialogsAdapter.update(true);
''', '''                if (!LockLists.isComplete(account)) { // NEKO:HE17
                    savedMessagesSearchAdapter.dialogs.removeIf(one -> LockLists.isUnseen(account, one.dialogId)); // NEKO:HE17
                    savedMessagesSearchAdapter.notifyDataSetChanged(); // NEKO:HE17
                } // NEKO:HE17
''')
sub(L, 'cell.setDialog(msg.getSavedDialogId(), msg, msg.messageOwner.date, false, false);', 'cell.setDialog(LockLists.savedFrom(currentAccount, msg.getSavedDialogId()), msg, msg.messageOwner.date, false, false); // NEKO:HE17')
sub(U + 'Adapters/MessagesSearchAdapter.java', 'did = messageObject.getSavedDialogId();', 'did = LockLists.savedFrom(currentAccount, messageObject.getSavedDialogId()); // NEKO:HE17')
sub(M + 'SavedMessagesController.java', '''            SavedDialog d = allDialogs.get(i);
            final String name;
''', '''            SavedDialog d = allDialogs.get(i);
            if (LockLists.isUnseen(currentAccount, d.dialogId)) continue; // NEKO:HE17
            final String name;
''')
sub(T, 'final int count = controller.getSavedMessagesController().allDialogs.size();', 'final int count = LockLists.saved(currentAccount, controller.getSavedMessagesController().allDialogs).size(); // NEKO:HE17')
sub(T, 'for (SavedMessagesController.SavedDialog d : MessagesController.getInstance(currentAccount).getSavedMessagesController().allDialogs) {',
    'for (SavedMessagesController.SavedDialog d : LockLists.saved(currentAccount, MessagesController.getInstance(currentAccount).getSavedMessagesController().allDialogs)) { // NEKO:HE17')
sub(U + 'Components/MediaActivity.java', 'int count = getMessagesController().getSavedMessagesController().getAllCount();', 'int count = getMessagesController().getSavedMessagesController().getAllCount() - LockLists.unseenSaved(currentAccount); // NEKO:HE17')
sub(R, 'if (savedDialogId == selfId) {', 'if (savedDialogId == selfId || LockLists.isUnseen(currentAccount, savedDialogId)) { // NEKO:HE17')
F = U + 'FilteredSearchView.java'
sub(F, '''            if (messageObject.getSavedDialogId() >= 0) {
                user = MessagesController.getInstance(UserConfig.selectedAccount).getUser(messageObject.getSavedDialogId());
            } else if (messageObject.getSavedDialogId() < 0) {
                chatFrom = MessagesController.getInstance(UserConfig.selectedAccount).getChat(-messageObject.getSavedDialogId());
''', '''            final long nekoFrom = LockLists.savedFrom(messageObject.currentAccount, messageObject.getSavedDialogId()); // NEKO:HE17
            if (nekoFrom >= 0) { // NEKO:HE17
                user = MessagesController.getInstance(UserConfig.selectedAccount).getUser(nekoFrom); // NEKO:HE17
            } else { // NEKO:HE17
                chatFrom = MessagesController.getInstance(UserConfig.selectedAccount).getChat(-nekoFrom); // NEKO:HE17
''')

# ---- the bot that answers for a business
BOT = U + 'Business/BusinessChatbotController.java'
sub(BOT, '''    public TLGen_account_ConnectedBots getValue() {
        return value;
''', '''    public TLGen_account_ConnectedBots getValue() {
        return LockLists.connected(currentAccount, value); // NEKO:HE18
''')
sub(BOT, 'callbacks.get(i).run(value);', 'callbacks.get(i).run(getValue()); // NEKO:HE18')
A = U + 'ChatActivity.java'
sub(A, 'preferences.getLong("dialog_botid" + did, 0) != 0 || DEBUG_TOP_PANELS;', 'preferences.getLong("dialog_botid" + did, 0) != 0 && !Locks.sealed(currentAccount, preferences.getLong("dialog_botid" + did, 0)) || DEBUG_TOP_PANELS; // NEKO:HE18')
sub(U + 'Cells/ChatMessageCell.java', '''            if (botUser == null) {
                signString = null;
''', '''            if (botUser == null || Locks.sealed(messageObject.currentAccount, botUser.id)) { // NEKO:HE18
                signString = null;
''')

# ---- a hidden bot that is used does not come back to those that are used often
N = M + 'MediaDataController.java'
sub(N, '''    private void increaseInlineRating(long uid, boolean guest) {
        if (!getUserConfig().suggestContacts) {
''', '''    private void increaseInlineRating(long uid, boolean guest) {
        if (!getUserConfig().suggestContacts || Locks.sealed(currentAccount, uid)) { // NEKO:HE19
''')
sub(N, 'if (user == null || !user.bot) return;\n\n        int dt;', 'if (user == null || !user.bot || Locks.sealed(currentAccount, uid)) return; // NEKO:HE19\n\n        int dt;')

# ---- a small window with a video or a call is no use of the app, and may not be of a guarded chat
LAUNCH, VOIP = U + 'LaunchActivity.java', U + 'Components/voip/'
after(LAUNCH, '        PipCoordinator.getInstance().onPictureInPictureModeChanged(isInPictureInPictureMode);\n', '        Gate.shrunk(isInPictureInPictureMode); // NEKO:HE20\n')
sub(P + 'utils/pip/PipCoordinator.java', '    void invalidateSystem() {\n', '    public void invalidateSystem() { // NEKO:HE20\n')
after(U + 'PhotoViewer.java', '    private boolean pipPrimaryHidden;\n', '''
    /** Its video is in the small window of Android now. */
    public boolean nekoIsSmall() { // NEKO:HE20
        return pipPrimaryHidden;
    }
''')
LIVE = U + 'Stories/LiveStoryPipContent.java'
after(LIVE, '''    public static boolean isFloating() {
        final LiveStoryPipContent content = instance;
        return content != null && content.session != null && content.session.isFloating();
    }
''', '''
    /** The live story in a small window, of Android or of the app. */
    public static @Nullable LivePlayer nekoSmall() { // NEKO:HE20
        return instance != null && isInPip(instance.player) ? instance.player : null;
    }

    /** The live story of this viewer is in the small window of Android, which would close with it. */
    public static boolean nekoHolds(StoryViewer viewer) { // NEKO:HE20
        return nekoSmall() != null && instance.viewer == viewer;
    }
''')
sub(LIVE, 'return player != null && !player.destroyed;', 'return player != null && !player.destroyed && !Viewers.staysInside(player.currentAccount, player.dialogId); // NEKO:HE20')
sub(LIVE, 'if (v != null && isPrimaryVisible() && session != null', 'if (v != null && isPrimaryVisible() && needsPipOutsideApp() /* NEKO:HE20 */ && session != null')
sub(VOIP + 'GroupCallPipContent.java', '&& !(call.call != null && call.call.rtmp_stream);', '&& !(call.call != null && call.call.rtmp_stream) && !Viewers.staysInside(service); // NEKO:HE20')
STREAM = VOIP + 'RtmpStreamPipContent.java'
sub(STREAM, '''    public boolean needsPipOutsideApp() {
        return getStreamCall() != null;
''', '''    public boolean needsPipOutsideApp() {
        return getStreamCall() != null && !Viewers.staysInside(VoIPService.getSharedInstance()); // NEKO:HE20
''')
after(STREAM, '''    public static boolean isFloating() {
        return instance != null && instance.session != null && instance.session.isFloating();
    }
''', '''
    /** The floating window goes, the stream does not. */
    public static void nekoCloseFloating() { // NEKO:HE20
        if (isFloating()) instance.session.dismiss();
    }
''')
sub(U + 'RtmpStreamActivity.java', '!RtmpStreamPipContent.isFloating()) {\n            RtmpStreamPipContent.openFloating(parentActivity);', '!RtmpStreamPipContent.isFloating() && !Viewers.staysInside(VoIPService.getSharedInstance())) { // NEKO:HE20\n            RtmpStreamPipContent.openFloating(parentActivity);')

# ---- the window of a group call and a mini app ask for the code of their chat like its pages
before(U + 'bots/BotWebViewSheet.java', '    public long getBotId() {\n', '''    public WebViewRequestProps nekoProps() { // NEKO:HE21
        return requestProps;
    }

''')
TABS = U + 'ActionBar/BottomSheetTabs.java'
after(TABS, '        if (lastFragment == null || lastFragment.getParentActivity() == null) return;\n', '        if (tab.props != null && Gate.holds(tab.props.currentAccount, tab.props.botId, () -> openTab(tab))) return; // NEKO:HE21\n')
sub(TABS, 'BaseFragment chatActivity = ChatActivity.of(tab.props.botId);', 'BaseFragment chatActivity = Gate.let(ChatActivity.of(tab.props.botId), tab.props.botId); // NEKO:HE21')
before(LAUNCH, '        WebViewRequestProps props = WebViewRequestProps.of(currentAccount, attachMenuBot.bot_id, attachMenuBot.bot_id,', '        if (Gate.holds(currentAccount, attachMenuBot.bot_id, () -> showAttachMenuBot(launchActivity, currentAccount, attachMenuBot, startApp, sidemenu))) return; // NEKO:HE21\n')
sub(LAUNCH, '                    Runnable loadBotSheet = () -> {\n', '                    Runnable nekoLoad = () -> { // NEKO:HE21\n')
before(LAUNCH, '''                    if (ignoreInactive) {
                        loadBotSheet.run();
''', '                    final Runnable loadBotSheet = () -> Gate.open(intentAccount, user.id, nekoLoad); // NEKO:HE21\n')
sub(C, '''        Runnable open = () -> {
            BaseFragment fragment = _fragment != null ? _fragment : LaunchActivity.getSafeLastFragment();
''', '''        Runnable nekoOpen = () -> { // NEKO:HE21
            BaseFragment fragment = _fragment != null ? _fragment : LaunchActivity.getSafeLastFragment();
''')
sub(C, '''                fragment.presentFragment(ChatActivity.of(bot.id));
            }
        };
''', '''                fragment.presentFragment(Gate.let(ChatActivity.of(bot.id), bot.id)); // NEKO:HE21
            }
        };
        final Runnable open = () -> { // NEKO:HE21
            if (cancelled[0] || !Gate.holds(currentAccount, bot.id, nekoOpen)) nekoOpen.run();
            else if (progress != null) progress.end();
        };
''')

# ---- the number of blocked people
sub(U + 'PrivacySettingsActivity.java', 'int totalCount = getMessagesController().totalBlockedCount;', 'int totalCount = LockLists.blockedCount(currentAccount); // NEKO:HE26')

# ---- a call rings and goes on while the section is closed
SERVICE = M + 'voip/VoIPService.java'
sub(SERVICE, 'user = MessagesController.getInstance(currentAccount).getUser(userID);', 'user = Caller.inside(currentAccount, MessagesController.getInstance(currentAccount).getUser(userID)); // NEKO:HE22')
before(SERVICE, '	private void showNotification() {\n', '''	/** He, or this chat, was hidden during the call, so Android names them anew. */ // NEKO:HE22
	public void nekoHide(long dialogId) {
		if (user != null && user.id == dialogId) user = Caller.inside(currentAccount, user);
		else if (chat == null || chat.id != -dialogId) return;
		if (foregroundId == ID_ONGOING_CALL_NOTIFICATION) showNotification();
	}

''')
FACES = U + 'Components/AvatarsDrawable.java'
sub(FACES, 'currentUser = MessagesController.getInstance(account).getUser(id);', 'currentUser = Caller.inside(account, MessagesController.getInstance(account).getUser(id)); // NEKO:HE22')
sub(FACES, 'currentChat = MessagesController.getInstance(account).getChat(-id);', 'currentChat = Caller.inside(account, MessagesController.getInstance(account).getChat(-id)); // NEKO:HE22')
BAR = U + 'Components/FragmentContextView.java'
sub(BAR, 'sb.append(DialogObject.getShortName(service.getAccount(), did));', 'sb.append(Caller.name(service.getAccount(), did)); // NEKO:HE22')
after(BAR, '            lastMessageObject = null; // NEKO:HC62\n', '            nekoRename(); // NEKO:HE22\n')
after(BAR, '    public void didReceivedNotification(int id, int account, Object... args) {\n', '        if (id == NotificationCenter.didSetPasscode) nekoRename(); // NEKO:HE22\n')
before(BAR, '    private void updateCallTitle() {\n', '''    /** Somebody in the call may have been hidden since it began. */ // NEKO:HE22
    private void nekoRename() {
        final VoIPService service = VoIPService.getSharedInstance();
        if (!isCallStyle() || service == null || LockLists.isComplete(service.getAccount()) || service.getChat() != null && service.groupCall == null) return;
        updateCallTitle();
        updateAvatars(false);
    }

''')
BUBBLE = U + 'Components/GroupCallPipAlertView.java'
sub(BUBBLE, 'sb.append(DialogObject.getShortName(did));', 'sb.append(Caller.name(service.getAccount(), did)); // NEKO:HE22')

# ---- what is forwarded or answered in a chat comes from another one, which may be closed by now
sub(A, '''    public void saveDraft() {
''', '''    /** The answer to a chat that is closed now. It is not shown, and the draft keeps it. */ // NEKO:HE23
    private MessageObject nekoReply;
    private ReplyQuote nekoQuote;

    private boolean nekoHold(java.util.function.LongPredicate closed) {
        final long from = replyingMessageObject == null || replyingMessageObject == threadMessageObject ? dialog_id : replyingMessageObject.getDialogId();
        if (from == dialog_id || from == mergeDialogId || !closed.test(from)) return false;
        nekoReply = replyingMessageObject;
        nekoQuote = replyingQuote;
        replyingMessageObject = threadMessageObject;
        replyingQuote = null;
        replyingQuoteGroup = null;
        return true;
    }

    /** Takes away what is forwarded or answered here from such a chat. Nothing is sent. */
    public void nekoClosePanel(java.util.function.LongPredicate closed) {
        if (chatActivityEnterView == null) return;
        boolean closes = nekoHold(closed);
        if (closes) {
            chatActivityEnterView.setReplyingMessageObject(threadMessageObject, null);
            if (messagePreviewParams != null) messagePreviewParams.updateReply(null, null, dialog_id, null);
        }
        if (messagePreviewParams != null && messagePreviewParams.forwardMessages != null) {
            boolean forwards = false;
            for (MessageObject one : messagePreviewParams.forwardMessages.messages) forwards |= one.getDialogId() != dialog_id && one.getDialogId() != mergeDialogId && closed.test(one.getDialogId());
            if (forwards) messagePreviewParams.updateForward(null, dialog_id);
            closes |= forwards;
        }
        if (!closes) return;
        if (forwardingPreviewView != null) {
            forwardingPreviewView.setVisibility(View.GONE); // else it would fade after the return
            forwardingPreviewView.dismiss(false);
        }
        fallbackFieldPanel();
    }

    /** What the draft answers: also what is not shown, until the draft was sent or answers something else. */
    private MessageObject nekoAnswered() {
        final boolean other = replyingMessageObject != null && replyingMessageObject != threadMessageObject;
        if (other || nekoReply != null && getMediaDataController().getDraft(dialog_id, computeDraftThreadId(nekoReply)) == null) nekoReply = null;
        return nekoReply == null ? replyingMessageObject : nekoReply;
    }

    public void saveDraft() {
''')
sub(A, '            replyMessage = replyingMessageObject;\n            draftMessage = AndroidUtilities', '            replyMessage = nekoAnswered(); // NEKO:HE23\n            draftMessage = AndroidUtilities')
sub(A, 'replyMessage.messageOwner : null, replyingQuote, messageSuggestionParams', 'replyMessage.messageOwner : null, replyMessage != null && replyMessage == nekoReply ? nekoQuote /* NEKO:HE23 */ : replyingQuote, messageSuggestionParams')
after(A, '                checkNewMessagesOnQuoteEdit(false);\n', '                if (nekoHold(dialog -> Locks.covers(currentAccount, dialog))) return; // NEKO:HE23\n')

# ---- sheets, questions and menus that no page closes when the app is left
for window in ('ActionBar/BottomSheet', 'ActionBar/AlertDialog', 'Components/ScrimOptions', 'MessageSendPreview', 'PollItemMenu', 'TodoItemMenu'):
    after(U + window + '.java', '        if (!AndroidUtilities.isSafeToShow(getContext())) return;\n', '        Viewers.opened(this); // NEKO:HE24\n')

# ---- gifts of the own profile, the programs of bots
sub(U + 'Gifts/GiftSheet.java', 'final long dialogId = DialogObject.getPeerDialogId(userGift.from_id);', 'final long dialogId = LockLists.giver(currentAccount, userGift.from_id); // NEKO:HE25')
GIFT = U + 'Stars/StarGiftSheet.java'
sub(GIFT, 'final long from_id = DialogObject.getPeerDialogId(savedStarGift.from_id);', 'final long from_id = LockLists.giver(currentAccount, savedStarGift.from_id); // NEKO:HE25')
sub(GIFT, 'final TLRPC.TL_textWithEntities message = savedStarGift.message;', 'final TLRPC.TL_textWithEntities message = LockLists.isUnseen(currentAccount, savedStarGift.from_id) ? null : savedStarGift.message; // NEKO:HE25')
sub(GIFT, '''getUserOrChat(DialogObject.getPeerDialogId(savedStarGift.from_id)) : null,
                savedStarGift.message);''', '''getUserOrChat(from_id) : null,
                message); // NEKO:HE25''')
sub(GIFT, '''            if (savedStarGift.message != null && !TextUtils.isEmpty(savedStarGift.message.text) && !refunded) {
                tableView.addFullRow(savedStarGift.message.text, savedStarGift.message.entities);''', '''            if (message != null && !TextUtils.isEmpty(message.text) && !refunded) { // NEKO:HE25
                tableView.addFullRow(message.text, message.entities);''')
sub(GIFT, 'details = findAttribute(gift.attributes, TLGen_StarGiftAttribute_starGiftAttributeOriginalDetails.class);', 'details = LockLists.details(currentAccount, findAttribute(gift.attributes, TLGen_StarGiftAttribute_starGiftAttributeOriginalDetails.class)); // NEKO:HE25')
sub(GIFT, 'if (gift == null || gift.from_id == null || !(gift.gift instanceof', 'if (gift == null || gift.from_id == null || LockLists.isUnseen(currentAccount, gift.from_id) /* NEKO:HE25 */ || !(gift.gift instanceof')
sub(GIFT, 'DialogObject.getPeerDialogId(savedStarGift.from_id) : UserObject.ANONYMOUS;', 'LockLists.giver(currentAccount, savedStarGift.from_id) : UserObject.ANONYMOUS; // NEKO:HE25')
PROGRAMS = U + 'bots/ChannelAffiliateProgramsFragment.java'
sub(PROGRAMS, '        if (!connectedBots.bots.isEmpty() || connectedBots.count > 0) {\n', '''        final ArrayList<TLGen_ConnectedBotStarRef> nekoBots = LockLists.shown(currentAccount, connectedBots.bots, one -> one.bot_id); // NEKO:HE25
        if (!nekoBots.isEmpty() || connectedBots.bots.isEmpty() && connectedBots.count > 0) {
''')
sub(PROGRAMS, '''i < connectedBots.bots.size(); ++i) {
                TLGen_ConnectedBotStarRef bot = connectedBots.bots.get(i);''', '''i < nekoBots.size(); ++i) { // NEKO:HE25
                TLGen_ConnectedBotStarRef bot = nekoBots.get(i);''')
# ---- the end of another call leaves the one that rings alone; and where the connection is lost while it rings, it stops when the caller has given up
sub('TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java', """                                if (call instanceof TLGen_PhoneCall_phoneCallDiscarded) {
                                    VoIPPreNotificationService.dismiss(""", """                                if (call instanceof TLGen_PhoneCall_phoneCallDiscarded && (VoIPPreNotificationService.pendingCall == null || VoIPPreNotificationService.pendingCall.id == call.id)) { // NEKO:VG77
                                    VoIPPreNotificationService.dismiss(""")
sub('TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPPreNotificationService.java', '            startRinging(context, account, user_id);\n        });\n', """            startRinging(context, account, user_id);
            AndroidUtilities.runOnUIThread(() -> { // NEKO:VG78
                if (pendingCall == null || pendingCall.id != call.id) return;
                if (VoIPService.callIShouldHavePutIntoIntent != null && VoIPService.callIShouldHavePutIntoIntent.id == call.id) VoIPService.callIShouldHavePutIntoIntent = null;
                dismiss(context, false);
            }, MessagesController.getInstance(account).callRingTimeout + 5000);
        });
""")
# ---- an invitation to a group call has its own question whether it may ring: it is asked first
NOTIFY = 'TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java'
SILENT = '        org.nekograph.feature.lock.Locks.dropSilent(currentAccount, messageObjects); // NEKO:VG47\n'
INVITED = """                        VoIPGroupNotification.hide(ApplicationLoader.applicationContext, currentAccount, messageObject.getId());
                    }
                }
            }
        }
"""
sub(NOTIFY, SILENT, '')
sub(NOTIFY, INVITED, INVITED + SILENT)
x.finish()
