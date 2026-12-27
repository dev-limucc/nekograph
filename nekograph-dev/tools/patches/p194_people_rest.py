"""People, accounts and what runs in the background, the rest: logging out of an account that is not the open one, members, blocked channels, the theme of an account at night."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
ACCOUNTS = 'org.nekograph.feature.account.Accounts.'

# ---- a logout: an account without a network has to get one first, or the server never hears of it
x.after(P + 'messenger/MessagesController.java', '        if (type != 0) org.nekograph.feature.kept.Kept.forgetAccount(currentAccount); // NEKO:RI4\n',
        f'        if (type == 1) {ACCOUNTS}connectAgain(currentAccount); // NEKO:RS1\n')
# ---- the question of the page, which also names the money of the wallet that goes with the account, for the menu of any account
L = P + 'ui/LogoutActivity.java'
x.sub(L, '''    public void showLogOutDialog() {
        final AlertDialog progressDialog = new AlertDialog(getContext(), AlertDialog.ALERT_TYPE_SPINNER);
''', '''    public void showLogOutDialog() { showLogOutDialog(getContext(), currentAccount, () -> { }); } // NEKO:RS2

    public static void showLogOutDialog(Context context, int currentAccount, Runnable done) { // NEKO:RS2
        final AlertDialog progressDialog = new AlertDialog(context, AlertDialog.ALERT_TYPE_SPINNER);
''')
x.sub(L, '            showLogOutDialog(localGramBalance);\n', '            showLogOutDialog(context, currentAccount, done, localGramBalance); // NEKO:RS2\n')
x.sub(L, '''    public void showLogOutDialog(long grams) {
        new AlertDialog.Builder(getContext())
''', '''    private static void showLogOutDialog(Context context, int currentAccount, Runnable done, long grams) { // NEKO:RS2
        new AlertDialog.Builder(context)
''')
x.sub(L, '''                MessagesController.getInstance(currentAccount).performLogout(1);
            })
''', '''                MessagesController.getInstance(currentAccount).performLogout(1);
                done.run(); // NEKO:RS2
            })
''')
# ---- without a network nobody tells how much there is: no waiting for it, the question says so
x.sub(P + 'ui/Wallet/GramWallet.java', '''        if (!MessagesController.getInstance(currentAccount).config.walletAvailable.get()) {
            whenDone.run();
''', f'''        if (!MessagesController.getInstance(currentAccount).config.walletAvailable.get() || {ACCOUNTS}isOff(currentAccount)) {{ // NEKO:RS10
            whenDone.run();
''')
# ---- another kind of members while the first part is still on its way: that answer is about the old kind
x.sub(P + 'ui/ChatUsersActivity.java', '            }, () -> loadChatParticipants(0, 200));\n', '''            }, () -> {
                loadingUsers = true;
                org.nekograph.Hook.askAnew(this, () -> { // NEKO:RS3
                    loadingUsers = false;
                    loadChatParticipants(0, 200);
                });
            });
''')
# ---- a channel can be blocked too, its page did not open
x.sub(P + 'ui/PrivacyUsersActivity.java', '''                if (currentType == TYPE_BLOCKED) {
                    Bundle args = new Bundle();
''', '''                if (currentType == TYPE_BLOCKED && nekoShown.get(position - usersStartRow) > 0) { // NEKO:RS4
                    Bundle args = new Bundle();
''')
# ---- the theme of an account that is opened at night: the day brings it
x.after(P + 'ui/ActionBar/Theme.java', '''        return currentDayTheme != null ? currentDayTheme : defaultTheme;
    }
''', '''
    public static void setCurrentTheme(ThemeInfo theme) { // NEKO:RS5
        currentDayTheme = theme;
        MessagesController.getGlobalMainSettings().edit().putString("theme", theme.getKey()).apply();
    }
''')
# ---- with an automatic night Telegram lets the day have only a light one, and takes one dark theme for as good as another
x.after(P + 'ui/ActionBar/Theme.java', '            ThemeInfo dayTheme = currentDayTheme;\n', '            final boolean nekoOwn = org.nekograph.feature.account.AccountTheme.isOwn(dayTheme); // NEKO:RS6\n')
x.sub(P + 'ui/ActionBar/Theme.java', 'selectedAutoNightType != AUTO_NIGHT_TYPE_NONE && defaultTheme != null) {\n', 'selectedAutoNightType != AUTO_NIGHT_TYPE_NONE && defaultTheme != null && !nekoOwn) {\n')
x.sub(P + 'ui/ActionBar/Theme.java', 'dayTheme != null && currentTheme.isDark() != dayTheme.isDark())) {\n', 'dayTheme != null && (nekoOwn || currentTheme.isDark() != dayTheme.isDark()))) {\n')
# ---- the two buttons for day and night of Telegram's pages: a night by hand stays in all accounts, a dark theme from the list does not
x.before(P + 'ui/ThemeActivity.java', '                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, themeInfo, false, pos, -1, toDark, menuItem.getIconView());\n',
         '                    org.nekograph.feature.account.AccountTheme.pressed(themeInfo); // NEKO:RS9\n')
x.before(P + 'ui/DefaultThemesPreviewCell.java', '                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, themeInfo, false, pos, -1, toDark, dayNightCell.getImageView(), dayNightCell, then);\n',
         '                    org.nekograph.feature.account.AccountTheme.pressed(themeInfo); // NEKO:RS9\n')
# ---- the sheet for the theme of a chat shows the whole app by day or by night, and at its end puts on the last theme of a list: what was chosen before comes back, that of an account too
C = P + 'ui/Components/ChatThemeBottomSheet.java'
x.after(C, '    private final boolean originalIsDark;\n', '''    private final Theme.ThemeInfo nekoDay = Theme.getCurrentTheme(); // NEKO:RS11
    private final boolean nekoByDay = nekoDay == Theme.getActiveTheme(); // NEKO:RS11
''')
x.before(C, '        appThemeSwitched = false;\n        startChatReveal(reveal);\n', '''        if (Theme.getCurrentTheme() != nekoDay) { // NEKO:RS11
            Theme.setCurrentTheme(nekoDay);
            if (nekoByDay) switchAppTheme(nekoDay);
        }
''')
# ---- the window of the "Reply" button can be what starts the app: the accounts are not loaded then, and what is unread still has to be read
W = P + 'ui/PopupNotificationActivity.java'
x.after(W, '''    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
''', '        ApplicationLoader.postInitApplication(); // NEKO:RS7\n')
x.sub(W, '            org.nekograph.feature.notify.Notices.fillReplies(account); // NEKO:NT9\n', '''            final boolean nekoRead = org.nekograph.feature.notify.Notices.fillReplies(account, intent, () -> { if (!isFinishing() && !finished) handleIntent(intent); }); // NEKO:NT9
            popupContainer.setVisibility(nekoRead ? View.VISIBLE : View.INVISIBLE); // NEKO:NT9
            if (!nekoRead) return; // NEKO:NT9
''')
x.sub(P + 'messenger/NotificationsController.java', '    private static final DispatchQueue2 notificationsQueue = new DispatchQueue2("notificationsQueue");\n',
      '    public static final DispatchQueue2 notificationsQueue = new DispatchQueue2("notificationsQueue"); // NEKO:RS8\n')
x.finish()
