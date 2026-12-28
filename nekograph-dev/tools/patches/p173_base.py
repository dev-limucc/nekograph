"""The base of the settings and the general page. usage: p173_base.py <app> [--check]"""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
p = Patch(sys.argv[1])
MESSENGER = 'TMessagesProj/src/main/java/org/telegram/messenger/'
UI = 'TMessagesProj/src/main/java/org/telegram/ui/'
# a backup asks on the page in front, whatever opened it
p.sub(MESSENGER + 'AndroidUtilities.java', 'org.nekograph.settings.BackupFile.ask(f, fileName, activity, resourcesProvider)', 'org.nekograph.settings.BackupFile.ask(f, fileName)')
# the whole link: a search has its words behind the path
p.sub(UI + 'LinkManager.java', '        if (org.nekograph.Hook.settingsLink(segments) != null) { presentFragment(org.nekograph.Hook.settingsLink(segments)); return true; } // NEKO:SE3\n', '')
p.before(UI + 'LinkManager.java', '        if ("settings".equalsIgnoreCase(first))\n            return handleSettings(', '        if (org.nekograph.Hook.settingsLink(segments, uri)) return true; // NEKO:SE3\n')
# the Persian calendar: what compares years and days, the names of months, the formats, the page with the months of a chat
LOCALE = MESSENGER + 'LocaleController.java'
CALENDAR = 'org.nekograph.Hook.calendar(); // NEKO:RB1'
p.sub(LOCALE, 'Calendar.getInstance();', CALENDAR, 23)
p.sub(LOCALE, '            final String[] months = new String[]{\n', '            final String[] months = org.nekograph.Hook.months(new String[]{ // NEKO:RB2\n', 2)
p.sub(LOCALE, '                    LocaleController.getString(R.string.December)\n            };\n', '                    LocaleController.getString(R.string.December)\n            }); // NEKO:RB2\n', 2)
p.sub(LOCALE, '            formatter = FastDateFormat.getInstance(format, locale);\n        }\n        return formatter;\n', '            formatter = FastDateFormat.getInstance(format, locale);\n        }\n        return org.nekograph.Hook.dates(formatter); // NEKO:RB3\n')
p.sub(MESSENGER + 'MessageObject.java', 'Calendar rightNow = new GregorianCalendar();', 'Calendar rightNow = ' + CALENDAR, 2)
p.sub(UI + 'CalendarActivity.java', 'Calendar calendar = Calendar.getInstance();', 'Calendar calendar = ' + CALENDAR, 5)
p.sub(UI + 'CalendarActivity.java', 'daysInMonth = yearMonthObject.lengthOfMonth();', 'daysInMonth = org.nekograph.Hook.monthLength(year, monthInYear, yearMonthObject.lengthOfMonth()); // NEKO:RB4')
# its wheel of months has the names of the formats
for time in ('systemTime', 'currentTime'):
    WHEEL = '        final Calendar calendar = %s\n        calendar.setTimeInMillis(' + time + ');\n'
    p.sub(UI + 'Components/AlertsCreator.java', WHEEL % 'Calendar.getInstance();', WHEEL % CALENDAR)
