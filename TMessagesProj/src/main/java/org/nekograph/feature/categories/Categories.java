package org.nekograph.feature.categories;

import static org.telegram.messenger.LocaleController.getString;

import android.content.ContentValues;
import android.database.Cursor;

import org.nekograph.core.NekoDb;
import org.nekograph.core.Setting;
import org.nekograph.feature.lock.LockLists;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.LongPredicate;

/** Which categories there are, which chats are in them, and which one the chat list shows now. Only on the main thread. */
public final class Categories {

    /** Instead of the id of a category. */
    public static final int LAST = -3, ALL = -2, NONE = -1;
    public static final int MAX = 50;

    /** 0 by hand, 1 unread messages of chats with sound, 2 unread messages of muted chats */
    public static final Setting sort = Setting.pick("categories_sort", R.string.NekoCatSort, 0, R.string.NekoCatSortManual, R.string.NekoCatSortUnmuted, R.string.NekoCatSortMuted).onChange(Categories::tell);
    /** {@link #LAST}, {@link #ALL}, {@link #NONE} or an id */
    public static final Setting start = Setting.custom("categories_start", R.string.NekoCatStart, CategoryStart::choose);
    public static final Setting last = Setting.text("categories_last", 0, "" + ALL).perAccount().when(() -> false);

    private static final List<Category> all = new ArrayList<>();
    /** user id, category id, chats */
    private static final Map<Long, Map<Integer, Set<Long>>> members = new HashMap<>();
    /** What is shown now, by account. null: this account was not looked at since the start of the app. */
    private static final Integer[] active = new Integer[UserConfig.MAX_ACCOUNT_COUNT];
    private static final Set<Runnable> listeners = new CopyOnWriteArraySet<>();
    private static boolean loading, loaded;

    private Categories() {
    }

    public static void listen(Runnable r) {
        listeners.add(r);
    }

    public static void unlisten(Runnable r) {
        listeners.remove(r);
    }

    private static void tell() {
        for (Runnable r : listeners) r.run();
    }

    private static void load() {
        if (loading) return;
        loading = true;
        NekoDb.queue.postRunnable(() -> {
            final List<Category> list = new ArrayList<>();
            final Map<Long, Map<Integer, Set<Long>>> chats = new HashMap<>();
            try (Cursor c = NekoDb.db().rawQuery("SELECT id, name, icon FROM category ORDER BY position, id", null)) {
                while (c.moveToNext()) list.add(new Category(c.getInt(0), c.getString(1), c.getInt(2)));
            } catch (Exception e) {
                FileLog.e(e);
            }
            try (Cursor c = NekoDb.db().rawQuery("SELECT user_id, category_id, dialog_id FROM category_chat", null)) {
                while (c.moveToNext()) chats.computeIfAbsent(c.getLong(0), k -> new HashMap<>()).computeIfAbsent(c.getInt(1), k -> new HashSet<>()).add(c.getLong(2));
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> {
                all.addAll(list);
                members.putAll(chats);
                loaded = true;
                tell();
                for (int a = 0; a < active.length; a++) {
                    if (UserConfig.getInstance(a).isClientActivated() && active(a) != ALL) reload(a);
                }
            });
        });
    }

    /** In the order made by hand. */
    static List<Category> manual() {
        load();
        return all;
    }

    /** A new list in the order the user has chosen. */
    public static List<Category> sorted(int account) {
        final List<Category> list = new ArrayList<>(manual());
        final int type = sort.get();
        if (type == 0) return list;
        final Map<Category, Integer> unread = new HashMap<>();
        for (Category c : list) unread.put(c, unread(account, c.id, type == 2));
        Collections.sort(list, Comparator.comparingInt((Category c) -> -unread.get(c)));
        return list;
    }

    private static int unread(int account, int id, boolean muted) {
        final MessagesController mc = MessagesController.getInstance(account);
        int n = 0;
        for (long chat : chats(account, id)) {
            final TLGen_Dialog d = mc.dialogs_dict.get(chat);
            if (d != null && mc.isDialogMuted(chat, 0) == muted) n += d.unread_count;
        }
        return n;
    }

