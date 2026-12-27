"""The official entries of the chat menu can be ordered and hidden."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
B = 'TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarMenuItem.java'
C = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
x.after(B, '    private HashMap<Integer, Item> lazyMap;\n', '    public Utilities.Callback<java.util.List<Item>> nekoBefore; // NEKO:HM1\n')
x.after(B, '    void layoutLazyItems() {\n        if (lazyList == null) {\n            return;\n        }\n', '        if (nekoBefore != null) nekoBefore.run(lazyList); // NEKO:HM2\n')
x.sub(C, '    private void updatePinnedMessageView(boolean animated) {\n', '    public void updatePinnedMessageView(boolean animated) { // NEKO:HM3\n', 1)
x.finish()
