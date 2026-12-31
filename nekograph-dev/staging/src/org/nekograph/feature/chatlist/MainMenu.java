package org.nekograph.feature.chatlist;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.design.BarColors;
import org.nekograph.design.glass.GlassMenu;
import org.nekograph.feature.account.AccountTheme;
import org.nekograph.feature.ai.AiChatPage;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategorySheet;
import org.nekograph.feature.download.Downloads;
import org.nekograph.feature.download.QueuePage;
import org.nekograph.feature.favorite.FavoriteChatsActivity;
import org.nekograph.feature.files.FilesPage;
import org.nekograph.feature.general.General;
import org.nekograph.feature.general.ScreenLight;
import org.nekograph.feature.ghost.Ghost;
import org.nekograph.feature.hashtag.HashtagsActivity;
import org.nekograph.feature.lock.Gate;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.people.ContactFilter;
import org.nekograph.feature.people.FinderPage;
import org.nekograph.feature.people.PersonEventsPage;
import org.nekograph.feature.people.WatchPage;
import org.nekograph.feature.stats.RecapPage;
import org.nekograph.feature.timeline.TimelinePage;
import org.nekograph.items.ItemSet;
import org.nekograph.items.ItemSetActivity;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarLayout;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ArticleViewer;
import org.telegram.ui.CallLogActivity;
import org.telegram.ui.ChannelCreateActivity;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.GroupCreateActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PasscodeActivity;
import org.telegram.ui.ProxyListActivity;
import org.telegram.ui.SettingsActivity;
import org.telegram.ui.ThemeActivity;
import org.telegram.ui.bots.BotWebViewSheet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The top of the chat list: icons in the bar, the three-dot menu and its "more" page, all from one {@link ItemSet}. */
public final class MainMenu {

    public static final String DOWNLOADS = "downloads", LOCK = "lock", CATEGORIES = "categories", SEARCH = "search", NEW = "new", BOTS = "bots", GHOST = "ghost";
    private static final String[] KINDS_OF_CHATS = {"new_group", "new_channel", "new_secret"};

    public static final ItemSet SET = new ItemSet("main_menu", R.string.NekoMainMenu, R.string.NekoZoneBar, R.string.NekoZoneMenu, R.string.NekoZoneMore).firstMax(4)
            .add(SEARCH, R.string.Search, R.drawable.outline_header_search)
            .add(GHOST, R.string.NekoGhost, R.drawable.neko_ghost)
            .add(CATEGORIES, R.string.NekoCategories, R.drawable.neko_categories, true, () -> Categories.any(UserConfig.selectedAccount) && !Locks.isOpen(UserConfig.selectedAccount)) // the hidden section is not filtered
            .add(LOCK, R.string.AccDescrPasscodeLock, R.drawable.outline_header_lock_24, true, () -> !SharedConfig.passcodeHash.isEmpty())
            .nextZone()
            // the order of Telegraph
            .add("night", R.string.NekoDayNight, R.drawable.menu_night_mode_24)
            .gap("gap1")
            .add(NEW, R.string.NekoNewChat, R.drawable.msg_add, false, null)
            .add("saved", R.string.SavedMessages, R.drawable.outline_saved_24)
            .add(BOTS, R.string.NekoMiniApps, R.drawable.msg_bot, false, null)
            .add("settings", R.string.Settings, R.drawable.msg_settings_old, true, () -> MessagesController.getInstance(UserConfig.selectedAccount).callsTabShown()) // else it has a tab below
            .add("proxy", R.string.MenuProxyTitle, R.drawable.outline_shield_check)
            .add("archive", R.string.ArchivedChats, R.drawable.msg_archive, true, () -> !MessagesController.getInstance(UserConfig.selectedAccount).getDialogs(1).isEmpty())
            .gap("gap2")
            .add("timeline", R.string.NekoTimeline, R.drawable.neko_timeline)
            .add("hashtags", R.string.NekoTags, R.drawable.menu_hashtag)
            .add("favorites", R.string.NekoFavMessages, R.drawable.msg_fave)
            .add("qr", R.string.AuthAnotherClientScan, R.drawable.msg_qrcode)
            .add("browser", R.string.NekoBrowser, R.drawable.msg_language)
            .add("ai_bot", R.string.NekoAiChat, R.drawable.neko_ai_tools)
            .nextZone()
            .add(DOWNLOADS, R.string.NekoDm, R.drawable.neko_download_manager)
            .add("file_manager", R.string.NekoFiles, R.drawable.msg_folders)
            .add("screen_light", R.string.NekoScreenLight, R.drawable.neko_screen_light)
            .gap("gap3")
            .add("id_finder", R.string.NekoFinder, R.drawable.neko_id)
            .add("online_contacts", R.string.NekoOnlineContacts, R.drawable.msg_contacts_time)
            .add("contacts_changes", R.string.NekoPeTitle, R.drawable.msg_contacts_name)
            .add("special_contact", R.string.NekoSpTitle, R.drawable.neko_special_contact)
            .add("contact_tracker", R.string.NekoTrTitle, R.drawable.msg_stats)
            .gap("gap4")
            // only here
            .add("neko", R.string.NekoSettings, R.drawable.msg_customize)
            .add("contacts", R.string.Contacts, R.drawable.msg_contacts, false, null)
            .add("calls", R.string.Calls, R.drawable.msg_calls, false, () -> !General.noCalls.on())
            .add("new_group", R.string.NewGroup, R.drawable.outline_groups_24, false, null)
            .add("new_channel", R.string.NewChannel, R.drawable.msg_channel, false, null)
            .add("new_secret", R.string.NewSecretChat, R.drawable.msg_secret, false, null)
            .add("read_all", R.string.MarkAllAsRead, R.drawable.msg_markread, false, null)
            .add("recap", R.string.NekoRecap, R.drawable.msg_calendar2);

