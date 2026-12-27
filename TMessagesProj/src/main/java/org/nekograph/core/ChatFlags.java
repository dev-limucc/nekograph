package org.nekograph.core;

import android.content.ContentValues;
import android.database.Cursor;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.UserConfig;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** What the user has marked a chat with, only on this phone. Kept by user id, so a new login in the same slot starts empty. */
public final class ChatFlags {

    public static final int FAVORITE = 1, READ_ONLY = 2, DOWNLOADS_SHIFT = 8, DOWNLOADS = 127 << DOWNLOADS_SHIFT, TOPICS_SHIFT = 16, TOPICS = 3 << TOPICS_SHIFT;

    private static final UserMap<Long, Integer> flags = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT dialog_id, flags FROM chat_flags WHERE user_id=?", new String[]{"" + user})) {
            while (c.moveToNext()) into.putIfAbsent(c.getLong(0), c.getInt(1));
        }
    });

    private ChatFlags() {
    }

    public static void listen(java.util.function.IntConsumer listener) {
        flags.listen(listener);
    }

    /** While the app starts, so that the marks are known when the first message comes. */
    public static void load() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (UserConfig.getInstance(a).isClientActivated()) flags.of(a);
    }

    public static boolean has(int account, long dialogId, int flag) {
        return (get(account, dialogId) & flag) != 0;
    }

    public static int get(int account, long dialogId) {
        final Integer set = flags.of(account).get(dialogId);
        return set == null ? 0 : set;
    }

    public static Set<Long> with(int account, int flag) {
        final Set<Long> ids = new HashSet<>();
        for (Map.Entry<Long, Integer> e : flags.of(account).entrySet()) {
            if ((e.getValue() & flag) != 0) ids.add(e.getKey());
        }
        return ids;
    }

    public static void set(int account, Collection<Long> dialogs, int flag, boolean on) {
        put(account, dialogs, flag, on ? flag : 0);
    }

    /** The group became a supergroup: its marks go over to that one, so a second call finds nothing. Any thread. */
    public static void move(int account, long group, long supergroup) {
        final Map<Long, Integer> known = flags.of(account);
        if (!known.isEmpty() && !known.containsKey(group)) return;
        // behind the loading of the table
        NekoDb.queue.postRunnable(() -> AndroidUtilities.runOnUIThread(() -> {
            final int all = get(account, group), bits = has(account, supergroup, DOWNLOADS) ? all & ~DOWNLOADS : all;
            put(account, Collections.singleton(supergroup), bits, bits);
            put(account, Collections.singleton(group), all, 0);
        }));
    }

    /** Replaces the bits of mask. */
    public static void put(int account, Collection<Long> dialogs, int mask, int bits) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        final Map<Long, Integer> map = flags.of(account);
        final Map<Long, Integer> changed = new HashMap<>();
        for (long id : dialogs) {
            final Integer old = map.get(id);
            final int was = old == null ? 0 : old, now = was & ~mask | bits;
            if (was == now) continue;
            if (now == 0) map.remove(id); else map.put(id, now);
            changed.put(id, now);
        }
        if (changed.isEmpty()) return;
        NekoDb.write(db -> {
            for (Map.Entry<Long, Integer> e : changed.entrySet()) {
                if (e.getValue() == 0) {
                    db.delete("chat_flags", "user_id=? AND dialog_id=?", new String[]{"" + user, "" + e.getKey()});
                    continue;
                }
                final ContentValues row = new ContentValues();
                row.put("user_id", user);
                row.put("dialog_id", e.getKey());
                row.put("flags", e.getValue());
                db.replaceOrThrow("chat_flags", null, row);
            }
        });
        flags.tell(account);
    }
}
