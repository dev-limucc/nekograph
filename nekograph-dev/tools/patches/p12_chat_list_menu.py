"""M3: bar icons and three-dot menu of the chat list come from our item set."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); D = 'TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java'; H = 'org.nekograph.Hook.'
x.before(D, '        final boolean isCurrentThemeDark;\n        if (resourceProvider != null) {\n            isCurrentThemeDark = resourceProvider.isDark();\n', '        if (' + H + 'mainMenu(this, io, optionsItem)) return; // NEKO:C1\n')
x.before(D, '        FragmentFloatingButton.setAnimatedVisibility(optionsItem, factor);\n', '        ' + H + 'mainBarVisibility(actionBar, factor); // NEKO:C2\n')
x.sub(D, '        final float factor0 = SharedConfig.passcodeHash.isEmpty() ? 0 : 1;\n', '        final float factor0 = SharedConfig.passcodeHash.isEmpty() || ' + H + 'hasMainBar(actionBar) ? 0 : 1; // NEKO:C3\n')
x.after(D, '    public void onResume() {\n        super.onResume();\n        listViewTick();\n', '        ' + H + 'mainBarResumed(actionBar); // NEKO:C4\n')
x.finish()
