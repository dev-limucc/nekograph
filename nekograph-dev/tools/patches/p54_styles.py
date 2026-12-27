"""Bubble shapes and tick styles."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/ui/ActionBar/MessageDrawable.java'
T = 'TMessagesProj/src/main/java/org/telegram/ui/ActionBar/Theme.java'
K = '        newRad = org.nekograph.Hook.bubbleKey(newRad); // NEKO:%s\n'
x.sub(M, '            newRad = dp(SharedConfig.bubbleRadius);\n        }\n', '            newRad = dp(SharedConfig.bubbleRadius);\n        }\n' + K % 'BB1', 1)
x.after(M, '        int newRad = dp(SharedConfig.bubbleRadius);\n', K % 'BB2')
x.before(M, '        if (transitionDrawable == null) {\n', '        if (nekoShape != (nekoShape = org.nekograph.Hook.bubbleKey(0))) transitionDrawable = null; // NEKO:BB3\n')
x.before(M, '    public Drawable getTransitionDrawable(int color) {\n', '    private int nekoShape; // NEKO:BB6\n')
x.after(M, 'int top, boolean drawFullBottom, boolean drawFullTop, boolean customPaint) {\n', '        if (overrideRoundRadius == 0 && overrideRounding <= 0 && currentType != TYPE_PREVIEW && org.nekograph.Hook.bubble(path, bounds, isOut, currentType == TYPE_MEDIA, isTopNear, isBottomNear || botButtonsBottom, rad, nearRad)) return; // NEKO:BB4\n')
x.sub(M, 'drawFullBottom, drawFullTop, true);\n        }\n        return path;', 'drawFullBottom, drawFullTop, true);\n        }\n        path.setFillType(Path.FillType.WINDING); // NEKO:BB5\n        return path;', 1)
x.after(T, '            chat_msgStickerHalfCheckDrawable = resources.getDrawable(R.drawable.msg_halfcheck_s).mutate();\n', '            org.nekograph.Hook.chatTicks(); // NEKO:TK1\n')
x.after(T, '            dialogs_halfCheckDrawable = resources.getDrawable(R.drawable.list_halfcheck);\n', '            org.nekograph.Hook.listTicks(); // NEKO:TK2\n')
x.finish()
