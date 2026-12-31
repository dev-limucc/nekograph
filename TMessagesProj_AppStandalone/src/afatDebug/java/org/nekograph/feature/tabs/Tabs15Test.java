package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.text.Spanned;
import android.util.SparseIntArray;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.core.Setting;
import org.nekograph.feature.chatlist.ListLook;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.forward.ForwardSheet;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.R;
import org.telegram.tlgen.*;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.FiltersSetupActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * "All chats", our tabs, the line, the folders of the account. The made-up list of 24 is there, with three folders: "Work", "Personal", which holds the same chats as our tab for persons and has its picture too, and "News".
 * Parts from 2 on leave a page in front, for a picture or a finger.
 */
public final class Tabs15Test {

    private static final int WORK = 2, PERSONAL = 3, NEWS = 4;
    private static final String UNSEEN = "secret,admin,admin_group,admin_channel", OURS = "unread favorite user group channel robot", FOLDERS = "f2 f3 f4";

    private Tabs15Test() {
    }

    public static String run(int account, int part) {
        final Proof proof = new Proof("tabs15");
        proof.then(0, () -> {
            if (part < 7) begin(account);
        });
        if (part == 0) order(proof, account);
        else if (part == 1) settings(proof, account);
        else if (part == 2) proof.then(0, () -> Proof.show(new DialogsActivity(null))).then(1200, () -> Check.same("the bar in front", "all " + OURS + " " + FOLDERS, list(account)));
        else if (part == 3) page(proof, account);
        else if (part == 4) proof.then(0, () -> NekoSettingsActivity.open(LaunchActivity.getLastFragment(), Tabs.show));
        else if (part == 5) forward(proof, account);
        else if (part == 6) proof.then(0, () -> {
            Tabs.hidden.setText(account, "unread,favorite," + UNSEEN);
            Tabs.counter.set(0); // so that all of them stand on the screen
            Tabs.changed();
            Proof.show(new DialogsActivity(null));
        });
        else if (part == 7) proof.then(0, () -> bar().setIsEditing(true)).then(700, () -> Proof.say("places" + place(account, "robot") + place(account, "f2") + place(account, "user") + place(account, "channel")));
        else if (part == 8) dragged(proof, account, "a finger cannot carry one of ours to the folders", "all user group channel robot " + FOLDERS, OURS);
        else dragged(proof, account, "a finger carries it among ours, and the hidden ones keep their places", "all group channel user robot " + FOLDERS, "unread favorite group channel user robot");
        return proof.run();
    }

    private static void begin(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final DialogFilter main = mc.dialogFiltersById.get(0), work = mc.dialogFiltersById.get(WORK);
        final DialogFilter personal = folder(mc, PERSONAL, "Personal", MessagesController.DIALOG_FILTER_FLAG_CONTACTS | MessagesController.DIALOG_FILTER_FLAG_NON_CONTACTS), news = folder(mc, NEWS, "News", MessagesController.DIALOG_FILTER_FLAG_CHANNELS);
        mc.dialogFilters.clear();
        Collections.addAll(mc.dialogFilters, main, work, personal, news);
        for (int i = 0; i < 4; i++) mc.dialogFilters.get(i).order = i;
        final List<TLGen_DialogFilter> server = new ArrayList<>();
        for (int id : new int[]{WORK, PERSONAL, NEWS}) {
            final TLGen_DialogFilter_dialogFilter f = new TLGen_DialogFilter_dialogFilter();
            f.id = id;
            f.emoticon = id == PERSONAL ? "👤" : null;
            server.add(f);
        }
        FolderIcons.loaded(account, server);
        for (Setting s : new Setting[]{Tabs.order, Tabs.hidden, Tabs.hiddenInForward, Tabs.last}) s.setText(account, s == Tabs.hidden || s == Tabs.hiddenInForward ? UNSEEN : s == Tabs.last ? "all" : "");
        mc.sortDialogs(null);
        Tabs.changed();
    }

