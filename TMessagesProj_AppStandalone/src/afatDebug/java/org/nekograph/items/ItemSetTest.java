package org.nekograph.items;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.feature.bubble.SideButtons;
import org.nekograph.feature.chatlist.ChatActions;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.select.ChatSelection;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** An order of icons or entries that somebody has saved, and the page that changes it. */
public final class ItemSetTest {

    private ItemSetTest() {
    }

    /** An order of an older version, read by one that has locked entries and new ones. */
    public static void orders(int account) {
        final ItemSet set = new ItemSet("test", R.string.Settings, R.string.NekoZoneBar, R.string.NekoZoneMenu)
                .add("a", R.string.Search, R.drawable.msg_add)
                .add("b", R.string.Delete, R.drawable.msg_add).lock()
                .nextZone()
                .add("c", R.string.Save, R.drawable.msg_add)
                .add("d", R.string.ShareFile, R.drawable.msg_add).was("c")
                .add("e", R.string.Copy, R.drawable.msg_add, false, null);
        for (String[] one : new String[][]{
                {"", "a b | c d |", "nothing saved: the order of the app"},
                {"-b,a,|,c,d,e", "b a | c d e |", "a hidden entry that is locked now comes back at its place"},
                {"a,b,|,-c", "a b | |", "what was hidden stays hidden also as the new entry that it was before"},
                {"a,b,|,c", "a b | c d |", "a new entry stands behind its neighbour"},
                {"b,|,c,a", "b | c d a |", "an entry stays in the part where it was put"}}) {
            set.setting.setText(account, one[0]);
            Check.same(one[2], one[1], keys(set));
        }
        set.setting.setText(account, "");
        final List<ItemSet.Row> rows = set.copy();
        rows.add(rows.remove(0));
        set.save(rows);
        Check.same("a changed order is saved", "b,|,c,d,-e,a", set.setting.getText(account));
        rows.add(0, rows.remove(rows.size() - 1));
        set.save(rows);
        Check.same("the order of the app is saved as nothing, so that later versions can change it", "", set.setting.getText(account));
        locked(MessageMenu.ITEMS, "copy", "link", "unvote", "poll_stop", "todo_edit", "todo_add", "edit", "reschedule", "report", "delete");
        locked(ChatActions.SET, "mute", "delete", "read");
        locked(ChatSelection.ITEMS, "edit", "copy", "delete");
    }

    private static String keys(ItemSet set) {
        final StringBuilder all = new StringBuilder();
        for (List<ItemSet.Item> zone : set.resolve()) {
            for (ItemSet.Item item : zone) all.append(item.key).append(' ');
            all.append("| ");
        }
        return all.toString().trim();
    }

    /** Exactly these. */
    private static void locked(ItemSet set, String... keys) {
        final Set<String> is = new TreeSet<>();
        for (ItemSet.Item item : set.all()) if (item.isLocked()) is.add(item.key);
        Check.same(set.id + ": the entries that cannot be hidden", new TreeSet<>(List.of(keys)), is);
    }

    /** Seven icons for the bar, which has room for four, a locked entry, and the switch in the editor of the buttons beside received messages. */
    public static void editors(Proof proof, int account) {
        proof.then(0, () -> {
            final List<ItemSet.Row> rows = MainMenu.SET.copy();
            for (String key : new String[]{"qr", "downloads", "night"}) rows.add(0, rows.remove(index(rows, key)));
            MainMenu.SET.save(rows);
            open(MainMenu.SET);
        }).then(600, () -> {
            Check.same("the bar shows the first four", "night downloads qr search", bar());
            Check.same("what has no room there is in the menu", true, MainMenu.SET.resolve().get(1).contains(MainMenu.SET.get(MainMenu.GHOST)));
            tap("qr");
            Check.same("one is hidden, so the next one gets its place", "night downloads search ghost", bar());
            Check.same("and is not in the menu any more", false, MainMenu.SET.resolve().get(1).contains(MainMenu.SET.get(MainMenu.GHOST)));
            Check.same("the order stays as it was made", "night,downloads,-qr,search,ghost,categories,lock", first(account));
            close();
            MainMenu.SET.setting.setText(account, "");
            open(ChatActions.SET);
        }).then(600, () -> {
            tap("delete");
            Check.shows("a locked entry says that it can only be moved", Check.note(), getString(R.string.NekoItemLocked), true);
            Check.same("and stays", true, ChatActions.SET.isShown("delete"));
            close();
            open(SideButtons.IN);
        }).then(600, () -> {
            final View row = list().getLayoutManager().findViewByPosition(1);
            Check.shows("the buttons beside received messages: a switch for the summary of Telegram", row instanceof TextCheckCell ? Check.texts(row) : "", "|" + getString(R.string.SummaryTitle) + "|", true);
            list().clickItem(row, 1);
            Check.same("it turns it off", false, SideButtons.summary.on());
            list().clickItem(row, 1);
            Check.same("and on", true, SideButtons.summary.on());
            close();
            open(SideButtons.OUT);
        }).then(600, () -> {
            Check.same("the own messages have no such switch", false, list().getLayoutManager().findViewByPosition(1) instanceof TextCheckCell);
            close();
        });
    }

    private static String bar() {
        final StringBuilder all = new StringBuilder();
        for (ItemSet.Item item : MainMenu.SET.resolve().get(0)) all.append(item.key).append(' ');
        return all.toString().trim();
    }

    /** The bar gets exactly these icons, in this order; what was there goes into the next part. */
    public static void bar(ItemSet set, String... keys) {
        final List<ItemSet.Row> rows = set.copy(), icons = new ArrayList<>();
        for (String key : keys) {
            final ItemSet.Row row = rows.remove(index(rows, key));
            row.shown = true;
            icons.add(row);
        }
        int next = 0;
        while (rows.get(next).item != null) next++;
        rows.add(0, rows.remove(next));
        rows.addAll(0, icons);
        set.save(rows);
    }

    private static BaseFragment page() {
        return LaunchActivity.getLastFragment();
    }

    private static void open(ItemSet set) {
        page().presentFragment(new ItemSetActivity(set), false, true);
    }

    private static void close() {
        Bulletin.hideVisible();
        page().finishFragment(false);
    }

    private static RecyclerListView list() throws Exception {
        return (RecyclerListView) SaveTest.field(page(), "list");
    }

    /** Taps the row of this entry. */
    @SuppressWarnings("unchecked")
    private static void tap(String key) throws Exception {
        final int position = (int) SaveTest.field(page(), "first") + index((List<ItemSet.Row>) SaveTest.field(page(), "rows"), key);
        list().clickItem(list().getLayoutManager().findViewByPosition(position), position);
    }

    private static int index(List<ItemSet.Row> rows, String key) {
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).item != null && rows.get(i).item.key.equals(key)) return i;
        throw new IllegalArgumentException("no entry " + key);
    }

    /** The saved order of the icons in the bar. */
    private static String first(int account) {
        return MainMenu.SET.setting.getText(account).split(",\\|")[0];
    }
}
