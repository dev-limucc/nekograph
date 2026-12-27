"""The colour sheet also works without an eyedropper."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/Paint/ColorPickerBottomSheet.java', '        if (!pipetteDelegate.isPipetteAvailable()) {\n', '        if (/* NEKO:PT9 */ pipetteDelegate == null || !pipetteDelegate.isPipetteAvailable()) {\n', 1)
x.finish()
