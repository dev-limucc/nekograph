"""F02: selecting people: members of a chat, removed users, exceptions; "Select all" in the contacts."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); J = 'TMessagesProj/src/main/java/org/telegram/ui/'; H = 'org.nekograph.Hook.'
U = J + 'ChatUsersActivity.java'; C = J + 'ContactsActivity.java'
ON = 'if (nekoMembers != null && nekoMembers.'
# members
x.after(U, '    private ArrayList<TLObject> participants = new ArrayList<>();\n', '    private org.nekograph.feature.select.MemberSelection nekoMembers; // NEKO:S14\n')
x.after(U, '        FrameLayout frameLayout = (FrameLayout) fragmentView;\n', '''        nekoMembers = isCommunity || selectType != SELECT_TYPE_MEMBERS ? null : ''' + H + '''members(this, simpleActionBar, type, () -> listView, p -> listView.getAdapter() == listViewAdapter ? listViewAdapter.getItem(p) : searchListViewAdapter.getItem(p), this::getAnyParticipant, () -> currentChat, this::removeSelected); // NEKO:S14b
''')
x.before(U, '    private TLObject getAnyParticipant(long userId) {\n', '''    private void removeSelected(long peerId) { // NEKO:S14c
        if (type != TYPE_USERS) deletePeer(peerId);
        else getMessagesController().deleteParticipantFromChat(chatId, getMessagesController().getInputPeer(peerId));
        removeParticipants(peerId);
    }

''')
x.sub(U, '            public void onItemClick(int id) {\n                if (id == -1) {\n                    if (checkDiscard(true)) {', '            public void onItemClick(int id) {\n                ' + ON + 'click(id)) return; // NEKO:S14d\n                if (id == -1) {\n                    if (checkDiscard(true)) {')
x.after(U, '        listView.setOnItemClickListener((view, position, x, y) -> {\n', '            ' + ON + 'tap(position)) return; // NEKO:S14e\n')
x.after(U, '        listView.setOnItemLongClickListener((view, position) -> {\n', '            ' + ON + 'longPress(position)) return true; // NEKO:S14f\n')
x.sub(U, 'userCell.setTag(position);\n', 'userCell.setTag(position); if (nekoMembers != null) nekoMembers.bound(userCell, position); // NEKO:S14g\n', 2)
x.after(U, '    public boolean onBackPressed(boolean invoked) {\n', '        ' + ON + 'isOn()) return invoked && !nekoMembers.close(); // NEKO:S14h\n')
# contacts
x.sub(C, '        actionMode.addItemWithWidth(delete, R.drawable.msg_delete, dp(54), getString(R.string.Delete));\n', '        ' + H + 'contactsBefore(actionMode); // NEKO:S15\n        actionMode.addItemWithWidth(delete, R.drawable.msg_delete, dp(45), getString(R.string.Delete)); ' + H + 'contactsAfter(actionMode); // NEKO:S15b\n')
x.sub(C, '            public void onItemClick(int id) {\n                if (id == -1) {\n                    if (simpleActionBar.isActionModeShowed()) {', '            public void onItemClick(int id) {\n                if (' + H + 'contactsClick(ContactsActivity.this, id, listView.getAdapter(), selectedContacts, () -> updateSelectedCount(true), ContactsActivity.this::hideActionMode)) return; // NEKO:S15c\n                if (id == -1) {\n                    if (simpleActionBar.isActionModeShowed()) {')
x.sub(C, '        simpleActionBar.setActionModeCount(selectedContacts.size(), updateAnimated);\n    }\n', '        updateSelectedCount(updateAnimated);\n    }\n\n    private void updateSelectedCount(boolean animated) { // NEKO:S15d\n        simpleActionBar.setActionModeCount(selectedContacts.size(), animated);\n        ' + H + 'contactsCount(simpleActionBar.createActionMode(), selectedContacts.size());\n    }\n')
x.finish()