# wheels of days: whether the year is written
ALERTS, NOW = UI + 'Components/AlertsCreator.java', 'Calendar.getInstance();'
p.sub(ALERTS, 'Calendar c = ' + NOW, 'Calendar c = ' + CALENDAR, 4)
CHECK = '\n\n        long systemTime = System.currentTimeMillis();\n        calendar.setTimeInMillis(systemTime);\n        int currentYear'
p.sub(ALERTS, 'Calendar calendar = ' + NOW + CHECK, 'Calendar calendar = ' + CALENDAR + CHECK)
p.sub(UI + 'GroupCallActivity.java', 'Calendar calendar = ' + NOW + '\n            calendar.setTimeInMillis(currentTime);\n            int currentYear', 'Calendar calendar = ' + CALENDAR + '\n            calendar.setTimeInMillis(currentTime);\n            int currentYear')
# wheels of days, months and years: a date in a chat, a birthday. The papers of the passport keep the usual ones.
FROM = '\n        calendar.setTimeInMillis(minDate);\n'
p.sub(ALERTS, 'Calendar calendar = ' + NOW + FROM, 'Calendar calendar = ' + CALENDAR + FROM, 2)
p.before(ALERTS, '        Calendar calendar = ' + CALENDAR + FROM + '        int minYear = calendar.get(Calendar.YEAR);\n        calendar.setTimeInMillis(System', '        org.nekograph.Hook.nameMonths(monthPicker); // NEKO:RB2\n')
p.sub(ALERTS, 'Calendar calendar = ' + NOW + '\n        int minYear = calendar.get(Calendar.YEAR) - 149;', 'Calendar calendar = ' + CALENDAR + '\n        int minYear = calendar.get(Calendar.YEAR) - 149;')
p.after(ALERTS, '        monthPicker.setOnScrollListener(onScrollListener);\n', '        org.nekograph.Hook.nameMonths(monthPicker); // NEKO:RB2\n')
for year, persian, times in (('2024', '1403', 1), ('yearPicker.getValue()', 'yearPicker.getValue()', 2)):
    LENGTH = 'YearMonth.of(' + year + ', 1 + monthPicker.getValue()).lengthOfMonth()'
    p.sub(ALERTS, 'dayPicker.setMaxValue(' + LENGTH + ');', 'dayPicker.setMaxValue(org.nekograph.Hook.monthLength(' + persian + ', monthPicker.getValue(), ' + LENGTH + ')); // NEKO:RB4', times)
p.sub(ALERTS, '        TL_account.TL_birthday currentBirthday,\n', '        TL_account.TL_birthday savedBirthday, // NEKO:RB1\n')
p.before(ALERTS, '        if (currentBirthday != null) {\n', '        final TL_account.TL_birthday currentBirthday = org.nekograph.Hook.birthdayShown(savedBirthday); // NEKO:RB1\n')
p.sub(ALERTS, 'whenSelectedBirthday.run(b);', 'whenSelectedBirthday.run(org.nekograph.Hook.birthdayChosen(b, savedBirthday)); // NEKO:RB1')
# and the card in a chat that suggests one
SUGGESTED = UI + 'Components/SuggestBirthdayActionLayout.java'
p.after(SUGGESTED, '        birthday = action.birthday;\n', '        final TL_account.TL_birthday shown = org.nekograph.Hook.birthdayShown(birthday); // NEKO:RB1\n')
for part, then in ('day', ', 11'), ('month - 1', ')'), ('year', ', 11'):
    p.sub(SUGGESTED, 'action.birthday.' + part + then, 'shown.' + part + ' /* NEKO:RB1 */' + then)
p.sub(SUGGESTED, 'return getString(months[month]);', 'return org.nekograph.Hook.month(month, getString(months[month])); // NEKO:RB2')
# faster upload: the connections of Premium
p.sub(MESSENGER + 'FileUploadOperation.java', 'uploadConnectionsCount = AccountInstance.getInstance(currentAccount).getUserConfig().isPremium() ?', 'uploadConnectionsCount = org.nekograph.Hook.fastUpload(AccountInstance.getInstance(currentAccount).getUserConfig().isPremium()) /* NEKO:RB5 */ ?')
# the quality of voice messages: the old recorder takes any rate, the new one only the best
MEDIA = MESSENGER + 'MediaController.java'
p.sub(MEDIA, '        if (shouldUseAudioRecorderV2(currentAccount)) {\n            startRecordingV2(', '        if (org.nekograph.Hook.newRecorder(shouldUseAudioRecorderV2(currentAccount))) { // NEKO:RB6\n            startRecordingV2(')
p.sub(MEDIA, '            AutoDeleteMediaTask.lockFile(recordingAudioFile);\n            try {\n                if (startRecord(', '            AutoDeleteMediaTask.lockFile(recordingAudioFile);\n            sampleRate = org.nekograph.Hook.voiceRate(); // NEKO:RB6\n            try {\n                if (startRecord(')
# streaming of MKV files and of all videos: for everybody, as in Telegraph
DATA = UI + 'DataSettingsActivity.java'
p.sub(DATA, '        if (BuildVars.DEBUG_VERSION) {\n            enableMkvRow = rowCount++;', '        if (org.nekograph.Hook.STREAM_ROWS) { // NEKO:RB7\n            enableMkvRow = rowCount++;')
for beta, name in (('Show MKV as Video', 'NekoStreamMkv'), ('Stream All Videos', 'NekoStreamAll')):
    p.sub(DATA, '"(beta only) ' + beta + '"', 'LocaleController.getString(R.string.' + name + ') /* NEKO:RB7 */')
