package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import androidx.collection.LongSparseArray;

import org.nekograph.core.OwnChannel;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Ask;
import org.nekograph.feature.links.QuickLinks;
import org.nekograph.feature.people.SpecialNotice;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The settings of locked and hidden chats, and locking and hiding itself. {@link Gate} asks for the code before either section opens. */
public final class LockSettings {

    /** Names of the sections. */
    public static final String LOCKS = "lock_chats", HIDDEN = "hidden", ACCOUNTS = "hidden_accounts";

    /** Where a hold opens the hidden section, in the order of {@link #access}. */
    public static final int BUTTON = 0, SEARCH = 1, LOCK = 2, BAR = 3, MENU = 4;
    private static final int[] PLACES = {R.string.NekoHiddenByButton, R.string.NekoHiddenBySearch, R.string.NekoHiddenByLock, R.string.NekoHiddenByBar, R.string.NekoHiddenByMenu};

    public static final Setting
            lockNote = note("lock_note", R.string.NekoLockChats, R.string.NekoLockChatsInfo),
            lockSet = enable("lock_set", Vault.LOCKS),
            lockOff = disable("lock_off", Vault.LOCKS),
            lockCode = change("lock_code", Vault.LOCKS),
            lockFinger = Setting.toggle("lock_finger", R.string.UnlockFingerprint, true).when(Vault.LOCKS::isSet).guard(Vault.LOCKS::isSet, 0),
            quote = Setting.toggle("lock_quote", R.string.NekoLockQuote, true).info(R.string.NekoLockQuoteInfo).when(Vault.LOCKS::isSet).onChange(Locks::refreshAll);

    public static final Setting
            hiddenNote = note("hidden_note", R.string.NekoHiddenSection, R.string.NekoHiddenSectionInfo),
            hiddenSet = enable("hidden_set", Vault.HIDDEN),
            hiddenOff = disable("hidden_off", Vault.HIDDEN),
            hiddenCode = change("hidden_code", Vault.HIDDEN),
            hiddenFinger = Setting.toggle("hidden_finger", R.string.UnlockFingerprint, true).when(Vault.HIDDEN::isSet).guard(Vault.HIDDEN::isSet, 0),
            access = Setting.pick("hidden_access", R.string.NekoHiddenAccess, BUTTON, PLACES).when(Vault.HIDDEN::isSet).guard(Vault.HIDDEN::isSet, -1).keywords("hold gesture open"),
            fakeName = Setting.text("hidden_name", R.string.NekoHiddenFakeName, "").named(name -> name.isEmpty() ? getString(R.string.NotificationDisabled) : name).when(Vault.HIDDEN::isSet).guard(Vault.HIDDEN::isSet, -1).onChange(Locks::refreshAll),
            noCode = Setting.official("hidden_no_code", R.string.NekoHiddenNoCode, () -> Vault.HIDDEN.flag("no_code"), () -> Vault.HIDDEN.flip("no_code")).secret().when(Vault.HIDDEN::isSet),
            fullPage = Setting.toggle("hidden_full_page", R.string.NekoHiddenFullPage, false).info(R.string.NekoHiddenFullPageInfo).when(() -> Vault.HIDDEN.isSet() && !PatternPad.isPattern(Vault.HIDDEN.type())),
            inForward = Setting.official("hidden_in_forward", R.string.NekoHiddenInForward, () -> Vault.HIDDEN.flag("in_forward"), () -> {
                Vault.HIDDEN.flip("in_forward");
                Locks.refreshAll();
            }).secret().when(Vault.HIDDEN::isSet),
            notify = Setting.toggle("hidden_notify", R.string.NekoHiddenNotify, true).when(Vault.HIDDEN::isSet).guard(Vault.HIDDEN::isSet, 0).onChange(Locks::refreshAll),
            vibrate = OwnChannel.vibrate("hidden_vibrate", Vault.HIDDEN::isSet),
            sound = Setting.action("hidden_sound", R.string.NekoHiddenSound, f -> OwnChannel.openSettings(f, Locks.channel(true))).info(R.string.NekoSpSoundInfo).when(Vault.HIDDEN::isSet);

    private LockSettings() {
    }

    public static Setting note(String key, int title, int text) {
        return Setting.action(key, title, f -> { }).view(page -> {
            final TextInfoPrivacyCell cell = new TextInfoPrivacyCell(page.getContext(), page.getResourceProvider());
            cell.setText(getString(text));
            return cell;
        });
    }

    /** Without an app passcode there is no lock button. */
    static int place() {
        return access.get() == LOCK && SharedConfig.passcodeHash.isEmpty() ? BUTTON : access.get();
    }

    static Setting enable(String key, Vault vault) {
        return Setting.action(key, vault.enable, f -> f.presentFragment(new SetupPage(vault))).when(() -> !vault.isSet());
    }

    static Setting change(String key, Vault vault) {
        return Setting.action(key, R.string.ChangePasscode, f -> f.presentFragment(new SetupPage(vault))).when(vault::isSet);
    }

    static Setting disable(String key, Vault vault) {
        return Setting.action(key, vault.disable, page -> Ask.confirm(page, getString(vault.disable), getString(vault.disableText), getString(R.string.Disable), true, () -> {
            vault.clear();
            changed(vault);
            ((NekoSettingsActivity) page).applied(SettingsRegistry.find(key).setting);
        })).when(vault::isSet);
    }