    private static DialogFilter folder(MessagesController mc, int id, String name, int flags) {
        DialogFilter f = mc.dialogFiltersById.get(id);
        if (f == null) mc.dialogFiltersById.put(id, f = new DialogFilter());
        f.id = id;
        f.name = name;
        f.flags = flags;
        return f;
    }

    private static FilterTabsView bar() throws Exception {
        return (FilterTabsView) SaveTest.field(LaunchActivity.getLastFragment(), "filterTabsView");
    }

    private static String keys(List<DialogFilter> tabs) {
        final List<String> keys = new ArrayList<>();
        for (DialogFilter f : tabs) keys.add(Tabs.key(f));
        return String.join(" ", keys);
    }

    private static String list(int account) {
        return keys(MessagesController.getInstance(account).getDialogFilters());
    }

    private static String folders(List<DialogFilter> tabs) {
        final List<DialogFilter> own = new ArrayList<>(tabs);
        own.removeIf(f -> Tabs.kind(f) != Tabs.FOLDER);
        return keys(own);
    }

    private static DialogFilter tab(int account, String key) {
        for (DialogFilter f : Tabs.all(account)) if (Tabs.key(f).equals(key)) return f;
        return null;
    }

    private static void open(int account, String key) throws Exception {
        final int place = MessagesController.getInstance(account).getDialogFilters().indexOf(tab(account, key));
        bar().scrollToTab(bar().getTab(place), place);
    }

    /** The marked tab, and what the list under it shows. */
    private static String front(int account) throws Exception {
        final List<DialogFilter> tabs = MessagesController.getInstance(account).getDialogFilters();
        final Object page = ((Object[]) SaveTest.field(LaunchActivity.getLastFragment(), "viewPages"))[0];
        final int shown = (int) SaveTest.field(page, "selectedType"), type = (int) SaveTest.field(page, "dialogsType");
        return Tabs.key(tabs.get(bar().getCurrentTabId())) + " " + (type == 0 ? "all" : Tabs.key(MessagesController.getInstance(account).selectedDialogFilter[type - 7])) + (tabs.size() > 1 && shown != bar().getCurrentTabId() ? " but " + shown : "");
    }

    /** The room between the two tabs beside this place, without that of the tabs themselves. */
    private static int gap(int place) throws Exception {
        final SparseIntArray x = (SparseIntArray) SaveTest.field(bar(), "positionToX"), width = (SparseIntArray) SaveTest.field(bar(), "positionToWidth");
        return x.get(place) - x.get(place - 1) - width.get(place - 1) - (x.get(1) - x.get(0) - width.get(0));
    }

    private static boolean hasIcon(int account, String key) throws Exception {
        final CharSequence title = bar().getTab(MessagesController.getInstance(account).getDialogFilters().indexOf(tab(account, key))).title;
        return title instanceof Spanned && ((Spanned) title).getSpans(0, title.length(), TabTitle.class).length > 0;
    }

    /** Whether the tab is drawn as its picture alone. */
    private static boolean isIcon(int account, String key) throws Exception {
        final CharSequence title = bar().getTab(MessagesController.getInstance(account).getDialogFilters().indexOf(tab(account, key))).title;
        return hasIcon(account, key) && TabTitle.width(title, -1) != -1;
    }

