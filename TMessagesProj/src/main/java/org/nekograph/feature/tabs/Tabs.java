package org.nekograph.feature.tabs;

import org.nekograph.core.ChatFlags;
import org.nekograph.core.Setting;
import org.nekograph.design.Pages;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.forward.ForwardSheet;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.DialogsActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/** The tabs above the chat list: the main list, our local ones, then the account's folders in the order of the account. A tab is moved only among its own kind. Only on the main thread. */
public final class Tabs {

    /** Where a tab is shown. */
    public static final int IN_LIST = 1, IN_FORWARD = 2;
    private static final String MAIN = "all", SAME = "same";
    /** The kinds of tabs, in their order. */
    static final int HOME = 0, BUILT_IN = 1, FOLDER = 2;

    public static final Setting show = Setting.toggle("tabs_show", R.string.NekoTabsShow, true).onChange(Tabs::changed);
    public static final Setting archive = Setting.toggle("tabs_archive", R.string.NekoTabsArchive, true).when(show::on);
    public static final Setting start = startPick("tabs_start");
    public static final Setting noMain = Setting.toggle("tabs_no_main", R.string.NekoTabsNoMain, false).info(R.string.NekoTabMainInfo).when(show::on).onChange(Tabs::changed).keywords("hide all chats");
    /** 0 below the header, 1 above the bottom bar */
    public static final Setting place = Setting.pick("tabs_place", R.string.NekoTabsPlace, 0, R.string.NekoTabsPlaceTop, R.string.NekoTabsPlaceBottom).when(show::on).onChange(Pages::rebuild);
    public static final Setting height = Setting.slider("tabs_height", R.string.NekoTabsHeight, 36, 30, 52).onChange(Tabs::changed);
    public static final Setting counterSize = Setting.slider("tabs_counter_size", R.string.NekoTabsCounterSize, 13, 8, 16).when(Tabs::hasCounters).onChange(Tabs::changed);
    public static final Setting counter = Setting.toggle("tabs_counter", R.string.NekoTabsCounter, true).info(R.string.NekoTabsCounterInfo).onChange(Tabs::changed);
    /** 0 all, 1 only muted, 2 only not muted */
    public static final Setting counterType = Setting.pick("tabs_counter_type", R.string.NekoTabsCounterType, 0, R.string.NekoTabsCounterAll, R.string.NekoTabsCounterMuted, R.string.NekoTabsCounterUnmuted).aside()
            .when(counter::on).onChange(TabCounters::refreshAll);
    public static final Setting countChats = Setting.toggle("tabs_count_chats", R.string.NekoTabsCountChats, false).info(R.string.NekoTabsCountChatsInfo).when(counter::on).onChange(TabCounters::refreshAll);
    public static final Setting filled = Setting.toggle("tabs_filled", R.string.NekoTabsFilled, true).onChange(Tabs::changed);

    /** Comma separated keys, not shown as rows: the page of the folders and the menu of a tab change them. This one orders only ours; an older version has written the folders too. */
    public static final Setting order = Setting.text("tabs_order", 0, "").perAccount().when(() -> false);
    public static final Setting hidden = Setting.text("tabs_hidden", 0, "secret,admin,admin_group,admin_channel").perAccount().when(() -> false);
    /** {@link #SAME} as for the main page until the user decides it for one of the two. */
    public static final Setting hiddenInForward = Setting.text("forward_tabs_hidden", 0, SAME).perAccount().when(() -> false);
    public static final Setting unreadFirst = Setting.text("tabs_unread_first", 0, "").perAccount().when(() -> false);
    public static final Setting last = Setting.text("tabs_last", 0, MAIN).perAccount().when(() -> false);
    /** "tab:chat:place" for each chat pinned in a local tab */
    public static final Setting pins = Setting.text("tabs_pins", 0, "").perAccount().chats().when(() -> false);

    static {
        ChatFlags.listen(account -> {
            final MessagesController mc = MessagesController.getInstance(account);
            for (LocalTab tab : of(account).local) {
                if (tab.type == LocalTab.Type.FAVORITE) mc.onFilterUpdate(tab);
            }
            TabCounters.of(account).refresh();
        });
    }

