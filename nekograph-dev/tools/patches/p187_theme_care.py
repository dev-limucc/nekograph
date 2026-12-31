"""Nothing of ours breaks a theme: glass has the colours of the window it is in, and a title is readable where the bar has the colour of the page."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
UI, D = P + 'ui/', 'org.nekograph.design.'
C = D + 'glass.GlassChoice.'

# ---- the answers of a question, the buttons of a sheet and those over a chat: in the theme of their window
A = UI + 'ActionBar/AlertDialog.java'
x.sub(A, C + 'text(this, color)', C + 'text(this, color, themedColors)', 4)
x.sub(A, C + 'face(this, color, Theme.getRoundRectSelectorDrawable(dp(20), color))', C + 'face(this, color, Theme.getRoundRectSelectorDrawable(dp(20), color), themedColors)', 4)
FACE = C + 'face(textView, getThemedColor(dialogButtonColorKey), Theme.getRoundRectSelectorDrawable(dp(20), getThemedColor(dialogButtonColorKey))'
x.sub(A, FACE + ')', FACE + ', themedColors)', 4)
B = UI + 'Stories/recorder/ButtonWithCounterView.java'
x.sub(B, C + 'sheet(this, false, radiusDp, color, text)', C + 'sheet(this, false, radiusDp, color, text, resourcesProvider)')
x.sub(B, 'Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider), text); // NEKO:GC12', 'Theme.getColor(textColorKey >= 0 ? textColorKey : Theme.key_featuredStickers_addButton, resourcesProvider), text, resourcesProvider); // NEKO:GC12')
H = UI + 'ChatActivity.java'
x.sub(H, C + 'Button(getContext(), false)', C + 'Button(getContext(), false, themeDelegate)')
x.sub(H, C + 'Button(getContext(), true)', C + 'Button(getContext(), true, themeDelegate)')

# ---- the title bar of a page
BAR = D + 'BarColors.'
F = UI + 'ActionBar/BaseFragment.java'
for key, mode in ('key_actionBarDefaultIcon', 'false'), ('key_actionBarActionModeDefaultIcon', 'true'):
    LINE = f'ThemeBind.actionBarItemsColor(actionBar, Theme.{key}, %s, {mode});'
    x.sub(F, LINE % 'themedColors', LINE % (BAR + 'of(actionBar, themedColors)') + ' // NEKO:TI1')
x.before(F, '        return ColorUtils.calculateLuminance(color) > 0.7f;\n    }\n\n    public void setPreviewOpenedProgress(', f'        if (key == Theme.key_actionBarDefault) color = {BAR}behind(actionBar, color, resourcesProvider); // NEKO:TI2\n')
T = UI + 'ActionBar/ActionBar.java'
for view, key in ('titleTextView[i]', 'key_actionBarDefaultTitle'), ('subtitleTextView', 'key_actionBarDefaultSubtitle'), ('additionalSubtitleTextView', 'key_actionBarDefaultSubtitle'):
    LINE = f'ThemeBind.textColor({view}, Theme.{key}, %s);'
    x.sub(T, LINE % 'resourcesProvider', LINE % (BAR + 'of(this, resourcesProvider)') + ' // NEKO:TI3')
NOTE = 'new ActionBarAnimatedSubtitleOverlayContainer(%s, %s, ellipsizeSpanAnimator) {'
x.sub(T, NOTE % ('getContext()', 'resourcesProvider'), NOTE % ('getContext()', BAR + 'of(this, resourcesProvider)') + ' // NEKO:TI3')
x.after(T, '    protected void onAttachedToWindow() {\n        super.onAttachedToWindow();\n        attached = true;\n', f'        {BAR}shown(this); // NEKO:TI4\n')
x.sub(T, '    boolean blurredBackground;\n', '    public boolean blurredBackground; // NEKO:TI4\n')
x.before(T, '    }\n\n    public int getBackgroundColor() {\n        return actionBarColor;\n', f'        if (attached) {BAR}shown(this); // NEKO:TI4\n')

# ---- the main page has its title on the page itself
M = UI + 'DialogsActivity.java'
OWN = BAR + 'of(actionBar, getResourceProvider())'
for call in 'actionBarItemsColor(actionBar, Theme.key_actionBarDefaultIcon, %s, false);', 'actionBarItemsColor(actionBar, Theme.key_actionBarDefaultArchivedIcon, %s, false);', 'actionBarTitleColor(actionBar, Theme.key_telegram_color_dialogsLogo, %s);':
    x.sub(M, 'ThemeBind.' + call % 'getResourceProvider()', 'ThemeBind.' + call % OWN + ' // NEKO:TI5')
x.sub(M, 'ThemeBind.textColor(doneItem.getTextView(), Theme.key_actionBarDefaultIcon, getResourceProvider());', f'ThemeBind.textColor(doneItem.getTextView(), Theme.key_actionBarDefaultIcon, {OWN}); // NEKO:TI5')
x.sub(M, 'doneItem.setIconColor(getThemedColor(Theme.key_actionBarDefaultIcon));', f'doneItem.setIconColor({OWN}.getColor(Theme.key_actionBarDefaultIcon)); // NEKO:TI5')
SEARCH = 'int color1 = (folderId != 0 || communityId != 0) ? %s : %s;'
KEYS = ('Theme.key_actionBarDefaultArchivedIcon', 'Theme.key_actionBarDefaultIcon')
x.sub(M, SEARCH % tuple(f'getThemedColor({k})' for k in KEYS), SEARCH % tuple(f'{OWN}.getColor({k})' for k in KEYS) + ' // NEKO:TI5')
# so are its bars of a selection and of the search
MODE = 'Theme.key_actionBarActionModeDefaultIcon'
OLD, NEW = f'getThemedColor({MODE})', f'{OWN}.getColor({MODE})'
SIGNS = 'actionBar.setItemsColor(ColorUtils.blendARGB(%s, %s, searchAnimationProgress), %s);'
for old, new, times in (
        (f'ThemeBind.actionBarItemsColor(actionBar, {MODE}, getResourceProvider(), true);', f'ThemeBind.actionBarItemsColor(actionBar, {MODE}, {BAR}plain(actionBar, getResourceProvider()), true);', 1),
        (f'ThemeBind.colorFilter(actionModeCloseView, {MODE}, getResourceProvider(), PorterDuff.Mode.MULTIPLY);', f'ThemeBind.colorFilter(actionModeCloseView, {MODE}, {OWN}, PorterDuff.Mode.MULTIPLY);', 1),
        (f'selectedDialogsCountTextView.setTextColor({OLD});', f'selectedDialogsCountTextView.setTextColor({NEW});', 2),
        (SIGNS % ('color1', OLD, 'false'), SIGNS % ('color1', NEW, 'false'), 1),
        (SIGNS % (OLD, OLD, 'true'), f'actionBar.setItemsColor({NEW}, true);', 1)):
    x.sub(M, old, new + ' // NEKO:TI5', times)
V, FOUND = UI + 'Components/SearchViewPager.java', BAR + 'of(parent.getActionBar(), null)'
x.after(V, '            actionMode = parent.getActionBar().createActionMode(true, actionModeTag);\n', f'            {FOUND}.selecting(); // NEKO:TI5\n')
for call in f'colorFilter(actionModeCloseView, {MODE},%s PorterDuff.Mode.MULTIPLY);', f'colorFilter(speedItem.getIconView(), {MODE},%s PorterDuff.Mode.SRC_IN);', f'drawableColorFilter(this, drawable, {MODE},%s PorterDuff.Mode.SRC_IN);':
    x.sub(V, 'ThemeBind.' + call % '', 'ThemeBind.' + call % f' {FOUND},' + ' // NEKO:TI5')
COUNT = f'ThemeBind.custom((ThemedNumberTextView) selectedMessagesCountTextView, 101, {MODE}, %s, ThemedNumberTextView::getAppliedColor, ThemedNumberTextView::setAppliedColor);'
x.sub(V, COUNT % 'null', COUNT % FOUND + ' // NEKO:TI5')
x.sub(M, 'io.setColors(getThemedColor(Theme.key_actionBarDefaultTitle), getThemedColor(Theme.key_actionBarDefaultTitle));', f'{BAR}menu(io, getResourceProvider()); // NEKO:TI6')
S = UI + 'Stories/DialogStoriesCell.java'
for key in 'key_actionBarDefaultTitle', 'key_actionBarDefaultArchivedTitle':
    x.sub(S, f'            return getThemedColor(Theme.{key});\n', f'            return {BAR}onPage(Theme.{key}, fragment == null ? null : fragment.getResourceProvider()); // NEKO:TI7\n')
x.sub(S, '        return getThemedColor(Theme.key_telegram_color_dialogsLogo);\n', f'        return {BAR}onPage(Theme.key_telegram_color_dialogsLogo, fragment == null ? null : fragment.getResourceProvider()); // NEKO:TI7\n')
x.sub(S, NOTE % ('context', 'null'), NOTE % ('context', BAR + 'PAGE') + ' // NEKO:TI7')

# ---- the older way in which pages renew their colours
K = UI + 'ActionBar/ActionBarLayout.java'
for line, part in ('startColors[a] = %s;', 'description'), ('endColors[a] = %s;', 'descriptions.get(a)'):
    x.sub(K, line % (part + '.getSetColor()'), line % f'{BAR}of({part})' + ' // NEKO:TI16')
x.sub(K, 'description.setColor(Theme.getColor(key, description.resourcesProvider), false, false);', f'description.setColor({BAR}of(description), false, false); // NEKO:TI16')
x.sub(UI + 'ActionBar/ThemeDescription.java', '    private View viewToInvalidate;\n', '    public View viewToInvalidate; // NEKO:TI16\n')

# a forum that is held in the list has no bar of its own; that of its search is the page; that of a selection stays as it was made when the theme changes
G = UI + 'TopicsFragment.java'
x.sub(G, SIGNS % ('color1', OLD, 'false'), SIGNS % ('color1', f'{BAR}onPage({MODE}, getResourceProvider())', 'false') + ' // NEKO:TI5')
x.sub(G, 'actionBar.setActionModeColor(getThemedColor(Theme.key_windowBackgroundWhite));', 'actionBar.setActionModeColor(getThemedColor(Theme.key_actionBarActionModeDefault)); // NEKO:TI5', 2)
x.sub(G, 'avatarContainer = new ChatAvatarContainer(context, this, false, resourceProvider);', f'avatarContainer = new ChatAvatarContainer(context, this, false, inPreviewMode ? {BAR}of(actionBar, resourceProvider) : resourceProvider); // NEKO:TI5')

# ---- the requests have a bar in the colour of the page until their list moves
x.after(UI + 'MemberRequestsActivity.java', '        searchItem.setSearchFieldHint(LocaleController.getString(R.string.Search));\n', f'        {BAR}typed(searchItem.getSearchField(), actionBar, getResourceProvider()); // NEKO:TI13\n')

# ---- the glass above a chat
x.sub(H, '            BlurredBackgroundProviderImpl.topPanelChatActivity(themeDelegate),\n            ChatObject.isForum(currentChat));\n', f'            BlurredBackgroundProviderImpl.topPanelChatActivity({BAR}glass(actionBar, themeDelegate)), // NEKO:TI8\n            ChatObject.isForum(currentChat));\n')
x.sub(H, 'ThemeBind.textColor(selectedMessagesCountTextView, Theme.key_actionBarActionModeDefaultIcon, getResourceProvider());', f'ThemeBind.textColor(selectedMessagesCountTextView, Theme.key_actionBarActionModeDefaultIcon, {BAR}of(actionBar, getResourceProvider())); // NEKO:TI8')
x.sub(UI + 'ChannelAdminLogActivity.java', 'actionBar.setupGlass(glassBackgroundDrawableFactory, BlurredBackgroundProviderImpl.topPanelChatActivity(resourceProvider));', f'actionBar.setupGlass(glassBackgroundDrawableFactory, BlurredBackgroundProviderImpl.topPanelChatActivity({BAR}glass(actionBar, resourceProvider))); // NEKO:TI8')

# ---- the gear of the drafts looks like the round buttons of the panel, also after the theme has changed
x.after(UI + 'Components/EmojiView.java', '            stickerSettingsButton.setColorFilter(new PorterDuffColorFilter(iconFilterColor, PorterDuff.Mode.MULTIPLY));\n', '            if (draftTexts != null) draftTexts.settings.setColorFilter(stickerSettingsButton.getColorFilter()); // NEKO:TI14\n')

# ---- a profile without an own colour has its arrow, its menu and its status on the page
R = UI + 'ProfileActivity.java'
x.sub(R, '    public int getThemedColor(int key) {\n        return Theme.getColor(key, resourcesProvider);\n', f'    public int getThemedColor(int key) {{\n        return peerColor == null ? {BAR}inProfile(key, resourcesProvider) : Theme.getColor(key, resourcesProvider); // NEKO:TI15\n')

# ---- what is loading, in the title of the main page
L = UI + 'DownloadProgressIcon.java'
ICON = 'Theme.getColor(Theme.key_actionBarDefaultIcon)'
SEEN = BAR + 'onPage(Theme.key_actionBarDefaultIcon, null)'
x.sub(L, f'        final int color = {ICON};\n', f'        final int color = {SEEN}; if (color != lastIconColor) currentColor = 0; // NEKO:TI9\n')
for line in 'paint.setColor(%s);', 'paint2.setColor(%s);', 'downloadImageReceiver.setColorFilter(new PorterDuffColorFilter(%s, PorterDuff.Mode.SRC_IN));', 'downloadCompleteImageReceiver.setColorFilter(new PorterDuffColorFilter(%s, PorterDuff.Mode.SRC_IN));':
    x.sub(L, line % ICON, line % SEEN + ' // NEKO:TI9')

# ---- a theme file may be made on Windows or by hand: other line ends, blanks round the sign, none behind the last line. Its card in the list reads it once more
Z = UI + 'ActionBar/Theme.java'
CARD = UI + 'Cells/ThemesHorizontalListCell.java'
for path, line, key in (Z, 'len - 1);', 'line.substring(0, idx);'), (CARD, 'len - 1, "UTF-8");', 'line.substring(0, idx));'):
    x.sub(path, 'for (int a = 0; a < read; a++) {', 'for (int a = 0; a <= read; a++) { // NEKO:TI10')
    x.sub(path, "if (bytes[a] == '\\n') {", "if (a < read ? bytes[a] == '\\n' : start < read && read < bytes.length) { // NEKO:TI10")
    x.sub(path, 'String line = new String(bytes, start, ' + line, 'String line = new String(bytes, start, ' + line[:-1] + '.trim(); // NEKO:TI10')
    x.sub(path, key, key.replace('idx)', 'idx).trim()') + ' // NEKO:TI10')
    x.sub(path, 'line.substring(idx + 1);', 'line.substring(idx + 1).trim(); // NEKO:TI10')

# ---- a theme that is deleted while it is in use, also by the server
x.sub(Z, '            applyTheme(defaultTheme, true, false, false);\n            currentThemeDeleted = true;\n', '''            if (themeInfo == currentNightTheme && themeInfo != currentDayTheme) applyTheme(themesDict.get("Dark Blue"), true, false, true); // NEKO:TI11
            else applyTheme(defaultTheme, true, false, false);
            currentThemeDeleted = true;
''')
x.before(Z, '        themeInfo.removeObservers();\n', '        if (themeInfo == currentDayTheme) currentDayTheme = defaultTheme; // NEKO:TI11\n')
for theme in '        %s(themeInfo%s);', '                        %s(info%s);':
    x.sub(Z, theme % ('themesDict.remove', '.name') + '\n', theme % ('themesDict.remove', '.getKey()') + ' // NEKO:TI11\n' + theme % ('org.nekograph.feature.account.AccountTheme.deleted', '') + ' // NEKO:TI12\n')

# ---- the lock on a switch and the lines of its cross have the colour of the bar, which is not seen on a bead of glass
x.sub(UI + 'Components/Switch.java', 'if (org.nekograph.design.glass.Glass.on()) tx = org.nekograph.design.glass.GlassControls.switchBead(canvasToDraw, this, progress, isChecked); else // NEKO:GC3', """if (org.nekograph.design.glass.Glass.on()) { // NEKO:GC3
                tx = org.nekograph.design.glass.GlassControls.switchBead(canvasToDraw, this, progress, isChecked, resourcesProvider);
                if (a == 0) org.nekograph.design.glass.GlassControls.sign(paint2, iconDrawable);
            } else""")
# ---- the panel of the emojis has the colours of its page, a question from it too
EMOJI = UI + 'Components/EmojiView.java'
x.sub(EMOJI, 'FavoriteEmojis.hold(view, (String) viewEmoji.getTag())', 'FavoriteEmojis.hold(view, (String) viewEmoji.getTag(), resourcesProvider)')
x.sub(EMOJI, 'FavoriteEmojis.menu(getContext(), fragment)', 'FavoriteEmojis.menu(getContext(), fragment, resourcesProvider)')
x.sub(EMOJI, 'FavoriteEmojis.hold(this, code, color)', 'FavoriteEmojis.hold(this, code, color, resourcesProvider)')
# ---- four pages of Telegram give an answer another background after its colour
x.after(UI + 'ActionBar/TextViewWithLoading.java', '        spinner.setColor(color);\n    }\n', """
    @Override
    public void setBackgroundDrawable(android.graphics.drawable.Drawable back) { // NEKO:GC95
        if (!org.nekograph.design.glass.GlassChoice.stays(this, back)) super.setBackgroundDrawable(back);
    }