    public static Category get(int id) {
        for (Category c : manual()) if (c.id == id) return c;
        return null;
    }

    public static String title(int id) {
        final Category c = get(id);
        return id == LAST ? getString(R.string.NekoCatLast) : id == NONE ? getString(R.string.NekoCatNone) : c == null ? getString(R.string.NekoCatAll) : c.name;
    }

    private static Map<Integer, Set<Long>> of(int account) {
        load();
        return members.computeIfAbsent(UserConfig.getInstance(account).getClientUserId(), k -> new HashMap<>());
    }

    /** The chats of a category. Do not change the set. */
    public static Set<Long> chats(int account, int id) {
        final Set<Long> set = of(account).get(id);
        return set == null ? Collections.emptySet() : set;
    }

    /** Those of them that may be seen now, as a list of its own. */
    static ArrayList<Long> shown(int account, int id) {
        return LockLists.shown(account, new ArrayList<>(chats(account, id)), Long::longValue);
    }

    /** Is there anything to choose from? */
    public static boolean any(int account) {
        for (Category c : manual()) if (!chats(account, c.id).isEmpty()) return true;
        return false;
    }

    public static boolean isCategorized(int account, long dialogId) {
        for (Set<Long> set : of(account).values()) if (set.contains(dialogId)) return true;
        return false;
    }

    private static boolean usable(int account, int id) {
        return id == ALL || id == NONE && any(account) || id >= 0 && get(id) != null && !chats(account, id).isEmpty();
    }

    /** The category the chat list shows: an id, {@link #ALL} or {@link #NONE}. */
    public static int active(int account) {
        load();
        if (!loaded) return ALL;
        if (active[account] == null) {
            final int first = startsWith();
            active[account] = first == LAST ? Utilities.parseInt(last.getText(account)) : first;
        }
        // its last chat may be gone by now
        return usable(account, active[account]) ? active[account] : ALL;
    }

    static int startsWith() {
        final String text = start.getText(0);
        return text == null || text.isEmpty() ? LAST : Utilities.parseInt(text);
    }

    public static void activate(int account, int id) {
        active[account] = id;
        last.setText(account, "" + id);
        tell();
        reload(account);
    }

    /** Another login in this slot starts anew. */
    public static void forget(int account) {
        last.reset(account);
        active[account] = null;
    }

