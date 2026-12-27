"""The list behind the round buttons is seen in them; the bar under the start page follows a dark theme."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/ui/'
x.sub(J + 'DialogsActivity.java', "            scrollableViewNoiseSuppressor.setupRenderNodes(iBlur3Positions, hasBottomBlur ? 2 : 1);\n", "            hasBottomBlur = org.nekograph.design.glass.GlassFab.seen(iBlur3PositionMainTabs, hasBottomBlur, fragmentView, floatingButton3); // NEKO:GC61\n            scrollableViewNoiseSuppressor.setupRenderNodes(iBlur3Positions, hasBottomBlur ? 2 : 1);\n")
x.sub(J + "IntroActivity.java", "        switchLanguageTextView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));\n        startMessagingButton.setTextColor", "        if (fromTheme && getParentActivity() instanceof LaunchActivity) ((LaunchActivity) getParentActivity()).checkSystemBarColors(true, true, true); // NEKO:GC62\n        switchLanguageTextView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));\n        startMessagingButton.setTextColor")
x.finish()
