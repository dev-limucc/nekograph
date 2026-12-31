"""RH: accounts that are turned off say so, their marks and lists, a bot as an account; no calls; sending with or without sound; what stands before the locks. usage: p179_accounts.py <app> [--check]"""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
A, M, U = P + 'ui/LaunchActivity.java', P + 'messenger/', P + 'ui/'
ACCOUNT, LOCK = 'org.nekograph.feature.account.', 'org.nekograph.feature.lock.'

# ---- a field with several lines keeps them
FIELD = U + 'Cells/EditEmojiTextCell.java'
x.sub(FIELD, '''                if (multiline) {
                    int pos;
''', '''                if (multiline && !keepsLines()) { // NEKO:RH1
                    int pos;
''')
x.before(FIELD, '    protected void onTextChanged(CharSequence newText) {\n', '''    protected boolean keepsLines() { // NEKO:RH1
        return false;
    }

''')

# ---- an account that is turned off
STRIP = f'{ACCOUNT}OffStrip.add(this, topPanelLayout); // NEKO:RH2\n'
x.after(U + 'DialogsActivity.java', '            topPanelLayout.setDefaultRadiusDp(communityId != 0 ? 18 : 24);\n', '            ' + STRIP)
x.before(U + 'ChatActivity.java', '            fragmentLocationContextViewWrapper = new FrameLayout(context);\n', '            ' + STRIP)
x.after(U + 'TopicsFragment.java', '''        if (!inPreviewMode) {
            fragmentContextViewWrapper = new FrameLayout(context);
''', '            ' + STRIP)
WAITS = 'ConnectionsManager.ConnectionStateWaitingForNetwork'
x.sub(A, f'''            if (currentConnectionState != state) {{
                if (BuildVars.LOGS_ENABLED) {{
                    FileLog.d("switch to state " + state);''', f'''            if (currentConnectionState != state || state == {WAITS}) {{ // NEKO:RH3
                if (BuildVars.LOGS_ENABLED) {{
                    FileLog.d("switch to state " + state);''')
x.sub(A, f'''        if (currentConnectionState == {WAITS}) {{
            title = "WaitingForNetwork";''', f'''        if (currentConnectionState == {WAITS} && {ACCOUNT}Accounts.isOff(currentAccount)) {{ // NEKO:RH4
            title = "NekoAcOff";
            titleId = R.string.NekoAcOff;
        }} else if (currentConnectionState == {WAITS}) {{
            title = "WaitingForNetwork";''')
TITLE = U + 'Components/ChatAvatarContainer.java'
x.sub(TITLE, '''            if (currentConnectionState != state) {
                currentConnectionState = state;
''', f'''            if (currentConnectionState != state || state == {WAITS}) {{ // NEKO:RH3
                currentConnectionState = state;
''')
x.sub(TITLE, '            title = getString(R.string.WaitingForNetwork);\n', f'            title = getString({ACCOUNT}Accounts.isOff(currentAccount) ? R.string.NekoAcOff : R.string.WaitingForNetwork); // NEKO:RH4\n')

# ---- the switcher
TABS = U + 'MainTabsActivity.java'
SWITCHER = ACCOUNT + 'Switcher.'
MARKS = f'{ACCOUNT}AccountMarks.show('
x.sub(TABS, '        ItemOptions o = ItemOptions.makeOptions(this, button);\n        if (UserConfig.getActivatedAccountsCount() < UserConfig.MAX_ACCOUNT_COUNT) {\n',
      f'''        ItemOptions o = ItemOptions.makeOptions(this, button, true); // NEKO:RH5 with a second page
        if (!{SWITCHER}hidden(this, o, button, () -> openAccountSelector(button)) && UserConfig.getActivatedAccountsCount() < UserConfig.MAX_ACCOUNT_COUNT) {{ // NEKO:RH6
''')
x.sub(TABS, f'{LOCK}HiddenAccounts.hold(this, o.getItemAt(i), o::dismiss); // NEKO:VG74', f'{LOCK}HiddenAccounts.hold(this, o.getItemAt(i), o::dismiss, () -> {SWITCHER}again(button, () -> openAccountSelector(button))); // NEKO:VG74')
x.sub(TABS, '                final View btn = accountView(acc, currentAccount == acc);\n', '                final LinearLayout btn = accountView(acc, currentAccount == acc);\n')
x.sub(TABS, f'''                btn.setOnLongClickListener(v -> {{ // NEKO:NT20
                    o.dismiss();
                    {ACCOUNT}AccountMenu.show(this, button, account, () -> {{}});
                    return true;
                }});
                o.addView(btn, LayoutHelper.createLinear(230, 48));
            }}
        }}

''', f'''                {SWITCHER}gear(this, o, btn, account); // NEKO:NT20
                o.addView(btn, LayoutHelper.createLinear(261, 48)); // NEKO:NT20
            }}
        }}

        {SWITCHER}fit(o); // NEKO:NT20
''')
x.after(TABS, f'        textView.setText({ACCOUNT}Accounts.title(account)); // NEKO:NT21\n', f'        {MARKS}avatarContainer, 34, account, getResourceProvider()); // NEKO:RH7\n')
x.after(U + 'SettingsActivity.java', f'            textView.setText({ACCOUNT}Accounts.title(account)); // NEKO:NT21b\n', f'            {MARKS}avatarView, 28, account, resourcesProvider); // NEKO:RH7\n')

