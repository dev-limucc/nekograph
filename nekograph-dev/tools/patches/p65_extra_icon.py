"""A search button in the header of every chat without a call button."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
a = '                if (showSearchAsIcon || showAudioCallAsIcon || UserObject.isBotForumWithEditableTopics(currentUser)) {\n'
b = '                if (searchIconItem != null && !showAudioCallAsIcon && (threadMessageId == 0 && !UserObject.isReplyUser(currentUser) || threadMessageObject != null && threadMessageObject.getRepliesCount() == 0)) showSearchAsIcon |= org.nekograph.Hook.searchIcon(ChatActivity.this); // NEKO:XI1\n'
x.sub('TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java', a, b + a, 1)
x.finish()
