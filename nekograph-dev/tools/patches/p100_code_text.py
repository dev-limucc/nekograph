"""The page for a new passcode says what the code is for."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/PasscodeActivity.java'
x.sub(A, 'LocaleController.getString(currentPasswordType == SharedConfig.PASSCODE_TYPE_PIN ? R.string.CreatePasscodeInfoPIN : R.string.CreatePasscodeInfoPassword)', 'LocaleController.getString(codeInfo(currentPasswordType == SharedConfig.PASSCODE_TYPE_PIN))', 2)
x.after(A, '    protected boolean hasCode() { return !SharedConfig.passcodeHash.isEmpty(); } // NEKO:VG5\n', '    protected int codeInfo(boolean pin) { return pin ? R.string.CreatePasscodeInfoPIN : R.string.CreatePasscodeInfoPassword; } // NEKO:VG5b\n')
x.finish()
