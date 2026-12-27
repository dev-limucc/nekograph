"""The built-in themes of Telegraph among those of Telegram: in the list, for the night, previewed, exported. The themes themselves are in design/BuiltInThemes."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch

p = Patch(sys.argv[1])
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'
THEME = UI + 'ActionBar/Theme.java'; PAGE = UI + 'ThemeActivity.java'
OWN = 'org.nekograph.design.BuiltInThemes.'; FILE = 'org.nekograph.feature.general.ThemeFile.'

# ---- in the list of all themes, behind those of the user: one of theirs with the same name goes first
p.before(THEME, '        sortThemes();\n\n        ThemeInfo applyingTheme = null;\n', f'''        for (int a = 0; a < {OWN}COUNT; a++) {{ // NEKO:TH1
            final ThemeInfo own = new ThemeInfo();
            {OWN}fill(own, a);
            if (themesDict.containsKey(own.getKey())) continue;
            own.loadWallpapers(themeConfig);
            themes.add(own);
            themesDict.put(own.getKey(), own);
        }}
''')
p.before(THEME, '            return info != null ? info.title : name;\n', f'''            final String own = {OWN}name(this); // NEKO:TH2
            if (own != null) return own;
''')
p.after(THEME, '''            } else if ("Blue".equals(name) || "Arctic Blue".equals(name) || "Day".equals(name)) {
                isDark = LIGHT;
''', f'''            }} else if (assetName != null) {{ // NEKO:TH3
                isDark = {OWN}isDark(this) ? DARK : LIGHT;
''')
# ---- one order in all lists
p.sub(THEME, '''        Collections.sort(themes, (o1, o2) -> {
            if (o1.pathToFile == null && o1.assetName == null) {
                return -1;
            } else if (o2.pathToFile == null && o2.assetName == null) {
                return 1;
            }
            return o1.name.compareTo(o2.name);
        });
''', '''        Collections.sort(themes, org.nekograph.design.BuiltInThemes::compare); // NEKO:TH6
''')
p.sub(PAGE, '                if (themeInfo.isLight() || themeInfo.info != null && themeInfo.info.document == null) {\n', f'                if ((themeInfo.pathToFile == null || {OWN}isMaterial(themeInfo)) && !themeInfo.isDark() || themeInfo.info != null && themeInfo.info.document == null) {{ // NEKO:TH7 a light one from a file can be that of the night\n')
p.sub(PAGE, '            if (themeInfo.pathToFile != null) {\n                darkThemes.add(themeInfo);\n', f'            if (themeInfo.pathToFile != null && !{OWN}isMaterial(themeInfo)) {{ // NEKO:TH6\n                darkThemes.add(themeInfo);\n')
p.sub(PAGE, '        Collections.sort(defaultThemes, (o1, o2) -> Integer.compare(o1.sortIndex, o2.sortIndex));\n', '        Collections.sort(defaultThemes, org.nekograph.design.BuiltInThemes::compare); // NEKO:TH6\n')
# ---- a light theme for the night, and Graphite for the day, are put on in the evening and in the morning
p.sub(THEME, '            if (currentTheme != currentNightTheme && (currentTheme == null || ', f'            if (currentTheme != currentNightTheme && (currentTheme == null || {OWN}isPair(currentTheme, currentNightTheme) /* NEKO:TH8 */ || ')
p.sub(THEME, '            if (dayTheme != null && dayTheme.isDark() && ', f'            if (dayTheme != null && dayTheme.isDark() && !{OWN}isDark(dayTheme) /* NEKO:TH8 */ && ')
p.sub(THEME, '            if (currentTheme != dayTheme && (currentTheme == null || ', f'            if (currentTheme != dayTheme && (currentTheme == null || {OWN}isPair(currentTheme, dayTheme) /* NEKO:TH8 */ || ')
# ---- the menu of a theme: its preview comes first; an exported one stays in the folder of the app too
p.sub(PAGE, '''            builder.setItems(items, icons, (dialog, which) -> {
                if (getParentActivity() == null) {
                    return;
                }
''', f'''            builder.setItems({FILE}withPreview(items), {FILE}withPreview(icons), (dialog, row) -> {{ // NEKO:TH9
                final int which = row - 1;
                if (getParentActivity() == null) {{
                    return;
                }}
                if (which < 0) {{
                    {FILE}preview(ThemeActivity.this, themeInfo);
                    return;
                }}
''')
p.after(PAGE, '''                        if (!AndroidUtilities.copyFile(currentFile, finalFile)) {
                            return;
                        }
''', f'''                        {FILE}keep(getParentActivity(), finalFile); // NEKO:TH10
''')
# ---- a theme of the list is put on from its preview as it is; only one from outside is copied into the app. The button for day and night knows it then, as it does when a card is tapped
PREVIEW = UI + 'ThemePreviewActivity.java'
p.sub(PREVIEW, '''                    Theme.clearPreviousTheme();
                    Theme.applyTheme(applyingTheme, nightTheme);
                    parentLayout.rebuildAllFragmentViews(false, false);
                } else {
                    parentLayout.rebuildAllFragmentViews(false, false);
                    Theme.applyThemeFile(''', f'''                    {FILE}apply(applyingTheme, nightTheme); // NEKO:TH11
                    parentLayout.rebuildAllFragmentViews(false, false);
                }} else if ({FILE}isInstalled(applyingTheme)) {{ // NEKO:TH11
                    {FILE}apply(applyingTheme, nightTheme);
                    parentLayout.rebuildAllFragmentViews(false, false);
                }} else {{
                    parentLayout.rebuildAllFragmentViews(false, false);
                    Theme.applyThemeFile(''')
# ---- who goes back from a look has the theme from before: also after one with accents, and after a dark one was chosen by hand at night. The editor of accents stays as it is
p.after(THEME, '    private static boolean isInNigthMode;\n', '    private static boolean nekoLook; // NEKO:TH13\n')
p.before(THEME, '        previousTheme = getCurrentTheme();\n        hasPreviousTheme = true;\n', '''        nekoLook = !accent || nekoLook && previousTheme != null; // NEKO:TH13
        if (nekoLook && previousTheme == null) isInNigthMode = currentTheme != getCurrentTheme() && (currentTheme == currentNightTheme || isInNigthMode);
''')
p.sub(THEME, '        } else if (!isApplyingAccent) {\n            applyTheme(previousTheme, true, false, false);\n', '        } else if (!isApplyingAccent || nekoLook) { // NEKO:TH13\n            applyTheme(previousTheme, true, false, false);\n')
# ---- the page of a look can be closed without its own buttons, when the account changes: until the next start no chosen theme would be kept then, and no night would come
p.before(PREVIEW, '        super.onFragmentDestroy();\n        checkBlur(null);\n', '        if (screenType == SCREEN_TYPE_PREVIEW) Theme.applyPreviousTheme(); // NEKO:TH15\n')
# ---- the mark of the chosen theme is white, also on a light card
p.before(UI + 'Cells/ThemesHorizontalListCell.java', '                inDrawable.setBounds(x + AndroidUtilities.dp(6), AndroidUtilities.dp(22), ', f'                {OWN}mark(themeInfo, button); // NEKO:TH14\n')
p.sub(PREVIEW, 'editor.putString("lastDayTheme", applyingTheme.getKey());', 'editor.putString(applyingTheme.isDark() ? "lastDarkTheme" : "lastDayTheme", applyingTheme.getKey()); // NEKO:TH11')
# ---- a theme that says how a pressed sign of the title bar looks means the bar of the selected chats too, as in Telegraph
p.after(THEME, '        fallbackKeys.put(key_actionBarTabSelector, key_actionBarDefaultSelector);\n', '        fallbackKeys.put(key_actionBarActionModeDefaultSelector, key_actionBarDefaultSelector); // NEKO:TH16\n')
p.finish()
