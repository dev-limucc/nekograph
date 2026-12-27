package org.nekograph.feature.account;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.inspector.WindowInspector;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.design.ManageCell;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_wallet;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatThemeBottomSheet;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Wallet.GramWallet;

import java.util.Calendar;
import java.util.List;
import java.util.Map;

/** Three made-up accounts without a network, as in {@link AccountsTest}: logging out of one that is not open, and the theme of the open one at night. */
public final class Accounts4Test {

    private static final int THIRD = 2, MENU = 600, SETTLES = 900, LONGEST = 5000, DAY = 24 * 60;
    private static final long MONEY = 5_000_000_000L;
    private static final String WALLET = "made_up_wallet";

    private static AccountsPage page;

    private Accounts4Test() {
    }

    public static String run() {
        final Proof proof = new Proof("accounts4");
        leaving(proof);
        nights(proof);
        return proof.run();
    }

    // region logging out

    private static void leaving(Proof proof) {
        final String question = formatString(R.string.AreYouSureLogoutGrams, GramWallet.formatGramsWithUnit(MONEY)).replace("**", "");
        proof.then(0, () -> {
            Accounts.turnOff(THIRD);
            fillWallet();
            page = new AccountsPage();
            LaunchActivity.getLastFragment().presentFragment(page);
        });
        ask(proof, question);
        proof.then(0, () -> {
            Proof.that(Proof.screen().contains(question), "the menu of an account asks like the page of Telegram: the money of a wallet that only this phone has is named", Proof.screen());
            Proof.that(Proof.screen().contains(getString(R.string.NekoAcLogoutWallet)), "without a connection it adds that nobody knows how much there is now", Proof.screen());
            Proof.that(Accounts.isOff(THIRD), "an account that is turned off is still so while it is asked", "it is on");
            Proof.tap(getString(R.string.Cancel));
        }).then(SETTLES, () -> Proof.that(Accounts.isOff(THIRD) && row() != null, "and after \"Cancel\"", Accounts.isOff(THIRD)));
        ask(proof, question);
        proof.then(0, () -> Proof.that(press(AlertDialog.BUTTON_POSITIVE), "the question has a button for it", Proof.screen()))
                .until(LONGEST, () -> row() == null)
                .then(0, () -> Proof.that(row() == null, "logged out, the account is off the list at once", Proof.texts(page.getFragmentView())))
                .until(LONGEST, () -> Proof.asked(THIRD, TLRPC.TL_auth_logOut.class) != null)
                .then(0, () -> {
                    Proof.that(Proof.asked(THIRD, TLRPC.TL_auth_logOut.class) != null && !Accounts.isOff(THIRD), "and may use the network again, or the server would never hear of it", Accounts.isOff(THIRD));
                    page.finishFragment(false);
                });
    }

    private static void ask(Proof proof, String question) {
        proof.then(SETTLES, () -> page.onGear(THIRD, ((ManageCell) row()).settings))
                .then(MENU, () -> Proof.tap(getString(R.string.LogOut)))
                .until(LONGEST, () -> Proof.screen().contains(question));
    }

    private static View row() {
        return Proof.find(page.getFragmentView(), v -> v instanceof ManageCell && Proof.texts(v).startsWith("Person 23|"));
    }