# ---- sharing into another account
LIST = U + 'DialogsActivity.java'
x.sub(LIST, '        textView.setText(UserObject.getUserName(user));\n        textView.setMaxLines(2);\n', f'''        textView.setText({ACCOUNT}Accounts.title(account)); // NEKO:RH8
        {MARKS}avatarContainer, 34, account, getResourceProvider()); // NEKO:RH7
        textView.setMaxLines(2);
''')

# ---- the accounts on Telegram's own pages
INFO = U + 'UserInfoActivity.java'
MENU = f'{ACCOUNT}AccountMenu.hold(this, item, view, () -> listView.adapter.update(false))'
x.before(INFO, '        logoutRow = items.size();\n', '        org.nekograph.Hook.accountsRow(items, InfoCell.Factory.of(org.nekograph.Hook.ACCOUNTS_ROW, R.drawable.msg_contacts, getString(R.string.NekoAcManage), null, 0).accent()); // NEKO:RH11\n')
x.before(INFO, '        } else if (item.id == BUTTON_BIRTHDAY || item.id == INFO_BIRTHDAY) {\n', '''        } else if (item.id == org.nekograph.Hook.ACCOUNTS_ROW) { // NEKO:RH11
            presentFragment(org.nekograph.Hook.settingsPage(item.id));
''')
x.sub(INFO, '''    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
''', f'''    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {{
        return {MENU}; // NEKO:RH12
''')
x.sub(INFO, '''        birthdayInfo = null;
        if (listView != null) {
            listView.adapter.update(true);
''', '''        birthdayInfo = null;
        if (listView != null) {
            listView.adapter.update(false); // NEKO:RH11 an account may have another name now
''')
x.after(U + 'SettingsActivity.java', '    private boolean onLongClick(UItem item, View view, int position, float x, float y) {\n', f'        if ({MENU}) return true; // NEKO:RH12\n')

# ---- any colour, for some without the bar that makes it transparent
x.before(U + 'Components/Paint/ColorPickerBottomSheet.java', '    public ColorPickerBottomSheet setColor(int color) {\n', '''    public void withoutAlpha() { // NEKO:RH13
        alphaPickerView.setVisibility(View.GONE);
    }

''')

# ---- calls off
CALLS = 'org.nekograph.Hook.calls()'
PEOPLE = U + 'Adapters/ContactsAdapter.java'
x.after(PEOPLE, '    private final boolean needPhonebook;\n', '    private boolean nekoCalls; // NEKO:RH14\n')
x.before(PEOPLE, '        hasPhonebook = !ContactsController', f'        nekoCalls = {CALLS}; // NEKO:RH14\n')
x.sub(PEOPLE, '''                } else if (needPhonebook) {
                    return row < 2;
''', '''                } else if (needPhonebook) {
                    return row < (nekoCalls ? 2 : 1); // NEKO:RH14
''')
x.sub(PEOPLE, '''                } else if (needPhonebook) {
                    return (includeSearch ? 1 : 0) + 4;
''', '''                } else if (needPhonebook) {
                    return (includeSearch ? 1 : 0) + (nekoCalls ? 4 : 3); // NEKO:RH14
''')
x.sub(PEOPLE, '''                } else if (needPhonebook) {
                    if (position < 2) {
''', '''                } else if (needPhonebook) {
                    if (position > 0 && !nekoCalls) position++; // NEKO:RH14
                    if (position < 2) {
''')
x.sub(TABS, '        o.add(R.drawable.msg_calls, getString(R.string.VoipChatRecentCalls)', f'        /* NEKO:RH14 */ if ({CALLS}) o.add(R.drawable.msg_calls, getString(R.string.VoipChatRecentCalls)')
x.sub(P + 'messenger/MessagesController.java', '        return getUserConfig().showCallsTab && !newsFeedAllowed();\n', f'        return getUserConfig().showCallsTab && !newsFeedAllowed() && {CALLS}; // NEKO:RH14\n')
x.sub(U + 'ProfileActivity.java', 'if (ChatObject.canManageCalls(chat) && chatInfo.call == null) {\n', f'if (ChatObject.canManageCalls(chat) && chatInfo.call == null && {CALLS}) {{ // NEKO:RH14\n', 2)
for page in ('ChatActivity.java', 'NewsLinks.java'):
    x.sub(U + page, '''                if (!UserObject.isUserSelf(user)) {
                    options.add(R.drawable.msg_calls, ''', f'''                if (!UserObject.isUserSelf(user) && {CALLS}) {{ // NEKO:RH14
                    options.add(R.drawable.msg_calls, ''')
