"""The buttons of the glass header under a finger."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java'
x.sub(A, "            glassDrawableBack.draw(canvas);\n", "            if (!org.nekograph.design.glass.GlassMelt.header(canvas, glassDrawableBack, this, backButtonImageView)) glassDrawableBack.draw(canvas); // NEKO:GC39\n")
x.sub(A, "            glassDrawableMenu.draw(canvas);\n", "            if (!org.nekograph.design.glass.GlassMelt.header(canvas, glassDrawableMenu, this, menu)) glassDrawableMenu.draw(canvas); // NEKO:GC40\n")
x.finish()
