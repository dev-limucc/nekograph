"""The chosen tab of the attach panel, the emoji panel and shared media has the light of the folder pill, as in Telegram iOS."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/Components/'
x.after(U + 'glass/GlassTabView.java', "            canvas.scale(s, s, tmpRectF.centerX(), tmpRectF.centerY());\n            canvas.drawRoundRect(tmpRectF, r, r, paintCounterBackground);\n", "            org.nekograph.design.glass.GlassRim.light(canvas, tmpRectF, alpha); // NEKO:GC71\n")
x.after(U + 'PagerSlidingTabStrip.java', "                canvas.drawRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.rectTmp.height() / 2f, AndroidUtilities.rectTmp.height() / 2f, rectPaint);\n", "                org.nekograph.design.glass.GlassRim.light(canvas, AndroidUtilities.rectTmp, 1); // NEKO:GC72\n")
x.finish()
