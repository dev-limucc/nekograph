"""Leaving the app closes what is guarded, pickers do not count as leaving, the card among the recent apps; hidden and paused accounts in widgets, launcher, watch, logout and calls."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
A, M, U = P + 'ui/LaunchActivity.java', P + 'messenger/', P + 'ui/'
LOCK, HIDDEN = 'org.nekograph.feature.lock.', 'org.nekograph.feature.lock.HiddenAccounts.'
ACCOUNTS = 'org.nekograph.feature.account.Accounts.'
CALLS = 'org.nekograph.feature.lock.Caller.isIgnored('

# ---- screenshots stay possible: only the card among the recent apps is held back
x.sub(A, '(SharedConfig.passcodeHash.length() > 0 || org.nekograph.feature.lock.Locks.isOpen()) && !SharedConfig.allowScreenCapture); // NEKO:VG10',
      f'SharedConfig.passcodeHash.length() > 0 && !SharedConfig.allowScreenCapture || {LOCK}RecentsCard.needsWindow()); // NEKO:VG10')
x.after(A, 'org.nekograph.feature.general.ScreenLight.front(false); // NEKO:GI1\n', f'        {LOCK}RecentsCard.front(false); flagSecureReason.invalidate(); // NEKO:HA16\n')
x.sub(A, 'org.nekograph.Hook.appResumed(); // NEKO:APP2', 'org.nekograph.Hook.appResumed(); flagSecureReason.invalidate(); // NEKO:APP2')
x.sub(U + 'PhotoViewer.java', 'if (org.nekograph.feature.lock.Locks.isSecure() || chatActivity != null && chatActivity.getCurrentEncryptedChat() != null || // NEKO:VG77', 'if (chatActivity != null && chatActivity.getCurrentEncryptedChat() != null ||')
x.sub(U + 'Stories/StoryViewer.java', 'allowScreenshots = !isShowing || allowScreenshots && !org.nekograph.feature.lock.Locks.isSecure(); // NEKO:VG78', 'allowScreenshots = !isShowing || allowScreenshots;')

# ---- leaving
x.before(A, '''    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
''', f'''    @Override
    public void startActivityForResult(Intent intent, int requestCode, Bundle options) {{ // NEKO:HA1
        super.startActivityForResult(intent, requestCode, options);
        if (requestCode >= 0) {LOCK}Gate.expect(true);
    }}

''')
x.sub(A, '''            if (lastFragment != null) {
                Bundle args = lastFragment.getArguments();
''', f'''            if (lastFragment != null && !{HIDDEN}isHidden(currentAccount)) {{ // NEKO:HA2
                Bundle args = lastFragment.getArguments();
''')
x.sub(U + 'PhotoViewer.java', 'PipCoordinator.getInstance().findFloating() != null || !isPlaying) {', f'PipCoordinator.getInstance().findFloating() != null || !isPlaying || {LOCK}Viewers.staysInside(currentMessageObject)) {{ // NEKO:HA14')
x.sub(U + 'PhotoViewer.java', 'return pipAvailable && isPlaying() && !isEmbedVideo;', f'return pipAvailable && isPlaying() && !isEmbedVideo && !{LOCK}Viewers.staysInside(currentMessageObject); // NEKO:HA15')

# ---- the account in use
x.sub(A, 'org.nekograph.feature.lock.Locks.close(); // NEKO:VG11', 'org.nekograph.Hook.accountSwitched(account); // NEKO:VG11')
x.sub(A, '''        if (account != -1) {
            switchToAccount(account, true);
''', f'''        if (account != -1) {{
            switchToAccount({ACCOUNTS}latest(account), true); // NEKO:HA3
''')
x.sub(M + 'MessagesController.java', '''                if (account != -1) {
                    UserConfig.selectedAccount = account;
''', f'''                if (account != -1) {{
                    {ACCOUNTS}switching(account = {ACCOUNTS}latest(account)); // NEKO:HA4
                    UserConfig.selectedAccount = account;
''')

# ---- calls
x.after(M + 'MessagesController.java', '''                                    FileLog.d("ignoring too old call");
                                }
                                continue;
                            }
''', f'''                            if ({CALLS}currentAccount, call.admin_id)) continue; // NEKO:HA5
''')
x.sub(M + 'voip/VoIPGroupNotification.java', 'currentState != null && currentState.call_id == call_id) return;', f'currentState != null && currentState.call_id == call_id || {CALLS}account, dialogId)) return; // NEKO:HA6')

# ---- widgets, watch, launcher
for name, hook in ('Chats', 'HA7'), ('Contacts', 'HA8'), ('Feed', 'HA9'):
    x.sub(M + name + 'WidgetService.java', 'if (accountInstance == null || !accountInstance.getUserConfig().isClientActivated()) {', f'if (accountInstance == null || !accountInstance.getUserConfig().isClientActivated() || {HIDDEN}isHidden(accountInstance.getCurrentAccount())) {{ // NEKO:{hook}')
x.before(U + 'WearAuthSheet.java', '''        if (accountNumbers.isEmpty())
''', '''        org.nekograph.feature.account.Accounts.sort(accountNumbers); // NEKO:HA10
''')
x.sub(U + 'WearAuthSheet.java', 'new int[] { UserConfig.selectedAccount };', 'new int[] { accountNumbers.contains(UserConfig.selectedAccount) ? UserConfig.selectedAccount : accountNumbers.get(0) }; // NEKO:HA11')
x.sub(M + 'MediaDataController.java', '''        if (Build.VERSION.SDK_INT < 23) {
            return;
        }
        int maxShortcuts =''', '''        if (Build.VERSION.SDK_INT < 23 || currentAccount != UserConfig.selectedAccount) { // NEKO:HA12
            return;
        }
        int maxShortcuts =''')
x.sub(M + 'MediaDataController.java', '''        if (SharedConfig.passcodeHash.length() <= 0) {
            for (int a = 0; a < hints.size(); a++) {''', f'''        if (SharedConfig.passcodeHash.length() <= 0 && !{HIDDEN}isHidden(currentAccount)) {{ // NEKO:HA13
            for (int a = 0; a < hints.size(); a++) {{''')
x.sub(M + 'NotificationsController.java', 'if (org.nekograph.feature.lock.Locks.isGuarded(currentAccount, did) /* NEKO:VG62 */ ||', f'if (org.nekograph.feature.lock.Locks.isGuarded(currentAccount, did) || {HIDDEN}isHidden(currentAccount) /* NEKO:VG62 */ ||')
x.finish()
