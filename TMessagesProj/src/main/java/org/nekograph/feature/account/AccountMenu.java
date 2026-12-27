package org.nekograph.feature.account;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.lock.HiddenAccounts;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.LogoutActivity;
import org.telegram.ui.SettingsActivity;

/** What can be done with one account; the same from the switcher and from every list of accounts. */
public final class AccountMenu {

    private static final int HOUR = 3600, NAME_MAX = 64;

    private AccountMenu() {
    }

    static void show(BaseFragment page, View anchor, int account, Runnable changed) {
        final ItemOptions menu = ItemOptions.makeOptions(page, anchor);
        fill(page, menu, account, changed);
        menu.show();
    }

    /** A row in one of Telegram's lists was held. */
    public static boolean hold(BaseFragment page, UItem item, View row, Runnable changed) {
        if (!item.instanceOf(SettingsActivity.AccountCell.Factory.class)) return false;
        show(page, row, item.intValue, changed);
        return true;
    }

    /** menu: a popup or a second page of one. */
    static void fill(BaseFragment page, ItemOptions menu, int account, Runnable changed) {
        final boolean first = Accounts.isFirst(account), off = Accounts.isOff(account), hidden = HiddenAccounts.isHidden(account), quiet = Accounts.quietUntil(account) != 0, always = Accounts.isAlways(account);
        menu.add(first ? R.drawable.msg_unpin : R.drawable.msg_home, getString(first ? R.string.NekoAcFirstOff : R.string.NekoAcFirstOn), () -> {
                    Accounts.setFirst(account, !first);
                    if (!first) BulletinFactory.of(page).createSimpleBulletin(R.raw.contact_check, getString(R.string.NekoAcFirstInfo)).show();
                    changed.run();
                })
                .add(always ? R.drawable.msg_unpin : R.drawable.msg_pin, getString(always ? R.string.NekoAcNotAlways : R.string.NekoAcAlways), () -> {
                    Accounts.setAlways(account, !always);
                    changed.run();
                })
                .addIf(!off && !always && account != UserConfig.selectedAccount, R.drawable.neko_rest, getString(R.string.NekoAcRest), () -> {
                    Accounts.rest(account);
                    changed.run();
                })
                .add(off ? R.drawable.neko_start : R.drawable.neko_stop, getString(off ? R.string.NekoAcTurnOn : R.string.NekoAcTurnOff), () -> {
                    if (off) {
                        Accounts.turnOn(account);
                        changed.run();
                    } else Ask.confirm(page, getString(R.string.NekoAcTurnOff), getString(R.string.NekoAcTurnOffInfo), getString(R.string.NekoAcTurnOff), false, () -> {
                        Accounts.turnOff(account);
                        changed.run();
                    });
                })
                .addIf(!hidden, R.drawable.neko_add_home, getString(R.string.AddShortcut), () ->
                        Ask.pick(page, getString(R.string.AddShortcut), new CharSequence[]{getString(R.string.NekoAcWithPhoto), getString(R.string.NekoAcNoPhoto)}, -1, i -> Accounts.addShortcut(account, i == 0)))
                .add(R.drawable.msg_edit, getString(R.string.NekoAcRename), () ->
                        TextPrompt.show(page, getString(R.string.NekoAcRename), Accounts.name(account), R.string.Save, TextPrompt.NAME, text -> {
                            if (text.length() > NAME_MAX) return false;
                            Accounts.rename(account, text);
                            changed.run();
                            return true;
                        }))
                .add(R.drawable.msg_theme, getString(R.string.NekoAcTheme), () -> AccountTheme.pick(page, account))
                .add(hidden ? R.drawable.msg_archive_show : R.drawable.neko_hide, getString(hidden ? R.string.Unhide : R.string.Hide), () -> HiddenAccounts.toggle(page, account, changed))
                .add(quiet ? R.drawable.msg_unmute : R.drawable.msg_mute, getString(quiet ? R.string.NekoAcResume : R.string.NekoAcPause), () -> {
                    if (quiet) pause(account, 0, changed);
                    else {
                        final int[] times = {HOUR, 8 * HOUR, Accounts.FOREVER};
                        Ask.pick(page, getString(R.string.NekoAcPause), new CharSequence[]{getString(R.string.NekoAcHour), getString(R.string.NekoAcHours), getString(R.string.NekoAcUntil)}, -1, i -> pause(account, times[i], changed));
                    }
                })
                .add(R.drawable.msg_leave, getString(R.string.LogOut), true, () -> {
                    final boolean open = account == UserConfig.selectedAccount;
                    LogoutActivity.showLogOutDialog(page.getParentActivity(), account, () -> {
                        // the pages of the open one are gone with it
                        if (!open) changed.run();
                    });
                });
    }

    private static void pause(int account, int seconds, Runnable changed) {
        Accounts.pause(account, seconds);
        changed.run();
    }
}
