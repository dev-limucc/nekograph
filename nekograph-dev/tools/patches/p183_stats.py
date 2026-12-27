"""Statistics and the online tracker: an emptied chat forgets how far its topics were loaded, and the statuses that Telegram asks for by itself are news too."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/messenger/'

# ---- as MessagesStorage.overwriteChannel does it; a row that says "the first message is here" would stay true for ever
S = M + 'MessagesStorage.java'
for pad, anchor in (
        (24, 'database.executeFast("DELETE FROM messages_topics WHERE uid = " + did + " AND mid != " + last_mid_i + " AND mid != " + last_mid).stepThis().dispose();\n'),
        (16, 'database.executeFast("DELETE FROM widget_heights WHERE uid = " + did).stepThis().dispose();\n                database.executeFast("DELETE FROM messages_topics WHERE uid = " + did).stepThis().dispose();\n')):
    x.after(S, anchor, ' ' * pad + 'database.executeFast("DELETE FROM messages_holes_topics WHERE uid = " + did).stepThis().dispose(); // NEKO:RL1\n')

# ---- they are written straight into the users, without an update
x.before(M + 'ContactsController.java', '                            toDbUser.status = status.status;\n',
         '                            org.nekograph.feature.people.PersonEvents.told(currentAccount, status.user_id, user, status.status); // NEKO:RL2\n')
x.finish()