# stories that save themselves
p.after(UI + 'Stories/PeerStoriesView.java', '        public void checkSendView() {\n', '            if (isActive && storyItem != null && allowScreenshots()) org.nekograph.Hook.storySeen(currentAccount, dialogId, storyItem); // NEKO:RB8\n')
# the login: where the code comes
p.after(UI + 'LoginActivity.java', '            if (currentType == AUTH_TYPE_FLASH_CALL) {\n                codeFieldContainer.setVisibility(GONE);\n            }\n', '            if (activityMode == MODE_LOGIN && currentType != AUTH_TYPE_FRAGMENT_SMS) org.nekograph.Hook.loginCodeView(this); // NEKO:RB9\n')
# the page transition of Telegram X: the lower page goes along, no round corners, a lighter shade, no shrinking page
LAYOUT = UI + 'ActionBar/ActionBarLayout.java'
p.after(LAYOUT, '                progress = value / containerView.getMeasuredWidth();\n            }\n', '            org.nekograph.Hook.pageUnder(containerViewBack, progress); // NEKO:RB10\n')
p.sub(LAYOUT, 'Build.VERSION_CODES.S && !isSheet && (translationX != 0 || overrideWidthOffset != -1)) {', 'Build.VERSION_CODES.S && !isSheet && (translationX != 0 || overrideWidthOffset != -1) && !org.nekograph.Hook.pageSlide()) { // NEKO:RB10')
p.sub(LAYOUT, 'MathUtils.clamp(widthOffset / (float) width, 0, 0.8f)', 'MathUtils.clamp(widthOffset / (float) width, 0, org.nekograph.Hook.pageSlide() ? 0.4f : 0.8f) /* NEKO:RB10 */')
p.sub(LAYOUT, '        return predictiveBackInProgress && predictiveBackHasProgress;\n', '        return predictiveBackInProgress && predictiveBackHasProgress && !org.nekograph.Hook.pageSlide(); // NEKO:RB10\n')
p.sub(LAYOUT, '"innerTranslationX", 0.0f).setDuration(duration)\n                );\n                if (newBackTransitions()) {\n', '"innerTranslationX", 0.0f).setDuration(duration)\n                );\n                if (newBackTransitions() || org.nekograph.Hook.pageSlide()) { // NEKO:RB10\n')
PROFILE = UI + 'ProfileActivity.java'
p.after(PROFILE, '        listView.setTranslationX(dp(48) - dp(48) * progress);\n', '        org.nekograph.Hook.profileSlide(listView, progress); // NEKO:RB11\n')
p.sub(PROFILE, '        animatorSet.setDuration(playProfileAnimation == 2 ? 250 : 180);\n', '        animatorSet.setDuration(playProfileAnimation == 2 ? 250 : org.nekograph.Hook.pageSlide() ? 360 : 180); // NEKO:RB11\n')
# the own number, once it is hidden: also not where a gift is moved
p.sub(UI + 'Stars/StarGiftSheet.java', 'if (self != null && !TextUtils.isEmpty(self.phone)) {', 'if (self != null && !TextUtils.isEmpty(self.phone) && org.nekograph.Hook.showMyNumber()) { // NEKO:RB12')
# all suggested people go at once, not only one by one
p.after(UI + 'DialogsActivity.java', "builder.setPositiveButton(LocaleController.getString(R.string.StickersRemove), (dialogInterface, i) -> getMediaDataController().removePeer(did));\n",
        '                builder.setNeutralButton(LocaleController.getString(R.string.PhotoEditorClearAll), (dialogInterface, i) -> org.nekograph.feature.chatlist.Suggestions.askClear(DialogsActivity.this)); // NEKO:RB13\n')