    static {
        Categories.listen(MainBar::refreshAll);
        Locks.listen(MainBar::refreshAll);
        Ghost.on.onChange(MainBar::refreshAll);
        SET.setting.icon(R.drawable.msg_list).keywords("chat list toolbar three dots more icons buttons order").onChange(MainBar::refreshAll);
    }

    private MainMenu() {
    }

    /** Fills the popup of the three dots. */
    public static void fill(DialogsActivity f, ItemOptions menu, View anchor) {
        final List<List<ItemSet.Item>> zones = SET.resolve();
        final ItemOptions more = page(menu), chat = page(menu);
        final Runnable newChat = () -> menu.openSwipeback(chat);
        addNew(f, chat);
        add(f, menu, zones.get(1), anchor, newChat);
        add(f, more, zones.get(2), anchor, newChat);
        if (!zones.get(2).isEmpty()) more.addGap();
        more.add(R.drawable.msg_edit, getString(R.string.NekoEditMenu), () -> f.presentFragment(new ItemSetActivity(SET)));
        menu.addGap();
        menu.add(R.drawable.msg_arrowright, getString(R.string.NekoMoreOptions), () -> menu.openSwipeback(more));
        // the popup is as wide as its widest page: a narrower one would not reach the edge of the screen
        final int width = Math.max(width(more.getLinearLayout()), width(chat.getLinearLayout()));
        more.getLinearLayout().setMinimumWidth(width);
        chat.getLinearLayout().setMinimumWidth(width);
        for (int i = 0; i < menu.getItemsCount(); i++) menu.getItemAt(i).setMinimumWidth(width);
    }

    private static int width(View page) {
        page.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        return page.getMeasuredWidth();
    }

    /** Opens inside the menu and has a way back. */
    public static ItemOptions page(ItemOptions menu) {
        final ItemOptions page = menu.makeSwipeback();
        page.setOnDismiss(menu::dismiss);
        page.add(R.drawable.msg_arrow_back, getString(R.string.Back), menu::closeSwipeback);
        page.addGap();
        return page;
    }

    private static void add(DialogsActivity f, ItemOptions to, List<ItemSet.Item> items, View anchor, Runnable newChat) {
        boolean gap = false, any = false;
        for (ItemSet.Item item : items) {
            if (item.isGap()) {
                gap = any;
                continue;
            }
            if (item.key.equals(BOTS) && bots(f.getCurrentAccount()).isEmpty()) continue;
            if (gap) to.addGap();
            gap = false;
            any = true;
            if (item.key.equals(BOTS)) {
                addBots(f, to);
                continue;
            }
            if (item.key.equals(NEW)) {
                to.add(R.drawable.msg_arrowright, label(item), newChat);
                continue;
            }
            to.add(icon(item), label(item), () -> run(f, item.key, anchor));
            if (item.key.equals("proxy")) to.getLast().setSubtext(getString(proxyState()));
            if (item.key.equals(SEARCH) || item.key.equals(LOCK)) to.getLast().setOnLongClickListener(v -> openHidden(f, to, item.key.equals(LOCK) ? LockSettings.LOCK : LockSettings.SEARCH));
        }
    }

    /** A hold on the icons of these two may open the hidden section, so it does here as well. */
    private static boolean openHidden(DialogsActivity f, ItemOptions menu, int place) {
        if (!Gate.isPlace(place)) return false;
        menu.dismiss();
        AndroidUtilities.runOnUIThread(() -> Gate.gesture(f, place), 250); // over a menu there is no keyboard for the code
        return true;
    }

