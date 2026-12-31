package org.nekograph.feature.tabs;

import static org.telegram.messenger.LocaleController.getString;

import android.graphics.RectF;
import android.util.Log;
import android.view.View;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.forward.ForwardSheet;
import org.nekograph.feature.lock.ManyLocksTest;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.lang.reflect.Method;
import java.util.Collections;

/** Tabs that are put in order, deleted folders, another login, chats that only the database knows. The made-up list of 24 chats is in front. */
public final class TabsRestTest {

    private static final long NEAR = 880_000_006L, FAR = 880_000_018L, FARTHER = 880_000_021L, BOT = 880_000_009L;

    private static ItemOptions menu;

    private TabsRestTest() {
    }

    public static String run(int account, int part) {
        final Proof proof = new Proof("tabs3");
        if (part == 0) signs(proof, account);
        else if (part == 1) numbers(proof, account);
        else readAll(proof, account);
        return proof.run();
    }

    private static FilterTabsView bar() throws Exception {
        return (FilterTabsView) SaveTest.field(LaunchActivity.getLastFragment(), "filterTabsView");
    }

    private static DialogFilter tab(int account, String key) {
        for (DialogFilter f : MessagesController.getInstance(account).getDialogFilters()) if (Tabs.key(f).equals(key)) return f;
        return null;
    }

