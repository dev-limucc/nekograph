"""Sharing into a chat closes the open chats only when the user wants it."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java', """                args.putBoolean("scrollToTopOnResume", true);
                if (!AndroidUtilities.isTablet()) {
                    NotificationCenter.getInstance(account)""", """                args.putBoolean("scrollToTopOnResume", true);
                if (!AndroidUtilities.isTablet() && org.nekograph.feature.message.ChatHabits.closeShared.on()) { // NEKO:XS16
                    NotificationCenter.getInstance(account)""")
x.finish()
