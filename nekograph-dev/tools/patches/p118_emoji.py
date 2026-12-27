"""Emoji drawn with a font of the user."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/messenger/Emoji.java', '                    bitmap = emojiPack.getEmoji(page, page2);\n', '                    bitmap = org.nekograph.feature.general.Fonts.emoji(EmojiData.data[page][page2]); // NEKO:MO9\n                    if (bitmap == null) bitmap = emojiPack.getEmoji(page, page2);\n')
x.finish()
