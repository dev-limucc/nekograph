"""A reused service text is read out with its new words."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatActionCell.java', '        customText = text;\n        if (customText != null) {', '        customText = text;\n        accessibilityText = null; // NEKO:XS15\n        if (customText != null) {')
x.finish()
