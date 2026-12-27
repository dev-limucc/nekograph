"""Reset and the two link tools while a message is edited; the draft tab can hand its text to them."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/ui/'
x.sub(J + 'ChatActivity.java', '            if (messageObjectToEdit != null) {\n                fieldPanelShown = 1;\n', '            org.nekograph.Hook.editTools(this, chatActivityEnterTopView, messageObjectToEdit != null); // NEKO:LT1\n            if (messageObjectToEdit != null) {\n                fieldPanelShown = 1;\n', 1)
x.sub(J + 'Components/EmojiView.java', 'public void switchToDrafts() { if (draftTexts != null && currentTabs.size() > 3) pager.setCurrentItem(3, false); }', 'public void switchToDrafts(java.util.function.Consumer<CharSequence> take) { if (draftTexts != null && currentTabs.size() > 3) { pager.setCurrentItem(3, false); draftTexts.setTake(take); } }', 1)
x.sub(J + 'Components/EmojiView.java', 'draftTexts.settings.setVisibility(position == 3 ? VISIBLE : GONE);', 'draftTexts.setShown(position == 3);', 1)
x.finish()
