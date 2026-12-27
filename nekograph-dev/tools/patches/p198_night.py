"""What misses a change between light and dark because it is not on the page at that moment, or takes its colours only once."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'

# ---- the attach menu is a window of its own kind, kept by the chat between two uses
x.sub(P + 'ui/Components/AttachSheetDialog.java', '''        if (!AndroidUtilities.isSafeToShow(getContext())) {
            return;
        }
        super.show();
''', '''        if (!AndroidUtilities.isSafeToShow(getContext())) {
            return;
        }
        org.nekograph.Hook.sheetOpens(container); // NEKO:LG15
        super.show();
''')
# ---- the emoji panel is taken out of the page each time it closes
F = P + 'ui/Components/ChatActivityEnterView.java'
x.before(F, '        emojiView.shouldDrawStickerSettings = true;\n', '        org.nekograph.Hook.sheetOpens(emojiView); // NEKO:LG16\n')
x.after(F, '''    private void attachEmojiView() {
        if (emojiView.getParent() == null) {
''', '            org.nekograph.Hook.sheetOpens(emojiView); // NEKO:LG16\n')
# ---- a page that is not shown is taken out: the bottom tabs, the tabs of a search and of many sheets
V = P + 'ui/Components/ViewPagerFixed.java'
x.sub(V, '''                viewsByType.remove(viewTypes[index]);
            }
            if (v.getParent() != null) {
''', '''                viewsByType.remove(viewTypes[index]);
            }
            org.nekograph.Hook.sheetOpens(v); // NEKO:LG18
            if (v.getParent() != null) {
''')
x.sub(V, '''                    viewsByType.remove(viewTypes[index]);
                }
                v.setTranslationX(''', '''                    viewsByType.remove(viewTypes[index]);
                }
                org.nekograph.Hook.sheetOpens(v); // NEKO:LG18
                v.setTranslationX(''')
x.after(P + 'ui/ViewPagerActivity.java', '''                final View fragmentView = fragment.getFragmentView();
                AndroidUtilities.removeFromParent(fragmentView);
''', '                org.nekograph.Hook.tabComes(fragment); // NEKO:LG19\n')
# ---- the answers of a question and the bar above a chat: glass has its own colour of the text
x.sub(P + 'ui/ActionBar/ThemeBind.java', '''                    if (tv.getTextColors().isStateful()) return; // replaced by a state list since
                    final int current = tv.getCurrentTextColor();
''', '''                    if (tv.getTextColors().isStateful()) return; // replaced by a state list since
                    final int current = org.nekograph.design.glass.GlassChoice.asked(tv); // NEKO:LG20
''')
# ---- the arrow of a row in a menu, whose icon and text do change
x.after(P + 'ui/ActionBar/ActionBarMenuSubItem.java', '''            imageView.setColorFilter(appliedIconFilter = new PorterDuffColorFilter(this.iconColor = iconColor, this.iconColorMode = mode));
            iconColorSet = true;
''', '            if (rightIcon != null) rightIcon.setColorFilter(iconColor, PorterDuff.Mode.MULTIPLY); // NEKO:LG21\n')
# ---- the buttons inside a bubble
R = P + 'messenger/RichMessageLayout.java'
x.after(R, '''        private final Theme.IvButtonColors styleKeys;
        private final int maxWidth;
''', '        private int nekoTheme = Theme.getThemeGenerationId(); // NEKO:LG17\n')
x.after(R, '''        public void draw(Canvas canvas) {
            final float s = getPressScale();
''', '            if (nekoTheme != Theme.getThemeGenerationId()) { nekoTheme = Theme.getThemeGenerationId(); updateColors(); } // NEKO:LG17\n')
# ---- sun and moon on the start page lead to the themes of the other buttons, not to two fixed ones
x.sub(P + 'ui/IntroActivity.java', '''            String dayThemeName = "Blue";
            String nightThemeName = "Night";

            Theme.ThemeInfo themeInfo;
            boolean toDark;
            if (toDark = !Theme.isCurrentThemeDark()) {
                themeInfo = Theme.getTheme(nightThemeName);
            } else {
                themeInfo = Theme.getTheme(dayThemeName);
            }
''', '''            final Theme.ThemeInfo themeInfo = org.nekograph.feature.account.AccountTheme.other(); // NEKO:LG23
            final boolean toDark = themeInfo.isDark();
''')
# ---- these ask whether it is dark, and mean the theme of the day also in the night
for path, n in (('ActionBar/ActionBarLayout', 2), ('Charts/view_data/LegendSignatureView', 1), ('Components/BottomPagesView', 1), ('Components/MapPlaceholderDrawable', 1), ('IntroActivity', 3), ('WallpapersListActivity', 1), ('WebviewActivity', 1)):
    x.sub(f'{P}ui/{path}.java', 'Theme.getCurrentTheme().isDark()', 'Theme.isCurrentThemeDark() /* NEKO:LG22 */', n)
x.finish()
