"""The mark of mutual contacts in lists of people; secret chats nobody asked for can be refused."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
x.sub(J + 'ui/Adapters/ContactsAdapter.java', "                userCell.setData(user, null, null, 0);\n", "                userCell.setData(user, null, null, org.nekograph.Hook.mutual(user)); // NEKO:PM20\n")
x.sub(J + 'ui/Components/SharedMediaLayout.java', "                userCell.setData(user, null, null, 0, position != chatInfo.participants.participants.size() - 1);\n", "                userCell.setData(user, null, null, org.nekograph.Hook.mutual(user), position != chatInfo.participants.participants.size() - 1); // NEKO:PM21\n")
x.sub(J + 'ui/ProfileActivity.java', "                        userCell.setData(user, null, null, 0, position != membersEndRow - 1);\n", "                        userCell.setData(user, null, null, org.nekograph.Hook.mutual(user), position != membersEndRow - 1); // NEKO:PM22\n")
x.after(J + 'messenger/SecretChatHelper.java', "        if (newChat instanceof TLRPC.TL_encryptedChatRequested && existingChat == null) {\n", "            if (org.nekograph.Hook.refusesSecretChats()) return; // NEKO:SC90\n")
x.finish()