# a new theme: from which one, and in which colors
p.after(UI + 'ThemeActivity.java', '    private void createNewTheme() {\n        if (getParentActivity() == null) {\n            return;\n        }\n', '        if (org.nekograph.Hook.newTheme(this)) return; // NEKO:RB14\n')
# a background of its own for the chat list: the row, its page of wallpapers, the picture itself and what lies over it
THEME = UI + 'ThemeActivity.java'
p.after(THEME, '    private int backgroundRow;\n', '    private int listBackgroundRow; // NEKO:RB15\n')
p.after(THEME, '        backgroundRow = -1;\n', '        listBackgroundRow = -1; // NEKO:RB15\n')
p.after(THEME, '            backgroundRow = rowCount++;\n', '            listBackgroundRow = rowCount++; // NEKO:RB15\n')
p.after(THEME, '                presentFragment(new WallpapersListActivity(WallpapersListActivity.TYPE_ALL));\n', '            } else if (position == listBackgroundRow) { // NEKO:RB15\n                org.nekograph.feature.chatlist.ListBackground.open(this);\n')
p.sub(THEME, '                    if (position == backgroundRow) {\n', '                    if (position == backgroundRow || position == listBackgroundRow) { // NEKO:RB15\n')
p.sub(THEME, 'cell.setTextAndIcon(getString(R.string.ChangeChatBackground),', 'cell.setTextAndIcon(getString(position == listBackgroundRow ? R.string.NekoListBackgroundChange : R.string.ChangeChatBackground) /* NEKO:RB15 */,')
p.sub(THEME, 'position == backgroundRow || position == editThemeRow', 'position == backgroundRow || position == listBackgroundRow /* NEKO:RB15 */ || position == editThemeRow')
# the same page has the looks of a chat too, and its preview what falls behind the messages
LOOKS = 'org.nekograph.settings.LookRows.'
p.after(THEME, '    private int backgroundRow;\n', '    private int looksRow; // NEKO:RB19\n')
p.after(THEME, '        backgroundRow = -1;\n', '        looksRow = -1; // NEKO:RB19\n')
p.after(THEME, '            changeUserColor = rowCount++;\n', '            looksRow = rowCount; // NEKO:RB19\n            rowCount += ' + LOOKS + 'COUNT; // NEKO:RB19\n')
p.before(THEME, '            } else if (position == changeUserColor) {\n                presentFragment(', '            } else if (' + LOOKS + 'has(looksRow, position)) { // NEKO:RB19\n                ' + LOOKS + 'open(this, view, position - looksRow);\n')
p.sub(THEME, '                    if (position == backgroundRow || position == listBackgroundRow) { // NEKO:RB15\n', '                    if (' + LOOKS + 'has(looksRow, position)) { // NEKO:RB19\n                        ' + LOOKS + 'bind(cell, position - looksRow);\n                    } else if (position == backgroundRow || position == listBackgroundRow) { // NEKO:RB15\n')
p.sub(THEME, '|| position == listBackgroundRow /* NEKO:RB15 */ || position == editThemeRow', '|| position == listBackgroundRow /* NEKO:RB15 */ || ' + LOOKS + 'has(looksRow, position) /* NEKO:RB19 */ || position == editThemeRow')
p.after(UI + 'PeerColorActivity.java', '        public void set(TLRPC.User user) {\n', '            needDivider = true; // NEKO:RB19\n')
p.before(UI + 'Cells/ThemePreviewMessagesCell.java', '        // inside a section the preview has no shadow edge\n', '        org.nekograph.Hook.chatEffect(this, this, canvas); // NEKO:RB19\n')
# its menu: a theme from a file
FILE = 'org.nekograph.feature.general.ThemeFile.'
p.after(THEME, '            menuItem.addSubItem(create_theme, R.drawable.msg_palette, getString("CreateNewThemeMenu", R.string.CreateNewThemeMenu));\n', '            menuItem.addSubItem(' + FILE + 'MENU, R.drawable.msg_palette, getString(R.string.NekoThemeImport)); // NEKO:RB20\n')
p.before(THEME, '                } else if (id == create_theme) {\n', '                } else if (id == ' + FILE + 'MENU) { // NEKO:RB20\n                    ' + FILE + 'choose(ThemeActivity.this);\n')
WALLPAPERS, OURS = UI + 'WallpapersListActivity.java', 'org.nekograph.feature.chatlist.ListBackground.'
p.after(WALLPAPERS, '            uploadImageRow = rowCount++;\n            setColorRow = rowCount++;\n', '            if (' + OURS + 'isGallery(this)) resetRow = rowCount++; // NEKO:RB16\n')
p.sub(WALLPAPERS, '        if (currentType == TYPE_ALL) {\n            resetRow = rowCount++;\n', '        if (' + OURS + 'isGallery(this)) { // NEKO:RB16\n            resetInfoRow = -1;\n        } else if (currentType == TYPE_ALL) {\n            resetRow = rowCount++;\n')
p.sub(WALLPAPERS, 'R.drawable.msg_palette, false);', 'R.drawable.msg_palette, resetRow == position + 1 /* NEKO:RB16 */);')
p.before(WALLPAPERS, '                        textCell.setText(LocaleController.getString(R.string.ResetChatBackgrounds), false);\n', '                        if (' + OURS + 'isGallery(WallpapersListActivity.this)) textCell.setTextAndIcon(LocaleController.getString(R.string.NekoListBackgroundOff), R.drawable.msg_remove, false); else // NEKO:RB16\n')
p.before(WALLPAPERS, '            } else if (position == resetRow) {\n                AlertDialog.Builder builder', '            } else if (position == resetRow && ' + OURS + 'isGallery(this)) { // NEKO:RB16\n                ' + OURS + 'askRemove(this);\n')
p.sub(WALLPAPERS, 'overrideWallpaper = themeInfo.overrideWallpaper;', 'overrideWallpaper = ' + OURS + 'marked(this, themeInfo.overrideWallpaper); // NEKO:RB16')
p.sub(WALLPAPERS, '            } else {\n                selectedBackgroundSlug = Theme.hasWallpaperFromTheme() ?', '            } else {\n                selectedBackgroundSlug = ' + OURS + 'isGallery(this) ? "" /* NEKO:RB16 */ : Theme.hasWallpaperFromTheme() ?')
p.sub(WALLPAPERS, 'if (wallPaper.slug != null && wallPaper.slug.equals(selectedBackgroundSlug)) {', 'if (wallPaper.slug != null && wallPaper.slug.equals(selectedBackgroundSlug) && !' + OURS + 'isGallery(WallpapersListActivity.this)) { // NEKO:RB16')
p.sub(WALLPAPERS, '        Theme.ThemeInfo themeInfo = Theme.getActiveTheme();\n        if (TextUtils.isEmpty(selectedBackgroundSlug)', '        final Theme.OverrideWallpaperInfo marked = ' + OURS + 'marked(this, Theme.getActiveTheme().overrideWallpaper); // NEKO:RB16\n        if (TextUtils.isEmpty(selectedBackgroundSlug)')
p.sub(WALLPAPERS, '                if (themeInfo.overrideWallpaper != null) {\n', '                if (marked != null) { // NEKO:RB16\n')
p.sub(WALLPAPERS, 'if (themeInfo.overrideWallpaper != null && !allWallPapersDict.containsKey(selectedBackgroundSlug)) {\n', 'if (marked != null && !allWallPapersDict.containsKey(selectedBackgroundSlug)) { // NEKO:RB16\n')
p.sub(WALLPAPERS, 'WallpaperFiles.userPicture(themeInfo.overrideWallpaper.fileName), WallpaperFiles.userPicture(themeInfo.overrideWallpaper.originalFileName));', 'WallpaperFiles.userPicture(marked.fileName), WallpaperFiles.userPicture(marked.originalFileName)); // NEKO:RB16')
p.sub(UI + 'ThemePreviewActivity.java', 'org.nekograph.Hook.keepsWallpaper(currentAccount, ', 'org.nekograph.Hook.keepsWallpaper(')
DIALOGS, GROUND = UI + 'DialogsActivity.java', OURS + 'color(%s) /* NEKO:RB18 */'
p.after(DIALOGS, '    private class ContentView extends SizeNotifierFrameLayout {\n\n', '        private final org.nekograph.feature.chatlist.ListPicture listPicture = new org.nekograph.feature.chatlist.ListPicture(this, DialogsActivity.this::cellDelegateThemeColors); // NEKO:RB17\n')
p.before(DIALOGS, '            final int actionBarHeight = getActionBarFullHeight();\n            final int top;\n', '            if (searchAnimationProgress < 1f) listPicture.draw(canvas); // NEKO:RB17\n')
WHITE = 'getThemedColor(Theme.key_windowBackgroundWhite)'
p.sub(DIALOGS, 'createThemedColorSource(() -> ' + WHITE + ');', 'createThemedColorSource(() -> ' + GROUND % WHITE + ');')
p.sub(DIALOGS, 'iBlur3SourceColor.setColor(' + WHITE + ');', 'iBlur3SourceColor.setColor(' + GROUND % WHITE + ');')
p.sub(DIALOGS, 'topBubblesFadeView.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));', 'topBubblesFadeView.setColor(' + GROUND % 'Theme.getColor(Theme.key_windowBackgroundWhite)' + ');', 2)
p.sub(DIALOGS, '            if (drawMovingViewsOverlayed()) {\n                paint.setColor(' + WHITE + ');\n', '            if (drawMovingViewsOverlayed()) {\n                paint.setColor(' + GROUND % WHITE + ');\n')
p.sub(UI + 'MainTabsActivity.java', '                ' + WHITE + ',\n                viewPager != null', '                ' + GROUND % WHITE + ',\n                viewPager != null')
# our build behind Telegram's number: the servers, the support and the bots hear what Telegram's own app says, our rows show both
OWN = 'org.nekograph.core.AppVersion.telegram('
p.sub('TMessagesProj/src/main/java/org/telegram/tgnet/ConnectionsManager.java', 'appVersion = pInfo.versionName + " (" + pInfo.versionCode + ")";', f'appVersion = {OWN}pInfo); // NEKO:B17')
p.sub('TMessagesProj/src/main/java/org/telegram/tgnet/ConnectionsManager.java', '        init(SharedConfig.buildVersion(), TLRPC.LAYER,', f'        init({OWN}SharedConfig.buildVersion()), /* NEKO:B17b */ TLRPC.LAYER,')
p.sub(UI + 'SessionsActivity.java', 'session.app_version = pInfo.versionName + " (" + pInfo.versionCode + ")";', f'session.app_version = {OWN}pInfo); // NEKO:B17c')
p.sub(UI + 'web/BotWebViewContainer.java', '" Telegram-Android/" + packageInfo.versionName + " ("', f'" Telegram-Android/" + {OWN}packageInfo.versionName) /* NEKO:B17d */ + " ("')
for f, count in ('LoginActivity', 3), ('PassportActivity', 1):
    p.sub(UI + f + '.java', 'String.format(Locale.US, "%s (%d)", pInfo.versionName, pInfo.versionCode);', f'{OWN}pInfo); // NEKO:B17e', count)
p.sub(UI + 'LoginActivity.java', 'switch (pInfo.versionCode % 10) {', f'switch ({OWN}pInfo.versionCode) % 10) {{ // NEKO:B18', 2)
p.sub(MESSENGER + 'ApplicationLoader.java', 'switch (info.versionCode % 10) {', f'switch ({OWN}info.versionCode) % 10) {{ // NEKO:B18b')
for f in MESSENGER + 'AndroidUtilities.java', UI + 'SettingsActivity.java':
    p.sub(f, 'int code = pInfo.versionCode / 10;\n            String abi = "";\n            switch (pInfo.versionCode % 10) {\n',
          f'int code = {OWN}pInfo.versionCode) / 10; // NEKO:B18c\n            String abi = "";\n            switch ({OWN}pInfo.versionCode) % 10) {{ // NEKO:B18d\n')
for v in 'ab':
    p.sub(MESSENGER + 'SharedConfig.java', f'String[] parts{v.upper()} = {v}.split("\\\\.");', f'String[] parts{v.upper()} = {OWN}{v}).split("\\\\."); // NEKO:B19')
p.finish()
