"""The line under the title of a page with messages of many chats."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAvatarContainer.java'
x.after(A, '        if (parentFragment.getChatMode() == ChatActivity.MODE_EDIT_BUSINESS_LINK) {\n            setSubtitle(BusinessLinksController.stripHttps(parentFragment.businessLink.link));\n            return;\n        }\n', '        if (org.nekograph.Hook.multiChatNote(parentFragment) != null) { setSubtitle(org.nekograph.Hook.multiChatNote(parentFragment)); getSubtitleTextView().setVisibility(VISIBLE); return; } // NEKO:M11\n')
x.finish()
