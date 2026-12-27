"""Our name whatever the server sends; no "send later" tips in Special forward."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
x.after(J + 'messenger/LocaleController.java', '    private String getStringV2(String key, @StringRes int stringRes, String fallback) {\n', '        if (org.nekograph.Hook.ownName(stringRes) != stringRes) return ApplicationLoader.applicationContext.getString(org.nekograph.Hook.ownName(stringRes)); // NEKO:NM1\n')
x.after(J + 'ui/ChatActivity.java', '    private void showScheduledHint() {\n', '        if (org.nekograph.Hook.plainBubbles(this)) return; // NEKO:SF4\n')
x.after(J + 'ui/ChatActivity.java', '    private void showScheduledOrNoSoundHint() {\n', '        if (org.nekograph.Hook.plainBubbles(this)) return; // NEKO:SF5\n')
x.finish()
