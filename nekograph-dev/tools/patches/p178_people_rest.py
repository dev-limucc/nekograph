"""People, the rest: the status circle in every row that shows a person, choosing several blocked people and exceptions, the three pages of people among the contacts, the filter of the members in a profile."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
M, U = P + 'messenger/', P + 'ui/'
HOOK = 'org.nekograph.Hook.'
CELLS = U + 'Cells/'

# ---- the status circle
AROUND = 'Theme.key_windowBackgroundWhite'
x.sub(CELLS + 'HintDialogCell.java', '} else if (showOnlineProgress != 0) {',
      f'}} else if (!{HOOK}statusDot(canvas, currentAccount, currentUser, child, backgroundColorKey, resourcesProvider) && showOnlineProgress != 0) {{ // NEKO:RG1')
x.sub(CELLS + 'UserCell.java', '''        return super.drawChild(canvas, child, drawingTime);
    }
''', f'''        final boolean result = super.drawChild(canvas, child, drawingTime); // NEKO:RG2
        if (child == avatarImageView) {HOOK}statusDot(canvas, currentAccount, currentObject, child, {AROUND}, resourcesProvider); // NEKO:RG2
        return result;
    }}
''')
x.after(CELLS + 'UserCell.java', '    public void update(int mask) {\n', f'        {HOOK}statusChanged(this, mask); // NEKO:RG2\n')
for cell, id, covered, around in (('ManageChatUserCell', 'RG3', '', AROUND), ('GroupCreateUserCell', 'RG4', ' && !premiumBlocked', f'forceDarkTheme ? Theme.key_voipgroup_inviteMembersBackground : {AROUND}')):
    x.sub(CELLS + cell + '.java', '    public void update(int mask) {\n', f'''    @Override
    protected boolean drawChild(Canvas canvas, android.view.View child, long time) {{ // NEKO:{id}
        final boolean result = super.drawChild(canvas, child, time);
        if (child == avatarImageView{covered}) {HOOK}statusDot(canvas, currentAccount, currentObject, child, {around}, resourcesProvider);
        return result;
    }}

    public void update(int mask) {{
        {HOOK}statusChanged(this, mask); // NEKO:{id}
''')
x.sub(CELLS + 'ProfileSearchCell.java', '            StoriesUtilities.drawAvatarWithStory(user.id, canvas, avatarImage, avatarStoryParams);\n',
      f'''            StoriesUtilities.drawAvatarWithStory(user.id, canvas, avatarImage, avatarStoryParams);
            {HOOK}statusDot(canvas, currentAccount, user, avatarStoryParams.originalAvatarRect, premiumBlocked, resourcesProvider); // NEKO:RG5
''')

# ---- choosing several blocked people, and looking for one of them
BLOCKED = U + 'PrivacyUsersActivity.java'
x.after(BLOCKED, '    private ArrayList<Long> nekoShown; // NEKO:HC22\n', '    private org.nekograph.feature.people.BlockedList nekoBlocked; // NEKO:RG6\n')
x.before(BLOCKED, '                if (id == -1) {\n', '                if (nekoBlocked != null && nekoBlocked.click(id)) return; // NEKO:RG6\n')
x.before(BLOCKED, '            if (position == deleteAllRow) {\n                AlertDialog', '            if (nekoBlocked != null && nekoBlocked.selection.tap(position)) return; // NEKO:RG6\n')
x.before(BLOCKED, '            if (position >= usersStartRow && position < usersEndRow) {\n                if (currentType == TYPE_BLOCKED) {\n                    showUnblockAlert',
         '            if (nekoBlocked != null && nekoBlocked.longPress(position)) return true; // NEKO:RG6\n')
x.before(BLOCKED, '        updateRows();\n        return fragmentView;\n', '''        if (currentType == TYPE_BLOCKED) { // NEKO:RG6
            nekoBlocked = new org.nekograph.feature.people.BlockedList(this, listView, emptyView, p -> p >= usersStartRow && p < usersEndRow ? nekoShown.get(p - usersStartRow) : null, this::updateRows);
        }

''')
x.after(BLOCKED, '() -> getMessagesController().unblockPeer(uid))\n',
        f'            .addIf(currentType == TYPE_BLOCKED, 0, {HOOK}hideName(currentAccount, uid), () -> nekoBlocked.selection.hide(java.util.Collections.singletonList(uid))) // NEKO:RG7\n')
x.after(BLOCKED, '            count = nekoShown.size(); // NEKO:HC22\n', '''            if (nekoBlocked != null) { // NEKO:RG8
                nekoShown = nekoBlocked.shown(nekoShown);
                count = nekoShown.size();
                if (nekoBlocked.isSearching() || count == 0 && nekoBlocked.isFiltered()) {
                    rowCount = 0;
                    blockUserRow = blockUserDetailRow = -1;
                }
            }
''')
x.sub(BLOCKED, '                if (currentType == TYPE_BLOCKED) {\n                    usersHeaderRow',
      '                if (currentType == TYPE_BLOCKED && (nekoBlocked == null || !nekoBlocked.isSearching())) { // NEKO:RG8\n                    usersHeaderRow')
x.sub(BLOCKED, 'formatPluralString("BlockedUsersCount", getMessagesController().totalBlockedCount)', 'formatPluralString("BlockedUsersCount", nekoBlocked.count() /* NEKO:RG8 */)')
x.after(BLOCKED, '                    userCell.setTag(uid);\n', '                    if (nekoBlocked != null) nekoBlocked.selection.bound(userCell, position); // NEKO:RG6\n')
x.sub(BLOCKED, '(mask & MessagesController.UPDATE_MASK_NAME) != 0) {', '(mask & MessagesController.UPDATE_MASK_NAME) != 0 || (mask & MessagesController.UPDATE_MASK_STATUS) != 0 /* NEKO:RG3 */) {')
x.before(BLOCKED, '    private void updateVisibleRows(int mask) {\n', '''    @Override
    public boolean onBackPressed(boolean invoked) { // NEKO:RG6
        if (nekoBlocked != null && nekoBlocked.selection.isOn()) return invoked && !nekoBlocked.selection.close();
        return super.onBackPressed(invoked);
    }

''')

# ---- the same for the exceptions of the notifications
EXCEPTIONS = U + 'NotificationsCustomSettingsActivity.java'
ONE = 'NotificationsSettingsActivity.NotificationException'
x.after(EXCEPTIONS, f'    private HashMap<Long, {ONE}> exceptionsDict = new HashMap<>();\n', '    private org.nekograph.feature.select.ExceptionSelection nekoSelection; // NEKO:RG9\n')
x.before(EXCEPTIONS, '                if (id == -1) {\n', '                if (nekoSelection != null && nekoSelection.click(id)) return; // NEKO:RG9\n')
x.sub(EXCEPTIONS, '        listView.setOnItemClickListener((view, position, x, y) -> {\n', '''        nekoSelection = new org.nekograph.feature.select.ExceptionSelection(this, listView, p -> listView.getAdapter() == adapter && p >= 0 && p < items.size() ? items.get(p).exception : null, this::nekoDelete); // NEKO:RG9
        listView.setOnItemLongClickListener((view, position) -> nekoSelection.longPress(position)); // NEKO:RG9
        listView.setOnItemClickListener((view, position, x, y) -> {
            if (nekoSelection.tap(position)) return; // NEKO:RG9
''')
x.after(EXCEPTIONS, '                    cell.setException(item.exception, null, divider);\n', '                    if (nekoSelection != null) nekoSelection.bound(cell, position); // NEKO:RG9\n')
x.before(EXCEPTIONS, f'    private void updateMute({ONE} exception, View view', f'''    private void nekoDelete(java.util.List<{ONE}> chosen) {{ // NEKO:RG9
        if (currentType == TYPE_STORIES) {{
            for ({ONE} exception : chosen) deleteException(exception, null, 0);
            return;
        }}
        {HOOK}forgetExceptions(currentAccount, chosen, topicId);
        for ({ONE} exception : chosen) {{
            exceptions.removeIf(e -> e.did == exception.did);
            exceptionsDict.remove(exception.did);
        }}
        updateRows(true);
    }}

    @Override
    public boolean onBackPressed(boolean invoked) {{ // NEKO:RG9
        if (nekoSelection != null && nekoSelection.isOn()) return invoked && !nekoSelection.close();
        return super.onBackPressed(invoked);
    }}

''')

# the list may have been loaded anew since they were chosen
x.sub(EXCEPTIONS, '            autoExceptions.remove(exception);\n        }\n        if (exceptions != null) {\n            exceptions.remove(exception);\n', '''            autoExceptions.removeIf(e -> e.did == exception.did); // NEKO:RG22
        }
        if (exceptions != null) {
            exceptions.removeIf(e -> e.did == exception.did); // NEKO:RG22
''')

# ---- the three dots of a row tick it while selecting
x.sub(BLOCKED, '                        if (click) {\n                            showUnblockAlert(', '                        if (click && (nekoBlocked == null || !nekoBlocked.selection.tap(listView.getChildAdapterPosition(cell)))) { // NEKO:RG6\n                            showUnblockAlert(')
x.before(U + 'ChatUsersActivity.java', '                        TLObject participant = listViewAdapter.getItem((Integer) cell.getTag());\n                        return createMenuForParticipant(participant, !click, cell);\n',
         '                        if (click && nekoMembers != null && nekoMembers.tap((Integer) cell.getTag())) return true; // NEKO:RG23\n')

# ---- the pages about people among the contacts
ADAPTER = U + 'Adapters/ContactsAdapter.java'
x.after(ADAPTER, 'nekoFilter; // NEKO:OC5\n', '    public final org.nekograph.feature.people.ContactRows nekoRows; // NEKO:RG10\n')
x.after(ADAPTER, '(fragment, currentAccount); // NEKO:OC5\n', '        nekoRows = new org.nekograph.feature.people.ContactRows(fragment, onlyUsers != 0 || isAdmin, needPhonebook); // NEKO:RG10\n')
x.before(ADAPTER, '        if (isEmptyWithMainTabs) {\n            return section == 1 && row > 1;', '''        if (nekoRows.has(section, row, isEmptyWithMainTabs)) return true; // NEKO:RG10
        row = nekoRows.official(section, row, isEmptyWithMainTabs); // NEKO:RG10
''')
x.sub(ADAPTER, '        return getCountForSectionInternal(section);\n', '        return getCountForSectionInternal(section) + nekoRows.count(section, isEmptyWithMainTabs); // NEKO:RG10\n')
x.before(ADAPTER, '        switch (holder.getItemViewType()) {\n            case EMPTY_CELL:', '''        if (nekoRows.bind(holder.itemView, section, position, isEmptyWithMainTabs)) return; // NEKO:RG10
        position = nekoRows.official(section, position, isEmptyWithMainTabs); // NEKO:RG10
''')
x.before(ADAPTER, '        if (isEmptyWithMainTabs) {\n            if (section == 0) {\n                return EMPTY_CELL;', '''        if (nekoRows.has(section, position, isEmptyWithMainTabs)) return TEXT_CELL; // NEKO:RG10
        if (nekoRows.isGap(section, position, isEmptyWithMainTabs)) return SHADOW_CELL; // NEKO:RG10
        position = nekoRows.official(section, position, isEmptyWithMainTabs); // NEKO:RG10
''')
x.after(ADAPTER, '                        int totalHeight = onlyUsers != 0 ? 0 : cellHeight + AndroidUtilities.dp(30);\n', '                        totalHeight += nekoRows.count(0, isEmptyWithMainTabs) * cellHeight; // NEKO:RG10\n')
x.before(U + 'ContactsActivity.java', '                if ((!onlyUsers || inviteViaLink != 0) && section == 0) {\n', '                if (listViewAdapter.nekoRows.open(section, row, listViewAdapter.isEmptyWithMainTabs)) return; // NEKO:RG10\n')

# ---- Hide and Block follow the people who are selected
x.sub(U + 'ContactsActivity.java', 'org.nekograph.Hook.contactsCount(simpleActionBar.createActionMode(), selectedContacts.size());', 'org.nekograph.Hook.contactsChanged(this, simpleActionBar.createActionMode(), selectedContacts);')

# ---- the filter of the members in the profile of a group
PROFILE = U + 'ProfileActivity.java'
MEMBERS = 'org.nekograph.feature.people.ShownMembers'
x.after(PROFILE, '    private int addMemberRow;\n', f'''    private int nekoFilterRow; // NEKO:RG11
    public final {MEMBERS} nekoMembers = new {MEMBERS}(this, () -> updateListAnimated(true)); // NEKO:RG11
''')
x.after(PROFILE, '        addMemberRow = -1;\n', '        nekoFilterRow = -1; // NEKO:RG11\n')
x.before(PROFILE, '                    int count = chatInfo.participants.participants.size();\n                    if ((count <= 5', '                    nekoFilterRow = rowCount++; // NEKO:RG11\n')
x.before(PROFILE, '                    int count = chatInfo.participants.participants.size();\n                    if (count <= 5', '                    nekoFilterRow = rowCount++; // NEKO:RG11\n')
FILL = 'rowCount += nekoMembers.fill(chatInfo, sortedUsers, visibleChatParticipants, visibleSortedUsers); // NEKO:RG11\n'
SHOWN = '''                        membersEndRow = rowCount;
                        membersSectionRow = rowCount++;
'''
ALL = '''                        visibleChatParticipants.addAll(chatInfo.participants.participants);
                        if (sortedUsers != null) {
                            visibleSortedUsers.addAll(sortedUsers);
                        }
'''
x.sub(PROFILE, 'rowCount += count;\n' + SHOWN + ALL, FILL + SHOWN)
x.sub(PROFILE, 'rowCount += chatInfo.participants.participants.size();\n' + SHOWN + ALL, FILL + SHOWN)
GAP = 'if (addMemberRow != -1) {\n                            membersSectionRow = rowCount++;\n                        }\n                        if (sharedMediaLayout != null) {\n                            '
for line in ('if (!sortedUsers.isEmpty()) {\n                                usersForceShowingIn = 2;', 'sharedMediaLayout.setChatUsers(sortedUsers, chatInfo);\n                        }\n                    }\n                } else {\n                    if (!ChatObject.isNotInChat(currentChat) && ChatObject.canAddUsers(currentChat) && chatInfo.participants_hidden'):
    x.sub(PROFILE, GAP + line, GAP.replace('if (addMemberRow != -1) {', 'if (nekoFilterRow != -1) { // NEKO:RG11') + line)
AT = f'participant = {MEMBERS}.at(visibleChatParticipants, visibleSortedUsers, position - membersStartRow); // NEKO:RG11\n'
x.sub(PROFILE, '''                TLRPC.ChatParticipant participant;
                if (!sortedUsers.isEmpty()) {
                    participant = chatInfo.participants.participants.get(sortedUsers.get(position - membersStartRow));
                } else {
                    participant = chatInfo.participants.participants.get(position - membersStartRow);
                }
''', '                final TLRPC.ChatParticipant ' + AT)
x.sub(PROFILE, '''                    final TLRPC.ChatParticipant participant;
                    if (!sortedUsers.isEmpty()) {
                        participant = visibleChatParticipants.get(sortedUsers.get(position - membersStartRow));
                    } else {
                        participant = visibleChatParticipants.get(position - membersStartRow);
                    }
''', '                    final TLRPC.ChatParticipant ' + AT)
x.before(PROFILE, '            } else if (position == addMemberRow) {\n                openAddMember();\n', '''            } else if (position == nekoFilterRow) { // NEKO:RG11
                nekoMembers.ask(chatInfo, () -> {
                    listAdapter.notifyItemChanged(nekoFilterRow);
                    if (membersStartRow == -1 && sharedMediaLayout != null) sharedMediaLayout.scrollToPage(SharedMediaLayout.TAB_GROUPUSERS);
                });
''')
x.sub(PROFILE, 'position == addMemberRow || position == joinRow', 'position == addMemberRow || position == nekoFilterRow /* NEKO:RG11 */ || position == joinRow')
x.before(PROFILE, '                    } else if (position == addMemberRow) {\n                        textCell.setColors(', '''                    } else if (position == nekoFilterRow) { // NEKO:RG11
                        nekoMembers.bind(textCell, position != membersSectionRow - 1);
''')
x.sub(PROFILE, 'membersSectionRow == -1 || isNextPositionMember);', 'membersSectionRow == -1 || isNextPositionMember || nekoFilterRow != -1 /* NEKO:RG11 */);')
x.after(PROFILE, '            put(++pointer, addMemberRow, sparseIntArray);\n', '            put(++pointer, nekoFilterRow, sparseIntArray); // NEKO:RG11\n')
x.before(PROFILE, '            @Override\n            protected void onSelectedTabChanged() {\n                updateSelectedMediaTabText();', '''            @Override
            public void setChatUsers(ArrayList<Integer> order, TLRPC.ChatFull info) { // NEKO:RG11
                super.setChatUsers(nekoMembers.order(info, order), nekoMembers.of(info, order));
            }

''')
x.before(PROFILE, '                sharedMediaLayout.setPinnedToTop(sharedMediaLayout.getY() <= 0);\n                updateBottomButtonY();\n            }', '                if (membersEndRow > 0) nekoMembers.scrolled(layoutManager.findLastVisibleItemPosition() - membersEndRow); // NEKO:RG11\n')
x.sub(PROFILE, 'if (chatInfo.participants.participants.remove(participant)) {', 'if (nekoMembers.remove(uid) | /* NEKO:RG11 */ chatInfo.participants.participants.remove(participant)) {')
x.sub(PROFILE, '                            boolean changed = false;\n                            for (int a = 0; a < chatInfo.participants.participants.size(); a++) {\n                                TLRPC.ChannelParticipant p', '                            boolean changed = nekoMembers.remove(participant.user_id); // NEKO:RG11\n                            for (int a = 0; a < chatInfo.participants.participants.size(); a++) {\n                                TLRPC.ChannelParticipant p')
x.before(U + 'Components/SharedMediaLayout.java', '        if (searching && searchWas && mediaPage.selectedType != TAB_SAVED_DIALOGS || mediaPage.selectedType == TAB_GROUPUSERS) {\n            return;',
         '        if (mediaPage.selectedType == TAB_GROUPUSERS && !searching && profileActivity instanceof ProfileActivity) ((ProfileActivity) profileActivity).nekoMembers.scrolled(layoutManager.findLastVisibleItemPosition() - chatUsersAdapter.getItemCount()); // NEKO:RG12\n')

# ---- stickers, GIFs, games and inline bots are four rights behind one row
RIGHTS = 'org.nekograph.feature.people.StickerRights.'
GROUP, MEMBER, CHAT = U + 'ChatUsersActivity.java', U + 'ChatRightsEditActivity.java', M + 'ChatObject.java'
x.sub(GROUP, '''                    } else if (position == sendMediaStickerGifsRow) {
                        defaultBannedRights.send_stickers = defaultBannedRights.send_games = defaultBannedRights.send_gifs = defaultBannedRights.send_inline = !defaultBannedRights.send_stickers;
''', f'''                    }} else if (position == sendMediaStickerGifsRow) {{
                        {RIGHTS}ask(this, defaultBannedRights, null, () -> {{ // NEKO:RG13
                            AndroidUtilities.updateVisibleRows(listView);
                            final DiffCallback was = saveState();
                            updateRows();
                            updateListAnimated(was);
                        }});
                        return;
''')
x.sub(GROUP, 'checkBoxCell.setText(getString("SendMediaPermissionStickersGifs", R.string.SendMediaPermissionStickersGifs), "", !defaultBannedRights.send_stickers, true, animated);',
      RIGHTS + 'bind(checkBoxCell, defaultBannedRights, null, animated); // NEKO:RG13')
x.sub(GROUP, '        if (!bannedRights.send_stickers) {\n            i++;', f'        if ({RIGHTS}any(bannedRights, null)) {{ // NEKO:RG13\n            i++;')
x.sub(MEMBER, '                        value = bannedRights.send_stickers = bannedRights.send_games = bannedRights.send_gifs = bannedRights.send_inline = !bannedRights.send_stickers;\n',
      f'                        {RIGHTS}ask(this, bannedRights, defaultBannedRights, () -> {{ // NEKO:RG13\n                            AndroidUtilities.updateVisibleRows(listView);\n                            listViewAdapter.notifyItemChanged(sendMediaRow);\n                        }});\n                        return;\n')
x.sub(MEMBER, '''                        checkBoxCell.setText(LocaleController.getString(R.string.SendMediaPermissionStickersGifs), "", !bannedRights.send_stickers && !defaultBannedRights.send_stickers, true, animated);
                        checkBoxCell.setIcon(defaultBannedRights.send_stickers ? R.drawable.permission_locked : 0);
''', f'                        {RIGHTS}bind(checkBoxCell, bannedRights, defaultBannedRights, animated); // NEKO:RG13\n')
x.sub(MEMBER, 'if (!bannedRights.send_stickers && !defaultBannedRights.send_stickers) {', f'if ({RIGHTS}any(bannedRights, defaultBannedRights)) {{ // NEKO:RG13')
x.sub(MEMBER, 'return defaultBannedRights.send_photos && defaultBannedRights.send_videos && defaultBannedRights.send_stickers\n',
      f'return defaultBannedRights.send_photos && defaultBannedRights.send_videos && !{RIGHTS}any(defaultBannedRights, null) // NEKO:RG13\n')
x.before(CHAT, '            case ACTION_EMBED_LINKS:\n            case ACTION_SEND_POLLS:\n', '            case ACTION_SEND_GIFS: // NEKO:RG14\n')
x.before(CHAT, '            case ACTION_EMBED_LINKS:\n                return rights.embed_links;\n', '            case ACTION_SEND_GIFS: // NEKO:RG14\n                return rights.send_gifs;\n')
x.sub(CHAT, '''        if (ChatObject.canSendStickers(chat)) {
            if (stringBuilder.length() > 0) {
                stringBuilder.append(", ");
            }
            stringBuilder.append(LocaleController.getString(R.string.SendMediaPermissionStickersGifs));
''', f'''        final String nekoStickers = {RIGHTS}names(chat); // NEKO:RG14
        if (nekoStickers != null) {{
            if (stringBuilder.length() > 0) {{
                stringBuilder.append(", ");
            }}
            stringBuilder.append(nekoStickers);
''')

# ---- who a privacy rule is for: from the contacts or from the private chats
RULE = U + 'PrivacyControlActivity.java'
x.sub(RULE, '                fragment.setDelegate((premium, miniapps, ids) -> {\n                    if (position == neverShareRow) {\n',
      '                final GroupCreateActivity.GroupCreateActivityDelegate nekoTake = (premium, miniapps, ids) -> { // NEKO:RG15\n                    if (position == neverShareRow) {\n')
x.sub(RULE, '''                    listAdapter.notifyDataSetChanged();
                });
                fragment.setShowDiscardConfirm(true);
                presentFragment(fragment);
''', '''                    listAdapter.notifyDataSetChanged();
                }; // NEKO:RG15
                fragment.setDelegate(nekoTake);
                fragment.setShowDiscardConfirm(true);
                org.nekograph.feature.people.RulePeople.ask(this, fragment, createFromArray, ids -> // NEKO:RG15
                        nekoTake.didSelectUsers(position == alwaysShareRow && currentPlusPremium[currentType == TYPE_CONTACTS ? 0 : 1], allowMiniapps && currentPlusMiniapps[currentType], ids));
''')

# ---- the mark of mutual contacts: at the end of the row, and among the exceptions of the notifications too
USER = CELLS + 'UserCell.java'
x.sub(USER, 'addView(imageView, LayoutHelper.createFrame(LayoutParams.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL, LocaleController.isRTL ? 0 : 16, 0, LocaleController.isRTL ? 16 : 0, 0));',
      'addView(imageView, LayoutHelper.createFrame(LayoutParams.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL, LocaleController.isRTL ? 24 : 0, 0, LocaleController.isRTL ? 0 : 24, 0)); // NEKO:RG16')
x.sub(USER, '''        if (imageView.getVisibility() == VISIBLE && currentDrawable == 0 || imageView.getVisibility() == GONE && currentDrawable != 0) {
            imageView.setVisibility(currentDrawable == 0 ? GONE : VISIBLE);
            imageView.setImageResource(currentDrawable);
        }
''', '        org.nekograph.feature.people.MutualMark.show(this, imageView, adminTextView, currentDrawable); // NEKO:RG16\n')
x.sub(USER, 'setData(user, encryptedChat, name, text, 0, false);', f'setData(user, encryptedChat, name, text, {HOOK}mutual(user), false); // NEKO:RG16')
x.sub(USER, 'setData(user, null, name, text, 0, divider);', f'setData(user, null, name, text, {HOOK}mutual(user), divider); // NEKO:RG16')

# ---- the rights of an admin whom I may not change
RIGHTS_OF = "R.drawable.msg_admin_add, getString(R.string.EditAdmin), () -> org.nekograph.feature.message.MemberMenu.rights(this, chatId, participant)) // NEKO:RG17"
x.before(PROFILE, '                    .addGapIf(!self && (canEditAdmin || canEditTag || canRestrict || allowKick))\n', f'                    .addIf(editingAdmin && !canEditAdmin, {RIGHTS_OF}\n')
x.before(GROUP, '                .addIf(allowSetAdmin, R.drawable.msg_admins, editingAdmin ? getString(R.string.EditAdminRights) : getString(R.string.SetAsAdmin), () -> openRightsFor.run(0))\n',
         f'                .addIf(editingAdmin && !allowSetAdmin, {RIGHTS_OF}\n')

# ---- a hold on a person in the list after @: a mention with another name
x.sub(U + 'Adapters/MentionsAdapter.java', 'return searchResultHashtags != null || searchResultCommands != null;', 'return searchResultUsernames != null || searchResultHashtags != null || searchResultCommands != null; // NEKO:RG18')
x.before(U + 'ChatActivity.java', '''            if (object instanceof MentionsAdapter.EphemeralCommand) {
                MentionsAdapter.EphemeralCommand ephemeralCommand''',
         '            if (object instanceof TLRPC.User && !searchingForUser && currentEncryptedChat == null) return org.nekograph.feature.send.Mention.named(this, chatActivityEnterView, (TLRPC.User) object, mentionContainer.getAdapter().getResultStartPosition(), mentionContainer.getAdapter().getResultLength()); // NEKO:RG18\n')

# ---- "Profile picture" in the menu of a profile, and the picture for the contacts of the phone in the viewer
SAVE = '''            otherItem.addSubItem(gallery_menu_save, R.drawable.msg_gallery, LocaleController.getString(R.string.SaveToGallery));
        }
        if (isPeerNoForwards()) {'''
x.sub(PROFILE, '        } else {\n' + SAVE, '        } else if (myProfile || isTopic) { // NEKO:RG19\n' + SAVE)
x.sub(PROFILE, 'ProfileMenu.add(this, otherItem, getDialogId()); // NEKO:PM1', 'ProfileMenu.add(this, otherItem, getDialogId(), gallery_menu_save, () -> avatarsViewPager); // NEKO:PM1')
x.sub(PROFILE, '''        if (!isPulledDown) {
            otherItem.hideSubItem(gallery_menu_save);
            otherItem.hideSubItem(set_as_main);''', '''        if (isPeerNoForwards()) otherItem.hideSubItem(gallery_menu_save); // NEKO:RG19
        if (!isPulledDown) {
            otherItem.hideSubItem(gallery_menu_save);
            otherItem.hideSubItem(set_as_main);''')
VIEWER, VIEW = U + 'PhotoViewer.java', 'org.nekograph.feature.viewer.ViewerMenu.'
x.after(VIEWER, "        menuItem.addSubItem(gallery_menu_share, R.drawable.msg_shareout, getString(R.string.ShareFile)).setColors(0xfffafafa, 0xfffafafa);\n", f'        {VIEW}addContact(menuItem); // NEKO:RG20\n')
x.sub(VIEWER, 'currentFileLocation == currentFileLocationVideo), currentMessageObject != null && sendItem', 'currentFileLocation == currentFileLocationVideo), currentAccount, avatarsDialogId, currentMessageObject != null && sendItem')
x.before(VIEWER, f'                }} else if ({VIEW}click(id, parentActivity', f'                }} else if ({VIEW}contact(id, currentAccount, avatarsDialogId, PhotoViewer.this::nekoFile, containerView, resourcesProvider)) {{ // NEKO:RG20\n')

# ---- a group that forbids GIFs alone: their tab in the emoji panel is locked like the one of the stickers
EMOJI = U + 'Components/EmojiView.java'
x.after(EMOJI, '    boolean stickersBanned;\n', '    private boolean gifsBanned; // NEKO:RG21 GIFs alone\n')
x.sub(EMOJI, """        }
    }

    private AnimatorSet showStickersBanAnimator;
