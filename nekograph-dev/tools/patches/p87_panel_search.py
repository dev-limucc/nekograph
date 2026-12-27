"""The search button of the emoji panel is shown, but not on the page of the draft texts."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
E = 'TMessagesProj/src/main/java/org/telegram/ui/Components/EmojiView.java'
x.after(E, '            bottomTabContainer.addView(searchButton, LayoutHelper.createFrame(48, 48, Gravity.BOTTOM | Gravity.LEFT, 2, 0, 2, 0));\n', '            if (needSearch) searchButton.setVisibility(View.VISIBLE); // NEKO:DT12\n')
x.sub(E, 'draftTexts.setShown(position == 3); } // NEKO:DT6', 'draftTexts.setShown(position == 3); if (needEmojiSearch) searchButton.setVisibility(position == 3 ? View.GONE : View.VISIBLE); } // NEKO:DT6', 1)
x.finish()
