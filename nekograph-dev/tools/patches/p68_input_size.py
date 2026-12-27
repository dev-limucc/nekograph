"""Text size of the message field."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java', 'messageEditText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);', 'messageEditText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, org.nekograph.Hook.inputSize()); // NEKO:IS1', 1)
x.finish()
