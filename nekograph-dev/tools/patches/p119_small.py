"""Inline bot for posts on X, notifications in the colour of the theme."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
x.sub(J + 'ui/Adapters/MentionsAdapter.java', '//            searchForStickers(text.trim(), false);\n            searchForContextBot(null, null);\n', '//            searchForStickers(text.trim(), false);\n            searchForContextBot(usernameOnly || !needBotContext ? null : org.nekograph.feature.message.ChatHabits.botFor(text), text.trim()); // NEKO:LB1\n')
N = J + 'messenger/NotificationsController.java'
x.sub(N, '                    .setColor(0xff11acfa);\n', '                    .setColor(org.nekograph.feature.notify.Notices.color()); // NEKO:NT40\n')
x.sub(N, '                    .setColor(0xff11acfa)\n', '                    .setColor(org.nekograph.feature.notify.Notices.color()) // NEKO:NT40\n')
x.finish()
