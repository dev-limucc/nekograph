"""Holding the Contacts tab: online contacts, changes, special contacts and the tracker come first, as in Telegraph."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.before('TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java', "        o.add(R.drawable.msg_contact_add, getString(R.string.NewContact), () -> {\n", "        org.nekograph.feature.chatlist.MainMenu.addPeople(this, o, anchor); // NEKO:QL2\n")
x.finish()
