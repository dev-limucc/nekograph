"""Dates in chats always have the year, as in Telegraph."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java', '|| !checkYear && Math.abs(System.currentTimeMillis() - date) < 31536000000L) {\n                return getInstance().getChatDate().format(date);', '|| !checkYear && !org.nekograph.Hook.CHAT_DATE_YEAR && Math.abs(System.currentTimeMillis() - date) < 31536000000L) { // NEKO:C5\n                return getInstance().getChatDate().format(date);')
x.finish()