    /** The title of the question has the words of its button. */
    private static boolean press(int button) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        final View view = windows.get(windows.size() - 1).findViewWithTag(button);
        return view != null && view.performClick();
    }

    /** As one that was made before the present one, with money in it. */
    @SuppressWarnings("unchecked")
    private static void fillWallet() throws Exception {
        final long user = UserConfig.getInstance(THIRD).getClientUserId();
        ApplicationLoader.applicationContext.getSharedPreferences("gramwallet_" + WALLET, Context.MODE_PRIVATE).edit()
                .putLong("userId", user).putString("pubkey", "aa").putString("phrase", "-").putString("iv", "-").putBoolean("locked", false).commit();
        Proof.put(MessagesController.getInstance(THIRD).config.walletAvailable, "value", true);
        final GramWallet wallet = GramWallet.getInstance(THIRD);
        wallet.updateState(new TL_wallet.TL_walletStateEmpty());
        final GramWallet.AddressInfo info = new GramWallet.AddressInfo();
        info.address = WALLET;
        info.balance = MONEY;
        info.time = (int) (System.currentTimeMillis() / 1000);
        info.done = true;
        ((Map<String, GramWallet.AddressInfo>) SaveTest.field(wallet, "cachedAddressInfos")).put(WALLET, info);
        ((Runnable) SaveTest.field(wallet, "onLocalWalletsChanged")).run();
    }

    // endregion
    // region the theme of the open account

    private static void nights(Proof proof) {
        final Theme.ThemeInfo common = Theme.getCurrentTheme(), night = Theme.getCurrentNightTheme(), light = Theme.getTheme("Arctic Blue"), dark = Theme.getTheme("Night".equals(night.getKey()) ? "Dark Blue" : "Night");
        final int type = Theme.selectedAutoNightType, start = Theme.autoNightDayStartTime, end = Theme.autoNightDayEndTime;
        proof.then(SETTLES, () -> clock(true));
        becomes(proof, night).then(SETTLES, () -> wear(light)).then(SETTLES, () -> {
            is(night, "at night the theme of the night stays on");
            clock(false);
        });
        becomes(proof, light).then(0, () -> {
            is(light, "an account that was opened at night has its own theme in the morning");
            wear(night);
        });
        // Telegram looks at the clock again two seconds after a change
        becomes(proof, night).then(3000, () -> {
            is(night, "a dark one is worn by day too");
            clock(true);
            wear(dark);
        }).then(SETTLES, () -> clock(false));
        becomes(proof, dark).then(0, () -> {
            is(dark, "the morning brings a dark one as well");
            automatic(Theme.AUTO_NIGHT_TYPE_NONE, start, end);
        });
        look(proof, dark);
        proof.then(0, () -> wear(night));
        becomes(proof, night).then(SETTLES, () -> wear(null));
        becomes(proof, common).then(0, () -> {
            is(common, "without its own the account gets the common one, also when its own was the theme of the night");
            // from the list of themes
            change(night);
        });
        becomes(proof, night).then(SETTLES, () -> wear(light));
        becomes(proof, light).then(0, () -> {
            is(light, "a common theme that is also the one of the night does not keep that of an account away");
            wear(null);
        });
        becomes(proof, night).then(0, () -> {
            is(night, "and is back in an account without one");
            Proof.that(day().equals(common.getKey()), "where the button for the day brings what it did before", day());
            change(common);
        });
        becomes(proof, common).then(SETTLES, () -> {
            AccountTheme.pressed(night);
            change(night);
        });
        becomes(proof, night).then(SETTLES, () -> wear(light)).then(SETTLES, () -> {
            is(night, "a night put on by hand stays when the account gets a theme");
            Proof.that(AccountTheme.refuses(null, common, -1), "a theme from the list is then for the other accounts", "it was for this one");
        }).then(SETTLES, () -> {
            is(night, "and leaves the night on");
            Proof.that(day().equals(light.getKey()), "the button goes back to the own one", day());
            AccountTheme.pressed(light);
            automatic(type, start, end);
            wear(null);
        });
    }

    /** The sheet for the theme of a chat, with what its button for day and night does in a chat without one. */
    private static void look(Proof proof, Theme.ThemeInfo own) {
        final ChatActivity[] chat = new ChatActivity[1];
        final ChatThemeBottomSheet[] sheet = new ChatThemeBottomSheet[1];
        proof.then(0, () -> {
            final TLRPC.User self = UserConfig.getInstance(0).getCurrentUser();
            MessagesController.getInstance(0).putUser(self, true);
            TestReceiver.open(0, self.id);
        }).until(LONGEST, () -> LaunchActivity.getLastFragment() instanceof ChatActivity).then(SETTLES, () -> {
            chat[0] = (ChatActivity) LaunchActivity.getLastFragment();
            sheet[0] = new ChatThemeBottomSheet(chat[0], chat[0].themeDelegate);
            chat[0].showDialog(sheet[0]);
        }).then(SETTLES, () -> {
            chat[0].themeDelegate.setCurrentTheme(null, null, false, false);
            Proof.that(!Theme.getActiveTheme().isDark(), "the sheet of a chat shows the whole app by day", Theme.getActiveTheme().getName());
            sheet[0].dismiss();
        }).then(SETTLES, () -> {
            is(own, "closed, it gives the account its own dark theme back");
            chat[0].finishFragment(false);
        });
    }

    private static void change(Theme.ThemeInfo theme) {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, false, null, -1);
    }

    /** What the button for day and night brings by day. */
    private static String day() {
        return ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE).getString("lastDayTheme", "");
    }

    private static Proof becomes(Proof proof, Theme.ThemeInfo theme) {
        return proof.until(LONGEST, () -> Theme.getActiveTheme() == theme);
    }

    private static void is(Theme.ThemeInfo wanted, String claim) {
        Proof.that(Theme.getActiveTheme() == wanted, claim, Theme.getActiveTheme().getName());
    }

    private static void wear(Theme.ThemeInfo own) {
        AccountTheme.own.setText(0, own == null ? "" : own.getKey());
        AccountTheme.wear(0);
    }

    /** It is night by the clock, or day. */
    private static void clock(boolean night) {
        final Calendar now = Calendar.getInstance();
        final int farAway = (now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) + DAY / 2) % (DAY - 1);
        automatic(Theme.AUTO_NIGHT_TYPE_SCHEDULED, night ? 0 : farAway, night ? DAY : farAway + 1);
    }

    private static void automatic(int type, int start, int end) {
        Theme.selectedAutoNightType = type;
        Theme.autoNightDayStartTime = start;
        Theme.autoNightDayEndTime = end;
        Theme.checkAutoNightThemeConditions(true);
    }

    // endregion
}
