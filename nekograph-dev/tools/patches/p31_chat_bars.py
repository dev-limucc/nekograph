"""Bars of recent chats and group members at the top of a chat."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); C = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
x.after(C, '    private ChatActivityTopPanelLayout topPanelLayout;\n', '    private org.nekograph.feature.chatbar.ChatBars nekoBars; // NEKO:CB0\n')
x.after(C, '        contentView.addView(topPanelLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));\n', '        if (nekoBars != null) nekoBars.destroy(); nekoBars = org.nekograph.Hook.chatBars(this, contentView, themeDelegate, glassBackgroundDrawableFactory, () -> { checkUi_topPanelLayoutVisibility(); checkUi_topPanelLayoutWidth(); }); // NEKO:CB1\n')
x.after(C, '            topPanelLayout.setTranslationY(ty - dp(5) - getTopicTabsSideSize(TopicsTabsView.Position.TOP) * getHashtagTabsShownT());\n        }\n', '        if (nekoBars != null) nekoBars.move(ty - dp(5)); // NEKO:CB2\n')
x.sub(C, '''        final float factor = 1f - animatorHideTopPanelByEmojiKeyboardExpanded.getFloatValue();
        topPanelLayout.setAlpha(factor);
''', '''        final float factor = (1f - animatorHideTopPanelByEmojiKeyboardExpanded.getFloatValue()) * (nekoBars != null ? nekoBars.panelAlpha() : 1f); // NEKO:CB3
        topPanelLayout.setAlpha(factor);
''')
x.sub(C, '            topPanelLayout.setPadding(dp(7) + (int) sideMenu, dp(7), dp(7), dp(7));\n', '''            final int nekoLeft = nekoBars != null && sideMenu == 0 ? nekoBars.roomLeft() : 0; // NEKO:CB4
            topPanelLayout.setPadding(dp(7) + (int) sideMenu + nekoLeft, dp(7), dp(7) + (nekoBars != null ? nekoBars.roomRight() : 0), dp(7)); // NEKO:CB5
''')
x.after(C, '        public void onSearchCollapse() {\n            searching = false;\n', '            if (nekoBars != null) nekoBars.setSearching(false); // NEKO:CB6\n')
x.after(C, '        public void onSearchExpand() {\n            searching = true;\n', '            if (nekoBars != null) nekoBars.setSearching(true); // NEKO:CB7\n')
x.after(C, '    public void onFragmentDestroy() {\n        AndroidUtilities.cancelRunOnUIThread(addToChatsOfferEnd); // [NEWS-ADD-CHATS]\n', '        if (nekoBars != null) nekoBars.destroy(); // NEKO:CB8\n')
x.after(C, '        if (topPanelLayout != null) {\n            topPanelLayout.updateColors();\n        }\n', '        if (nekoBars != null) nekoBars.updateColors(); // NEKO:CB9\n')
x.finish()