""", """        }
        gifsBanned = !stickersBanned && org.nekograph.feature.people.StickerRights.forbidsGifs(currentAccount, chatId); // NEKO:RG21
        if (gifsBanned) currentChatId = chatId; // NEKO:RG21
        if (gifsBanned && pager.getCurrentItem() == 1) pager.setCurrentItem(emojiBanned ? 2 : 0, false); // NEKO:RG21
        if (typeTabs.getTab(1) != null) typeTabs.getTab(1).setAlpha(gifsBanned ? .15f : 1); // NEKO:RG21
    }

    private AnimatorSet showStickersBanAnimator;
""")
x.sub(EMOJI, """        if (currentPage == 0 && emojiBanned) {
            currentPage = 1;
        }
""", """        if (currentPage == 0 && emojiBanned) {
            currentPage = 1;
        }
        if (currentPage == 2 && gifsBanned) currentPage = emojiBanned ? 1 : 0; // NEKO:RG21
""")
x.before(EMOJI, '            if ((position == 1 || position == 2) && stickersBanned) {\n', '            if (position == 1 && gifsBanned) { showStickerBanHint(true, false, true); return false; } // NEKO:RG21\n')
x.sub(EMOJI, '(chat.default_banned_rights.send_stickers || (emoji && chat.default_banned_rights.send_plain))) {', '(chat.default_banned_rights.send_stickers || gif && chat.default_banned_rights.send_gifs || (emoji && chat.default_banned_rights.send_plain))) { // NEKO:RG21')

# ---- the rows of the profile menu say what is true now
x.after(U + 'ProfileActivity.java', '            public void onShowSubMenu() {\n                updateScrimSourceBitmap();\n', '                org.nekograph.feature.profile.ProfileMenu.opens(otherItem); // NEKO:PM10\n')
x.finish()
