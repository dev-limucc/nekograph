"""The tab with the saved texts also while a message is edited, where Telegram hides stickers and GIFs."""
import sys
from patchlib import Patch
E = 'TMessagesProj/src/main/java/org/telegram/ui/Components/EmojiView.java'
p = Patch(sys.argv[1])
p.sub(E, 'type == 3 && allowEmoji && allowStickers && allowGifs)', 'type == 3 && allowEmoji)', 1)
p.sub(E, 'if (draftTexts != null) { if (position == 3) showBackspaceButton(true, true); draftTexts.setShown(position == 3); if (needEmojiSearch) searchButton.setVisibility(position == 3 ?', 'if (draftTexts != null) { if (isDrafts(position)) showBackspaceButton(true, true); draftTexts.setShown(isDrafts(position)); if (needEmojiSearch) searchButton.setVisibility(isDrafts(position) ?', 1)
p.sub(E, 'if (draftTexts != null && currentTabs.size() > 3) { pager.setCurrentItem(3, false); draftTexts.setTake(take); } }', 'if (isDrafts(currentTabs.size() - 1)) { pager.setCurrentItem(currentTabs.size() - 1, false); draftTexts.setTake(take); } }', 1)
p.sub(E, 'if (position == 3) return getString(R.string.NekoDrafts);', 'if (isDrafts(position)) return getString(R.string.NekoDrafts);', 1)
p.after(E, '        int newPage;\n        int currentItem = pager.getCurrentItem();\n', '        if (isDrafts(currentItem)) return; // NEKO:DT13\n', 1)
p.sub(E, 'if (currentPage == 0 || forceEmoji || currentTabs.size() == 1) {', 'if (currentPage == 0 || forceEmoji || currentTabs.size() == 1 || isDrafts(1)) { // NEKO:DT14', 1)
p.after(E, 'private org.nekograph.feature.drafts.DraftsView draftTexts; // NEKO:DT1\n', '    private boolean isDrafts(int position) { return draftTexts != null && position >= 0 && position < currentTabs.size() && currentTabs.get(position).type == 3; } // NEKO:DT15\n', 1)
p.finish()
