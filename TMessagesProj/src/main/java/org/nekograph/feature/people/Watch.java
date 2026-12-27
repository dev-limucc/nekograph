package org.nekograph.feature.people;

import android.database.Cursor;

import org.nekograph.core.NekoDb;
import org.nekograph.core.Setting;
import org.nekograph.core.UserMap;
import org.nekograph.feature.notify.KeepAlive;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Whom special contacts and the tracker look after. */
public final class Watch {

    public static final int MOST = 500;
    private static final Watch NONE = new Watch(0, 0, 0);

    public static final Setting special = Setting.toggle("special_contacts", R.string.NekoSpOn, false).info(R.string.NekoSpOnInfo).onChange(KeepAlive::changed);
    public static final Setting tracker = Setting.toggle("contact_tracker", R.string.NekoTrOn, false).info(R.string.NekoTrOnInfo).onChange(KeepAlive::changed);

    public static final UserMap<Long, Watch> ALL = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT person_id, special, special_since, tracked_since FROM person_watch WHERE user_id=?", new String[]{"" + user})) {
            while (c.moveToNext()) into.putIfAbsent(c.getLong(0), new Watch(c.getInt(1), c.getLong(2), c.getLong(3)));
        }
    });

    /** Bits of PersonEvents that are told. */
    public final int kinds;
    public final long specialSince, trackedSince;

    private Watch(int special, long specialSince, long trackedSince) {
        this.kinds = special;
        this.specialSince = specialSince;
        this.trackedSince = trackedSince;
    }

    public static Watch of(int account, long person) {
        final Watch w = ALL.of(account).get(person);
        return w == null ? NONE : w;
    }

    static List<Long> people(int account, boolean tracked) {
        return ALL.of(account).entrySet().stream().filter(e -> since(e.getValue(), tracked) != 0)
                .sorted((a, b) -> Long.compare(since(a.getValue(), tracked), since(b.getValue(), tracked))).map(Map.Entry::getKey).collect(Collectors.toList());
    }

    private static long since(Watch w, boolean tracked) {
        return tracked ? w.trackedSince : w.specialSince;
    }

    /** kinds 0 takes the person off the list. */
    public static void setSpecial(int account, long person, int kinds) {
        final Watch old = of(account, person);
        put(account, person, new Watch(kinds, kinds == 0 ? 0 : old.specialSince == 0 ? System.currentTimeMillis() : old.specialSince, old.trackedSince));
        if (kinds != 0 && !special.on()) special.set(true);
    }

    public static void setTracked(int account, long person, boolean on) {
        final Watch old = of(account, person);
        put(account, person, new Watch(old.kinds, old.specialSince, !on ? 0 : old.trackedSince == 0 ? System.currentTimeMillis() : old.trackedSince));
        if (on && !tracker.on()) tracker.set(true);
        OnlineTimes.tracked(account, person, on);
    }

    private static void put(int account, long person, Watch w) {
        final long me = UserConfig.getInstance(account).getClientUserId();
        ALL.of(account).put(person, w);
        NekoDb.write(db -> {
            if (w.specialSince == 0 && w.trackedSince == 0) db.execSQL("DELETE FROM person_watch WHERE user_id=? AND person_id=?", new Object[]{me, person});
            else db.execSQL("INSERT OR REPLACE INTO person_watch(user_id, person_id, special, special_since, tracked_since) VALUES(?,?,?,?,?)", new Object[]{me, person, w.kinds, w.specialSince, w.trackedSince});
        });
        ALL.tell(account);
    }
}
