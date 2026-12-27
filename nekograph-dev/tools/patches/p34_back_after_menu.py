"""A hold menu that is already closed must not take the next Back."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java', '        } else if (filterOptions != null) {\n            if (invoked) {', '        } else if (filterOptions != null && filterOptions.isShown()) { // NEKO:BK1\n            if (invoked) {')
x.finish()
