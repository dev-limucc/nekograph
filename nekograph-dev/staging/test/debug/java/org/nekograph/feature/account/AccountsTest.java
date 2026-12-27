package org.nekograph.feature.account;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.view.View;

import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.Setting;
import org.nekograph.design.ManageCell;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.lock.HiddenAccounts;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ThemesHorizontalListCell;
import org.telegram.ui.Components.CounterView;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.LogoutActivity;
import org.telegram.ui.MainTabsActivity;
import org.telegram.ui.SettingsActivity;
import org.telegram.ui.ThemeActivity;
import org.telegram.ui.UserInfoActivity;

import java.util.ArrayList;
import java.util.List;

/** Three made-up accounts without a network: "Person 21" is open, "Person 22" and "Person 23" are the others. */
public final class AccountsTest {

    private static final long GUEST = 880_000_051L;
    private static final int PROFILE = 5;

    private static AccountsPage page;

    private AccountsTest() {
    }

    /** part: 0 the lists and what is turned off, 1 the third one is hidden and the lists show it, 2 what a logout takes and the theme of an account */
    public static String run(int part) {
        return part == 0 ? lists() : part == 1 ? hidden() : leaving();
    }

    private static String lists() {
        final String strip = "* " + getString(R.string.NekoAcOffNow), off = getString(R.string.NekoAcOff) + "|";
        return new Proof("accounts")
                .then(0, AccountsTest::open)
                .then(1200, () -> {
                    // Telegram has counted by now
                    Proof.put(MessagesStorage.getInstance(1), "mainUnreadCount", 7);
                    page.onResume();
                })
                .then(300, () -> {
                    Proof.that(unread("Person 22") == 7 && unread("Person 21") == 0, "each account has its unread number behind its name", unread("Person 22"));
                    menu(0);
                })
                .then(600, () -> {
                    Proof.that(below(R.string.NekoAcFirstOn, R.string.NekoAcTurnOff) && !Proof.screen().contains(getString(R.string.NekoAcRest) + "|"), "the open account cannot be told to rest", Proof.screen());
                    Proof.closePopup();
                })
                .then(500, () -> menu(1))
                .then(600, () -> {
                    Proof.that(below(R.string.NekoAcFirstOn, R.string.NekoAcAlways, R.string.NekoAcRest, R.string.NekoAcTurnOff, R.string.AddShortcut, R.string.NekoAcRename), "Deactivate stands between Always active and Turn off", Proof.screen());
                    Proof.tap(getString(R.string.NekoAcRest));
                })
                .then(700, () -> {
                    Proof.that(Accounts.isResting(1) && Proof.texts(row("Person 22")).contains(getString(R.string.NekoAcResting)) && unread("Person 22") == 0, "it rests, its row says so and has no number", Proof.texts(row("Person 22")));
                    Accounts.turnOn(1);
                    page.finishFragment(false);
                    Accounts.turnOff(0);
                })
                .then(1200, () -> {
                    final String chats = Proof.screen();
                    Proof.that(chats.contains(strip), "above the chats stands that the account is turned off", chats);
                    Proof.that(chats.contains(off) && !chats.contains(getString(R.string.WaitingForNetwork)), "and the title says so instead of waiting for a network", chats);
                    final TLRPC.TL_user guest = new TLRPC.TL_user();
                    guest.id = guest.access_hash = GUEST;
                    guest.first_name = "Guest 51";
                    guest.flags = 1 | 2;
                    MessagesController.getInstance(0).putUser(guest, false);
                    TestReceiver.open(0, GUEST);
                })
                .then(2500, () -> {
                    Proof.that(Proof.texts(Proof.chat().getFragmentView()).contains(strip), "the same in a chat", Proof.texts(Proof.chat().getFragmentView()));
                    Proof.tap(strip);
                })
                .then(1200, () -> {
                    Proof.that(!Accounts.isOff(0) && !Proof.texts(Proof.chat().getFragmentView()).contains(strip), "a tap on it turns the account on and takes it away", Accounts.isOff(0));
                    Proof.chat().finishFragment(false);
                })
                .then(700, () -> {
                    Proof.that(!Proof.screen().contains(strip) && Proof.screen().contains(getString(R.string.WaitingForNetwork)), "above the chats too", Proof.screen() + " state " + ConnectionsManager.getInstance(0).getConnectionState());
                    switcher();
                })
                .then(700, () -> {
                    Proof.that(below(R.string.AddAccount, R.string.NekoAcManage) && Proof.screen().contains("Person 21|Person 22|Person 23|"), "a hold on the profile tab lists the accounts", Proof.screen());
                    Proof.called(R.string.AccDescrMoreOptions).performClick();
                })
                .then(700, () -> {
                    Proof.that(below(R.string.Back, R.string.NekoAcFirstOn, R.string.NekoAcRename, R.string.LogOut), "the gear of a row turns the list to the menu of that account", Proof.screen());
                    Proof.tap(getString(R.string.Back));
                })
                .then(700, () -> {
                    Proof.that(below(R.string.AddAccount, R.string.NekoAcManage) && !Proof.screen().contains(getString(R.string.NekoAcRename)), "Back turns it to the list again", Proof.screen());
                    Proof.tap("Person 22");
                })
                .then(2000, () -> {
                    Proof.that(UserConfig.selectedAccount == 1, "a tap on a row opens that account", UserConfig.selectedAccount);
                    LaunchActivity.instance.switchToAccount(0, true);
                })
                .then(1500, () -> LaunchActivity.getLastFragment().presentFragment(new UserInfoActivity()))
                .then(1200, () -> {
                    Proof.that(manages(), "the page of the own account has Manage accounts above the others", "no such row");
                    LaunchActivity.getLastFragment().finishFragment(false);
                    // for the picture
                    Accounts.setFirst(1, true);
                    Accounts.setAlways(1, true);
                    Accounts.turnOff(2);
                })
                .then(300, AccountsTest::open)
                .then(800, () -> {
                    final CharSequence said = ((ManageCell) row("Person 23")).avatar.getContentDescription();
                    Proof.that(Accounts.state(2).equals(said), "the marks at a picture have words for a screen reader", said);
                })
                .run();
    }

