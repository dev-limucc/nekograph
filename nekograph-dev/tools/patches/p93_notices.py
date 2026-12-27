"""Notifications, auto answer, accounts and proxy tools."""
import sys, pathlib
here = pathlib.Path(__file__).resolve()
sys.path[:0] = [str(here.parent), str(here.parents[2] / 'tools/patches')]
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
F = 'org.nekograph.feature.'
N, U, P, S = F + 'notify.Notices', F + 'account.Accounts', F + 'proxy.ProxyTools', J + 'messenger/SharedConfig.java'

C = J + 'messenger/NotificationsController.java'
x.before(C, """        ArrayList<MessageObject> popupArrayAdd = new ArrayList<>(0);
        notificationsQueue.postRunnable(() -> {
            boolean added = false;
""", f'        {F}notify.AutoAnswer.received(currentAccount, messageObjects, openedDialogId); // NEKO:NT1\n')
x.sub(C, '        if (!getUserConfig().isClientActivated() || pushMessages.isEmpty() && storyPushMessages.isEmpty() ||',
      f'        if ({U}.isQuiet(currentAccount) /* NEKO:NT2 */ || !getUserConfig().isClientActivated() || pushMessages.isEmpty() && storyPushMessages.isEmpty() ||')
x.sub(C, '            if (!controller.showBadgeNumber) {', f'            if (!controller.showBadgeNumber || {U}.isQuiet(a)) {{ // NEKO:NT3')
x.after(C, '                inboxStyle.setBigContentTitle(name);\n', '                ArrayList<String> lines = new ArrayList<>(); // NEKO:NT4\n')
x.sub(C, '                    inboxStyle.addLine(message);\n', '                    lines.add(message); // NEKO:NT4b\n')
x.before(C, '                inboxStyle.setSummaryText(detailText);\n', f'                {N}.fill(inboxStyle, lines); // NEKO:NT4c\n')
x.sub(C, '                    .setGroupSummary(true)\n', f'                    .setGroupSummary({N}.inlineReply.on()) // NEKO:NT5\n')
x.before(C, '            if (!hasCallback && Build.VERSION.SDK_INT < 24 && SharedConfig.passcodeHash.length() == 0 && hasMessagesToReply()) {\n',
         f'            if (!hasCallback && SharedConfig.passcodeHash.length() == 0) {N}.buttons(mBuilder, currentAccount, hasMessagesToReply()); // NEKO:NT6\n')
x.sub(C, '        if (Build.VERSION.SDK_INT <= 19) {\n            notificationManager.notify(notificationId, mainNotification);',
      f'        if (Build.VERSION.SDK_INT <= 19 || {N}.onlySummary(notificationManager, wearNotificationsIds)) {{ // NEKO:NT7\n            notificationManager.notify(notificationId, mainNotification);')
x.before(J + 'messenger/PopupReplyReceiver.java', '        NotificationsController.getInstance(currentAccount).forceShowPopupForReply();\n',
         f'        if ({N}.read(context, currentAccount, intent)) return; // NEKO:NT8\n')
W = J + 'ui/PopupNotificationActivity.java'
x.before(W, '            popupMessages.addAll(NotificationsController.getInstance(account).popupReplyMessages);\n', f'            {N}.fillReplies(account); // NEKO:NT9\n')
x.after(W, """    private void updateInterfaceForCurrentMessage(int move) {
        if (actionBar == null) {
            return;
        }
""", f'        {N}.shown(currentMessageObject); // NEKO:NT10\n')

x.sub(J + 'messenger/UserConfig.java', """    public final static int MAX_ACCOUNT_DEFAULT_COUNT = 3;
    public final static int MAX_ACCOUNT_COUNT = 4;
""", """    public final static int MAX_ACCOUNT_DEFAULT_COUNT = 10; // NEKO:NT11
    public final static int MAX_ACCOUNT_COUNT = 10; // NEKO:NT11b
""")
x.sub(C, '        notificationId = currentAccount + 1;', '        notificationId = currentAccount + (currentAccount < 3 ? 1 : 7000); // NEKO:NT29')
x.sub(J + 'messenger/UserConfig.java', '        return hasPremiumOnAccounts() ? 5 : 3;', '        return MAX_ACCOUNT_COUNT; // NEKO:NT11c')
x.after(J + 'messenger/UserConfig.java', '    public void clearConfig() {\n', f'        {U}.clear(currentAccount); // NEKO:NT12\n')
x.sub('TMessagesProj/jni/tgnet/Defines.h', '#define MAX_ACCOUNT_COUNT 5', '#define MAX_ACCOUNT_COUNT 11 // NEKO:NT13')
cases = ''.join(f"""        case {i}:
            static ConnectionsManager instance{i}({i});
            return instance{i};
""" for i in range(4, 10))
x.sub('TMessagesProj/jni/tgnet/ConnectionsManager.cpp', """        case 4:
        default:
            static ConnectionsManager instance4(4);
            return instance4;
""", f"""        // NEKO:NT13b
{cases}        default:
            static ConnectionsManager instance10(10);
            return instance10;
""")
x.before(J + 'messenger/ApplicationLoader.java', '        ApplicationLoader app = (ApplicationLoader) ApplicationLoader.applicationContext;\n        app.initPushServices();\n', f'        {U}.start(); // NEKO:NT14\n')
T = J + 'tgnet/ConnectionsManager.java'
x.sub(T, '        native_setNetworkAvailable(currentAccount, ApplicationLoader.isNetworkOnline(), ', f'        native_setNetworkAvailable(currentAccount, ApplicationLoader.isNetworkOnline() && !{U}.isOff(currentAccount) /* NEKO:NT15 */, ')
x.sub(T, '        native_setPushConnectionEnabled(currentAccount, value);', f'        native_setPushConnectionEnabled(currentAccount, value && !{U}.isOff(currentAccount)); // NEKO:NT15b')
x.sub(T, 'userPremium, enablePushConnection, ApplicationLoader.isNetworkOnline(), ', f'userPremium, enablePushConnection && !{U}.isOff(currentAccount), ApplicationLoader.isNetworkOnline() && !{U}.isOff(currentAccount) /* NEKO:NT15c */, ')
x.after(J + 'messenger/MessagesController.java', '    public void processUpdates(final TLRPC.Updates updates, boolean fromQueue) {\n', f'        if ({U}.isOff(currentAccount)) return; // NEKO:NT16\n')
x.before(J + 'ui/LaunchActivity.java', '        UserConfig.selectedAccount = account;\n        UserConfig.getInstance(0).saveConfig(false);\n', f'        {U}.switching(account); // NEKO:NT17\n')