    private static void order(Proof proof, int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        proof.then(400, () -> {
                    Tabs.order.setText(account, "f2,user,all,f3,unread");
                    Tabs.changed();
                    Check.same("an order from an older version: the main list, ours in that order, then the folders of the account, none is missing", "all user unread favorite group channel robot " + FOLDERS, list(account));
                    Proof.show(new DialogsActivity(null));
                })
                .then(1200, () -> {
                    Check.same("a new page opens \"All chats\"", "all all", front(account));
                    Check.same("the line has its room between ours and the folders, and nowhere else", "0 " + dp(9) + " 0", gap(6) + " " + gap(7) + " " + gap(8));
                    Check.same("ours are icons, folders have their names, with a picture only where the user chose one", "true true false true false false",
                            isIcon(account, "all") + " " + isIcon(account, "user") + " " + isIcon(account, "f3") + " " + hasIcon(account, "f3") + " " + hasIcon(account, "f2") + " " + hasIcon(account, "f4"));
                    final StringBuilder stays = new StringBuilder();
                    for (int[] way : new int[][]{{0, -1}, {1, 0}, {0, 1}, {6, 7}, {7, 6}, {1, 2}, {7, 9}, {1, -1}}) stays.append(org.nekograph.Hook.tabStays(bar(), way[0], way[1]) ? "no " : "yes ");
                    Check.same("a tab is moved only among its own kind", "no no no no no yes yes yes ", stays);
                    Tabs.swap(account, tab(account, "user"), tab(account, "f2"));
                    Tabs.swap(account, tab(account, "all"), tab(account, "user"));
                    Check.same("the page of the folders refuses it too", "all user unread favorite group channel robot " + FOLDERS, list(account));
                    Tabs.swap(account, tab(account, "f2"), tab(account, "f3"));
                    Tabs.swap(account, tab(account, "user"), tab(account, "robot"));
                    Check.same("inside its own kind it moves", "all robot unread favorite group channel user f3 f2 f4", list(account));
                    Check.same("and the account has the new order of its folders, without ours", "all f3 f2 f4", keys(mc.dialogFilters));
                    TabLook.LIST.invert.set(true);
                })
                .then(600, () -> {
                    Check.same("in the other direction all of it is turned", "f4 f2 f3 user channel group favorite unread robot all", list(account));
                    Check.same("the open tab stays the same one, and it is the first one for the key Back", "all all true", front(account) + " " + bar().isFirstTabSelected());
                    Check.same("the line is in the right place there", "0 " + dp(9) + " 0", gap(2) + " " + gap(3) + " " + gap(4));
                    open(account, "f3");
                })
                .then(700, () -> bar().selectFirstTab())
                .then(700, () -> {
                    Check.same("Back leads to \"All chats\", not to the tab on the left edge", "all all", front(account));
                    LaunchActivity.getLastFragment().finishFragment(false);
                    Proof.show(new DialogsActivity(null));
                })
                .then(1200, () -> {
                    Check.same("a new page begins there too", "all all", front(account));
                    TabLook.LIST.invert.reset(account);
                    begin(account);
                    LaunchActivity.getLastFragment().finishFragment(false);
                });
    }

