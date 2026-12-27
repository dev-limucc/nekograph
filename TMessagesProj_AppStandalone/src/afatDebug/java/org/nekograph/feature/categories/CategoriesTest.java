package org.nekograph.feature.categories;

import android.database.Cursor;

import org.nekograph.Check;
import org.nekograph.core.NekoDb;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CategoriesTest {

    public static String fill(int account, String[] names, int n) {
        for (Category c : new ArrayList<>(Categories.manual())) Categories.delete(c);
        final List<TLRPC.Dialog> dialogs = MessagesController.getInstance(account).getAllDialogs();
        final StringBuilder b = new StringBuilder("categories");
        for (int i = 0; i < names.length; i++) {
            final Category c = Categories.create(names[i], i * 3);
            if (c == null) return "categories refused at " + i;
            final List<Long> ids = new ArrayList<>();
            for (int k = i * n; k < (i + 1) * n && k < dialogs.size(); k++) ids.add(dialogs.get(k).id);
            Categories.add(account, c.id, ids);
            b.append(' ').append(c.id).append('=').append(c.name).append(':').append(Categories.chats(account, c.id).size());
        }
        return b.toString();
    }

    /** Made, moved, deleted and renamed: what is kept is what the page shows. */
    public static void changes(int account) {
        final String last = Categories.last.getText(account);
        fill(account, new String[]{"One", "Two", "Three"}, 1);
        final List<Category> all = Categories.manual();
        Collections.swap(all, 1, 2);
        Categories.saveOrder();
        Categories.delete(all.get(0));
        final Category two = all.get(1);
        Categories.edit(two, "Second", two.icon);
        NekoDb.queue.postRunnable(() -> {
            final StringBuilder kept = new StringBuilder();
            try (Cursor c = NekoDb.db().rawQuery("SELECT name FROM category ORDER BY position, id", null)) {
                while (c.moveToNext()) kept.append(c.getString(0)).append(' ');
            }
            Check.same("after a restart the categories stand as before, also when one was deleted", "Three Second ", kept);
        });
        final Category gone = Categories.create("Gone", 0);
        Categories.last.setText(account, "" + gone.id);
        Categories.delete(gone);
        Check.same("a new category does not get the number of a deleted one that is still written down", false, Categories.create("New", 0).id == gone.id);
        fill(account, new String[0], 0);
        Categories.last.setText(account, last);
    }

    public static void icons() {
        final Set<Integer> pictures = new HashSet<>();
        for (int picture : Category.ICONS) pictures.add(picture);
        Check.same("95 icons for categories, no picture twice", "95 95", Category.ICONS.length + " " + pictures.size());
    }
}