    static {
        Categories.listen(TabCounters::refreshAll);
        // the names of ours are in the language of the app
        AndroidUtilities.runOnUIThread(() -> NotificationCenter.getGlobalInstance().addObserver((id, account, args) -> changed(), NotificationCenter.reloadInterface));
    }

    private static final Tabs[] accounts = new Tabs[UserConfig.MAX_ACCOUNT_COUNT];

    private final int account;
    private final List<LocalTab> local = new ArrayList<>();
    /** what {@link #shown} was built from */
    private ArrayList<DialogFilter> from;
    private boolean turned;
    private ArrayList<DialogFilter> shown;

    private Tabs(int account) {
        this.account = account;
        for (LocalTab.Type type : LocalTab.Type.values()) local.add(new LocalTab(type));
        for (String pin : list(pins, account)) {
            final String[] part = pin.split(":");
            for (LocalTab tab : local) {
                if (part.length == 3 && tab.type.key.equals(part[0])) tab.pinnedDialogs.put(Utilities.parseLong(part[1]), Utilities.parseInt(part[2]));
            }
        }
    }

    static Tabs of(int account) {
        if (accounts[account] == null) accounts[account] = new Tabs(account);
        return accounts[account];
    }

    /** At a logout: the folders of the next user have the same numbers. */
    public static void forget(int account) {
        for (Setting s : new Setting[]{order, hidden, hiddenInForward, unreadFirst, last, pins, ForwardSheet.lastTab}) s.reset(account);
        accounts[account] = null;
    }

    /** The next new folder gets the number of a deleted one, but nothing of what was set for it. */
    static void dropFolders(int account, IntPredicate gone) {
        for (Setting s : new Setting[]{order, hidden, hiddenInForward, unreadFirst, ForwardSheet.lastTab}) {
            final Set<String> keys = set(s, account);
            if (keys.removeIf(key -> key.matches("f\\d+") && gone.test(Utilities.parseInt(key)))) s.setText(account, String.join(",", keys));
        }
    }

    /** The account knows its own folders by number, our tabs are only here. */
    public static DialogFilter byId(int account, int id) {
        for (LocalTab tab : of(account).local) {
            if (tab.id == id) return tab;
        }
        return MessagesController.getInstance(account).dialogFiltersById.get(id);
    }

    private static boolean hasCounters() {
        return counter.on();
    }

