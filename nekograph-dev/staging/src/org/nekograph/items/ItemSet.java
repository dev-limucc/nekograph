package org.nekograph.items;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.Setting;
import org.telegram.messenger.UserConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * A menu the user can rearrange: which entries it has, their order, and in which zone (bar, menu, "more") each one is.
 * Stored as one line, for example {@code downloads,|,night,-calls,|,qr}: "|" starts the next zone, "-" is hidden.
 */
public final class ItemSet {

    public static final class Item {
        public final String key;
        public final int title, icon;
        final boolean shown;
        boolean locked;
        BooleanSupplier exists;

        public Item(String key, int title, int icon, boolean shown) {
            this.key = key;
            this.title = title;
            this.icon = icon;
            this.shown = shown;
        }

        /** Cannot be hidden. */
        public boolean isLocked() {
            return locked;
        }

        /** A line between entries, not an entry. */
        public boolean isGap() {
            return icon == 0;
        }

        /** False: it makes no sense now, so nobody should offer it. */
        public boolean exists() {
            return exists == null || exists.getAsBoolean();
        }
    }

    /** One line of the editor. */
    static final class Row {
        /** null: the start of the next zone */
        final Item item;
        boolean shown;

        Row(Item item, boolean shown) {
            this.item = item;
            this.shown = shown;
        }
    }

    private static final String NEXT_ZONE = "|";

    public final String id;
    public final Setting setting;
    /** Titles of the zones, first to last. */
    final int[] zones;
    /** How many entries the first zone shows; 0 = any number. */
    int firstMax;
    /** Stands above the entries in the editor. */
    Setting extra;
    private final Map<String, Item> items = new LinkedHashMap<>(), before = new HashMap<>();
    private final List<Row> defaults = new ArrayList<>();
    private String parsed;
    private List<Row> rows;

    public ItemSet(String id, int title, int... zones) {
        this.id = id;
        this.zones = zones;
        setting = Setting.custom("items_" + id, title, f -> f.presentFragment(new ItemSetActivity(this))).inside(this::names);
    }

    private String names() {
        final StringBuilder names = new StringBuilder();
        for (Item item : all()) names.append(getString(item.title)).append('\n');
        return names.toString();
    }

    public ItemSet firstMax(int max) {
        firstMax = max;
        return this;
    }

    public ItemSet with(Setting toggle) {
        extra = toggle;
        return this;
    }

    public ItemSet add(String key, int title, int icon) {
        return add(key, title, icon, true, null);
    }

    /** exists: asked each time the menu is built; an entry that makes no sense now is left out. */
    public ItemSet add(String key, int title, int icon, boolean shown, BooleanSupplier exists) {
        final Item item = new Item(key, title, icon, shown);
        item.exists = exists;
        items.put(key, item);
        defaults.add(new Row(item, shown));
        return this;
    }

    public ItemSet gap(String key) {
        return add(key, org.telegram.messenger.R.string.NekoItemGap, 0);
    }

    /** These entries can be moved, but not hidden; without a key it is the one that was added last. */
    public ItemSet lock(String... keys) {
        if (keys.length == 0) defaults.get(defaults.size() - 1).item.locked = true;
        for (String key : keys) items.get(key).locked = true;
        return this;
    }

    /** The entry that was added last had this key before, when its place did not count: of that one only the hiding is taken over. */
    public ItemSet was(String key) {
        before.put(key, defaults.get(defaults.size() - 1).item);
        return this;
    }

    public ItemSet nextZone() {
        defaults.add(new Row(null, true));
        return this;
    }

    /** An entry by its key, shown or not. */
    public Item get(String key) {
        final Item item = items.get(key);
        return item == null || item.isGap() ? null : item;
    }

    public List<Item> all() {
        final List<Item> all = new ArrayList<>();
        for (Item item : items.values()) {
            if (!item.isGap()) all.add(item);
        }
        return all;
    }