    /** Tabs that are put in order. An older version has put "User" before the main list; now it is the first of ours. */
    private static void signs(Proof proof, int account) {
        final String order = Tabs.order.getText(account), hidden = Tabs.hidden.getText(account), forward = Tabs.hiddenInForward.getText(account);
        proof.then(0, () -> {
                    Tabs.order.setText(account, "user,all,unread,favorite");
                    Tabs.changed();
                    Proof.show(new DialogsActivity(null));
                })
                .then(1500, () -> bar().setIsEditing(true))
                .then(700, () -> {
                    touch(0);
                    Check.same("the main list is the first one again and has no sign", "all ", Tabs.key(MessagesController.getInstance(account).getDialogFilters().get(0)) + " " + Proof.dialog());
                    final Object tabs = bar().getTabsContainer().getAdapter();
                    final Method drag = tabs.getClass().getMethod("swapElements", int.class, int.class);
                    drag.setAccessible(true);
                    drag.invoke(tabs, 2, 3);
                    touch(1);
                })
                .then(500, () -> {
                    Check.shows("the sign at the first of ours asks to hide it: it is no folder", Proof.dialog(), getString(R.string.NekoTabHideTitle), true);
                    if (!Proof.dialog().isEmpty()) Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(700, () -> {
                    Check.same("then it is hidden", "true null", Tabs.set(Tabs.hidden, account).contains("user") + " " + tab(account, "user"));
                    final String now = Tabs.order.getText(account);
                    Proof.that(now.indexOf("favorite") < now.indexOf("unread"), "and what was dragged before keeps its place", now);
                    LaunchActivity.getLastFragment().finishFragment(false);
                    Tabs.order.setText(account, order);
                    Tabs.hidden.setText(account, hidden);
                    Tabs.hiddenInForward.setText(account, forward);
                    Tabs.changed();
                });
    }

    /** A finger on the sign or the number of this tab. */
    private static void touch(int place) throws Exception {
        final RecyclerListView tabs = bar().getTabsContainer();
        final View tab = tabs.getLayoutManager().findViewByPosition(place);
        final RectF sign = (RectF) SaveTest.field(tab, "rect");
        ((RecyclerListView.OnItemClickListenerExtended) SaveTest.field(tabs, "onItemClickListenerExtended")).onItemClick(tab, place, sign.centerX(), sign.centerY());
    }

    /** Folders have the same few numbers again and again, on every account. */
    private static void numbers(Proof proof, int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final String order = Tabs.order.getText(account), hidden = Tabs.hidden.getText(account), first = Tabs.unreadFirst.getText(account), forward = ForwardSheet.lastTab.getText(account);
        final int free = UserConfig.MAX_ACCOUNT_COUNT - 1;
        final DialogFilter trip = new DialogFilter();
        trip.id = 7;
        trip.name = "Trip";
        proof.then(0, () -> {
                    mc.dialogFilters.add(trip);
                    mc.dialogFiltersById.put(trip.id, trip);
                    Tabs.hidden.setText(account, "secret,f7,f2");
                    Tabs.unreadFirst.setText(account, "f7,user");
                    Tabs.order.setText(account, "f7,all");
                    ForwardSheet.lastTab.setText(account, "f7");
                    mc.removeFilter(trip);
                    Check.same("what was set for a deleted folder does not wait for the next one with its number", "secret,f2 user all |",
                            Tabs.hidden.getText(account) + " " + Tabs.unreadFirst.getText(account) + " " + Tabs.order.getText(account) + " " + ForwardSheet.lastTab.getText(account) + "|");
                    Tabs.hidden.setText(account, "secret,f7,f2");
                    final TLGen_DialogFilter_dialogFilter work = new TLGen_DialogFilter_dialogFilter();
                    work.id = 2;
                    FolderIcons.loaded(account, Collections.singletonList(work));
                })
                .then(300, () -> {
                    Check.same("also when it was deleted on another device", "secret,f2", Tabs.hidden.getText(account));
                    Tabs.hidden.setText(account, hidden);
                    Tabs.unreadFirst.setText(account, first);
                    Tabs.order.setText(account, order);
                    ForwardSheet.lastTab.setText(account, forward);
                    Tabs.changed();

                    final String fresh = settings(free);
                    Tabs.order.setText(free, "f2,all");
                    Tabs.hidden.setText(free, "f2");
                    Tabs.unreadFirst.setText(free, "f2");
                    Tabs.last.setText(free, "f2");
                    Tabs.pins.setText(free, "user:" + NEAR + ":1");
                    Categories.last.setText(free, "1");
                    ForwardSheet.lastTab.setText(free, "f2");
                    ChatBars.pinned.setText(free, "" + NEAR);
                    Accounts.clear(free);
                    Check.same("the next login in this place starts with its own tabs, also when it forwards, and with no pinned chat of the one before", fresh, settings(free));

                    tab(account, "user").name = "?";
                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface);
                })
                .then(1500, () -> Check.same("after a change of the language the tabs have their names in the new one", getString(R.string.NekoTabUser), tab(account, "user").name));
    }

    private static String settings(int account) {
        return Tabs.order.getText(account) + " " + Tabs.hidden.getText(account) + " " + Tabs.unreadFirst.getText(account) + " " + Tabs.last.getText(account) + " " + Tabs.pins.getText(account) + " " + Categories.last.getText(account)
                + " " + ForwardSheet.lastTab.getText(account) + " " + ChatBars.pinned.getText(account);
    }

    /** What the bar shows on a tab. */
    private static int number(int account, String key) throws Exception {
        return bar().getTab(MessagesController.getInstance(account).getDialogFilters().indexOf(tab(account, key))).counter;
    }

    /** The list in memory ends before the unread chats of the tab, as after a start. One of them is hidden. */
    private static void readAll(Proof proof, int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final int[] all = new int[1];
        proof.then(0, () -> {
                    ManyLocksTest.guard(account, FARTHER, true, true);
                    Proof.show(new DialogsActivity(null));
                })
                .then(1500, () -> {
                    all[0] = number(account, "user");
                    Tabs.counter.set(false);
                    final int off = number(account, "user");
                    Tabs.counter.set(true);
                    Check.same("the switch for the numbers works at once, both ways", "true 0 true", (all[0] > 0) + " " + off + " " + (number(account, "user") == all[0]));
                    for (long id : new long[]{NEAR, FAR, FARTHER, BOT}) {
                        mc.nekoAllDialogs().remove(mc.dialogs_dict.get(id));
                        mc.dialogs_dict.remove(id);
                    }
                    mc.sortDialogs(null);
                    mc.markDialogAsRead(NEAR, 1, 0, 0, false, 0, 0, true, 0); // found by search, opened and read
                })
                .then(1500, () -> {
                    Check.same("a chat that was read takes its number away, though the list has never come to it", 6, all[0] - number(account, "user"));
                    menu = TabMenu.show((DialogsActivity) LaunchActivity.getLastFragment(), bar().getTabsContainer().getChildAt(0), tab(account, "user"), () -> { }, f -> { }, chats -> { });
                })
                .then(400, () -> Check.same("a tab with a number can be marked as read, though none of the loaded chats is unread", true, Check.press(menu.getLayout(), getString(R.string.MarkAllAsRead))))
                .then(1500, () -> {
                    Check.same("and its number goes with that, though nobody says that such a chat was read", false, TabCounters.hasUnread(account, tab(account, "user"), false));
                    menu.dismiss();
                    LaunchActivity.getLastFragment().finishFragment(false);
                    final MessagesStorage storage = MessagesStorage.getInstance(account);
                    storage.getStorageQueue().postRunnable(() -> {
                        final StringBuilder left = new StringBuilder();
                        try {
                            final SQLiteCursor c = storage.getDatabase().queryFinalized("SELECT unread_count FROM dialogs WHERE did IN (" + NEAR + "," + BOT + "," + FAR + "," + FARTHER + ") ORDER BY did");
                            while (c.next()) left.append(c.intValue(0)).append(' ');
                            c.dispose();
                        } catch (Exception e) {
                            Log.e("NekoTest", "FAILED unread", e);
                        }
                        Check.same("then its chats are read, but no other one and none that is hidden", "0 9 0 21 ", left);
                    });
                    storage.readAllDialogs(0); // from the main menu
                })
                .then(1500, () -> {
                    Check.same("the main menu takes the number of such a chat away too", false, TabCounters.hasUnread(account, tab(account, "robot"), false));
                    ManyLocksTest.guard(account, FARTHER, true, false);
                });
    }
}