    /** Every switch that could take a tab away. */
    private static void settings(Proof proof, int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        proof.then(400, () -> {
                    final Setting[] all = {TabLook.LIST.local, TabLook.LIST.style, TabLook.LIST.width, TabLook.LIST.infinite, TabLook.LIST.invert, TabLook.LIST.swipe, Tabs.noMain, Tabs.archive, Tabs.place, Tabs.start, Tabs.filled, Tabs.counter, Tabs.counterType, Tabs.countChats,
                            ListLook.archiveInTabs, TabLook.FORWARD.local, TabLook.FORWARD.style, TabLook.FORWARD.width, TabLook.FORWARD.infinite, ForwardSheet.tabs, ForwardSheet.contactTab, ForwardSheet.startTab};
                    final StringBuilder lost = new StringBuilder();
                    for (Setting s : all) {
                        for (int value = 0; value < (s.control == Setting.Control.PICK ? s.options.length : 2); value++) {
                            s.set(account, value);
                            final List<DialogFilter> here = new ArrayList<>(mc.getDialogFilters()), there = Tabs.forward(account);
                            if (TabLook.LIST.isTurned()) Collections.reverse(here);
                            if (!FOLDERS.equals(folders(here)) || !FOLDERS.equals(folders(there))) lost.append(s.key).append('=').append(value).append(": ").append(keys(here)).append(" | ").append(keys(there)).append("; ");
                        }
                        s.reset(account);
                    }
                    Check.same("none of " + all.length + " settings takes a folder of the user away", "", lost);
                    Proof.show(new DialogsActivity(null));
                })
                .then(1200, () -> open(account, "f3"))
                .then(700, () -> {
                    TabLook.LIST.local.set(false);
                    Check.same("without our tabs: the main list and the folders", "all " + FOLDERS, list(account));
                })
                .then(500, () -> {
                    Check.same("an open folder stays open", "f3 f3", front(account));
                    TabLook.LIST.local.reset(account);
                })
                .then(500, () -> open(account, "group"))
                .then(700, () -> TabLook.LIST.local.set(false))
                .then(500, () -> {
                    Check.same("when the open tab goes, \"All chats\" opens, not its neighbour", "all all", front(account));
                    Check.same("no line without ours", 0, TabBorder.room(bar()));
                    Tabs.setPlaces(account, tab(account, "user"), Tabs.IN_LIST | Tabs.IN_FORWARD);
                    Check.same("one of ours that is wanted while all are off comes back alone", "all user " + FOLDERS, list(account));
                    begin(account);
                    Tabs.setPlaces(account, tab(account, "f3"), Tabs.IN_FORWARD);
                    Check.same("a folder goes by its own Hide, and only there", "f2 f4 | " + FOLDERS, folders(mc.getDialogFilters()) + " | " + folders(Tabs.forward(account)));
                    begin(account);
                    Tabs.noMain.set(true);
                    Check.same("without \"All chats\" all others are there", OURS + " " + FOLDERS, list(account));
                    Tabs.setPlaces(account, tab(account, "all"), Tabs.IN_LIST | Tabs.IN_FORWARD);
                    Check.same("its own row brings it back", false, Tabs.noMain.on());
                    open(account, "f4");
                })
                .then(700, () -> Tabs.show.set(false))
                .then(500, () -> {
                    Check.same("without the bar there is only the main list", "all", list(account));
                    Check.same("the sheet for forwarding keeps its own", "all " + OURS + " " + FOLDERS, keys(Tabs.forward(account)));
                    Tabs.show.reset(account);
                })
                .then(500, () -> {
                    Check.same("then all of them are back", "all " + OURS + " " + FOLDERS, list(account));
                    Tabs.hidden.setText(account, "user");
                    Tabs.changed();
                    Tabs.start.set(2 + LocalTab.Type.USER.ordinal());
                    Check.same("a start tab that is hidden: \"All chats\" opens", 0, Tabs.startIndex(account, mc.getDialogFilters()));
                    Tabs.start.reset(account);
                    TabLook.LIST.local.reset(account);
                    Setting.prefs().edit().remove("tabs_local").putInt("tabs_hide_local", 1).apply();
                    final Setting old = Setting.toggle("tabs_local", 0, true).was("tabs_hide_local", hidden -> hidden == 0 ? 1 : 0);
                    final boolean hid = !old.on();
                    Setting.prefs().edit().putInt("tabs_hide_local", 0).apply();
                    Check.same("who had hidden our tabs before the update still has them off, others have them on", "true true", hid + " " + Setting.toggle("tabs_local", 0, true).was("tabs_hide_local", hidden -> hidden == 0 ? 1 : 0).on());
                    Setting.prefs().edit().remove("tabs_hide_local").apply();
                    begin(account);
                    LaunchActivity.getLastFragment().finishFragment(false);
                });
    }

