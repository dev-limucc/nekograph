"""Telegram's contacts page gets the people filter."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C, A = ('TMessagesProj/src/main/java/org/telegram/ui/' + n for n in ('ContactsActivity.java', 'Adapters/ContactsAdapter.java'))
O, F = 'org.nekograph.feature.people.OnlineContacts', 'org.nekograph.feature.people.ContactFilter'
x.sub(C, f'            sortByName = SharedConfig.sortContactsByName && !{O}.only(this); // NEKO:OC1\n', '            sortByName = SharedConfig.sortContactsByName;\n')
x.sub(C, f'getString({O}.only(this) ? R.string.NekoOnlineContacts : R.string.Contacts)); // NEKO:OC2', f'getString({F}.title(this))); // NEKO:OC2')
x.sub(C, f' && !{O}.only(this), true); // NEKO:OC3', ', true);')
x.before(C, '                } else if (id == sort_button) {\n', f'                }} else if (id == {F}.FILTER) {{ // NEKO:OC3\n                    listViewAdapter.nekoFilter.ask(ContactsActivity.this, () -> listViewAdapter.setSortType(sortByName ? 1 : 2, true));\n')
x.sub(A, f'onlineContacts = {O}.filter(fragment, onlineContacts); // NEKO:OC4', 'onlineContacts = nekoFilter.byTime(onlineContacts); // NEKO:OC4')
x.after(A, '    public boolean isEmptyWithMainTabs;\n', f'    public final {F} nekoFilter; // NEKO:OC5\n')
x.after(A, '        this.fragment = fragment;\n', f'        nekoFilter = new {F}(fragment, currentAccount); // NEKO:OC5\n')
x.sub(A, 'ContactsController.getInstance(currentAccount).usersSectionsDict', 'nekoFilter.sections()', 6)
x.sub(A, 'ContactsController.getInstance(currentAccount).sortedUsersSectionsArray', 'nekoFilter.letters()', 8)
P, U, M, G = ('TMessagesProj/src/main/java/org/telegram/' + n for n in ('ui/ProfileActivity.java', 'ui/ChatUsersActivity.java', 'messenger/MessagesController.java', 'ui/ContactsActivity.java'))
K = 'org.nekograph.feature.message.MemberMenu'
x.after(C, '            sortItem = menu.addItem(sort_button, sortByName ? R.drawable.msg_contacts_time : R.drawable.msg_contacts_name);\n', f'            {F}.add(menu, sortItem, sort_button); // NEKO:OC1\n')
x.sub(P, 'boolean result = (canEditAdmin || canEditTag || canRestrict || allowKick);', 'boolean result = true; // NEKO:MP1')
x.sub(P, '''            ItemOptions.makeOptions(this, view)
                    .setScrimViewBackground(bg)
                    .setLongPressSelectionEnabled(false)
''', f'''            {K}.invitedBy(this, participant, ItemOptions.makeOptions(this, view) // NEKO:MP2
                    .setScrimViewBackground(bg)
                    .setLongPressSelectionEnabled(false)
                    .addText({K}.head(user, participant.date), 13) // NEKO:MP3
''')
x.after(P, '() -> org.nekograph.Hook.memberUsername(this, user.id)) // NEKO:MM3\n', f'''                    .addIf({K}.promoter(this, participant) != null, R.drawable.msg_admin_add, formatString(R.string.EditAdminPromotedBy, UserObject.getUserName({K}.promoter(this, participant))), () -> presentFragment(ProfileActivity.of({K}.promoter(this, participant).id))) // NEKO:MP4
''')
x.sub(P, '''                        kickUser(selectedUser, participant);
                    })
                    .setMinWidth(190)
                    .show();''', '''                        kickUser(selectedUser, participant);
                    }))
                    .setMinWidth(190)
                    .show();''')
x.before(P, '        nameTextView.setPadding(0, AndroidUtilities.dp(6), 0, AndroidUtilities.dp(4));\n', '        nameTextView.setOnLongClickListener(v -> !isTopic && org.nekograph.feature.profile.FaceMenu.show(this, v, getDialogId())); // NEKO:PM9\n')
x.sub(M, '''            if (error != null) {
                return;
            }
            TLRPC.Updates updates = (TLRPC.Updates) response;
            processUpdates(updates, false);
            if (isChannel && !self) {''', '''            if (error != null) {
                org.nekograph.feature.people.RemoveMembers.failed(whenDone); // NEKO:RM1
                return;
            }
            TLRPC.Updates updates = (TLRPC.Updates) response;
            processUpdates(updates, false);
            if (isChannel && !self) {''')
x.finish()
