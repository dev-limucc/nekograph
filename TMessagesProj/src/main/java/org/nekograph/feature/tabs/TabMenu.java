package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.feature.lock.Locks;
import org.nekograph.items.ItemSet;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.FilterChatlistActivity;
import org.telegram.ui.FilterCreateActivity;
import org.telegram.ui.FiltersSetupActivity;

import java.util.ArrayList;

/** The menu of a held tab. */
public final class TabMenu {

    public static final ItemSet SET = new ItemSet("tab_menu", R.string.NekoTabMenu, R.string.NekoZoneMenu)
            .add("reorder", R.string.FilterReorder, R.drawable.tabs_reorder).lock()
            .add("edit_folders", R.string.FilterEditAll, R.drawable.msg_folders)
            .add("edit", R.string.FilterEdit, R.drawable.msg_edit)
            .add("delete", R.string.FilterDeleteItem, R.drawable.msg_delete).lock()
            .add("hide", R.string.Hide, R.drawable.neko_hide).lock()
            .add("sort", R.string.NekoTabSortUnread, R.drawable.neko_sort_unread)
            .add("read_all", R.string.MarkAllAsRead, R.drawable.msg_markread)
            .add("mute_all", R.string.FilterMuteAll, R.drawable.msg_mute)
            .add("unmute_all", R.string.FilterUnmuteAll, R.drawable.msg_unmute)
            .add("share", R.string.LinkActionShare, R.drawable.msg_share)
            .add("unread_only", R.string.FilterShowUnread, R.drawable.msg_markunread);

    static {
        SET.setting.icon(R.drawable.msg_list).keywords("tab folder hold menu");
    }

    private TabMenu() {
    }

    public static ItemOptions show(DialogsActivity f, View tab, DialogFilter filter, Runnable reorder, Utilities.Callback<DialogFilter> delete, Utilities.Callback<ArrayList<TLRPC.Dialog>> read) {
        final int account = f.getCurrentAccount();
        final MessagesController mc = f.getMessagesController();
        final boolean main = filter.isDefault(), folder = !main && !(filter instanceof LocalTab), archive = f.isArchive();
        final ArrayList<TLRPC.Dialog> dialogs = Tabs.chats(account, filter, archive);
        boolean unread = false;
        for (TLRPC.Dialog d : dialogs) unread |= mc.isDialogUnreadForList(d);
        final ItemOptions menu = ItemOptions.makeOptions(f, tab).setScrimViewBackground(new Pill(f.getThemedColor(Theme.key_actionBarDefaultSubmenuBackground)));
        for (ItemSet.Item item : SET.resolve().get(0)) {
            final String label = getString(item.title);
            switch (item.key) {
                case "reorder":
                    // only the main list has the button that ends it
                    menu.addIf(!archive && mc.getDialogFilters().size() > 1, item.icon, label, reorder);
                    break;
                case "edit_folders":
                    menu.add(item.icon, label, () -> f.presentFragment(new FiltersSetupActivity()));
                    break;
                case "edit":
                    menu.addIf(folder, item.icon, label, () -> f.presentFragment(new FilterCreateActivity(filter)));
                    break;
                case "delete":
                    menu.addIf(folder, item.icon, label, true, () -> delete.run(filter));
                    break;
                case "hide":
                    menu.addIf(!main || mc.getDialogFilters().size() > 2, item.icon, label, true, () -> askHide(f, filter));
                    break;
                case "sort":
                    final boolean on = Tabs.isUnreadFirst(account, filter);
                    menu.addIf(!main || !archive, on ? R.drawable.msg_recent : item.icon, getString(on ? R.string.NekoTabSortDate : item.title), () -> Tabs.setUnreadFirst(account, filter, !on));
                    break;
                case "read_all":
                    menu.addIf(unread || TabCounters.hasUnread(account, filter, archive), item.icon, label, () -> {
                        read.run(dialogs);
                        TabCounters.readRest(account, filter, archive);
                    });
                    break;
                case "mute_all":
                    menu.addIf(!dialogs.isEmpty(), item.icon, label, () -> f.showDialog(AlertsCreator.createMuteAlert(f, ids(dialogs), 0, f.getResourceProvider())));
                    break;
                case "unmute_all":
                    menu.addIf(!dialogs.isEmpty(), item.icon, label, () -> unmute(f, dialogs));
                    break;
                case "share":
                    menu.addIf(folder && isShareable(filter), item.icon, label, () -> {
                        if (hasNothingToShare(f, filter)) f.presentFragment(new FilterChatlistActivity(filter, null));
                        else FilterCreateActivity.FilterInvitesBottomSheet.show(f, filter, null);
                    });
                    break;
                case "unread_only":
                    final boolean only = mc.isFilterUnreadOnly(filter);
                    menu.addIf(!archive && (main || folder) && mc.canFilterBeUnreadOnly(filter), only ? R.drawable.msg_discussion : item.icon, getString(only ? R.string.FilterShowAllChats : item.title), () -> mc.setFilterUnreadOnly(filter, !only));
                    break;
            }
        }
        return menu.setDimAlpha(0x60).setGravity(Gravity.LEFT).translate(dp(-12), dp(Tabs.place.get() == 0 ? -4 : 4)).show();
    }