    private static void page(Proof proof, int account) {
        proof.then(0, () -> Proof.show(new FiltersSetupActivity()))
                .then(1200, () -> {
                    listed("the page has our tabs under their title", getString(R.string.NekoTabsBuiltIn), getString(R.string.FilterAllChats), getString(R.string.NekoTabUser));
                    Check.same("\"All chats\" has an eye", true, eye(getString(R.string.FilterAllChats), R.string.Hide) && Tabs.noMain.on());
                })
                .then(300, () -> {
                    eye(getString(R.string.FilterAllChats), R.string.Unhide);
                    Check.same("that brings it back", false, Tabs.noMain.on());
                    scroll(true);
                })
                .then(500, () -> {
                    listed("says that they are only here, and has the folders under theirs", getString(R.string.NekoTabsBuiltInInfo), getString(R.string.NekoMyFolders), "Work", "Personal", "News");
                    Check.same("the eye of a folder", true, eye("Personal", R.string.Hide));
                    Check.same("hides it above the chat list", "f2 f4", folders(MessagesController.getInstance(account).getDialogFilters()));
                })
                .then(500, () -> {
                    Check.same("its row stays, and the eye brings it back", true, eye("Personal", R.string.Unhide));
                    Check.same("to its place", FOLDERS, folders(MessagesController.getInstance(account).getDialogFilters()));
                    eye("News", R.string.Hide); // for the picture
                });
    }

    private static void listed(String what, String... texts) {
        final String all = Proof.page();
        int last = -1;
        boolean right = true;
        for (String text : texts) {
            final int at = all.indexOf("|" + text + "|", Math.max(last, 0));
            right &= at > last;
            last = at;
        }
        Proof.that(right, what, all);
    }

    private static void scroll(boolean down) throws Exception {
        final RecyclerListView list = (RecyclerListView) SaveTest.field(LaunchActivity.getLastFragment(), "listView");
        list.scrollToPosition(down ? list.getAdapter().getItemCount() - 1 : 0);
    }

    private static boolean eye(String row, int now) {
        final View name = Check.find(LaunchActivity.getLastFragment().getFragmentView(), row);
        return name != null && Check.press((ViewGroup) name.getParent(), getString(now));
    }

    private static void forward(Proof proof, int account) {
        proof.then(0, () -> {
                    final ViewGroup list = Proof.chat().getChatListView();
                    ChatMessageCell cell = null;
                    for (int i = 0; i < list.getChildCount() && cell == null; i++) if (list.getChildAt(i) instanceof ChatMessageCell) cell = (ChatMessageCell) list.getChildAt(i);
                    ForwardSheet.open(Proof.chat(), new ArrayList<>(Collections.singletonList(cell.getMessageObject())), null, () -> { });
                })
                .then(1200, () -> {
                    final FilterTabsView strip = (FilterTabsView) SaveTest.field(Proof.chat().getVisibleDialog(), "strip");
                    final List<String> names = new ArrayList<>();
                    for (int i = 0; i < strip.getTabsCount(); i++) names.add(strip.getTab(i).title.toString().trim());
                    final List<String> want = new ArrayList<>();
                    for (int name : new int[]{R.string.FilterAllChats, R.string.NekoTabUnread, R.string.NekoTabFavorite, R.string.NekoTabUser, R.string.NekoTabGroup, R.string.NekoTabChannel, R.string.NekoTabBot, R.string.Contacts}) want.add(getString(name));
                    Collections.addAll(want, "Work", "Personal", "News");
                    Check.same("the sheet for forwarding has the same order, its contacts are the last of ours", want, names);
                    Check.same("with the line", dp(9), TabBorder.room(strip));
                });
    }

    /** The middle of a tab on the screen. */
    private static String place(int account, String key) throws Exception {
        final View tab = bar().getTabsContainer().getLayoutManager().findViewByPosition(MessagesController.getInstance(account).getDialogFilters().indexOf(tab(account, key)));
        final int[] at = new int[2];
        tab.getLocationOnScreen(at);
        return " " + (at[0] + tab.getWidth() / 2) + " " + (at[1] + tab.getHeight() / 2);
    }

    private static void dragged(Proof proof, int account, String what, String want, String saved) {
        proof.then(300, () -> bar().setIsEditing(false))
                .then(500, () -> {
                    Check.same(what, want, list(account));
                    final List<DialogFilter> all = Tabs.all(account);
                    all.removeIf(f -> ("," + UNSEEN + ",").contains("," + Tabs.key(f) + ","));
                    Check.same("the page of the folders has the same order, with the hidden ones", "all " + saved + " " + FOLDERS, keys(all));
                });
    }
}