    /** What to draw now: one list for each zone. What has no room in the first one stands at the end of the next. */
    public List<List<Item>> resolve() {
        final List<List<Item>> result = new ArrayList<>(zones.length);
        for (int i = 0; i < zones.length; i++) result.add(new ArrayList<>());
        int zone = 0;
        for (Row row : rows()) {
            if (row.item == null) {
                zone++;
            } else if (row.shown && row.item.exists()) {
                result.get(zone).add(row.item);
            }
        }
        if (firstMax > 0) {
            final List<Item> first = result.get(0);
            first.removeIf(Item::isGap);
            while (first.size() > firstMax) result.get(1).add(first.remove(firstMax));
        }
        return result;
    }

    public boolean isShown(String key) {
        for (Row row : rows()) {
            if (row.item != null && row.item.key.equals(key)) return row.shown;
        }
        return false;
    }

    /** The saved order. Do not change the list: use a {@link #copy()}. */
    private List<Row> rows() {
        final String text = setting.getText(UserConfig.selectedAccount);
        if (rows == null || !text.equals(parsed)) {
            rows = parse(text);
            parsed = text;
        }
        return rows;
    }

    List<Row> copy() {
        final List<Row> copy = new ArrayList<>();
        for (Row row : rows()) copy.add(new Row(row.item, row.shown));
        return copy;
    }

    void save(List<Row> list) {
        final String text = write(list);
        setting.setText(UserConfig.selectedAccount, text.equals(write(defaults)) ? "" : text);
    }

    private static String write(List<Row> list) {
        final StringBuilder b = new StringBuilder();
        for (Row row : list) {
            if (b.length() > 0) b.append(',');
            if (row.item == null) b.append(NEXT_ZONE);
            else b.append(row.shown ? "" : "-").append(row.item.key);
        }
        return b.toString();
    }

    private List<Row> parse(String text) {
        if (text.isEmpty()) return new ArrayList<>(defaults);
        final List<Row> list = new ArrayList<>();
        final Map<String, Item> left = new LinkedHashMap<>(items);
        final Set<Item> hiddenBefore = new HashSet<>();
        int separators = 0;
        for (String word : text.split(",")) {
            if (word.equals(NEXT_ZONE)) {
                if (++separators < zones.length) list.add(new Row(null, true));
                continue;
            }
            final boolean hidden = word.startsWith("-");
            final String key = hidden ? word.substring(1) : word;
            final Item item = left.remove(key);
            if (item != null) list.add(new Row(item, !hidden || item.locked));
            // the old entry may still be there for a part of what it was
            if (hidden) hiddenBefore.add(before.get(key));
        }
        for (int i = Math.min(separators, zones.length - 1); i < zones.length - 1; i++) list.add(new Row(null, true));
        // entries of a newer version go behind the one they follow by default
        for (Item item : left.values()) {
            int at = 0;
            for (int d = indexOf(defaults, item) - 1; d >= 0; d--) {
                final Row before = defaults.get(d);
                if (before.item == null) {
                    at = zoneStart(list, countZones(defaults, d + 1));
                    break;
                }
                final int found = indexOf(list, before.item);
                if (found >= 0) {
                    at = found + 1;
                    break;
                }
            }
            list.add(at, new Row(item, item.shown && !hiddenBefore.contains(item)));
        }
        return list;
    }

    private static int indexOf(List<Row> list, Item item) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).item == item) return i;
        }
        return -1;
    }

    private static int countZones(List<Row> list, int end) {
        int zone = 0;
        for (int i = 0; i < end; i++) {
            if (list.get(i).item == null) zone++;
        }
        return zone;
    }

    private static int zoneStart(List<Row> list, int zone) {
        for (int i = 0; i < list.size() && zone > 0; i++) {
            if (list.get(i).item == null && --zone == 0) return i + 1;
        }
        return 0;
    }

    static String label(Item item) {
        return getString(item.title);
    }
}
