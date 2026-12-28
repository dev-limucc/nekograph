package org.nekograph.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;

import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.function.LongPredicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * One option of the app: its stored value and everything the settings screen, the search, the backup and the reset need to know.
 * Values are kept in memory after the first read, so {@link #on()} and {@link #get()} are cheap enough for drawing code.
 */
public final class Setting {

    public enum Control { SWITCH, PICK, FLAGS, SLIDER, COLOR, TEXT, OPEN, ACTION }

    public final String key;
    public final Control control;
    public final int title;
    public int info, icon;
    /** PICK: names of the options in stored order. FLAGS: names of the bits. */
    public int[] options, pictures;
    /** FLAGS: what the row says while nothing is chosen. */
    public int none = R.string.NekoFlagsNone;
    public int min, max;
    public boolean perAccount, needsRestart;
    private boolean kept, chats;
    private BooleanSupplier guard;
    private int strict;
    private BooleanSupplier now;
    private Runnable flip;
    public BooleanSupplier visible;
    public Runnable onChange;
    public Utilities.Callback<BaseFragment> open;
    private UnaryOperator<String> naming, toFile, fromFile;
    private Setting holder;
    private String former;
    private Integer before;
    private IntUnaryOperator number;
    /** Stands in the page instead of a row. */
    public Function<BaseFragment, View> view;
    public boolean slide, aside;
    /** COLOR: may be half transparent. */
    public boolean alpha;
    private boolean secret;
    /** search words that are not in the title */
    public String keywords = "";
    /** the names of what is inside, for an editor */
    public Supplier<String> inside;

    /** All that have a value for each account. */
    private static final List<Setting> OWN = new CopyOnWriteArrayList<>();

    private final int defInt;
    private final String defString;
    private final int[] ints;
    private final String[] strings;
    private final boolean[] loaded;

    private Setting(String key, Control control, int title, int defInt, String defString) {
        this.key = key;
        this.control = control;
        this.title = title;
        this.defInt = defInt;
        this.defString = defString;
        ints = new int[UserConfig.MAX_ACCOUNT_COUNT];
        strings = defString != null ? new String[UserConfig.MAX_ACCOUNT_COUNT] : null;
        loaded = new boolean[UserConfig.MAX_ACCOUNT_COUNT];
    }

    public static Setting toggle(String key, int title, boolean def) {
        return new Setting(key, Control.SWITCH, title, def ? 1 : 0, null);
    }

    /** One of Telegram's own switches; Telegram keeps the value. */
    public static Setting official(String key, int title, BooleanSupplier now, Runnable flip) {
        final Setting s = toggle(key, title, false);
        s.now = now;
        s.flip = flip;
        return s;
    }

    public static Setting pick(String key, int title, int def, int... options) {
        final Setting s = new Setting(key, Control.PICK, title, def, null);
        s.options = options;
        s.max = options.length - 1;
        return s;
    }

    /** Any number of the options; the value has one bit for each. */
    public static Setting flags(String key, int title, int def, int... options) {
        final Setting s = new Setting(key, Control.FLAGS, title, def, null);
        s.options = options;
        return s;
    }

    public static Setting slider(String key, int title, int def, int min, int max) {
        final Setting s = new Setting(key, Control.SLIDER, title, def, null);
        s.min = min;
        s.max = max;
        return s;
    }

    public static Setting color(String key, int title, int def) {
        return new Setting(key, Control.COLOR, title, def, null);
    }

    public static Setting text(String key, int title, String def) {
        return new Setting(key, Control.TEXT, title, 0, def);
    }

    public static Setting open(String key, int title, Utilities.Callback<BaseFragment> open) {
        final Setting s = new Setting(key, Control.OPEN, title, 0, null);
        s.open = open;
        return s;
    }

    /** A page of its own that keeps its state in one line of text. */
    public static Setting custom(String key, int title, Utilities.Callback<BaseFragment> open) {
        final Setting s = new Setting(key, Control.OPEN, title, 0, "");
        s.open = open;
        return s;
    }

    public static Setting action(String key, int title, Utilities.Callback<BaseFragment> action) {
        final Setting s = new Setting(key, Control.ACTION, title, 0, null);
        s.open = action;
        return s;
    }

    public Setting info(int res) { info = res; return this; }
    /** PICK: a page of its own instead of the popup. */
    public Setting page(Utilities.Callback<BaseFragment> page) { open = page; return this; }
    /** How the text is shown in its row. */
    public Setting named(UnaryOperator<String> name) { naming = name; return this; }
    public Setting view(Function<BaseFragment, View> view) { this.view = view; return this; }
    /** A slider with the names of the options. */
    public Setting slide() { slide = true; return this; }
    /** The value stands beside the name, not under it. */
    public Setting aside() { aside = true; return this; }
    public Setting alpha() { alpha = true; return this; }
    public Setting none(int res) { none = res; return this; }
    /** {@link #official}: a switch of ours that weakens a lock. No backup has it, and a reset turns it off. */
    public Setting secret() { secret = true; return this; }
    /** One for each option. */
    public Setting pictures(int... icons) { pictures = icons; return this; }
    public Setting icon(int res) { icon = res; return this; }
    public Setting perAccount() { perAccount = true; OWN.add(this); return this; }
    public Setting restart() { needsRestart = true; return this; }
    /** Something the user made: a reset leaves it alone. */
    public Setting keep() { kept = true; return this; }
    /** Its text is a list with commas; each entry is the number of a chat, or has it after the first ":". */
    public Setting chats() { chats = true; return this; }
    /** Could weaken what a code protects: while that is so, only its own page changes it, which asks for the code. Everything else may give it just the strict value, -1 = none. */
    public Setting guard(BooleanSupplier condition, int strict) {
        guard = condition;
        this.strict = strict;
        return this;
    }
    /** What a backup file gets of a text, and what is set when a file with that is used. */
    public Setting file(UnaryOperator<String> to, UnaryOperator<String> from) { toFile = to; fromFile = from; return this; }
    public Setting when(BooleanSupplier condition) { visible = condition; return this; }
    /** Its name when its numbers meant something else: a value from then is still understood. */
    public Setting was(String former, IntUnaryOperator number) { this.former = former; this.number = number; return this; }
    /** A switch that was off by default in the apps before version 15. A backup without a word about it is from one of those: ours always say it. */
    public Setting wasOff() { before = 0; return this; }
    /** One more to be told; whoever was told before still is. */
    public Setting onChange(Runnable r) {
        final Runnable before = onChange;
        onChange = before == null ? r : () -> {
            before.run();
            r.run();
        };
        return this;
    }
    public Setting keywords(String words) { keywords = words; return this; }
    public Setting inside(Supplier<String> names) { inside = names; return this; }

    public boolean hasValue() {
        return now == null && (strings != null || control != Control.OPEN && control != Control.ACTION);
    }

    public boolean isVisible() {
        return visible == null || visible.getAsBoolean();
    }

    /** These have a row only while this one allows it. */
    public void holds(Setting... rows) {
        for (Setting row : rows) row.holder = this;
    }

    /** The row to go to for this one: its own, or the one that has to be changed before it gets one. null when it never has one. */
    public Setting row() {
        return isVisible() ? this : holder == null ? null : holder.row();
    }

    public boolean on() { return get() != 0; }
    public boolean on(int account) { return get(account) != 0; }
    public int get() { return get(UserConfig.selectedAccount); }

    public int get(int account) {
        if (now != null) return now.getAsBoolean() ? 1 : 0;
        final int slot = perAccount ? account : 0;
        if (!loaded[slot]) load(slot);
        return ints[slot];
    }

    public String getText(int account) {
        final int slot = perAccount ? account : 0;
        if (!loaded[slot]) load(slot);
        return strings[slot];
    }

    public String shownText(int account) {
        return naming == null ? getText(account) : naming.apply(getText(account));
    }

    public void set(boolean value) { set(value ? 1 : 0); }
    public void set(int value) { set(UserConfig.selectedAccount, value); }

    public void set(int account, int value) {
        if (now != null) {
            if (value != get(account)) flip.run();
            return;
        }
        final int slot = perAccount ? account : 0;
        if (control == Control.PICK || control == Control.SLIDER) {
            value = Math.max(min, Math.min(max, value));
        }
        ints[slot] = value;
        loaded[slot] = true;
        prefs(slot).edit().putInt(key, value).apply();
        changed();
    }

    public void setText(int account, String value) {
        final int slot = perAccount ? account : 0;
        strings[slot] = value;
        loaded[slot] = true;
        prefs(slot).edit().putString(key, value).apply();
        changed();
    }

    /** The default of a number. */
    public int usual() {
        return defInt;
    }

    public boolean isDefault(int account) {
        return secret ? !on() : !hasValue() || (strings != null ? defString.equals(getText(account)) : get(account) == defInt);
    }

    /** Whether a place that asks for no code may give it this value; null = the default one. */
    public boolean takes(Object value) {
        if (guard == null || !guard.getAsBoolean()) return true;
        if (value == null && strings == null) return defInt == strict;
        return value instanceof Number && ((Number) value).intValue() == strict;
    }

    /** {@link #wasOff}: an app from then goes on with it, unless the user has chosen. */
    public void stayOff() {
        if (!prefs().contains(key)) set(before);
    }

    /** Back to the default. Returns whether that changed anything. */
    public boolean reset(int account) {
        return !kept && clear(account);
    }

    /** Also what the user made. */
    boolean clear(int account) {
        if (isDefault(account)) return false;
        if (secret) flip.run();
        final int slot = perAccount ? account : 0;
        final SharedPreferences.Editor edit = prefs(slot).edit().remove(key);
        if (former != null) edit.remove(former);
        edit.apply();
        loaded[slot] = false;
        changed();
        return true;
    }

    /** For the backup file, null for the default. The chats that skip names are left out. */
    Object export(int account, LongPredicate skip) {
        if (secret) return null;
        if (isDefault(account) && before == null) return null;
        if (strings == null) return get(account);
        final String all = getText(account), text = chats ? String.join(",", entries(all, skip.negate())) : toFile == null ? all : toFile.apply(all);
        return text.equals(defString) ? null : text;
    }

    /** Takes its value from a backup file; wrong types are ignored. In a list of chats those that keep names stay, and those that skip names are not taken. */
    boolean restore(int account, JSONObject saved, LongPredicate keep, LongPredicate skip) {
        final boolean old = former != null && !saved.has(key);
        final Object value = before != null && !saved.has(key) ? before : saved.opt(old ? former : key);
        if (chats) {
            final Set<String> all = new LinkedHashSet<>(entries(value instanceof String ? (String) value : defString, skip.negate()));
            all.addAll(entries(getText(account), keep));
            setText(account, String.join(",", all));
        } else if (strings != null && value instanceof String) {
            setText(account, fromFile == null ? (String) value : fromFile.apply((String) value));
        } else if (strings == null && hasValue() && value instanceof Number) {
            final int n = ((Number) value).intValue();
            set(account, old ? number.applyAsInt(n) : n);
        } else {
            return false;
        }
        return true;
    }

    private static List<String> entries(String list, LongPredicate wanted) {
        final List<String> some = new ArrayList<>();
        for (String entry : list.split(",")) {
            final String[] parts = entry.split(":", 3);
            if (!entry.isEmpty() && wanted.test(Utilities.parseLong(parts[Math.min(1, parts.length - 1)]))) some.add(entry);
        }
        return some;
    }

    private void changed() {
        if (onChange != null) onChange.run();
    }

    private void load(int slot) {
        final SharedPreferences prefs = prefs(slot);
        try {
            if (strings != null) {
                strings[slot] = prefs.getString(key, defString);
            } else {
                final boolean old = former != null && !prefs.contains(key) && prefs.contains(former);
                ints[slot] = old ? number.applyAsInt(prefs.getInt(former, 0)) : prefs.getInt(key, defInt);
            }
        } catch (ClassCastException e) {
            if (strings != null) strings[slot] = defString; else ints[slot] = defInt;
        }
        loaded[slot] = true;
    }

    private SharedPreferences prefs(int slot) {
        return perAccount ? file("nekograph_" + slot) : prefs();
    }

    /** The file with the settings of the app, for small things that are no setting. */
    public static SharedPreferences prefs() {
        return file("nekograph");
    }

    /** Waits until everything is written; not on the main thread. */
    static void flush(int account) {
        file("nekograph").edit().commit();
        file("nekograph_" + account).edit().commit();
    }

    /** Every value of this account goes back to its default. */
    public static void forget(int account) {
        file("nekograph_" + account).edit().clear().apply();
        for (Setting s : OWN) s.loaded[account] = false;
    }

    private static SharedPreferences file(String name) {
        return ApplicationLoader.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE);
    }
}
