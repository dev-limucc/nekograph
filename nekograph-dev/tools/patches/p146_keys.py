"""The keys of a code: MaterialGlass, sizes of Android's lock screen, background from the theme."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/ui/Components/PasscodeView.java'
G = 'org.nekograph.design.glass.GlassKeys'
x.before(P, "        passcodeTextView.setText(isAppLock() ? LocaleController.getString(R.string.AppLocked) : title);\n",
         f"        backgroundDrawable = {G}.look(this, backgroundFrameLayout, numbersFrameLayout, backgroundDrawable, () -> glassBitmap, () -> passwordEditText2.length()); // NEKO:GC88\n")
x.after(P, "        int buttonSize = dp(BUTTON_SIZE);\n", f"        if ({G}.works()) {{ sizeBetweenNumbersX = sizeBetweenNumbersY = dp({G}.GAP); buttonSize = dp({G}.SIZE); }} // NEKO:GC89\n")
x.after(P, "                    glassFactory.invalidateAllLinkedViews();\n", f"                    {G}.changed(numbersFrameLayout); // NEKO:GC90\n")
x.after(P, "    private void checkTitle() {\n", f"        {G}.changed(numbersFrameLayout); // NEKO:GC91\n")
x.finish()