    private static String hidden() {
        return new Proof("accounts")
                .then(0, AccountsTest::switcher)
                .then(800, () -> {
                    final String popup = Proof.screen();
                    Proof.that(below(R.string.NekoHiddenAccounts, R.string.Hide, R.string.NekoAcManage) && popup.contains("Person 23|") && !popup.contains("Person 22|") && !popup.contains(getString(R.string.AddAccount) + "|"),
                            "the switcher names what it shows while the hidden accounts are open, and has only them", popup);
                    Proof.tap(getString(R.string.Hide));
                })
                .then(1500, () -> {
                    final String popup = Proof.screen();
                    Proof.that(popup.contains(getString(R.string.AddAccount) + "|") && popup.contains("Person 22|") && !popup.contains("Person 23|") && !popup.contains(getString(R.string.NekoHiddenAccounts)),
                            "Hide there turns to the others, and nothing says that there are more", popup);
                    Proof.closePopup();
                })
                .then(500, AccountsTest::open)
                .then(1000, () -> HiddenAccounts.turn(page, () -> { }))
                .then(800, () -> {
                    Proof.that(Proof.screen().contains(getString(R.string.NekoHiddenAccounts)) && row("Person 23") != null && row("Person 22") == null, "the page of all accounts says under its title that it shows the hidden ones", Proof.screen());
                    HiddenAccounts.turn(page, () -> { });
                })
                .then(800, () -> {
                    Proof.that(!Proof.screen().contains(getString(R.string.NekoHiddenAccounts)) && row("Person 23") == null && row("Person 22") != null, "closed, it has no word of them", Proof.screen());
                    HiddenAccounts.turn(page, () -> { });
                    LaunchActivity.instance.switchToAccount(2, true);
                })
                .until(5000, () -> UserConfig.selectedAccount == 2)
                .then(1500, AccountsTest::open)
                .then(1000, () -> HiddenAccounts.turn(page, () -> { }))
                .until(5000, () -> UserConfig.selectedAccount != 2)
                .then(1500, () -> Proof.that(UserConfig.selectedAccount != 2 && !HiddenAccounts.isShown(2) && !Proof.screen().contains("Person 23"), "Hide while a hidden account is in use goes to one that may be seen", UserConfig.selectedAccount + " " + Proof.screen()))
                .run();
    }