    private static void addNew(BaseFragment f, ItemOptions to) {
        for (String key : KINDS_OF_CHATS) {
            final ItemSet.Item item = SET.get(key);
            to.add(item.icon, label(item), () -> run(f, key, null));
        }
    }

    /** What an icon of the bar opens that stands for several entries. */
    private static void popup(BaseFragment f, View icon, Consumer<ItemOptions> fill) {
        final ItemOptions menu = ItemOptions.makeOptions(f, icon);
        BarColors.menu(menu, f.getResourceProvider());
        fill.accept(menu);
        menu.setDimAlpha(GlassMenu.dim(0x08));
        menu.show();
        menu.setTranslationY(-AndroidUtilities.dp(64));
    }

    private static void browser() {
        BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page != null && page.getParentLayout() instanceof ActionBarLayout) page = ((ActionBarLayout) page.getParentLayout()).getSheetFragment();
        if (page == null) return;
        final ArticleViewer viewer = page.createArticleViewer(false);
        viewer.open("about:blank", null);
        askAddress(viewer, 12);
    }

    /** The page has to be there first, and its coming closes the field. */
    private static void askAddress(ArticleViewer viewer, int tries) {
        if (tries > 0) AndroidUtilities.runOnUIThread(() -> askAddress(viewer, viewer.askAddress() ? 0 : tries - 1), 250);
    }

    private static int proxyState() {
        if (!SharedConfig.isProxyEnabled()) return R.string.MenuProxyDisabled;
        final int state = ConnectionsManager.getInstance(UserConfig.selectedAccount).getConnectionState();
        return state == ConnectionsManager.ConnectionStateConnected || state == ConnectionsManager.ConnectionStateUpdating ? R.string.MenuProxyConnected : R.string.MenuProxyConnecting;
    }

    /** A row of the settings that opens the same page as this entry. */
    public static Setting open(String key) {
        final ItemSet.Item item = SET.get(key);
        return Setting.open("open_" + key, item.title, f -> run(f, key, null)).icon(item.icon);
    }

    /** The entries about people, for the menu of the Contacts tab. */
    public static void addPeople(BaseFragment f, ItemOptions to, View anchor) {
        for (String key : new String[]{"online_contacts", "contacts_changes", "special_contact", "contact_tracker"}) {
            final ItemSet.Item item = SET.get(key);
            to.add(icon(item), label(item), () -> run(f, key, anchor));
        }
    }

    public static int icon(ItemSet.Item item) {
        if (item.key.equals(CATEGORIES) && Categories.active(UserConfig.selectedAccount) != Categories.ALL) return R.drawable.neko_categories_on;
        if (item.key.equals(GHOST) && Ghost.on.on()) return R.drawable.neko_ghost_on;
        return item.key.equals("night") && Theme.isCurrentThemeDark() ? R.drawable.menu_day_mode_24 : item.icon;
    }

    public static String label(ItemSet.Item item) {
        if (item.key.equals(GHOST)) return getString(Ghost.on.on() ? R.string.NekoGhostTurnOff : R.string.NekoGhostTurnOn);
        return getString(item.key.equals("night") ? Theme.isCurrentThemeDark() ? R.string.SwitchThemeToDay : R.string.SwitchThemeToNight : item.title);
    }

    public static void run(BaseFragment f, String key, View anchor) {
        final Bundle args = new Bundle();
        switch (key) {
            case SEARCH:
                if (f instanceof DialogsActivity) ((DialogsActivity) f).searchItem.performClick();
                break;
            case NEW:
                popup(f, anchor, menu -> addNew(f, menu));
                break;
            case BOTS:
                popup(f, anchor, menu -> addBots(f, menu));
                break;
            case CATEGORIES:
                CategorySheet.filter(f);
                break;
            case DOWNLOADS:
                f.presentFragment(new QueuePage(Downloads.defaultQueue()));
                break;
            case "file_manager":
                f.presentFragment(new FilesPage());
                break;
            case "screen_light":
                ScreenLight.open(f);
                break;
            case "timeline":
                f.presentFragment(new TimelinePage());
                break;
            case "hashtags":
                f.presentFragment(new HashtagsActivity());
                break;
            case "favorites":
                f.presentFragment(new FavoriteChatsActivity());
                break;
            case LOCK:
                lock(f, anchor);
                break;
            case "night":
                switchNight(f, anchor);
                break;
            case "saved":
                args.putLong("user_id", UserConfig.getInstance(f.getCurrentAccount()).getClientUserId());
                f.presentFragment(new ChatActivity(args));
                break;
            case "contacts":
                f.presentFragment(new ContactsActivity(null));
                break;
            case "calls":
                f.presentFragment(new CallLogActivity());
                break;
            case "archive":
                args.putInt("folderId", 1);
                f.presentFragment(new DialogsActivity(args));
                break;
            case "new_group":
                f.presentFragment(new GroupCreateActivity(args));
                break;
            case "new_channel":
                args.putInt("step", 0);
                f.presentFragment(new ChannelCreateActivity(args));
                break;
            case "new_secret":
                args.putBoolean("onlyUsers", true);
                args.putBoolean("destroyAfterSelect", true);
                args.putBoolean("createSecretChat", true);
                args.putBoolean("allowBots", false);
                args.putBoolean("allowSelf", false);
                f.presentFragment(new ContactsActivity(args));
                break;
            case "settings":
                f.presentFragment(new SettingsActivity());
                break;
            case "neko":
                f.presentFragment(new NekoSettingsActivity());
                break;
            case "online_contacts":
                f.presentFragment(ContactFilter.online());
                break;
            case "contacts_changes":
                f.presentFragment(new PersonEventsPage());
                break;
            case "special_contact":
                f.presentFragment(new WatchPage(false));
                break;
            case "contact_tracker":
                f.presentFragment(new WatchPage(true));
                break;
            case "id_finder":
                f.presentFragment(new FinderPage());
                break;
            case "qr":
                Browser.openUrl(f.getParentActivity(), "tg://scanqr");
                break;
            case "browser":
                browser();
                break;
            case "ai_bot":
                AiChatPage.open(f);
                break;
            case "proxy":
                f.presentFragment(new ProxyListActivity());
                break;
            case GHOST:
                Ghost.toggle(f);
                break;
            case "read_all":
                f.getMessagesStorage().readAllDialogs(0);
                break;
            case "recap":
                f.presentFragment(new RecapPage());
                break;
        }
    }

    private static int[] center(View v) {
        final int[] pos = new int[2];
        v.getLocationInWindow(pos);
        pos[0] += v.getMeasuredWidth() / 2;
        pos[1] += v.getMeasuredHeight() / 2;
        return pos;
    }

    private static void lock(BaseFragment f, View anchor) {
        if (SharedConfig.passcodeHash.isEmpty()) { // nothing would open the app again
            f.presentFragment(PasscodeActivity.determineOpenFragment());
            return;
        }
        if (!(f.getParentActivity() instanceof LaunchActivity)) return;
        SharedConfig.appLocked = true;
        SharedConfig.saveConfig();
        final int[] pos = center(anchor);
        ((LaunchActivity) f.getParentActivity()).showPasscodeActivity(false, true, pos[0], pos[1], () -> anchor.setAlpha(1f), () -> anchor.setAlpha(0f));
        NotificationsController.getInstance(f.getCurrentAccount()).showNotifications();
    }

    /** Changes between the last used day and night theme, the new one grows out of the button. */
    private static void switchNight(BaseFragment f, View anchor) {
        final Theme.ThemeInfo theme = AccountTheme.other();
        AccountTheme.pressed(theme);
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, false, center(anchor), -1, theme.isDark(), null, null, null, true);
        Theme.turnOffAutoNight(BulletinFactory.of(f), () -> f.presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_NIGHT)));
    }

    /** Mini apps the user has allowed to be in the menu. */
    public static List<TLGen_AttachMenuBot_attachMenuBot> bots(int account) {
        final TLGen_AttachMenuBots_attachMenuBots all = MediaDataController.getInstance(account).getAttachMenuBots();
        final List<TLGen_AttachMenuBot_attachMenuBot> bots = new ArrayList<>();
        if (all == null) return bots;
        for (TLGen_AttachMenuBot one : all.bots) {
            if (!(one instanceof TLGen_AttachMenuBot_attachMenuBot)) continue;
            final TLGen_AttachMenuBot_attachMenuBot bot = (TLGen_AttachMenuBot_attachMenuBot) one;
            if (bot.show_in_side_menu && !bot.inactive && !bot.side_menu_disclaimer_needed && !Locks.sealed(account, bot.bot_id)) bots.add(bot);
        }
        return bots;
    }

    /** A hold takes one out of the menu, after a question, as in Telegram. */
    public static void addBots(BaseFragment f, ItemOptions to) {
        final int account = f.getCurrentAccount();
        if (!(f.getParentActivity() instanceof LaunchActivity)) return;
        for (TLGen_AttachMenuBot_attachMenuBot bot : bots(account)) {
            to.addBot(bot, () -> LaunchActivity.showAttachMenuBot((LaunchActivity) f.getParentActivity(), account, bot, null, true), () -> BotWebViewSheet.deleteBot(account, bot.bot_id, null));
        }
    }
}