    /** A section lost its code or got the first one; what was marked for it counts no more, or again. */
    static void changed(Vault vault) {
        if (vault == Vault.HIDDEN) Locks.close();
        if (vault == Vault.ACCOUNTS) HiddenAccounts.close();
        Locks.refreshAll();
        if (vault == Vault.ACCOUNTS) HiddenAccounts.tellAndroid();
    }

    /** False when there is no code yet; then the user is told where to set one. */
    static boolean ready(BaseFragment page, Vault vault) {
        if (vault.isSet()) return true;
        Ask.confirm(page, getString(vault.title), getString(vault.missing), getString(R.string.NekoGoToSettings), false, () -> NekoSettingsActivity.open(page, SettingsRegistry.section(vault.section)));
        return false;
    }

    /** Whether {@link #toggleLock} would lock these chats. */
    public static boolean locks(int account, List<Long> dialogs) {
        for (long id : dialogs) if (!Locks.isLocked(account, id)) return true;
        return false;
    }

    /** The first lock is explained, and a lock goes only with the code. */
    public static void toggleLock(BaseFragment page, List<Long> dialogs, Runnable done) {
        if (!ready(page, Vault.LOCKS)) return;
        final int account = page.getCurrentAccount();
        final boolean lock = locks(account, dialogs);
        final List<Long> chats = new ArrayList<>(dialogs);
        final Runnable mark = () -> {
            for (long id : chats) {
                Vault.LOCKS.mark(account, id, lock);
                if (lock) removeShortcut(account, id);
            }
            done.run();
            Locks.refresh(account);
        };
        if (lock && !Vault.LOCKS.flag("explained")) {
            Ask.confirm(page, getString(R.string.NekoLockChat), getString(R.string.NekoLockAsk), getString(R.string.NekoLockYes), false, () -> {
                Vault.LOCKS.flip("explained");
                mark.run();
            });
        } else if (lock || chats.stream().allMatch(id -> Gate.isInside(account, id))) {
            mark.run();
        } else if (page.getParentActivity() != null) {
            Gate.ask(page.getParentActivity(), Vault.LOCKS, mark);
        }
    }

    /** Whether {@link #toggleHidden} would hide these chats. */
    public static boolean hides(int account, List<Long> dialogs) {
        for (long id : dialogs) if (!Locks.isHidden(account, id)) return true;
        return false;
    }

    public static void toggleHidden(BaseFragment page, List<Long> dialogs, Runnable done) {
        if (!ready(page, Vault.HIDDEN)) return;
        final int account = page.getCurrentAccount();
        final boolean hide = hides(account, dialogs), first = hide && !Vault.HIDDEN.flag("explained");
        for (long id : withNamesakes(account, dialogs)) {
            Vault.HIDDEN.mark(account, id, hide);
            if (hide) forget(account, id);
        }
        done.run();
        Locks.refresh(account);
        if (hide) {
            Locks.endSearch(account);
            QuickLinks.remember();
        }
        BulletinFactory.of(page).createSimpleBulletin(hide ? R.raw.chats_hide : R.raw.chats_unhide, getString(hide ? R.string.NekoHiddenGoing : R.string.NekoHiddenGone)).show();
        if (!first) return;
        Vault.HIDDEN.flip("explained");
        AndroidUtilities.runOnUIThread(() -> {
            if (page.getParentActivity() != null) BulletinFactory.of(page).createSimpleBulletin(R.raw.info, formatString(R.string.NekoHiddenHow, getString(PLACES[place()])), 4).show();
        }, 1000);
    }

    /** These chats, and those that have their names, as the secret ones with a person: they are hidden and shown together. */
    private static Set<Long> withNamesakes(int account, List<Long> dialogs) {
        final Set<Long> all = new LinkedHashSet<>(dialogs);
        for (long id : dialogs) {
            final long other = LockLists.namesake(account, id);
            if (Locks.isHidden(account, other)) all.add(other);
        }
        final LongSparseArray<TLRPC.Dialog> loaded = MessagesController.getInstance(account).dialogs_dict;
        for (int i = 0; i < loaded.size(); i++) {
            if (all.contains(LockLists.namesake(account, loaded.keyAt(i)))) all.add(loaded.keyAt(i));
        }
        return all;
    }

    /** Several people at once are asked about first. */
    public static void toggleHiddenPeople(BaseFragment page, List<Long> people, Runnable done) {
        if (people.size() < 2 || !Vault.HIDDEN.isSet()) {
            toggleHidden(page, people, done);
            return;
        }
        final String action = getString(hides(page.getCurrentAccount(), people) ? R.string.Hide : R.string.Unhide);
        Ask.confirm(page, action, formatString(R.string.NekoHiddenPeople, action, people.size()), action, false, () -> toggleHidden(page, people, done));
    }

    /** Takes the name of a hidden chat out of Android: its notifications, that of a call which goes on, and its shortcut. Its channel goes with {@link Locks#refresh}. */
    static void forget(int account, long dialog) {
        final NotificationsController notifications = NotificationsController.getInstance(account);
        notifications.removeNotificationsForDialog(dialog);
        notifications.processReadStories(dialog, 0); // a higher number would take the live stories of other chats too
        SpecialNotice.hide(account, dialog);
        final VoIPService call = VoIPService.getSharedInstance();
        if (call != null && call.getAccount() == account) call.nekoHide(dialog);
        removeShortcut(account, dialog);
    }

    private static void removeShortcut(int account, long dialog) {
        MediaDataController.getInstance(account).uninstallShortcut(dialog, MediaDataController.SHORTCUT_TYPE_USER_OR_CHAT);
    }
}