    static void changed() {
        for (int a = 0; a < accounts.length; a++) {
            if (accounts[a] == null) continue;
            accounts[a].from = null;
            NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.dialogFiltersUpdated);
        }
    }

    /** The tabs of the bar. The place in this list is the id of the tab, so the same list object stays until something changes. */
    public static ArrayList<DialogFilter> shown(int account, ArrayList<DialogFilter> folders) {
        // nothing loaded yet, or an account without a main list
        if (folders.isEmpty()) {
            FolderIcons.load(account);
            return folders;
        }
        final Tabs t = of(account);
        final boolean turned = TabLook.LIST.isTurned();
        if (t.from == null || t.turned != turned || !same(t.from, folders)) {
            t.shown = t.build(folders, TabLook.LIST);
            t.from = new ArrayList<>(folders);
            t.turned = turned;
        }
        return t.shown;
    }

    public static ArrayList<DialogFilter> forward(int account) {
        return of(account).build(MessagesController.getInstance(account).dialogFilters, TabLook.FORWARD);
    }

    /** With the hidden ones, for the page of the folders. */
    public static ArrayList<DialogFilter> all(int account) {
        return of(account).build(MessagesController.getInstance(account).dialogFilters, null);
    }

    /** The rows of a tab above the archive. */
    public static ArrayList<TLGen_Dialog> archived(int account, int index) {
        final MessagesController mc = MessagesController.getInstance(account);
        final ArrayList<DialogFilter> tabs = mc.getDialogFilters();
        return index < 0 || index >= tabs.size() || tabs.get(index).isDefault() ? mc.getDialogs(1) : members(account, tabs.get(index), true);
    }

    /** The chats that a tab shows, in the main list or above the archive, which knows no categories. */
    static ArrayList<TLGen_Dialog> chats(int account, DialogFilter tab, boolean archive) {
        final ArrayList<TLGen_Dialog> out = tab.isDefault() ? new ArrayList<>(MessagesController.getInstance(account).getDialogs(archive ? 1 : 0)) : members(account, tab, archive);
        out.removeIf(d -> !(d instanceof TLGen_Dialog_dialog) || !archive && !Categories.shows(account, d.id));
        return out;
    }

    private static ArrayList<TLGen_Dialog> members(int account, DialogFilter tab, boolean archive) {
        final AccountInstance me = AccountInstance.getInstance(account);
        final MessagesController mc = me.getMessagesController();
        final int flags = tab.flags;
        if (archive) tab.flags &= ~MessagesController.DIALOG_FILTER_FLAG_EXCLUDE_ARCHIVED;
        final ArrayList<TLGen_Dialog> out = new ArrayList<>();
        for (TLGen_Dialog d : archive ? mc.getDialogs(1) : mc.getAllDialogs()) {
            if (tab.includesDialog(me, person(mc, d.id), d)) out.add(d);
        }
        tab.flags = flags;
        // the archive has its own pinned chats
        if (archive) unreadUp(account, key(tab), out, d -> d.pinned);
        return out;
    }

    /** Tabs of the archive and categories show a list made from another one. A pinned chat that is dragged there has to move in that one too. */
    public static void pinMoved(int account, ArrayList<TLGen_Dialog> shown, int type, int folder, TLGen_Dialog from, TLGen_Dialog to) {
        final MessagesController mc = MessagesController.getInstance(account);
        final DialogFilter tab = folder == 1 ? null : type == DialogsActivity.DIALOGS_TYPE_FOLDER1 ? mc.selectedDialogFilter[0] : type == DialogsActivity.DIALOGS_TYPE_FOLDER2 ? mc.selectedDialogFilter[1] : null;
        final ArrayList<TLGen_Dialog> source = tab == null ? mc.getDialogs(folder) : tab.dialogs;
        final int a = source.indexOf(from), b = source.indexOf(to);
        if (source != shown && a >= 0 && b >= 0) Collections.swap(source, a, b);
    }

    /** A folder asks about the person of a secret chat. */
    private static long person(MessagesController mc, long dialog) {
        final TLRPC.EncryptedChat secret = DialogObject.isEncryptedDialog(dialog) ? mc.getEncryptedChat(DialogObject.getEncryptedChatId(dialog)) : null;
        return secret == null ? dialog : secret.user_id;
    }

    private static boolean same(ArrayList<DialogFilter> a, ArrayList<DialogFilter> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) != b.get(i)) return false;
        }
        return true;
    }

    /** For {@link #startKey}. */
    public static Setting startPick(String key) {
        return Setting.pick(key, R.string.NekoTabsStart, 0, R.string.NekoTabsStartLast, R.string.FilterAllChats, R.string.NekoTabUnread, R.string.NekoTabFavorite,
                R.string.NekoTabUser, R.string.NekoTabSecret, R.string.NekoTabGroup, R.string.NekoTabChannel, R.string.NekoTabAdmin, R.string.NekoTabAdminGroup, R.string.NekoTabAdminChannel, R.string.NekoTabBot);
    }

    public static String startKey(Setting start, Setting last, int account) {
        final int pick = start.get();
        return pick == 0 ? last.getText(account) : pick == 1 ? MAIN : LocalTab.Type.values()[pick - 2].key;
    }

    public static String key(DialogFilter f) {
        return f instanceof LocalTab ? ((LocalTab) f).type.key : f.isDefault() ? MAIN : "f" + f.id;
    }

    /** null: the contacts of the forward sheet. */
    static int kind(DialogFilter f) {
        return f == null || f instanceof LocalTab ? BUILT_IN : f.isDefault() ? HOME : FOLDER;
    }

    /** Whether one can be put in the place of the other. */
    public static boolean canMove(DialogFilter from, DialogFilter to) {
        return kind(from) != HOME && kind(from) == kind(to);
    }

    /** The place where the folders of the account meet the other tabs. */
    public static int border(TabLook look, List<DialogFilter> tabs) {
        int folders = 0;
        for (DialogFilter f : tabs) if (kind(f) == FOLDER) folders++;
        return look != null && look.isTurned() ? folders : tabs.size() - folders;
    }

    /** look == null: all of them. */
    private ArrayList<DialogFilter> build(ArrayList<DialogFilter> folders, TabLook look) {
        for (LocalTab tab : local) tab.refreshName();
        final ArrayList<DialogFilter> out = new ArrayList<>(folders);
        out.addAll(local);
        final List<String> ours = list(order, account);
        Collections.sort(out, Comparator.<DialogFilter>comparingInt(Tabs::kind).thenComparingInt(f -> !(f instanceof LocalTab) ? 0 : ours.contains(key(f)) ? ours.indexOf(key(f)) : ours.size()));
        final Set<String> gone = hiddenIn(account, look);
        if (look != null) out.removeIf(f -> !f.isDefault() && (look == TabLook.LIST && !show.on() || gone.contains(key(f)) || f instanceof LocalTab && !look.local.on()));
        // Telegram shows no bar for a single tab
        if (look == TabLook.LIST && noMain.on() && out.size() > 2) out.removeIf(DialogFilter::isDefault);
        if (look != null && look.isTurned()) Collections.reverse(out);
        return out;
    }

    static List<String> list(Setting s, int account) {
        final String text = s.getText(account);
        return text.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(text.split(",")));
    }

    static Set<String> set(Setting s, int account) {
        return new LinkedHashSet<>(list(s, account));
    }

    static void put(Setting s, int account, String key, boolean in) {
        final Set<String> keys = set(s, account);
        if (in ? keys.add(key) : keys.remove(key)) s.setText(account, String.join(",", keys));
    }

    /** The user has dragged tabs: {@link #shown} holds the new order. The hidden ones keep their places. */
    public static void saveOrder(int account) {
        final ArrayList<DialogFilter> shown = of(account).shown;
        if (shown == null) return;
        final List<DialogFilter> all = all(account), now = new ArrayList<>(shown);
        if (TabLook.LIST.isTurned()) Collections.reverse(now);
        now.retainAll(all);
        final Iterator<DialogFilter> next = now.iterator();
        all.replaceAll(f -> now.contains(f) ? next.next() : f);
        save(account, all);
    }

    /** Dragging on the page of the folders. */
    public static void swap(int account, DialogFilter a, DialogFilter b) {
        final List<DialogFilter> all = all(account);
        if (!canMove(a, b) || !all.contains(a) || !all.contains(b)) return;
        Collections.swap(all, all.indexOf(a), all.indexOf(b));
        save(account, all);
    }

    /** The main list keeps its place among the folders: a Premium account can have it anywhere. */
    private static void save(int account, List<DialogFilter> all) {
        final List<String> ours = new ArrayList<>();
        final List<DialogFilter> folders = new ArrayList<>();
        for (DialogFilter f : all) {
            if (kind(f) == BUILT_IN) ours.add(key(f));
            else if (kind(f) == FOLDER) folders.add(f);
        }
        order.setText(account, String.join(",", ours));
        final Iterator<DialogFilter> next = folders.iterator();
        MessagesController.getInstance(account).dialogFilters.replaceAll(f -> f.isDefault() ? f : next.next());
        if (UserConfig.getInstance(account).isPremium()) count(account);
        else mainFirst(account);
    }

    /** Without Premium the server wants it to be the first. */
    public static void mainFirst(int account) {
        Collections.sort(MessagesController.getInstance(account).dialogFilters, Comparator.comparingInt(f -> f.isDefault() ? 0 : 1));
        count(account);
    }

    private static void count(int account) {
        final ArrayList<DialogFilter> folders = MessagesController.getInstance(account).dialogFilters;
        for (int i = 0; i < folders.size(); i++) folders.get(i).order = i;
        of(account).from = null;
    }

    private static boolean isOneSet(int account) {
        return SAME.equals(hiddenInForward.getText(account));
    }

    private static Set<String> hiddenIn(int account, TabLook look) {
        return set(look == TabLook.FORWARD && !isOneSet(account) ? hiddenInForward : hidden, account);
    }

    /** {@link #IN_LIST} and {@link #IN_FORWARD} */
    public static int places(int account, DialogFilter f) {
        return (isShown(account, f, TabLook.LIST) ? IN_LIST : 0) | (isShown(account, f, TabLook.FORWARD) ? IN_FORWARD : 0);
    }

    private static boolean isShown(int account, DialogFilter f, TabLook look) {
        return f.isDefault() ? look == TabLook.FORWARD || !noMain.on() : !hiddenIn(account, look).contains(key(f)) && (look.local.on() || !(f instanceof LocalTab));
    }

    public static void setPlaces(int account, DialogFilter f, int places) {
        final int changed = places ^ places(account, f);
        if (f.isDefault()) {
            if ((changed & IN_LIST) != 0) noMain.set((places & IN_LIST) == 0);
            return;
        }
        if (isOneSet(account)) hiddenInForward.setText(account, hidden.getText(account));
        if ((changed & IN_LIST) != 0) show(account, f, TabLook.LIST, hidden, (places & IN_LIST) != 0);
        if ((changed & IN_FORWARD) != 0) show(account, f, TabLook.FORWARD, hiddenInForward, (places & IN_FORWARD) != 0);
        of(account).from = null;
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogFiltersUpdated);
    }

    private static void show(int account, DialogFilter f, TabLook look, Setting hidden, boolean on) {
        // the switch hides all of ours: the one that is wanted now comes back alone
        if (on && f instanceof LocalTab && !look.local.on()) {
            for (LocalTab tab : of(account).local) put(hidden, account, key(tab), true);
            look.local.set(true);
        }
        put(hidden, account, key(f), !on);
    }

    public static boolean isUnreadFirst(int account, DialogFilter f) {
        return set(unreadFirst, account).contains(key(f));
    }

    static void setUnreadFirst(int account, DialogFilter f, boolean on) {
        put(unreadFirst, account, key(f), on);
        final MessagesController mc = MessagesController.getInstance(account);
        mc.sortDialogs(null);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload, true);
    }

    /** filter == null: the main list. Pinned chats stay on top, then the unread ones; inside each part nothing moves. */
    public static void sort(int account, DialogFilter filter, ArrayList<TLGen_Dialog> dialogs) {
        unreadUp(account, filter == null ? MAIN : key(filter), dialogs, filter == null ? d -> d.pinned : d -> filter.pinnedDialogs.indexOfKey(d.id) >= 0);
    }

    private static void unreadUp(int account, String tab, ArrayList<TLGen_Dialog> dialogs, Predicate<TLGen_Dialog> pinned) {
        if (unreadFirst.getText(account).isEmpty() || !set(unreadFirst, account).contains(tab)) return;
        final MessagesController mc = MessagesController.getInstance(account);
        Collections.sort(dialogs, Comparator.comparingInt(d -> pinned.test(d) ? 0 : d.unread_mark || mc.getDialogUnreadCount(d) > 0 ? 1 : 2));
    }

    /** The chat list wants to send a changed folder to the server. Ours stay here; only their pinned chats can change that way. */
    public static boolean savedLocally(int account, DialogFilter f, Runnable done) {
        if (!(f instanceof LocalTab)) return false;
        final List<String> all = new ArrayList<>();
        for (LocalTab tab : of(account).local) {
            for (int i = 0; i < tab.pinnedDialogs.size(); i++) all.add(tab.type.key + ':' + tab.pinnedDialogs.keyAt(i) + ':' + tab.pinnedDialogs.valueAt(i));
        }
        pins.setText(account, String.join(",", all));
        MessagesController.getInstance(account).onFilterUpdate(f);
        if (done != null) done.run();
        return true;
    }

    /** The place of the tab to open the chat list with; "All chats" when the wanted one is hidden or gone. */
    public static int startIndex(int account, List<DialogFilter> tabs) {
        final String key = startKey(start, last, account);
        for (int i = 0; i < tabs.size(); i++) {
            if (key(tabs.get(i)).equals(key)) return i;
        }
        return TabLook.LIST.first(tabs.size());
    }

    public static void saveLast(int account, int index) {
        final ArrayList<DialogFilter> tabs = MessagesController.getInstance(account).getDialogFilters();
        if (index < 0 || index >= tabs.size()) return;
        final String key = key(tabs.get(index));
        if (!key.equals(last.getText(account))) last.setText(account, key);
    }
}