    private static void reload(int account) {
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload);
    }

    public static boolean shows(int account, long dialogId) {
        return isIn(account, active(account), dialogId);
    }

    /** id: a category, {@link #ALL} or {@link #NONE}. */
    public static boolean isIn(int account, int id, long dialogId) {
        return id == ALL || (id == NONE ? !isCategorized(account, dialogId) : chats(account, id).contains(dialogId));
    }

    /** The same question for another thread. */
    public static LongPredicate snapshot(int account) {
        final int id = active(account);
        if (id == ALL) return d -> true;
        final Set<Long> set = new HashSet<>();
        if (id >= 0) set.addAll(chats(account, id));
        else for (Set<Long> s : of(account).values()) set.addAll(s);
        return d -> set.contains(d) == (id >= 0);
    }

    private static final ArrayList<?>[] sources = new ArrayList<?>[6];
    @SuppressWarnings("unchecked")
    private static final ArrayList<TLGen_Dialog>[] results = new ArrayList[6];
    private static int next;

    /**
     * The chats of the list that belong to the active category. The chat list asks many times for each frame and compares what it gets,
     * so the same list object comes back as long as its content is the same.
     */
    public static ArrayList<TLGen_Dialog> filter(int account, ArrayList<TLGen_Dialog> source) {
        int slot = -1;
        for (int i = 0; i < sources.length; i++) if (sources[i] == source) slot = i;
        final ArrayList<TLGen_Dialog> old = slot < 0 ? null : results[slot];
        final int id = active(account);
        final Set<Long> only = id >= 0 ? chats(account, id) : null;
        ArrayList<TLGen_Dialog> fresh = null;
        int n = 0;
        for (int i = 0, size = source.size(); i < size; i++) {
            final TLGen_Dialog d = source.get(i);
            // the row of the archive stays: the list counts on its place
            final boolean chat = d instanceof TLGen_Dialog_dialog || d instanceof TLGen_Dialog_dialogCommunity;
            if (chat && !(only != null ? only.contains(d.id) : !isCategorized(account, d.id))) continue;
            if (fresh == null && (old == null || n >= old.size() || old.get(n) != d)) {
                fresh = new ArrayList<>();
                for (int k = 0; k < n; k++) fresh.add(old.get(k));
            }
            if (fresh != null) fresh.add(d);
            n++;
        }
        if (fresh == null) {
            if (old != null && old.size() == n) return old;
            fresh = old == null ? new ArrayList<>() : new ArrayList<>(old.subList(0, n));
        }
        if (slot < 0) {
            slot = next;
            next = (next + 1) % sources.length;
            sources[slot] = source;
        }
        results[slot] = fresh;
        return fresh;
    }

    /** null: there are too many already. */
    static Category create(String name, int icon) {
        if (!loaded || all.size() >= MAX) return null;
        // the number of a deleted one may still be written down as the default: it is not given away again
        int id = Math.max(0, startsWith());
        for (int a = 0; a < active.length; a++) id = Math.max(id, Utilities.parseInt(last.getText(a)));
        for (Category c : all) id = Math.max(id, c.id);
        final Category c = new Category(id + 1, name, icon);
        all.add(c);
        write(c, all.size());
        tell();
        return c;
    }

    static void edit(Category c, String name, int icon) {
        c.name = name;
        c.icon = icon;
        write(c, all.indexOf(c));
        tell();
    }

    private static void write(Category c, int position) {
        final ContentValues row = new ContentValues();
        row.put("id", c.id);
        row.put("name", c.name);
        row.put("icon", c.icon);
        row.put("position", position);
        NekoDb.write(db -> db.replaceOrThrow("category", null, row));
    }

    static void saveOrder() {
        final List<Integer> ids = new ArrayList<>();
        for (Category c : all) ids.add(c.id);
        NekoDb.write(db -> {
            for (int i = 0; i < ids.size(); i++) db.execSQL("UPDATE category SET position=? WHERE id=?", new Object[]{i, ids.get(i)});
        });
    }

    /** The chats themselves are not touched. */
    static void delete(Category c) {
        all.remove(c);
        saveOrder();
        final List<Integer> changed = new ArrayList<>();
        for (int a = 0; a < active.length; a++) if (active[a] != null && active[a] == c.id) changed.add(a);
        for (Map<Integer, Set<Long>> of : members.values()) of.remove(c.id);
        NekoDb.write(db -> {
            db.delete("category", "id=?", new String[]{"" + c.id});
            db.delete("category_chat", "category_id=?", new String[]{"" + c.id});
        });
        tell();
        for (int a : changed) activate(a, ALL);
    }

    public static void add(int account, int id, Collection<Long> dialogs) {
        change(account, id, dialogs, true);
    }

    public static void remove(int account, int id, Collection<Long> dialogs) {
        change(account, id, dialogs, false);
    }

    private static void change(int account, int id, Collection<Long> dialogs, boolean in) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        final Set<Long> set = of(account).computeIfAbsent(id, k -> new HashSet<>());
        final List<Long> changed = new ArrayList<>();
        for (long d : dialogs) if (in ? set.add(d) : set.remove(d)) changed.add(d);
        if (changed.isEmpty()) return;
        NekoDb.write(db -> {
            for (long d : changed) {
                db.execSQL(in ? "INSERT OR IGNORE INTO category_chat(user_id, category_id, dialog_id) VALUES(?, ?, ?)" : "DELETE FROM category_chat WHERE user_id=? AND category_id=? AND dialog_id=?", new Object[]{user, id, d});
            }
        });
        tell();
        final Integer now = active[account];
        if (now != null && now != ALL) reload(account);
    }
}
