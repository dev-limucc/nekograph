"""What people change or do goes to our recorder."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java'
E = 'org.nekograph.feature.people.PersonEvents'
x.after(M, '            TLRPC.Update baseUpdate = updates.get(c);\n', f'            {E}.update(currentAccount, baseUpdate); // NEKO:PE1\n')
x.sub(M, """                users.put(user.id, user);
                if (user.id == getUserConfig().getClientUserId()) {""", f"""                {E}.changed(currentAccount, oldUser, user); // NEKO:PE2
                users.put(user.id, user);
                if (user.id == getUserConfig().getClientUserId()) {{""")
C = 'TMessagesProj/src/main/java/org/telegram/ui/ContactsActivity.java'
O = 'org.nekograph.feature.people.OnlineContacts'
x.sub(C, '            sortByName = SharedConfig.sortContactsByName;\n', f'            sortByName = SharedConfig.sortContactsByName && !{O}.only(this); // NEKO:OC1\n')
x.sub(C, '            simpleActionBar.setTitle(getString(R.string.Contacts));\n', f'            simpleActionBar.setTitle(getString({O}.only(this) ? R.string.NekoOnlineContacts : R.string.Contacts)); // NEKO:OC2\n')
x.sub(C, 'sortItem.setShown(listViewAdapter != null && !listViewAdapter.isEmpty(), true);', f'sortItem.setShown(listViewAdapter != null && !listViewAdapter.isEmpty() && !{O}.only(this), true); // NEKO:OC3')
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Adapters/ContactsAdapter.java', """        if (onlineContacts == null) {
            return;
        }
""", f"""        if (onlineContacts == null) {{
            return;
        }}
        onlineContacts = {O}.filter(fragment, onlineContacts); // NEKO:OC4
""")
x.after('TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java', '    public void onResume() {\n        super.onResume();\n', '        org.nekograph.feature.people.SpecialNotice.hide(currentAccount, dialog_id); // NEKO:PE3\n')
x.finish()
