"""Light of glass on the date over messages, as in Telegram iOS; its colour stays Telegram's."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.before('TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatActionCell.java', "        if (hasWalletActionLayout()) {\n            final float x = (getWidth() - walletActionLayout.getWidth()) / 2.0f;\n            final float y = getWalletActionTop();\n            walletActionRect.set(", "        if (currentMessageObject == null || currentMessageObject.isDateObject) org.nekograph.design.glass.GlassRim.pill(canvas, backgroundPath, (fromParent ? getAlpha() : 1) * floatingAlpha); // NEKO:GC70\n")
x.finish()