    /** On the main page, in the forward sheet, in both or in none. */
    public static void places(BaseFragment page, DialogFilter filter, Runnable changed) {
        final int account = page.getCurrentAccount();
        Ask.tick(page, getString(R.string.NekoTabPlaces), Tabs.places(account, filter), new int[]{R.string.NekoTabInMain, R.string.NekoTabInForward}, places -> {
            Tabs.setPlaces(account, filter, places);
            changed.run();
        });
    }

    public static void askHide(DialogsActivity f, DialogFilter filter) {
        final int account = f.getCurrentAccount();
        final boolean main = filter.isDefault();
        Ask.confirm(f, getString(R.string.NekoTabHideTitle), getString(main ? R.string.NekoTabHideMainAsk : R.string.NekoTabHideAsk), getString(R.string.Hide), false,
                main ? () -> hideMain(f) : () -> Tabs.setPlaces(account, filter, Tabs.places(account, filter) & ~Tabs.IN_LIST));
    }

    private static void hideMain(DialogsActivity f) {
        Tabs.noMain.set(true);
        BulletinFactory.of(f).createSimpleBulletin(R.raw.chats_infotip, getString(R.string.NekoTabMainHidden), getString(R.string.Settings), () -> NekoSettingsActivity.open(f, Tabs.noMain)).show();
    }

    private static ArrayList<Long> ids(ArrayList<TLRPC.Dialog> dialogs) {
        final ArrayList<Long> ids = new ArrayList<>();
        for (TLRPC.Dialog d : dialogs) ids.add(d.id);
        return ids;
    }

    private static void unmute(DialogsActivity f, ArrayList<TLRPC.Dialog> dialogs) {
        for (TLRPC.Dialog d : dialogs) {
            NotificationsController.getInstance(f.getCurrentAccount()).setDialogNotificationsSettings(d.id, 0, NotificationsController.SETTING_MUTE_UNMUTE);
        }
        BulletinFactory.createMuteBulletin(f, false, dialogs.size(), null).show();
    }

    private static boolean isShareable(DialogFilter f) {
        return f.isChatlist() || f.neverShow.isEmpty() && (f.flags & ~(MessagesController.DIALOG_FILTER_FLAG_CHATLIST | MessagesController.DIALOG_FILTER_FLAG_CHATLIST_ADMIN)) == 0;
    }

    private static boolean hasNothingToShare(DialogsActivity f, DialogFilter filter) {
        for (long id : filter.alwaysShow) {
            final TLRPC.Chat chat = id < 0 ? f.getMessagesController().getChat(-id) : null;
            if (chat != null && FilterCreateActivity.canAddToFolder(chat) && !Locks.isHidden(f.getCurrentAccount(), id)) return false;
        }
        return true;
    }

    /** Lies behind the held tab, as high as the mark of the selected one. */
    private static final class Pill extends GradientDrawable {
        Pill(int color) {
            setColor(color);
            setCornerRadius(dp(14));
        }

        @Override
        public void setBounds(int left, int top, int right, int bottom) {
            final int middle = (top + bottom) / 2;
            super.setBounds(left, middle - dp(14), right, middle + dp(14));
        }
    }
}
