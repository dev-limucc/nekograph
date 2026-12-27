"""M2: Material colours follow the phone."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java', '        super.onResume();\n        WidgetMedia.onAppPaused(false);\n', '        org.nekograph.Hook.appResumed(); // NEKO:APP2\n')
x.finish()