""")
# ---- the page about Premium shows three of our icons, none of which has to be paid for
x.sub(UI + 'Components/Premium/PremiumAppIconsPreviewView.java', '            if (icon.premium) {\n', '            if (icon != LauncherIconController.LauncherIcon.DEFAULT) { // NEKO:IC3\n')
# ---- with Telegram's own look the light comes from above
x.sub(UI + 'Components/blur3/drawable/BlurredBackgroundDrawable.java', 'lightAngle = GlassRim.LIGHT_TOP_LEFT; // NEKO:G3', 'lightAngle = org.nekograph.design.glass.Glass.on() ? GlassRim.LIGHT_TOP_LEFT : GlassRim.LIGHT_TOP; // NEKO:G3')
x.sub(UI + 'Components/blur3/LiquidGlassEffect.java', 'org.nekograph.Neko.skin.get() == 1 ? R.raw.', 'org.nekograph.design.glass.Glass.on() ? R.raw.')
# ---- a theme that was sent to the server has another key: it stays the one of the day, of the night, of an account
x.sub(Z, '            themesDict.put(theme.getKey(), theme);\n        }\n        saveOtherThemes(true);\n    }\n\n    public static File getAssetFile(', '            themesDict.put(theme.getKey(), theme);\n            org.nekograph.feature.account.AccountTheme.renamed(key, theme.getKey()); // NEKO:TI18\n        }\n        saveOtherThemes(true);\n    }\n\n    public static File getAssetFile(')
# ---- the cards on the page below may show the one that was deleted
x.sub(UI + 'ThemeActivity.java', '                            parentLayout.rebuildAllFragmentViews(true, true);\n                        }\n                        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.themeListUpdated);\n', '                            parentLayout.rebuildAllFragmentViews(true, true);\n                        } else parentLayout.rebuildAllFragmentViews(false, false); // NEKO:TI11\n                        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.themeListUpdated);\n')
# ---- the circle of a recording, its lock, its time and the strip of the voice before it is sent, the emoji and attach signs at night, the speed in the player: a theme that has a colour for them is asked, as in Telegraph
N = UI + 'Components/ChatActivityEnterView.java'
ASK, HAS = D + 'BuiltInThemes.own(', D + 'BuiltInThemes.has('
x.sub(N, 'if (key == Theme.key_chat_messagePanelVoiceBackground) key = Theme.key_chat_messagePanelSend;', f'if (key == Theme.key_chat_messagePanelVoiceBackground) key = {ASK}key, Theme.key_chat_messagePanelSend); // NEKO:TI19')
x.sub(N, '(resourcesProvider != null ? resourcesProvider.isDark() : Theme.isCurrentThemeDark());\n        if (on) {\n            if (iosIconLayerPaint == null)', f'(resourcesProvider != null ? resourcesProvider.isDark() : Theme.isCurrentThemeDark()) && !{HAS}Theme.key_chat_messagePanelIcons); // NEKO:TI19\n        if (on) {{\n            if (iosIconLayerPaint == null)')
x.sub(N, 'vmIslandSurface(vmComposerGlassColor(dark), dark) : dark ? 0x8C262A30 : 0xC4FFFFFF;', f'vmIslandSurface(vmComposerGlassColor(dark), dark) : /* NEKO:TI19 */ {HAS}Theme.key_chat_messagePanelVoiceLockBackground) ? Theme.multAlpha(getThemedColor(Theme.key_chat_messagePanelVoiceLockBackground), dark ? .55f : .77f) : dark ? 0x8C262A30 : 0xC4FFFFFF;')
x.sub(N, 'textPaint.setColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));', f'textPaint.setColor(getThemedColor({ASK}Theme.key_chat_recordTime, Theme.key_windowBackgroundWhiteBlackText))); // NEKO:TI19', 2)
x.sub(UI + 'Components/RecordedAudioPlayerView.java', 'return Theme.getColor(Theme.key_chat_messagePanelSend, resourcesProvider);', f'return Theme.getColor({ASK}Theme.key_chat_recordedVoiceBackground, Theme.key_chat_messagePanelSend), resourcesProvider); // NEKO:TI19')
x.sub(UI + 'Components/FragmentContextView.java', '? Theme.key_featuredStickers_addButtonPressed : Theme.key_inappPlayerClose);', f'? {ASK}Theme.key_inappPlayerPlayPause, Theme.key_featuredStickers_addButtonPressed) : Theme.key_inappPlayerClose); // NEKO:TI19')
x.sub(UI + 'VoiceMessageEnterTransition.java', 'getThemedColor(Theme.key_chat_messagePanelSend /* [VOICE-ONE-ACCENT] */)', f'getThemedColor(/* NEKO:TI19 */ {ASK}Theme.key_chat_messagePanelVoiceBackground, Theme.key_chat_messagePanelSend))')
# the arrows of our bars have the ground of the round buttons at the bottom
x.sub(UI + 'ChatActivity.java', 'Hook.chatBars(this, contentView, themeDelegate, glassBackgroundDrawableFactory, () -> {', 'Hook.chatBars(this, contentView, themeDelegate, glassBackgroundDrawableFactory, blurredBackgroundButtonsColorProvider, () -> {')
x.finish()
