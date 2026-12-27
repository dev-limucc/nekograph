"""Plus and send under a finger, camera button after the plus, glass for every menu over a page."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/Components/'
G = 'org.nekograph.design.glass.'
F = U + 'FragmentFloatingButton.java'
x.sub(F, f'            final float over = isSubButton ? {G}GlassMelt.over(this, animatorButtonVisible.getValue(), factor) : -1; if (over >= 0) {{ setAdditionalTranslationY(over); setClickable(factor >= 0.99f); return; }} // NEKO:GC29\n', f'            if ({G}GlassMelt.floating(this, animatorButtonVisible.getValue(), factor, this::setAdditionalTranslationY)) {{ setClickable(factor >= 0.99f); return; }} // NEKO:GC29\n')
x.sub(F, f'            {G}GlassRim.set(this, true, SIZE); // NEKO:GC22\n', '')
x.after(F, '                setBackground(themedBackground = Theme.createSimpleSelectorCircleDrawable(dp(48), color, pressedColor));\n            }\n', f'            {G}GlassRim.face(this, color); // NEKO:GC22\n')
x.after(U + 'ChatActivityEnterView.java', '        sendButtonContainer.addView(sendButton, LayoutHelper.createFrame(100, DEFAULT_HEIGHT, Gravity.RIGHT | Gravity.BOTTOM));\n', f'        {G}GlassPress.still(sendButton); // NEKO:GC36\n')
x.before(U + 'ItemOptions.java', '        if (menuGlassColors != null) {\n            setMenuGlassLook(menuGlassColors);\n', f'        if (menuGlassColors == null) {G}GlassMenu.popup(this, resourcesProvider); // NEKO:GC37\n')
x.finish()