x.sub(U + 'ChatActivity.java', '''                    items.add((call.reason instanceof TLGen_PhoneCallDiscardReason_phoneCallDiscardReasonMissed || call.reason instanceof TLGen_PhoneCallDiscardReason_phoneCallDiscardReasonBusy) && !message.isOutOwner() ? LocaleController.getString(R.string.CallBack) : LocaleController.getString(R.string.CallAgain));
                    options.add(OPTION_CALL_AGAIN);
                    icons.add(R.drawable.msg_callback);
''', f'''                    if ({CALLS}) {{ // NEKO:RH14
                    items.add((call.reason instanceof TLGen_PhoneCallDiscardReason_phoneCallDiscardReasonMissed || call.reason instanceof TLGen_PhoneCallDiscardReason_phoneCallDiscardReasonBusy) && !message.isOutOwner() ? LocaleController.getString(R.string.CallBack) : LocaleController.getString(R.string.CallAgain));
                    options.add(OPTION_CALL_AGAIN);
                    icons.add(R.drawable.msg_callback);
                    }}
''')

# ---- the hidden section opens with a hold on the main menu button too
x.sub(LIST, '''            optionsItem.setOnLongClickListener(v -> {
''', '''            optionsItem.setOnLongClickListener(v -> {
                if (folderId == 0 && communityId == 0 && org.nekograph.feature.lock.Gate.gesture(this, org.nekograph.feature.lock.LockSettings.MENU)) return true; // NEKO:RH15
''')

# ---- everything goes without sound: one message can go with it, and the send button shows it
SEND, SOUND = M + 'SendMessagesHelper.java', 'org.nekograph.feature.send.SendConfirm.'
BELL = '!notify || MessagesController.getNotificationsSettings(currentAccount).getBoolean("silent_" + peer, false);'
QUIET = f'{SOUND}isQuiet(currentAccount, peer, notify);'
x.sub(SEND, '        if (notify && org.nekograph.feature.send.SendConfirm.silent.on()) return sendMessage(messages, peer, forwardFromMyName, hideCaption, false, scheduleDate, scheduleRepeatPeriod, replyToTopMsg, video_timestamp, payStars, monoForumPeerId, suggestionParams); // NEKO:XS5b\n', '')
x.before(SEND, '                // A widget always keeps who it is from: ', f'                newMsg.silent = {QUIET} // NEKO:XS5b\n')
x.sub(SEND, 'req.silent = ' + BELL, f'req.silent = {QUIET} // NEKO:XS5b')
x.sub(SEND, 'boolean notify = sendMessageParams.notify && !org.nekograph.feature.send.SendConfirm.silent.on(); // NEKO:XS5', 'boolean notify = sendMessageParams.notify;')
x.sub(SEND, 'newMsg.silent = ' + BELL, f'newMsg.silent = {QUIET} // NEKO:XS5')
x.sub(SEND, 'return of(string, null, null, null, null, null, null, null, null, null, dialogId, null, null, null, null, true, null, null, null, null, false, 0, 0, 0, null, null, false);',
      f'return of(string, null, null, null, null, null, null, null, null, null, dialogId, null, null, null, null, true, null, null, null, null, {SOUND}flag(false), 0, 0, 0, null, null, false); // NEKO:XS5')
