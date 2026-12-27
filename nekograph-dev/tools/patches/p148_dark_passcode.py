"""The page of a new passcode in dark mode: light status bar icons, and the strip under it in the colour of the page."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/ui/'
x.sub(P + 'ActionBar/BaseFragment.java', 'if (hasForceLightStatusBar() && !Theme.getCurrentTheme().isDark()) {', 'if (hasForceLightStatusBar() && !Theme.isCurrentThemeDark()) { // NEKO:SC91')
x.before(P + 'PasscodeActivity.java', '    public boolean hasForceLightStatusBar() {\n', '    public int getNavigationBarColor() { return type == TYPE_MANAGE_CODE_SETTINGS ? super.getNavigationBarColor() : getThemedColor(Theme.key_windowBackgroundWhite); } // NEKO:SC92\n    @Override\n')
x.finish()
