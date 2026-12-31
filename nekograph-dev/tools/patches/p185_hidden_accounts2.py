"""Hidden accounts, second part: the lists and rows that still told of them, windows of other apps, Android's notifications and channels, live locations, calls, and what the app wrote into the phone and its gallery."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
A, M, U = P + 'ui/LaunchActivity.java', P + 'messenger/', P + 'ui/'
N, L, B = M + 'NotificationsController.java', M + 'LocationController.java', M + 'ContactsController.java'
LOCK, HIDDEN = 'org.nekograph.feature.lock.', 'org.nekograph.feature.lock.HiddenAccounts.'
ACCOUNTS = 'org.nekograph.feature.account.Accounts.'
CALLER = 'org.nekograph.feature.lock.Caller.'
SORT = f'        {ACCOUNTS}sort(accountNumbers); // NEKO:'

# ---- which accounts and how many: what exists only with several of them counts those that are shown
x.sub(U + 'DialogsActivity.java', 'if (allowSwitchAccount && UserConfig.getActivatedAccountsCount() > 1) {', f'if (allowSwitchAccount && {ACCOUNTS}count() > 1) {{ // NEKO:HF1')
x.before(U + 'DialogsActivity.java', '''        ItemOptions o = ItemOptions.makeOptions(this, view);
        if (accountNumbers.size() > 0) {
''', SORT + 'HF2\n')
x.sub(U + 'Components/AlertsCreator.java', '        if (UserConfig.getActivatedAccountsCount() < 2) {', f'        if ({ACCOUNTS}count() < 2) {{ // NEKO:HF3')
x.sub(A, 'state == 0 && UserConfig.getActivatedAccountsCount() >= 2 && auth != null) {', f'state == 0 && {ACCOUNTS}count() >= 2 && auth != null) {{ // NEKO:HF4')
x.sub(U + 'ExternalActionActivity.java', '} else if (activatedAccountsCount >= 2) {', f'}} else if ({ACCOUNTS}count() >= 2) {{ // NEKO:HF5')
for call in 'handleIntent(getIntent(), false, savedInstanceState != null,', 'handleIntent(intent, true, false, false,':
    x.before(U + 'ExternalActionActivity.java', '        ' + call, f'        switchToAccount({HIDDEN}outside()); // NEKO:HF5\n')
x.sub(U + 'NotificationsSettingsActivity.java', '        if (UserConfig.getActivatedAccountsCount() > 1) {', f'        if ({ACCOUNTS}count() > 1) {{ // NEKO:HF6')
x.before(U + 'OAuthSheet.java', '        final boolean bot = request.peer != null;\n', SORT + 'HF7\n')
x.sub(U + 'SettingsActivity.java', 'org.nekograph.Hook.settingsRows(items); // NEKO:SE1', 'org.nekograph.Hook.settingsRows(items, !accountNumbers.isEmpty()); // NEKO:SE1')

# the check stays: without it the login would go on, with a saved token even without a code
for same, hook in ('PhoneNumberUtils.compare(phone, userPhone)', 'HF22'), ('userConfig.getClientUserId() == userId', 'HF24'):
    x.after(U + 'LoginActivity.java', f'                        if ({same} && ConnectionsManager.getInstance(a).isTestBackend() == testBackend) {{\n', f'                            if (nekoRefuses(a)) return; // NEKO:{hook}\n')
x.before(U + 'LoginActivity.java', '    private void needShowAlert(String title, String text) {\n', f'''    /** A hidden account is confirmed to nobody: the answer is the same as after too many attempts. */
    private boolean nekoRefuses(int account) {{ // NEKO:HF22
        if (!{HIDDEN}isSecret(account)) return false;
        needShowAlert(getString(R.string.RestorePasswordNoEmailTitle), getString(R.string.FloodWait));
        needHideProgress(false);
        return true;
    }}

''')
x.sub(A, 'cfg.getClientUserId() == wantUserId) {', f'cfg.getClientUserId() == wantUserId && !{HIDDEN}isSecret(a)) {{ // NEKO:HF23')

# ---- notifications
x.sub(N, '                if (UserConfig.getActivatedAccountsCount() > 1) {', f'                if ({ACCOUNTS}isNamed(currentAccount)) {{ // NEKO:HF8')
x.sub(M + 'voip/VoIPService.java', '\t\t\tif (UserConfig.getActivatedAccountsCount() > 1) {', f'\t\t\tif ({ACCOUNTS}isNamed(currentAccount)) {{ // NEKO:HF9')
x.sub(N, '''            if (!getUserConfig().isClientActivated()
                    || !SharedConfig.showNotificationsForAllAccounts''', f'''            if ({HIDDEN}isSilent(currentAccount) /* NEKO:HF10 */ || !getUserConfig().isClientActivated()
                    || !SharedConfig.showNotificationsForAllAccounts''')
x.sub(N, 'String channelId = "wallet_tonconnect_" + currentAccount;', f'String channelId = "wallet_tonconnect_" + {HIDDEN}visible(currentAccount); // NEKO:HF10')
x.sub(N, '''            editor.commit();

            if (Build.VERSION.SDK_INT >= 26) {
                try {
                    systemNotificationManager.deleteNotificationChannelGroup("channels" + currentAccount);
''', '''            editor.commit();
        });
        nekoForgetChannels();
    }

    public void nekoForgetChannels() { // NEKO:HF11 the second half of cleanup
        notificationsQueue.postRunnable(() -> {
            channelGroupsCreated = false;
            if (Build.VERSION.SDK_INT >= 26) {
                try {
                    systemNotificationManager.deleteNotificationChannelGroup("reactions" + currentAccount);
                    systemNotificationManager.deleteNotificationChannel("wallet_tonconnect_" + currentAccount);
                    systemNotificationManager.deleteNotificationChannelGroup("channels" + currentAccount);
''')
INSIDE = f'{LOCK}Viewers.staysInside(messageObject)'
x.sub(N, 'if (messageObject.isReactionPush ||\n', f'if (messageObject.isReactionPush || {INSIDE} || // NEKO:HF12\n')
x.sub(N, '''                long dialog_id = messageObject.getDialogId();
                if (messageObject.messageOwner.mentioned && messageObject.messageOwner.action instanceof TLGen_MessageAction_messageActionPinMessage ||
                        DialogObject.isEncryptedDialog(dialog_id) || messageObject.messageOwner.peer_id.channel_id != 0 && !messageObject.isSupergroup()) {
                    continue;
                }
                popupArray.add(0, messageObject);
''', f'''                long dialog_id = messageObject.getDialogId();
                if ({INSIDE} || // NEKO:HF13
                        messageObject.messageOwner.mentioned && messageObject.messageOwner.action instanceof TLGen_MessageAction_messageActionPinMessage ||
                        DialogObject.isEncryptedDialog(dialog_id) || messageObject.messageOwner.peer_id.channel_id != 0 && !messageObject.isSupergroup()) {{
                    continue;
                }}
                popupArray.add(0, messageObject);
''')
x.sub(N, 'if (messageObject.isStoryReactionPush || org.nekograph.feature.lock.Locks.isGuarded(currentAccount, dialogId)) return 0; // NEKO:VG48',
      f'if (messageObject.isStoryReactionPush || {LOCK}Locks.isGuarded(currentAccount, dialogId) || {INSIDE} || {ACCOUNTS}isQuiet(currentAccount)) return 0; // NEKO:VG48')
x.sub(N, 'if (Build.VERSION.SDK_INT >= 28 && selfPerson == null) {', f'if (Build.VERSION.SDK_INT >= 28 && selfPerson == null && !{HIDDEN}isHidden(currentAccount)) {{ // NEKO:HF21')
x.after(N, 'Intent shortcutIntent = new Intent(ApplicationLoader.applicationContext, OpenChatReceiver.class);\n', f'            shortcutIntent.putExtra({ACCOUNTS}OWNER, currentAccount); // NEKO:HF37\n')
for name in 'dialogId', 'lastDialogId':
    x.sub(N, f'setChannelId({LOCK}Locks.isHidden(currentAccount, {name}) ?', f'setChannelId({LOCK}Locks.isHidden(currentAccount, {name}) || {HIDDEN}isHidden(currentAccount) ?')

x.sub(U + 'PopupNotificationActivity.java', 'popupMessages.addAll(NotificationsController.getInstance(a).popupMessages);',
      f'popupMessages.addAll(NotificationsController.getInstance(a).popupMessages); popupMessages.removeIf({LOCK}Viewers::staysInside); // NEKO:HF20', 2)

# ---- calls: who calls a hidden chat or account, and what its bar, its page and Android's notification name
V, GROUP = M + 'voip/VoIPService.java', M + 'voip/VoIPGroupNotification.java'
for one in 'user', 'chat':
    x.sub(V, f'\t\treturn {one};\n', f'\t\treturn {CALLER}inside(currentAccount, {one}); // NEKO:HF25\n')
x.after(V, '\tpublic String getTitle() {\n', f'''\t\tfinal TLGen_User user = {CALLER}outside(currentAccount, this.user); // NEKO:HF26
\t\tfinal TLGen_Chat chat = {CALLER}outside(currentAccount, this.chat); // NEKO:HF26
''')
x.after(V, '\t\tif (!notificationsDisabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {\n', f'\t\t\tfinal TLGen_User user = {CALLER}outside(currentAccount, this.user); // NEKO:HF26\n')
x.after(V, '\tpublic static Bitmap getRoundAvatarBitmap(Context context, int currentAccount, TLObject userOrChat) {\n', f'\t\tuserOrChat = {CALLER}outside(currentAccount, userOrChat); // NEKO:HF26\n')
x.sub(M + 'voip/VoIPPreNotificationService.java', 'return MessagesController.getInstance(currentAccount).getUser(userId);', f'return {CALLER}inside(currentAccount, MessagesController.getInstance(currentAccount).getUser(userId)); // NEKO:HF27')
x.sub(M + 'voip/VoIPPreNotificationService.java', 'final TLGen_User user = MessagesController.getInstance(account).getUser(user_id);', f'final TLGen_User user = {CALLER}outside(account, MessagesController.getInstance(account).getUser(user_id)); // NEKO:HF27')
x.sub(GROUP, 'return MessagesController.getInstance(currentAccount).getUser(dialogId);', f'return {CALLER}inside(currentAccount, MessagesController.getInstance(currentAccount).getUser(dialogId)); // NEKO:HF28')
x.sub(GROUP, 'TLObject obj = MessagesController.getInstance(account).getUserOrChat(dialogId);', f'TLObject obj = {CALLER}outside(account, MessagesController.getInstance(account).getUserOrChat(dialogId)); // NEKO:HF28')
x.sub(GROUP, 'String personName = !TextUtils.isEmpty(names) ? names :', f'String personName = !TextUtils.isEmpty(names) && !{CALLER}hidesNames(account) /* NEKO:HF28 */ ? names :')
x.sub(U + 'VoIPFragment.java', 'final TLObject obj = MessagesController.getInstance(currentAccount).getUserOrChat(did);', f'final TLObject obj = {CALLER}inside(currentAccount, MessagesController.getInstance(currentAccount).getUserOrChat(did)); // NEKO:HF29')
BAR, WINDOW = U + 'Components/FragmentContextView.java', U + 'Components/GroupCallPipAlertView.java'
x.sub(BAR, '                    call = VoIPService.getSharedInstance().groupCall;', f'                    call = {CALLER}people(VoIPService.getSharedInstance()); // NEKO:HF30')
x.sub(U + 'Components/GroupCallPip.java', '                call = voIPService.groupCall;', f'                call = {CALLER}people(voIPService); // NEKO:HF31')
for path, few, hook in (BAR, '<= 1', 'HF30'), (WINDOW, '== 1', 'HF31'):
    for title, joined in (f'if (service.groupCall.sortedParticipants.size() {few}) {{', f' || {CALLER}people(service) == null'), ('if (!TextUtils.isEmpty(service.groupCall.call.title)) {', f' && {CALLER}people(service) != null'):
        x.sub(path, title, title[:-3] + joined + f') {{ // NEKO:{hook}')
x.sub(U + 'Components/voip/VoIPHelper.java', 'sb.append(DialogObject.getShortName(account, dialogId));', f'sb.append({CALLER}name(account, dialogId)); // NEKO:HF32')
for one in 'controller.getUser(peerId)', 'controller.getChat(-peerId)':
    x.sub(U + 'Components/voip/GroupCallPipContent.java', f' = {one};', f' = {CALLER}inside(account, {one}); // NEKO:HF33')
x.after(U + 'GroupCallActivity.java', '''        if (groupCallInstance != null || RtmpStreamActivity.instance != null || schedulePeer == null && VoIPService.getSharedInstance() == null) {
            return;
        }
''', f'        if (schedulePeer == null && {CALLER}asksFirst(activity, () -> create(activity, account, scheduleChat, schedulePeer, hasFewPeers, scheduledHash))) return; // NEKO:HF34\n')

# ---- live locations: the service goes on for all accounts, the app tells of those that may be seen
x.sub(L, '        if (getLocationsCount() > 0) {', f'        if ({LOCK}LockLists.isSharing()) {{ // NEKO:HF14')
x.sub(L, 'count += LocationController.getInstance(a).sharingLocationsUI.size();', f'count += {LOCK}LockLists.sharing(a).size(); // NEKO:HF14')
x.sub(A, '''            } else if (showLocations) {
                if (!actionBarLayout.getFragmentStack().isEmpty()) {''', '''            } else if (showLocations) {
                if (!actionBarLayout.getFragmentStack().isEmpty() && org.telegram.messenger.LocationController.getLocationsCount() > 0) { // NEKO:HF15''')

# ---- the phone: its list of accounts, its contacts and its gallery
x.sub(B, 'if (acc.name.equals("" + user.id)) {\n                                if (b == currentAccount) {', f'if (acc.name.equals("" + user.id) && !{HIDDEN}isHidden(b)) {{ // NEKO:HF16\n                                if (b == currentAccount) {{')
x.sub(B, 'am.addAccountExplicitly(systemAccount, "", null);', f'if ({HIDDEN}isHidden(currentAccount)) systemAccount = null; else am.addAccountExplicitly(systemAccount, "", null); // NEKO:HF17', 2)
x.sub(U + 'NotificationPermissionDialog.java', 'if (messagesStorage != null) {', f'if (messagesStorage != null && !{HIDDEN}isHidden(a)) {{ // NEKO:HF18')

# all that is left in a widget of a hidden account is the row to edit it: without the account a tap opens the page in the one in use and asks for no code
for name in 'Chats', 'Contacts':
    put = 'extras.putInt("currentAccount", accountInstance.getCurrentAccount());'
    page = '\n            Intent fillInIntent = new Intent();'
    x.sub(M + f'{name}WidgetService.java', put + page, f'if (!{HIDDEN}isHidden(accountInstance.getCurrentAccount())) {put} // NEKO:HF38{page}')

x.after(M + 'SaveToGallerySettingsHelper.java', '    public static boolean needSave(int flag, FilePathDatabase.FileMeta metaData, MessageObject messageObject, int currentAccount) {\n',
        f'        if (metaData != null && {LOCK}Viewers.staysInside(currentAccount, metaData.dialogId)) return false; // NEKO:HF35\n')

# ---- wrong codes: the code of another section, or a finger there, must not wipe them
CODE = U + 'Components/PasscodeView.java'
for old, new in (('                SharedConfig.increaseBadPasscodeTries();\n', '                onWrongCode(); // NEKO:HF36\n'), ('        SharedConfig.badPasscodeTries = 0;\n', '        onRightCode(); // NEKO:HF36\n')):
    x.sub(CODE, old, new)
x.after(CODE, '    protected boolean useFingerprint() { return SharedConfig.useFingerprintLock; } // NEKO:VG1\n', '''    protected void onWrongCode() { SharedConfig.increaseBadPasscodeTries(); } // NEKO:HF36
    protected void onRightCode() { SharedConfig.badPasscodeTries = 0; } // NEKO:HF36
    /** A question of Android takes every touch, so none is there: the keys must be. */
    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent event) { // NEKO:HA20
        if (!pinShown && !dismissing && retryTextView.getVisibility() != VISIBLE) {
            showPin(true);
            if (passcodeType() == SharedConfig.PASSCODE_TYPE_PIN) return true; // the finger may be on a key that nobody could see
        }
        return super.dispatchTouchEvent(event);
    }
''')

# ---- the keys of the code page: they come back when no finger is asked for, and end above Android's bar
x.sub(CODE, '    protected void checkFingerprint() {\n        if (dismissing) return;\n', '''    /** Not at once: the finger that has opened the page before is still being answered, and with that answer Android takes this question away too. */
    protected void checkFingerprint() { AndroidUtilities.runOnUIThread(this::nekoAskFinger); } // NEKO:HA17

    private void nekoAskFinger() { // NEKO:HA17
        if (dismissing || !isAttachedToWindow()) return;
''')
x.sub(CODE, '''            if (retryTextView.getVisibility() != VISIBLE) {
                numbersFrameLayout.setVisibility(VISIBLE);
            }
''', '            numbersFrameLayout.setVisibility(VISIBLE); // NEKO:HA19 a text password has taken it away; while the user has to wait it is hidden by its alpha\n')
SHOW = 'if (retryTextView.getVisibility() != VISIBLE) showPin(true); // NEKO:HA19\n'
x.sub(CODE, '                    imageView.playAnimation();\n                    showPin(true);\n', '                    imageView.playAnimation();\n                    ' + SHOW)
x.after(CODE, '            setAlpha(1.0f);\n            onAnimationUpdate(shownT = 1f);\n', '            ' + SHOW)
x.after(CODE, '                    float scale = Math.min((float) parentHeight / height, 1f);\n', '                    nekoFit = scale; // NEKO:HA18\n')
for side in 'XY': x.sub(CODE, f'numbersFrameLayout.setScale{side}(AndroidUtilities.lerp(.8f, 1f, t));', f'numbersFrameLayout.setScale{side}(nekoFit * AndroidUtilities.lerp(.8f, 1f, t)); // NEKO:HA18', 2)
x.before(CODE, '    private boolean pinShown = true;\n', '    private float nekoFit = 1f; // NEKO:HA18 the size at which the keys have room\n')
x.before(CODE, '        int headerMargin = dp(landscape ? 52 : 82);\n', '''        layoutParams = (LayoutParams) numbersContainer.getLayoutParams(); // NEKO:HA18
        layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT;
        // asked of its own window: when the app starts with this page, the other one has not told the height yet
        final androidx.core.view.WindowInsetsCompat bars = androidx.core.view.ViewCompat.getRootWindowInsets(this);
        layoutParams.bottomMargin = bars == null ? AndroidUtilities.navigationBarHeight : AndroidUtilities.getDefaultWindowInsets(bars, false).bottom;

''')

# ---- a car or another app that plays music
for name in 'TelegramMediaSession.java', 'car/HomeScreen.java':
    x.sub(M + name, 'currentAccount = UserConfig.selectedAccount;', f'currentAccount = {HIDDEN}visible(UserConfig.selectedAccount); // NEKO:HF19', 2)

# ---- the same person may write to two accounts: the second notification took the place of the first
x.sub(N, 'internalId = Integer.MAX_VALUE - 1;', 'internalId = Integer.MAX_VALUE - 1 - currentAccount; // NEKO:NT47')
x.sub(N, 'internalId = (int) dialogKey.dialogId + (int) (dialogKey.dialogId >> 32);', 'internalId = (int) dialogKey.dialogId + (int) (dialogKey.dialogId >> 32) + currentAccount * 1000003; // NEKO:NT47')
x.finish()
