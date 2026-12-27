"""The member list of a group: a filter, and more members while scrolling."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
F = 'TMessagesProj/src/main/java/org/telegram/ui/ChatUsersActivity.java'
K = 'org.nekograph.feature.people.MemberFilter'
x.after(F, '    private org.nekograph.feature.select.MemberSelection nekoMembers; // NEKO:S14\n', f'    private {K} nekoFilter; // NEKO:MF1\n')
x.before(F, '''        FrameLayout progressLayout = new FrameLayout(context);
        flickerLoadingView = ''', f'''        if (nekoMembers != null && type == TYPE_USERS) {{ // NEKO:MF2
            nekoFilter = nekoMembers.filter = new {K}(this, chatId, java.util.Arrays.asList(participants, contacts, bots), java.util.Arrays.asList(participantsMap, contactsMap, botsMap), () -> loadingUsers, () -> {{
                updateRows();
                listViewAdapter.notifyDataSetChanged();
            }}, () -> loadChatParticipants(0, 200));
            nekoFilter.add(simpleActionBar.createMenu());
        }}

''')
x.after(F, '                if (nekoMembers != null && nekoMembers.click(id)) return; // NEKO:S14d\n', '                if (nekoFilter != null && nekoFilter.click(id)) return; // NEKO:MF3\n')
x.after(F, '''        currentChat = getMessagesController().getChat(chatId);
        if (currentChat == null) {
            return;
        }
''', '        if (nekoFilter != null) nekoFilter.sort(); // NEKO:MF4\n')
x.before(F, '        req.filter.q = "";\n        req.offset = offset;\n', '        if (nekoFilter != null) req.filter = nekoFilter.server(req.filter); // NEKO:MF5\n')
x.sub(F, '''                public void onScrolled(RecyclerView recyclerView, int dx, int dy) {

                }''', '''                public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                    if (nekoFilter != null && recyclerView.getAdapter() == listViewAdapter) nekoFilter.scrolled(recyclerView); // NEKO:MF6
                }''')

M = 'org.nekograph.feature.message.MemberMenu'
x.sub(F, """            ItemOptions.makeOptions(this, view)
                .setScrimViewBackground(listView.getClipBackground(view))
                .addIf(!isChannel, R.drawable.msg_message,""", f"""            {M}.invitedBy(this, participant, {M}.promotedBy(this, participant, ItemOptions.makeOptions(this, view) // NEKO:MP5
                .setScrimViewBackground(listView.getClipBackground(view))
                .addText({M}.head(user, date), 13)
                .addIf(!isChannel, R.drawable.msg_message,""")
x.sub(F, """() -> org.nekograph.Hook.memberUsername(this, peerId)) // NEKO:MM6
                .addIf(allowSetAdmin,""", """() -> org.nekograph.Hook.memberUsername(this, peerId))) // NEKO:MM6 // NEKO:MP6
                .addIf(allowSetAdmin,""")
x.sub(F, """                        BulletinFactory.createRemoveFromChatBulletin(this, user, currentChat.title).show();
                    }
                })
                .setMinWidth(190)
                .show();
        } else {
""", """                        BulletinFactory.createRemoveFromChatBulletin(this, user, currentChat.title).show();
                    }
                }))
                .setMinWidth(190)
                .show();
        } else {
""")

# contacts: sorting only under the dots, title and empty text of the chosen kind
C, A, V = ('TMessagesProj/src/main/java/org/telegram/ui/' + n for n in ('ContactsActivity.java', 'Adapters/ContactsAdapter.java', 'Components/ContactsEmptyView.java'))
x.sub(C, 'sortItem.setShown(listViewAdapter != null && !listViewAdapter.isEmpty(), true);', 'sortItem.setShown(false, false); // NEKO:OC6')
x.sub(C, 'nekoFilter.ask(ContactsActivity.this, () -> listViewAdapter.setSortType(sortByName ? 1 : 2, true));', 'nekoFilter.ask(ContactsActivity.this, simpleActionBar::setTitle, () -> listViewAdapter.setSortType(sortByName ? 1 : 2, true));')
x.after(A, '    public void onBindViewHolder(int section, int position, RecyclerView.ViewHolder holder) {\n', '        nekoFilter.bound(holder.itemView); // NEKO:OC7\n')
x.before(V, '    public void setColors() {\n', """    public void nekoFiltered(boolean filtered) { // NEKO:OC8
        titleTextView.setText(getString(filtered ? R.string.NekoPfNobody : R.string.NoContactsYet3));
        subtitleTextView.setVisibility(filtered ? GONE : VISIBLE);
        button.setVisibility(filtered ? GONE : VISIBLE);
    }

""")
x.finish()