    private static String leaving() {
        final Theme.ThemeInfo day = Theme.getTheme("Day"), other = Theme.getTheme("Arctic Blue");
        return new Proof("accounts")
                // the part before has left the one that opens first
                .then(0, () -> {
                    if (UserConfig.selectedAccount != 0) LaunchActivity.instance.switchToAccount(0, true);
                })
                .until(5000, () -> UserConfig.selectedAccount == 0)
                .then(1200, () -> {
                    Accounts.setFirst(1, false);
                    Accounts.setAlways(1, false);
                    Accounts.turnOn(2);
                    Proof.that(Accounts.losses(1).isEmpty(), "nothing is lost with an account that is as Telegram made it", Accounts.losses(1));
                    Accounts.rename(1, "Work");
                    final BaseFragment top = LaunchActivity.getLastFragment();
                    top.showDialog(LogoutActivity.makeLogOutDialog(top.getParentActivity(), 1));
                })
                .then(600, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoAcLogout)), "the question before a logout says what goes with an account that has a name of its own", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                    Accounts.rename(1, "");
                    used(0, 90);
                    used(1, 50);
                    used(2, 10);
                    Proof.that(Accounts.latest(0) == 2, "after a logout the account that was open last comes", Accounts.latest(0));
                    Accounts.turnOff(2);
                    Proof.that(Accounts.latest(0) == 1, "but not one that is turned off", Accounts.latest(0));
                    Accounts.turnOn(2);
                    AccountTheme.own.setText(0, day.getKey());
                    AccountTheme.wear(0);
                })
                .until(5000, () -> Theme.getActiveTheme() == day)
                .then(1200, () -> {
                    Proof.that(AccountTheme.isWorn(), "the account wears its own theme", Theme.getActiveTheme().getName());
                    choose(other);
                })
                .then(1200, () -> {
                    Proof.that(Theme.getActiveTheme() == day && Proof.note().contains(getString(R.string.NekoAcThemeSet)), "a theme chosen in the settings does not take it off, and a note says why", Theme.getActiveTheme().getName() + " " + Proof.note());
                    AccountTheme.own.setText(0, "");
                    AccountTheme.wear(0);
                })
                .until(5000, () -> Theme.getActiveTheme() == other)
                .then(1200, () -> {
                    Proof.that(Theme.getActiveTheme() == other, "without its own it gets the one that was chosen", Theme.getActiveTheme().getName());
                    choose(Theme.getTheme("Blue"));
                })
                .until(5000, () -> Theme.getActiveTheme() == Theme.getTheme("Blue"))
                .then(500, () -> Proof.that(Theme.getActiveTheme() == Theme.getTheme("Blue") && !Proof.note().contains(getString(R.string.NekoAcThemeSet)), "and themes are chosen as ever then", Theme.getActiveTheme().getName()))
                .then(300, () -> {
                    // for the picture
                    Accounts.turnOff(0);
                    TestReceiver.open(0, GUEST);
                })
                .then(2000, () -> { })
                .run();
    }

    private static void open() {
        page = new AccountsPage();
        LaunchActivity.getLastFragment().presentFragment(page);
    }

    /** The row of this account on the page in front, or null. */
    private static View row(String name) {
        return Proof.find(page.getFragmentView(), v -> v instanceof ManageCell && Proof.texts(v).startsWith(name + "|"));
    }

    private static int unread(String name) throws Exception {
        final CharSequence shown = (CharSequence) SaveTest.field(((CounterView) SaveTest.field(row(name), "counter")).counterDrawable, "currentText");
        return TextUtils.isEmpty(shown) ? 0 : Integer.parseInt(shown.toString());
    }

    private static void menu(int account) {
        page.onGear(account, ((ManageCell) row("Person " + (21 + account))).settings);
    }

    private static void switcher() {
        final MainTabsActivity tabs = (MainTabsActivity) LaunchActivity.getLastFragment();
        tabs.openAccountSelector(tabs.tabs[PROFILE]);
    }

    /** Whether these entries stand one below the other. */
    private static boolean below(int... names) {
        final String all = Proof.screen();
        int at = 0;
        for (int name : names) {
            at = all.indexOf(getString(name) + "|", at);
            if (at < 0) return false;
        }
        return true;
    }

    /** Whether the row is there and the next one is an account. */
    private static boolean manages() {
        final UniversalAdapter rows = ((UserInfoActivity) LaunchActivity.getLastFragment()).listView.adapter;
        final List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < rows.getItemCount(); i++) ids.add(rows.getItem(i).id);
        final int at = ids.indexOf(Hook.ACCOUNTS_ROW);
        return at >= 0 && at + 1 < ids.size() && rows.getItem(at + 1).instanceOf(SettingsActivity.AccountCell.Factory.class);
    }

    private static void used(int account, int secondsAgo) throws Exception {
        ((Setting) SaveTest.field(Accounts.class, "opened")).set(account, (int) (System.currentTimeMillis() / 1000) - secondsAgo);
    }

    /** As a tap in Chat Settings. */
    private static void choose(Theme.ThemeInfo theme) {
        final BaseFragment top = LaunchActivity.getLastFragment();
        new ThemesHorizontalListCell(top.getContext(), top, ThemeActivity.THEME_TYPE_BASIC, new ArrayList<>(), new ArrayList<>()).selectTheme(theme);
    }
}
