package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.account.AccountsPage;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.util.function.IntConsumer;

/** Accounts that are in no list. After a hold on "Add Account" and the code, the lists show them and nothing else. */
public final class HiddenAccounts {

    public static final Setting
            note = LockSettings.note("accounts_note", R.string.NekoHiddenAccounts, R.string.NekoHiddenAccountsInfo),
            set = LockSettings.enable("accounts_set", Vault.ACCOUNTS),
            off = LockSettings.disable("accounts_off", Vault.ACCOUNTS),
            code = LockSettings.change("accounts_code", Vault.ACCOUNTS),
            finger = Setting.toggle("accounts_finger", R.string.UnlockFingerprint, true).when(Vault.ACCOUNTS::isSet).guard(Vault.ACCOUNTS::isSet, 0),
            noCode = Setting.official("accounts_no_code", R.string.NekoHiddenNoCode, () -> Vault.ACCOUNTS.flag("no_code"), () -> Vault.ACCOUNTS.flip("no_code")).secret().when(Vault.ACCOUNTS::isSet),
            notify = Setting.toggle("accounts_notify", R.string.NekoHiddenNotify, false).when(Vault.ACCOUNTS::isSet).guard(Vault.ACCOUNTS::isSet, 0).onChange(Accounts::noticesOfAll),
            onLeave = Setting.toggle("accounts_hide_on_leave", R.string.NekoHiddenAccountsLeave, false).info(R.string.NekoHiddenAccountsLeaveInfo).when(Vault.ACCOUNTS::isSet).guard(Vault.ACCOUNTS::isSet, 1);

    /** An account is marked like a chat with this id. */
    private static final long ALL = 0;
    private static boolean open;

    private HiddenAccounts() {
    }

    public static boolean isHidden(int account) {
        return Vault.ACCOUNTS.has(account, ALL);
    }

    /** Hidden, and another account is on the screen, where nothing of this one is named. */
    public static boolean isUnseen(int account) {
        return isHidden(account) && account != UserConfig.selectedAccount;
    }

    /** Nobody may learn now that it is on this phone, not even who knows its number or its id. */
    public static boolean isSecret(int account) {
        return isUnseen(account) && !isOpen();
    }

    private static boolean isOpen() {
        return open && any(true);
    }

    /** A hidden account is in use, or the lists show the hidden ones. */
    static boolean isUp() {
        return isOpen() || isHidden(UserConfig.selectedAccount);
    }

    private static boolean any(boolean hidden) {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (UserConfig.getInstance(a).isClientActivated() && isHidden(a) == hidden) return true;
        return false;
    }

    /** Without a hidden account nothing is open: the next one that is hidden needs the code. */
    private static void closeEmpty() {
        if (!any(true)) open = false;
    }

    /** Whether the lists of accounts have this one now. */
    public static boolean isShown(int account) {
        return isHidden(account) == isOpen();
    }

    public static boolean isSilent(int account) {
        return isHidden(account) && !notify.on();
    }

    /** The code has to be given before anything of this account is seen. */
    static boolean isSealed(int account) {
        return isHidden(account) && !isOpen() && !noCode.on();
    }

