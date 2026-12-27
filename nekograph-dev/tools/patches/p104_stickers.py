"""Size of stickers in a chat, number of recent stickers."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
F = 'org.nekograph.feature.message.'
x.before(J + 'ui/Cells/ChatMessageCell.java', '                    String filter;\n                    if (messageObject.isAnimatedEmoji() || messageObject.isDice()) {\n', f'                    maxHeight = maxWidth = {F}ChatLook.sticker(messageObject, maxWidth); // NEKO:XS10\n')
M = J + 'messenger/MediaDataController.java'
x.sub(M, '            maxCount = getMessagesController().maxRecentStickersCount;\n        }\n        if (recentStickers', f'            maxCount = {F}EmojiHabits.recent(getMessagesController().maxRecentStickersCount); // NEKO:XS11\n        }}\n        if (recentStickers')
x.sub(M, '                            maxCount = getMessagesController().maxRecentStickersCount;\n                        }\n                    }\n', f'                            maxCount = {F}EmojiHabits.recent(getMessagesController().maxRecentStickersCount); // NEKO:XS11\n                        }}\n                    }}\n')
x.finish()
