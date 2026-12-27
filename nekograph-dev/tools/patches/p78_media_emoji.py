"""Next photo, other players, round video size, emoji size and packs, pinching text."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/'
V, C, A, E, P = U + 'ui/PhotoViewer.java', U + 'ui/ChatActivity.java', U + 'messenger/AndroidUtilities.java', U + 'messenger/Emoji.java', U + 'ui/Components/EmojiView.java'
H = 'org.nekograph.Hook.'
x.sub(V, 'DownloadController.AUTODOWNLOAD_TYPE_PHOTO) != 0;', 'DownloadController.AUTODOWNLOAD_TYPE_PHOTO) != 0 && ' + H + 'loadsNextPhoto(); // NEKO:MO1', 2)
x.sub(V, '            preparePlayer(videoUrises, uri, true, false, currentMessageObject != null', '            if (' + H + 'playsOutside(currentMessageObject, parentActivity)) return; // NEKO:MO2\n            preparePlayer(videoUrises, uri, true, false, currentMessageObject != null', 1)
x.sub(C, '            } else if (message.isVideo() || message.type == MessageObject.TYPE_PHOTO || message.type == MessageObject.TYPE_TEXT', '            } else if (' + H + 'playsOutside(message, getParentActivity())) { // NEKO:MO3\n            } else if (message.isVideo() || message.type == MessageObject.TYPE_PHOTO || message.type == MessageObject.TYPE_TEXT', 1)
x.sub(A, 'roundMessageSize = (int) (getMinTabletSide() * 0.6f);', 'roundMessageSize = (int) (getMinTabletSide() * ' + H + 'roundVideoShare()); // NEKO:MO4', 1)
x.sub(A, 'roundMessageSize = (int) (Math.min(displaySize.x, displaySize.y) * 0.6f);', 'roundMessageSize = (int) (Math.min(displaySize.x, displaySize.y) * ' + H + 'roundVideoShare()); // NEKO:MO5', 1)
x.sub(E, 'size = Math.abs(fontMetrics.descent) + Math.abs(fontMetrics.ascent);', 'size = ' + H + 'emojiSize(Math.abs(fontMetrics.descent) + Math.abs(fontMetrics.ascent)); // NEKO:MO6', 2)
s = x.load(P); a = s.index('public void processEmoji(boolean updateEmojipacks)'); b = s.index('if (!allowAnimatedEmoji) {', a)
x.files[P] = s[:b] + 'if (!allowAnimatedEmoji || ' + H + 'hidesEmojiPacks()) { // NEKO:MO7' + s[b + len('if (!allowAnimatedEmoji) {'):]
s = x.load(C); a = s.index('        chatListView = new ChatListRecyclerView(context, themeDelegate) {'); b = s.index('\n        };', a) + len('\n        };')
x.files[C] = s[:b] + '\n        chatListView.addOnItemTouchListener(' + H + 'textPinch(this)); // NEKO:MO8' + s[b:]
x.finish()
