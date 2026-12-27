"""The title of the chat list is the open tab; snow or fireworks around it."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); U = 'TMessagesProj/src/main/java/org/telegram/ui/'
D = U + 'DialogsActivity.java'
x.sub(D, '                actionBar.setTitle(ssb, statusDrawable);\n', '                actionBar.setTitle(org.nekograph.Hook.listTitle(currentAccount), statusDrawable); // NEKO:H1\n')
x.after(D, '    private void showScrollbars(boolean show) {\n', '        if (show && statusDrawable != null && filterTabsView != null) org.nekograph.Hook.listTitleChanged(actionBar, statusDrawable, currentAccount, filterTabsView.getCurrentTabId()); // NEKO:H2\n')
x.after(D, '        org.nekograph.Hook.mainBarResumed(actionBar); // NEKO:C4\n', '        if (statusDrawable != null && filterTabsView != null) org.nekograph.Hook.listTitleChanged(actionBar, statusDrawable, currentAccount, filterTabsView.getCurrentTabId()); // NEKO:H4\n')
x.before(U + 'ActionBar/ActionBar.java', '        if (clip) {\n            canvas.restore();\n        }\n        return result;\n    }\n\n    @Override\n    public void setTranslationY', '        if (supportsHolidayImage && !titleOverlayShown && child == titlesContainer) org.nekograph.Hook.titleEffect(this, canvas); // NEKO:H3\n')
x.finish()