    /** This account, or one that is not hidden: the default one, else the first. */
    public static int visible(int account) {
        if (!isHidden(account)) return account;
        int found = account;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated() || isHidden(a)) continue;
            if (found == account || Accounts.isFirst(a) && !Accounts.isOff(a)) found = a;
        }
        return found;
    }

    static void open() {
        open = true;
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page != null) show(page);
    }

    /** The page of all accounts reads its list again, and a locked chat asks for its own code. */
    private static void show(BaseFragment page) {
        if (page instanceof AccountsPage) page.onResume();
        else Gate.resumed(page);
    }

    static void close() {
        open = false;
        leave();
    }

    /** To an account that is not hidden. */
    static void leave() {
        // the call of a hidden account can run beside any account in use
        Caller.closeHidden();
        Viewers.closeSheets();
        final int account = UserConfig.selectedAccount;
        if (!isHidden(account) || LaunchActivity.instance == null) return;
        Viewers.close();
        Viewers.closeApps();
        LaunchActivity.instance.switchToAccount(visible(account), true);
    }

    /** A window that Android or another app opens stands on its own: it starts with an account that is not hidden. */
    public static int outside() {
        if (isUp()) close();
        return visible(UserConfig.selectedAccount);
    }

    static void inBackground() {
        if (onLeave.on() && any(true)) close();
        // the home screen is seen now, and a chat may have got a shortcut there while it was open
        each(account -> {
            if (isHidden(account) || !Vault.HIDDEN.isEmpty(account)) Accounts.updateShortcut(account);
        });
    }

    /** The app is back after a while. A call goes on in its account. */
    static void returned() {
        if (isUp() && VoIPService.getSharedInstance() == null) close();
    }

    /** A hold on this button shows the hidden accounts, or hides them again; then changed is run. */
    public static void hold(BaseFragment page, View button, Runnable done, Runnable changed) {
        if (button == null) return;
        button.setOnLongClickListener(v -> {
            if (!any(true)) return false;
            done.run();
            if (isOpen() || noCode.on()) turn(page, changed);
            else Gate.ask(page.getParentActivity(), Vault.ACCOUNTS, () -> turn(page, changed));
            return true;
        });
    }

    /** The title of the lists while they show the hidden accounts, null otherwise. */
    public static String title() {
        return isOpen() ? getString(R.string.NekoHiddenAccounts) : null;
    }

    /** The lists change between the hidden accounts and the others. */
    public static void turn(BaseFragment page, Runnable changed) {
        if (isOpen()) {
            close();
            // it was one of a hidden account
            if (page.getParentLayout() != null) show(page);
        } else {
            open();
        }
        changed.run();
    }

    public static void toggle(BaseFragment page, int account, Runnable changed) {
        if (!LockSettings.ready(page, Vault.ACCOUNTS)) return;
        final boolean hide = !isHidden(account);
        Vault.ACCOUNTS.mark(account, ALL, hide);
        if (hide && !any(false)) {
            Vault.ACCOUNTS.mark(account, ALL, false);
            BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoHiddenAccountsLast)).show();
            return;
        }
        closeEmpty();
        Locks.refresh(account);
        tellAndroid();
        changed.run();
        BulletinFactory.of(page).createSimpleBulletin(hide ? R.raw.chats_hide : R.raw.chats_unhide, getString(hide ? R.string.NekoHiddenAccountsGone : R.string.NekoHiddenAccountsBack), 4).show();
        if (hide && !isOpen()) leave();
    }

    /** The user of this place is gone. The shortcuts stay grey: no name of theirs comes back. */
    public static void forget(int account) {
        Vault.ACCOUNTS.mark(account, ALL, false);
        closeEmpty();
    }

    /** What this app wrote into the phone for an account goes away while it is hidden, and comes back later. */
    static void tellAndroid() {
        dropChannels();
        // the notifications of the others name their account only beside another one that is shown
        Accounts.noticesOfAll();
        // behind the change of the contacts that is on its way
        Utilities.phoneBookQueue.postRunnable(() -> {
            each(account -> ContactsController.getInstance(account).checkAppAccount());
            // who stood in the phone only for a hidden account is written for the others now
            Utilities.globalQueue.postRunnable(() -> AndroidUtilities.runOnUIThread(() -> each(account -> ContactsController.getInstance(account).performWriteContactsToPhoneBook())));
        });
    }

    /** In Android's settings the groups of the notification channels have the name of the account, and many channels the name of a chat. */
    public static void dropChannels() {
        each(account -> {
            if (isHidden(account)) NotificationsController.getInstance(account).nekoForgetChannels();
        });
    }

    private static void each(IntConsumer todo) {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (UserConfig.getInstance(a).isClientActivated()) todo.accept(a);
    }
}