M = J + 'ui/MainTabsActivity.java'
x.sub(M, '            return 0;\n        });\n\n        ItemOptions o = ItemOptions.makeOptions(this, button);\n',
      f'            return 0;\n        }});\n        {U}.sort(accountNumbers); // NEKO:NT18\n\n        ItemOptions o = ItemOptions.makeOptions(this, button);\n')
x.before(M, '        if (BuildConfig.DEBUG_PRIVATE_VERSION) {\n            o.add(R.drawable.menu_download_round',
         f'        o.add(R.drawable.msg_contacts, getString(R.string.NekoAcManage), () -> presentFragment(new {F}account.AccountsPage())); // NEKO:NT19\n')
x.before(M, '                o.addView(btn, LayoutHelper.createLinear(230, 48));\n', f"""                btn.setOnLongClickListener(v -> {{ // NEKO:NT20
                    o.dismiss();
                    {F}account.AccountMenu.show(this, button, account, () -> {{}});
                    return true;
                }});
""")
x.sub(M, '        textView.setText(UserObject.getUserName(user));', f'        textView.setText({U}.title(account)); // NEKO:NT21')
G = J + 'ui/SettingsActivity.java'
x.sub(G, '            return 0;\n        });\n\n        final Set<String> suggestions', f'            return 0;\n        }});\n        {U}.sort(accountNumbers); // NEKO:NT18b\n\n        final Set<String> suggestions')
x.sub(G, '            textView.setText(UserObject.getUserName(user));', f'            textView.setText({U}.title(account)); // NEKO:NT21b')
x.sub(J + 'ui/UserInfoActivity.java', '            return 0;\n        });\n    }\n', f'            return 0;\n        }});\n        {U}.sort(accountNumbers); // NEKO:NT18c\n    }}\n')

L = J + 'ui/ProxyListActivity.java'
x.before(L, '        SimpleActionBarMenu actionMode = simpleActionBar.createActionMode();\n', f'        {P}.menu(simpleActionBar); // NEKO:NT22\n')
x.after(L, '        deleteMenuItem.setContentDescription(getString(R.string.Delete));\n', f'        {P}.icons(actionMode); // NEKO:NT23\n')
x.sub(L, 'proxyList.indexOf(p)))) return; // NEKO:S7b\n', f"""proxyList.indexOf(p)))) return; // NEKO:S7b
                if ({P}.click(ProxyListActivity.this, simpleActionBar, id, selectedItems, listAdapter::clearSelected)) return; // NEKO:NT24
""")
x.sub(L, 'selectedCount); // NEKO:S7c\n', f'selectedCount); // NEKO:S7c\n            {P}.count(simpleActionBar.createActionMode(), selectedCount); // NEKO:NT25\n')
x.sub(L, '        } else if (id == NotificationCenter.proxySettingsChanged) {\n', '        } else if (id == NotificationCenter.proxySettingsChanged) {\n            useProxySettings &= SharedConfig.currentProxy != null; // NEKO:NT26\n')
x.sub(L, '            Collections.sort(proxyList, (o1, o2) -> {', f'            if ({P}.sorted.on()) /* NEKO:NT27 */ Collections.sort(proxyList, (o1, o2) -> {{')
x.sub(S, '        Collections.sort(infoToSerialize, (o1, o2) -> {', f'        if ({P}.sorted.on()) /* NEKO:NT27b */ Collections.sort(infoToSerialize, (o1, o2) -> {{')
x.before(L, '    @Override\n    public void onResume() {\n        super.onResume();\n', f"""    @Override // NEKO:NT28
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {{
        {P}.picked(this, requestCode, resultCode, data);
    }}

""")
x.finish()
