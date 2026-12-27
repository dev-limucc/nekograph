"""The pages of a pro theme instead of the color editor. usage: p189_theme_page.py <app> [--check]"""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
p = Patch(sys.argv[1])
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'
THEME = UI + 'ActionBar/Theme.java'
EDITOR = 'new ThemeEditorView().show(getParentActivity(), themeInfo)'
# "Edit" in the menu of a theme
p.sub(UI + 'ThemeActivity.java', '                        ' + EDITOR + ';\n', '                        org.nekograph.feature.general.ProTheme.edit(ThemeActivity.this, themeInfo, () -> ' + EDITOR + '); // NEKO:TJ1\n')
# Telegram writes the whole file of a theme anew
p.before(THEME, '        FileOutputStream stream = null;\n        try {\n            stream = new FileOutputStream(themeInfo.pathToFile);\n', '        result.insert(0, org.nekograph.feature.general.ProTheme.lines(themeInfo.pathToFile)); // NEKO:TJ2\n')
# a new theme that does not go to the cloud
p.after(THEME, '    public static ThemeInfo createNewTheme(String name) {\n', '''        return createNewTheme(name, true); // NEKO:TJ3
    }

    /** upload: Telegram's cloud gets it too. */
    public static ThemeInfo createNewTheme(String name, boolean upload) { // NEKO:TJ3
''')
p.sub(THEME, '        saveCurrentTheme(newTheme, true, true, false);\n        return newTheme;\n', '        saveCurrentTheme(newTheme, upload, true, false); // NEKO:TJ3\n        return newTheme;\n')
# other colors for a theme: seen at once when it is in use
p.before(THEME, '    private static void checkIsDark(SparseIntArray colors, Theme.ThemeInfo info) {\n', '''    /** Other colors for this theme, not yet in its file. The background is loaded anew only when one of its colors changes. */
    public static void setColors(ThemeInfo theme, SparseIntArray colors) { // NEKO:TJ4
        theme.isDark = ThemeInfo.UNKNOWN;
        checkIsDark(colors, theme);
        if (theme != currentTheme) return;
        boolean same = true;
        for (int key : new int[]{key_chat_wallpaper, key_chat_wallpaper_gradient_to1, key_chat_wallpaper_gradient_to2, key_chat_wallpaper_gradient_to3}) {
            same &= colors.get(key) == currentColors.get(key);
        }
        currentColorsNoAccent = colors.clone();
        themedWallpaperFileOffset = colors.get(key_wallpaperFileOffset, -1);
        refreshThemeColors(false, same);
    }

''')
# a gradient color of 0 is none, not black
p.sub(THEME, '            if (key != key_chat_outBubble && colors.indexOfKey(key) < 0) {\n', '            if (key != key_chat_outBubble && colors.get(key) == 0) { // NEKO:TJ6\n')
# the small picture of a pro theme has a badge
LIST = UI + 'Cells/ThemesHorizontalListCell.java'
p.after(THEME, '        public boolean previewParsed;\n', '        public boolean nekoPro; // NEKO:TJ5\n')
p.after(LIST, '            boolean finished = false;\n            File file = new File(themeInfo.pathToFile);\n', '            themeInfo.nekoPro = org.nekograph.feature.general.ProTheme.isPro(themeInfo.pathToFile); // NEKO:TJ5\n')
p.after(LIST, '                    optionsDrawable.draw(canvas);\n                }\n', '                if (themeInfo.nekoPro) org.nekograph.feature.general.ProTheme.badge(canvas, rect, hasWhiteBackground ? 0xffb3b3b3 : 0xffffffff); // NEKO:TJ5\n')
p.finish()
