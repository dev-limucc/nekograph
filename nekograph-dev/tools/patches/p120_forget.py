"""What happens when a code of ours is forgotten."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
F = 'TMessagesProj/src/main/java/org/telegram/ui/PasscodeActivity.java'
x.sub(F, 'LocaleController.getString(R.string.PasscodeReinstallNotice)));\n        firstPassword', 'LocaleController.getString(forgetInfo())));\n        firstPassword')
x.sub(F, '    protected boolean storeCode(String code, int type) { return false; } // NEKO:VG5\n', '    protected boolean storeCode(String code, int type) { return false; } // NEKO:VG5\n    protected int forgetInfo() { return R.string.PasscodeReinstallNotice; } // NEKO:VG76\n')
x.finish()