x.sub(SEND, 'retryMessageObject.messageOwner.params, !retryMessageObject.messageOwner.silent, ', f'retryMessageObject.messageOwner.params, /* NEKO:XS5 */ {SOUND}flag(!retryMessageObject.messageOwner.silent), ')
x.sub(U + 'Components/Premium/LimitReachedBottomSheet.java', '.of(link, user.id, null, null, null, true, null, null, null, false, 0, 0, null, false);', f'.of(link, user.id, null, null, null, true, null, null, null, {SOUND}flag(false), 0, 0, null, false); // NEKO:RH16')
x.sub(U + 'ChatActivity.java', '            sendPhotosGroup(entries, false, 0, false);\n', f'            sendPhotosGroup(entries, {SOUND}flag(false), 0, false); // NEKO:RH16\n')
for file, times in (('Components/AIEditorAlert.java', 1), ('Components/ChatActivityEnterView.java', 2), ('Components/ChatAttachAlert.java', 1), ('DialogsActivity.java', 1),
                    ('PhotoViewer.java', 1), ('iv/ChatAttachAlertRichLayout.java', 1), ('iv/RichEditor.java', 1)):
    x.sub(U + file, 'R.drawable.input_notify_off, getString(R.string.SendWithoutSound), ', f'/* NEKO:RH16 */ {SOUND}soundIcon(), getString({SOUND}soundName()), ', times)
for file in ('Components/ChatActivityEnterView.java', 'Components/ShareAlert.java', 'PhotoAlbumPickerActivity.java', 'PhotoPickerActivity.java'):
    x.sub(U + file, '.setTextAndIcon(LocaleController.getString(R.string.SendWithoutSound), R.drawable.input_notify_off);', f'.setTextAndIcon(LocaleController.getString({SOUND}soundName()), {SOUND}soundIcon()); // NEKO:RH16')
x.sub(U + 'ContentPreviewViewer.java', 'items.add(LocaleController.getString(R.string.SendWithoutSound));', f'items.add(LocaleController.getString({SOUND}soundName())); // NEKO:RH16', 2)
x.sub(U + 'ContentPreviewViewer.java', 'icons.add(R.drawable.input_notify_off);', f'icons.add({SOUND}soundIcon()); // NEKO:RH16', 2)
x.sub(U + 'PhotoPickerActivity.java', '''                            } else {
                                sendSelectedPhotos(true, 0, 0);
''', '''                            } else {
                                sendSelectedPhotos(false, 0, 0); // NEKO:RH16 the entry said it, the photos went with sound
''')
x.sub(U + 'PhotoAlbumPickerActivity.java', '''                        } else {
                            sendSelectedPhotos(selectedPhotos, selectedPhotosOrder, true, 0);
''', '''                        } else {
                            sendSelectedPhotos(selectedPhotos, selectedPhotosOrder, false, 0); // NEKO:RH16
''')
for file, chat in (('Components/ChatActivityEnterView.java', 'dialog_id'), ('Components/ChatAttachAlert.java', 'chatActivity.getDialogId()'), ('PhotoViewer.java', 'parentChatActivity.getDialogId()')):
    KEEP = f'MessagesController.getNotificationsSettings(currentAccount).edit().putBoolean("silent_" + {chat}, !notify).commit();'
    x.sub(U + file, KEEP, f'if (!{SOUND}silent.on()) {KEEP} // NEKO:RH16')
x.before(U + 'Components/ChatActivityEnterView.java', '''            if (countScale < 1) {
                final int r = dp(8);
''', f'''            if (isNewDesignSendButton) {SOUND}mark(this, canvas, backgroundRect.right, backgroundRect.bottom, backgroundRect.height(), 1f - priceProgress); // NEKO:RH17
            else {SOUND}mark(this, canvas, right, cy + h / 2f, h, 1f - priceProgress); // NEKO:RH17
''')
x.after(U + 'Components/ChatActivityEnterView.java', '        public boolean newCounterPos;\n', '        public boolean nekoNoSound; // NEKO:RH17 what it sends never has a sound\n')
x.after(U + 'Gifts/GiftMessageBottomSheet.java', '        writeButton.newCounterPos = true;\n', '        writeButton.nekoNoSound = true; // NEKO:RH17\n')

# ---- before Android 8 the hidden section has its own vibration
x.before(M + 'NotificationsController.java', '''            if (isInApp) {
                if (!preferences.getBoolean("EnableInAppSounds", true)) {
''', f'''            if ({LOCK}Locks.isHidden(currentAccount, dialog_id)) {{ // NEKO:RH18
                vibrate = org.nekograph.core.OwnChannel.vibration({LOCK}LockSettings.vibrate);
                vibrateOnlyIfSilent = false;
            }}
''')

