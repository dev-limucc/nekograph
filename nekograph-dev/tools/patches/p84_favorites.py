"""Favourite emojis: their rows and tab before the recent ones, hold to add or remove."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'
E = UI + 'Components/EmojiView.java'
T = UI + 'Components/EmojiTabsStrip.java'
C = UI + 'ContentPreviewViewer.java'
F = 'org.nekograph.feature.emoji.FavoriteEmojis'

# rows
x.before(E, '        private int trendingHeaderRow = -1;\n        private int trendingRow = -1;\n        private int firstTrendingRow',
         '        private final org.nekograph.feature.emoji.FavoriteRows favorites = new org.nekograph.feature.emoji.FavoriteRows(this::notifyDataSetChanged); // NEKO:FE2\n')
x.after(E, '                recentlyUsedHeaderRow = -1;\n            }\n            ArrayList<String> recent = getRecentEmoji();\n',
        '            itemCount = favorites.add(itemCount, recentlyUsedHeaderRow >= 0, !recent.isEmpty(), allowAnimatedEmoji, rowHashCodes); recentlyUsedHeaderRow = favorites.recentHeader; if (emojiTabs != null) emojiTabs.showFavorites(favorites.header >= 0); // NEKO:FE3\n')
x.sub(E, 'position == trendingHeaderRow || position == recentlyUsedHeaderRow) {',
      'position == trendingHeaderRow || position == recentlyUsedHeaderRow || position == favorites.header) { // NEKO:FE4')
x.sub(E, '                        position == emojiAdapter.recentlyUsedHeaderRow ||\n',
      '                        position == emojiAdapter.recentlyUsedHeaderRow || position == emojiAdapter.favorites.header || // NEKO:FE5\n')
x.sub(E, '                        cell.setText(getString(R.string.RecentlyUsed), 0);\n                    } else if (index >= emojiTitles.length) {',
      '                        cell.setText(getString(R.string.RecentlyUsed), 0);\n                    } else if (position == favorites.header) { cell.setText(getString(R.string.FavoriteStickers), 0); // NEKO:FE6\n                    } else if (index >= emojiTitles.length) {')
x.sub(E, '                    int count = getRecentEmoji().size();\n                    if (position < count) {\n                        coloredCode = code = getRecentEmoji().get(position);',
      '                    position -= favorites.rows(); // NEKO:FE7\n                    int count = getRecentEmoji().size();\n                    if (position < count) {\n                        coloredCode = code = position < 0 ? favorites.at(imageView.position) : getRecentEmoji().get(position); // NEKO:FE8')

# tab
x.after(E, '            if (tab >= 0) {\n                emojiTabs.select(', 'emojiAdapter.favorites.contains(position) ? EmojiTabsStrip.FAVORITES : ')
x.sub(E, 'EmojiTabsStrip.FAVORITES : tab);', 'EmojiTabsStrip.FAVORITES : tab); // NEKO:FE9')
x.sub(E, '                if (index == 0) {\n                    position = needEmojiSearch ? 1 : 0;',
      '                if (index <= 0) {\n                    position = emojiAdapter.favorites.start(index == EmojiTabsStrip.FAVORITES, needEmojiSearch ? 1 : 0); // NEKO:FE10')
x.sub(E, '            int count = getRecentEmoji().size() + (needEmojiSearch ? 1 : 0) + (emojiAdapter.trendingHeaderRow >= 0 ? 3 : 0);',
      '            int count = emojiAdapter.sectionToPosition.get(0); // NEKO:FE11')

# hold
x.sub(E, '                if (viewEmoji.isRecent) {\n                    RecyclerListView.ViewHolder',
      '                if (viewEmoji.isRecent && !' + F + '.shown.on()) { // NEKO:FE12\n                    RecyclerListView.ViewHolder')
x.after(E, '                        colorPickerView.setEmoji(toCheck);\n',
        '                        emojiAdapter.favorites.press(colorPickerView.getSelection()); // NEKO:FE13\n')
x.sub(E, '                        emojiGridView.clearTouchesFor(view);\n                        return true;\n                    }\n                }\n            }\n            return false;\n',
      '                        emojiGridView.clearTouchesFor(view);\n                        return true;\n                    }\n                    if (' + F + '.hold(view, (String) viewEmoji.getTag())) { emojiGridView.clearTouchesFor(view); return true; } // NEKO:FE14\n                }\n            }\n            return false;\n')
x.after(E, '                        colorPickerView.onTouchMove((int) x);\n',
        '                        emojiAdapter.favorites.move(colorPickerView.getSelection()); // NEKO:FE15\n')
x.sub(E, '                        String code = (String) emojiTouchedView.getTag();\n                        if (!emojiTouchedView.isRecent) {',
      '                        String code = (String) emojiTouchedView.getTag();\n                        if (emojiAdapter.favorites.held()) ' + F + '.hold(this, code, color); else // NEKO:FE16\n                        if (!emojiTouchedView.isRecent) {')

# strip
x.before(T, '    private int packsIndexStart;\n', '''    public static final int FAVORITES = -1; // NEKO:FE17
    private EmojiTabButton favoritesTab;
    private int before;

    public void addFavorites(Runnable onHold, Runnable onRecentHold) {
        contentView.addView(favoritesTab = new EmojiTabButton(getContext(), R.drawable.emoji_tabs_faves, false, false), 0);
        favoritesTab.setContentDescription(LocaleController.getString(R.string.FavoriteStickers));
        favoritesTab.id = (long) "favorites".hashCode();
        favoritesTab.setVisibility(View.GONE);
        favoritesTab.setOnLongClickListener(v -> { onHold.run(); return true; });
        recentTab.setOnLongClickListener(v -> { onRecentHold.run(); return true; });
        packsIndexStart++;
        selectT = selected = before = 1;
        updateClickListeners();
    }

    public void showFavorites(boolean show) {
        if (favoritesTab == null || show == (favoritesTab.getVisibility() == View.VISIBLE)) return;
        favoritesTab.setVisibility(show ? View.VISIBLE : View.GONE);
        contentView.requestLayout();
    }

''')
x.sub(T, 'if (child == recentTab && !recentIsShown ||', 'if (child == favoritesTab && child.getVisibility() == GONE || child == recentTab && !recentIsShown || /* NEKO:FE18 */')
x.sub(T, '                int width = getPaddingLeft() + getPaddingRight() - (int)',
      '                int width = (favoritesTab == null || favoritesTab.getVisibility() == VISIBLE ? 0 : -AndroidUtilities.dp(30 + 3)) /* NEKO:FE19 */ + getPaddingLeft() + getPaddingRight() - (int)')
x.sub(T, 'Math.abs(selectT - (1 + (giftsTab', 'Math.abs(selectT - (/* NEKO:FE20 */ before + 1 + (giftsTab')
x.sub(T, 'getChildBounds(1, rect);', 'getChildBounds(before + 1, rect); // NEKO:FE21')
x.sub(T, '!show && selected == 0 || show && selected == 1', '!show && selected == before || show && selected == before + 1 /* NEKO:FE22 */')
x.sub(T, 'for (int i = 0, j = 0; i < contentView.getChildCount(); ++i, ++j) {', 'for (int i = 0, j = -before; i < contentView.getChildCount(); ++i, ++j) { // NEKO:FE23', 2)
x.sub(T, '        if (!recentIsShown || toggleEmojiStickersTab != null) {\n            index =', '        if (index != FAVORITES && (!recentIsShown || toggleEmojiStickersTab != null)) { // NEKO:FE24\n            index =')
x.sub(T, 'emojiTabs.show(selected == 1 || forceTabsShow, animated);', 'emojiTabs.show(selected == before + 1 || forceTabsShow, animated); // NEKO:FE25')
x.sub(T, '            if (selected >= 2) {', '            if (selected >= before + 2) { // NEKO:FE26')
x.sub(T, 'if (emojiTabs != null && selected == 1 && index >= 1', 'if (emojiTabs != null && selected == before + 1 /* NEKO:FE27 */ && index >= 1')
x.sub(T, '            recentTab.updateColor();\n', '            recentTab.updateColor(); if (favoritesTab != null) favoritesTab.updateColor(); // NEKO:FE28\n')
s = x.load(E).replace('\r\n', '\n')
i = s.index('        emojiTabs = new EmojiTabsStrip(')
end = s[i:s.index('        };\n', i)][-90:] + '        };\n'
x.after(E, end, '        if (needAnimatedEmoji) emojiTabs.addFavorites(() -> ' + F + '.menu(getContext(), fragment), () -> { if (delegate != null) delegate.onClearEmojiRecent(); }); // NEKO:FE29\n')

# animated emojis
x.after(C, '                    icons.add(R.drawable.msg_delete);\n                    actions.add(4);\n                }\n                final boolean inFavs = MediaDataController.getInstance(currentAccount).isStickerInFavorites(currentDocument);\n',
        '                if (' + F + '.shown.on() && MessageObject.isAnimatedEmoji(currentDocument)) { final boolean favorite = ' + F + '.has(currentDocument); items.add(LocaleController.getString(favorite ? R.string.DeleteFromFavorites : R.string.AddToFavorites)); icons.add(favorite ? R.drawable.msg_unfave : R.drawable.msg_fave); actions.add(6); } // NEKO:FE30\n')
x.sub(C, '                    } else if (action == 4) {\n                        delegate.removeFromRecent(currentDocument);\n',
      '                    } else if (action == 6) { ' + F + '.toggle(currentDocument); // NEKO:FE31\n                    } else if (action == 4) {\n                        delegate.removeFromRecent(currentDocument);\n')
x.finish()
