"""Quality and size of sent photos, no themes set by the other side."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/'
H = 'org.nekograph.Hook.'
x.sub(U + 'messenger/AndroidUtilities.java', '                photoSize = 1280;\n            }\n            return photoSize;', '                photoSize = 1280;\n            }\n            return ' + H + 'photoSide(); // NEKO:QU1', 1)
x.sub(U + 'messenger/MediaController.java', 'highQuality ? 99 : 87, false, 101, 101);', 'highQuality ? 99 : ' + H + 'photoQuality(), false, 101, 101); // NEKO:QU2', 1)
x.sub(U + 'messenger/SendMessagesHelper.java', 'AndroidUtilities.getPhotoSize(highQuality), true, 80, false, 101, 101);', 'AndroidUtilities.getPhotoSize(highQuality), true, ' + H + 'photoQuality(), false, 101, 101); // NEKO:QU3', 1)
a = '        public boolean isThemeChangeAvailable(boolean canEdit) {\n'
x.sub(U + 'ui/ChatActivity.java', a, a + '            if (' + H + 'noUserThemes()) return false; // NEKO:QU4\n', 1)
x.finish()