# ---- "Forgot passcode?" stands at the field of the code screen
x.sub(U + 'Components/PasscodeView.java', '    private FrameLayout passwordFrameLayout;\n', '    protected FrameLayout passwordFrameLayout; // NEKO:RH20\n')

# ---- a theme chosen while the open account has one of its own
x.before(U + 'Cells/ThemesHorizontalListCell.java', '''        SharedPreferences.Editor editor = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE).edit();
        editor.putString(currentType == ThemeActivity.THEME_TYPE_NIGHT || themeInfo.isDark() ? "lastDarkTheme" : "lastDayTheme", themeInfo.getKey());
''', f'''        if (currentType != ThemeActivity.THEME_TYPE_NIGHT && {ACCOUNT}AccountTheme.refuses(fragment, themeInfo, -1)) return; // NEKO:RH21
''')
x.before(U + 'DefaultThemesPreviewCell.java', '            Theme.switchThemeWithReveal(info, false, accentId, view);\n', f'            if ({ACCOUNT}AccountTheme.isWorn() && {ACCOUNT}AccountTheme.refuses(parentFragment, info, accentId)) return; // NEKO:RH21\n')
x.after(U + 'ThemePreviewActivity.java', '                Theme.turnOffAutoNight(lastFragment);\n', f'                if (!nightTheme) {ACCOUNT}AccountTheme.installed(lastFragment, applyingTheme); // NEKO:RH21\n')

# ---- the question before a logout says what this app forgets
x.sub(U + 'LogoutActivity.java', 'builder.setMessage(LocaleController.getString(R.string.AreYouSureLogout));', f'builder.setMessage(LocaleController.getString(R.string.AreYouSureLogout) + {ACCOUNT}Accounts.losses(currentAccount)); // NEKO:RH22')
x.sub(U + 'LogoutActivity.java', '.setMessage(AndroidUtilities.replaceTags(grams > 0 ? formatString(R.string.AreYouSureLogoutGrams, GramWallet.formatGramsBalanceWithUnit(grams, false)) : getString(R.string.AreYouSureLogout)))', f'.setMessage(AndroidUtilities.replaceTags((grams > 0 ? formatString(R.string.AreYouSureLogoutGrams, GramWallet.formatGramsBalanceWithUnit(grams, false)) : getString(R.string.AreYouSureLogout)) + {ACCOUNT}Accounts.losses(currentAccount))) // NEKO:RH22')

# ---- an account that is a bot: its own page in the settings, and its chats are deleted on this phone only
x.sub(U + 'SettingsActivity.java', 'items.add(SettingCell.Factory.of(1, ', 'items.add(/* NEKO:RH25 */ org.nekograph.feature.login.BotAccount.isBot(currentAccount) ? org.nekograph.Hook.botRow() : SettingCell.Factory.of(1, ')
x.sub(U + 'SettingsActivity.java', 'case org.nekograph.Hook.ACCOUNTS_ROW: case org.nekograph.Hook.SETTINGS_ROW:', 'case org.nekograph.Hook.ACCOUNTS_ROW: case org.nekograph.Hook.BOT_ROW: case org.nekograph.Hook.SETTINGS_ROW:')
x.sub(M + 'MessagesController.java', '''        if (onlyHistory == 3) {
            return;
        }

        if (!DialogObject.isEncryptedDialog(did)) {
            if (peer == null) {
''', '''        if (onlyHistory == 3 || org.nekograph.feature.login.BotAccount.deletesHere(currentAccount, taskId)) { // NEKO:RH23
            return;
        }

        if (!DialogObject.isEncryptedDialog(did)) {
            if (peer == null) {
''')

# ---- the app's own passcode can lock at once, too
x.before(U + 'PasscodeActivity.java', '''                        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                        builder.setTitle(LocaleController.getString(R.string.AutoLock));
''', f'''                        if ({LOCK}AutoLock.pick(this, () -> listAdapter.notifyItemChanged(position))) return; // NEKO:RH24
''')
x.sub(U + 'PasscodeActivity.java', 'textCell.setTextAndValue(LocaleController.getString(R.string.AutoLock), val, true);', 'textCell.setTextAndValue(LocaleController.getString(R.string.AutoLock), SharedConfig.autoLockIn == 1 ? LocaleController.getString(R.string.NekoLockInstant) : val, true); // NEKO:RH24')

x.finish()
