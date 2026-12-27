"""Light of glass on the small notices and on the chosen tab of shared media, as in Telegram iOS; colours stay Telegram's."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/Components/'
x.sub(U + 'ScrollSlidingTextTabStrip.java', "            selectorDrawable.draw(canvas);\n", "            org.nekograph.design.glass.GlassTabs.pill(canvas, selectorDrawable); // NEKO:GC73\n")
x.after(U + 'Bulletin.java', "                    canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), alpha, Canvas.ALL_SAVE_FLAG);\n                }\n                background.draw(canvas);\n", "                if (canHaveGlassBackground()) org.nekograph.design.glass.GlassRim.notice(canvas, background); // NEKO:GC74\n")
x.after(U + 'Bulletin.java', "            } else {\n                background.draw(canvas);\n", "                if (canHaveGlassBackground()) org.nekograph.design.glass.GlassRim.notice(canvas, background); // NEKO:GC75\n")
x.finish()
