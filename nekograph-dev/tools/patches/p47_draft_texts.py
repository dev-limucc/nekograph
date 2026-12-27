"""Draft texts as the fourth tab of the emoji panel; icons instead of words for the tabs, four words do not fit."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/ui/Components/'
E = J + 'EmojiView.java'
x.after(E, '    private Drawable[] tabIcons;\n', '    private org.nekograph.feature.drafts.DraftsView draftTexts; // NEKO:DT1\n')
x.after(E, '            allTabs.add(stickersTabHolder);\n', '            if (needGif && fragment instanceof ChatActivity) { draftTexts = org.nekograph.Hook.draftTexts((ChatActivity) fragment, () -> delegate.onSearchOpenClose(1)); Tab drafts = new Tab(); drafts.type = 3; drafts.view = draftTexts; allTabs.add(drafts); tabIcons = java.util.Arrays.copyOf(tabIcons, 4); tabIcons[3] = Theme.createEmojiIconSelectorDrawable(context, R.drawable.neko_tab_text, glassDesign ? getGlassIconColor(0.4f) : getThemedColor(Theme.key_chat_emojiPanelBackspace), glassDesign ? getGlassIconColor(0.8f) : getThemedColor(Theme.key_chat_emojiPanelIconSelected)); } // NEKO:DT2\n')
x.sub(E, """            }  if (allTabs.get(i).type == TAB_STICKERS && allowStickers) {
                currentTabs.add(allTabs.get(i));
            }
""", """            }  if (allTabs.get(i).type == TAB_STICKERS && allowStickers) {
                currentTabs.add(allTabs.get(i));
            }
            if (allTabs.get(i).type == 3 && allowEmoji && allowStickers && allowGifs) currentTabs.add(allTabs.get(i)); // NEKO:DT3
""", 1)
x.after(E, '        public Drawable getPageIconDrawable(int position) {\n', '            if (draftTexts != null) return tabIcons[currentTabs.get(position).type]; // NEKO:DT4\n')
x.after(E, '        public CharSequence getPageTitle(int position) {\n', '            if (position == 3) return getString(R.string.NekoDrafts); // NEKO:DT5\n')
x.after(E, '                    showBackspaceButton(position == 0, true);\n', '                    if (draftTexts != null) { if (position == 3) showBackspaceButton(true, true); draftTexts.settings.setVisibility(position == 3 ? VISIBLE : GONE); } // NEKO:DT6\n')
x.after(E, '                bottomTabContainer.addView(stickerSettingsButton, LayoutHelper.createFrame(48, 48, Gravity.BOTTOM | Gravity.RIGHT, 2, 0, 2, 0));\n', '                org.nekograph.Hook.draftSettings(draftTexts, bottomTabContainer, stickerSettingsButton); // NEKO:DT7\n')
x.after(E, '    public void setBlurredBackgroundDrawableFactory(BlurredBackgroundDrawableViewFactory factory) {\n', '        if (draftTexts != null) draftTexts.settings.setBackground(factory.create(draftTexts.settings).setColorProvider(BlurredBackgroundProviderImpl.emojiViewButton(resourcesProvider)).setRadius(dp(18)).setPadding(dp(6))); // NEKO:DT8\n')
x.before(E, '    public void switchToGifRecent() {\n', '    public void switchToDrafts() { if (draftTexts != null && currentTabs.size() > 3) pager.setCurrentItem(3, false); } // NEKO:DT9\n\n')
x.after(E, '    public void closeSearch(boolean animated, long scrollToSet) {\n', '        if (draftTexts != null) draftTexts.closeSearch(); // NEKO:DT10\n')
x.before(J + 'ChatActivityEnterView.java', '        emojiButton.setOnClickListener(v -> {\n', '        emojiButton.setOnLongClickListener(v -> !emojiButton.isFormatMode() && !emojiButtonRestricted && !dictTrashShown() && org.nekograph.Hook.openDrafts(this)); // NEKO:DT11\n')
x.finish()
