package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatString;

import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.os.SystemClock;

import org.nekograph.core.NekoDb;
import org.nekograph.core.Peers;
import org.nekograph.core.Setting;
import org.nekograph.core.UserMap;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.ghost.Ghost;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.Vector;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

/** When people were online, one row for each time. The server tells only a part of it; what was missed between two news is worked out here. */
public final class OnlineTimes {

    /** Seconds. Somebody who stays online is told again before GAP; two "last seen" within SAME are one; the clocks of the server and this phone are less than CLOCK apart. */
    static final int GAP = 6 * 60, SAME = 60, CLOCK = 5;
    private static final int COLLECT = 400, MOST = 200;
    private static final int LISTED = 0, EVERYBODY = 1;

    public static final Setting whose = Setting.pick("tracker_whose", R.string.NekoTrWhose, LISTED, R.string.NekoTrListed, R.string.NekoTrEverybody).info(R.string.NekoTrWhoseInfo).when(Watch.tracker::on);

    /** start = end: only known as last seen. end 0: still online, or nobody saw the end. seen: the last moment that is known. */
    static final class Period {
        long id;
        final int start;
        int end, seen;
        /** Until when the last "online" of it was to hold; only in memory. */
        int expires;

        Period(long id, int start, int end, int seen) {
            this.id = id;
            this.start = start;
            this.end = end;
            this.seen = seen;
        }
    }

    /** What the server said about one person. seen: when that person was online last, 0 when it is not told. */
    private static final class News {
        final int account, now, seen, expires;
        final long me, person;
        final boolean online;
        final Map<Long, Period> newest;

        News(int account, long person, TLGen_UserStatus status, int now) {
            this.account = account;
            this.person = person;
            this.now = now;
            online = isOnline(status, now);
            expires = online ? status.expires : 0;
            seen = seen(status, now);
            me = UserConfig.getInstance(account).getClientUserId();
            newest = NEWEST.of(account);
        }
    }

    /** The newest time of each person; written on the database thread only. */
    private static final UserMap<Long, Period> NEWEST = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT person_id, id, start, end, seen FROM online_time WHERE id IN (SELECT MAX(id) FROM online_time WHERE user_id=? GROUP BY person_id)", new String[]{"" + user})) {
            while (c.moveToNext()) into.putIfAbsent(c.getLong(0), new Period(c.getLong(1), c.getInt(2), c.getInt(3), c.getInt(4)));
        }
    });

    private static final List<News> waiting = new ArrayList<>();

    private OnlineTimes() {
    }

    /** Called on the main thread with the account whose times have changed. */
    static void listen(IntConsumer listener) {
        NEWEST.listen(listener);
    }

    static void unlisten(IntConsumer listener) {
        NEWEST.unlisten(listener);
    }

    static boolean isOnline(TLGen_UserStatus status, int now) {
        return status instanceof TLGen_UserStatus_userStatusOnline && status.expires > now;
    }

    static int seen(TLGen_UserStatus status, int now) {
        return status instanceof TLGen_UserStatus_userStatusOnline || status instanceof TLGen_UserStatus_userStatusOffline ? Math.min(status.expires, now) : 0;
    }

    /** Whether times of this person are kept now. Main thread. */
    static boolean isWatched(int account, long person) {
        return Watch.tracker.on() && Watch.of(account, person).trackedSince != 0 || isWatchedAnyway(account, person);
    }

    /** The same for somebody who is not on the list. */
    static boolean isWatchedAnyway(int account, long person) {
        if (!Watch.tracker.on() || whose.get() != EVERYBODY) return false;
        final MessagesController mc = MessagesController.getInstance(account);
        return (ContactsController.getInstance(account).isContact(person) || mc.dialogs_dict.get(person) != null) && !PersonEvents.isIgnored(mc.getUser(person));
    }

    /** Whether times of this person are kept now or were kept before. */
    public static boolean isKnown(int account, long person) {
        return isWatched(account, person) || NEWEST.of(account).containsKey(person);
    }

    // region writing

    /** From any thread, for everything the server says about somebody. */
    static void status(int account, long person, TLGen_UserStatus status) {
        if (status == null || !Watch.tracker.on()) return;
        // an empty list is perhaps not read yet; write() looks again
        if (whose.get() == LISTED && !Watch.ALL.of(account).isEmpty() && Watch.of(account, person).trackedSince == 0) return;
        status(account, person, status, ConnectionsManager.getInstance(account).getCurrentTime());
    }

    static void status(int account, long person, TLGen_UserStatus status, int now) {
        final News news = new News(account, person, status, now);
        synchronized (waiting) {
            waiting.add(news);
            if (waiting.size() == 1) AndroidUtilities.runOnUIThread(OnlineTimes::write, COLLECT);
        }
    }

    private static void write() {
        final List<News> all;
        synchronized (waiting) {
            all = new ArrayList<>(waiting);
            waiting.clear();
        }
        final List<News> others = new ArrayList<>();
        all.removeIf(n -> !isWatched(n.account, n.person) && others.add(n));
        keep(all);
        if (!Watch.tracker.on() || whose.get() != EVERYBODY) return;
        others.stream().collect(Collectors.groupingBy(n -> n.account)).forEach(OnlineTimes::search);
    }

    /** Telegram reads the chats bit by bit, and those of an account that is not open not at all. Its database knows whether there is one. */
    private static void search(int account, List<News> others) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final Set<Long> chats = new HashSet<>();
            SQLiteCursor row = null;
            try {
                row = storage.getDatabase().queryFinalized("SELECT did FROM dialogs WHERE did IN(" + others.stream().map(n -> "" + n.person).collect(Collectors.joining(",")) + ")");
                while (row.next()) chats.add(row.longValue(0));
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (row != null) row.dispose();
            }
            if (chats.isEmpty()) return;
            Peers.load(account, chats, Collections.emptyList(), () -> {
                others.removeIf(n -> !chats.contains(n.person) || PersonEvents.isIgnored(MessagesController.getInstance(account).getUser(n.person)));
                keep(others);
            });
        });
    }

    private static void keep(List<News> all) {
        if (all.isEmpty()) return;
        final Set<Integer> changed = new HashSet<>();
        NekoDb.write(db -> {
            for (News n : all) if (take(db, n)) changed.add(n.account);
        });
        tell(changed);
    }

    /** After what was written so far. */
    private static void tell(Set<Integer> accounts) {
        NekoDb.queue.postRunnable(() -> AndroidUtilities.runOnUIThread(() -> accounts.forEach(NEWEST::tell)));
    }

    /** @return whether it was worth a row or a change of one */
    private static boolean take(SQLiteDatabase db, News n) {
        final Period last = n.newest.get(n.person);
        final int at = n.online || n.seen == 0 ? n.now : n.seen;
        if (last != null && isLate(n, last, at)) return false;
        if (last != null && last.end == 0 && Math.abs(at - last.seen) <= GAP) {
            last.seen = n.online ? Math.max(last.seen, at) : Math.max(last.start, at);
            if (n.online) last.expires = n.expires;
            else last.end = last.seen;
            db.execSQL("UPDATE online_time SET end=?, seen=? WHERE id=?", new Object[]{last.end, last.seen, last.id});
        } else if (n.online) {
            add(db, n, at, 0);
        } else if (n.seen != 0 && (last == null || at > last.seen + SAME)) {
            add(db, n, at, at);
        } else return false;
        return true;
    }

    /** An answer that was on its way already when this person went or came: the same "online" again, or a "last seen" from before. */
    private static boolean isLate(News n, Period last, int at) {
        return n.online ? last.end != 0 && n.expires <= last.expires : last.end == 0 && at < last.start - CLOCK && n.now <= last.start + SAME;
    }

    private static void add(SQLiteDatabase db, News n, int start, int end) {
        db.execSQL("INSERT INTO online_time(user_id, person_id, start, end, seen) VALUES(?,?,?,?,?)", new Object[]{n.me, n.person, start, end, start});
        final Period added = new Period(DatabaseUtils.longForQuery(db, "SELECT last_insert_rowid()", null), start, end, start);
        added.expires = n.expires;
        n.newest.put(n.person, added);
        db.execSQL("DELETE FROM online_time WHERE id IN (SELECT id FROM online_time WHERE user_id=? AND person_id=? ORDER BY start DESC LIMIT -1 OFFSET ?)", new Object[]{n.me, n.person, MOST});
    }

    /** The person came on the list or was taken off it. The times go only when no more of them come. */
    static void tracked(int account, long person, boolean on) {
        final TLGen_User user = on ? MessagesController.getInstance(account).getUser(person) : null;
        if (!on && !isWatched(account, person)) delete(account, person);
        else if (user != null) status(account, person, user.status);
    }

    static void delete(int account, long person) {
        final long me = UserConfig.getInstance(account).getClientUserId();
        final Map<Long, Period> newest = NEWEST.of(account);
        NekoDb.write(db -> {
            db.execSQL("DELETE FROM online_time WHERE user_id=? AND person_id=?", new Object[]{me, person});
            newest.remove(person);
        });
        tell(Collections.singleton(account));
    }

    // endregion
    // region reading

    /** Newest first. */
    static void load(int account, long person, Consumer<List<Period>> done) {
        final long me = UserConfig.getInstance(account).getClientUserId();
        NekoDb.queue.postRunnable(() -> {
            final List<Period> found = new ArrayList<>();
            try (Cursor c = NekoDb.db().rawQuery("SELECT id, start, end, seen FROM online_time WHERE user_id=? AND person_id=? ORDER BY start DESC, id DESC", new String[]{"" + me, "" + person})) {
                while (c.moveToNext()) found.add(new Period(c.getLong(0), c.getInt(1), c.getInt(2), c.getInt(3)));
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> done.accept(found));
        });
    }

    /** "14:05 – 14:20 (15 min)"; with a "~" when nobody saw the end. */
    static String describe(Period p, int now) {
        final String from = time(p.start);
        if (p.end == 0 && now - p.seen <= GAP) return formatString(R.string.NekoTrNow, from);
        final int until = p.end == 0 ? p.seen : p.end;
        if (until == p.start) return formatString(R.string.NekoTrSeen, from);
        return formatString(p.end == 0 ? R.string.NekoTrAbout : R.string.NekoTrTime, from, time(until), Math.max(1, (until - p.start) / 60));
    }

    private static String time(int seconds) {
        return LocaleController.getInstance().getFormatterDay().format(seconds * 1000L);
    }

    // endregion
    // region asking

    /** Seconds: in front while the own status is hidden, and in the background. */
    private static final int FRONT = 45, BACK = 15 * 60;
    private static final Runnable next = OnlineTimes::ask;
    /** By account: milliseconds since the phone started, and whether the answer is still on the way. */
    private static final long[] asked = new long[UserConfig.MAX_ACCOUNT_COUNT];
    private static final boolean[] waits = new boolean[UserConfig.MAX_ACCOUNT_COUNT];

    static {
        Watch.tracker.onChange(OnlineTimes::ask);
        Watch.special.onChange(OnlineTimes::ask);
    }

    /** A status that was asked for: it may be old. */
    private static final Set<TLGen_Update> ASKED = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private static TLGen_Update_updateUserStatus answer(TLGen_ContactStatus one) {
        final TLGen_Update_updateUserStatus a = new TLGen_Update_updateUserStatus();
        a.user_id = one.user_id;
        a.status = one.status;
        return a;
    }

    /** Once: was this status asked for? */
    static boolean wasAsked(TLGen_Update update) {
        return ASKED.remove(update);
    }

    /** The app has started. */
    public static void start() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated()) continue;
            NEWEST.of(a);
            know(a);
        }
        ask();
    }

    /** The news name people only by their numbers. Who is no contact comes into memory with the chat list, and that is read when the account is opened. */
    static void know(int account) {
        final Set<Long> watched = Watch.ALL.of(account).keySet();
        NekoDb.queue.postRunnable(() -> Peers.load(account, watched, Collections.emptyList(), () -> {
        }));
    }

    /** The server does not tell others' statuses to somebody who hides the own one, and nothing comes while the connection sleeps in the background. */
    static void ask() {
        final long now = SystemClock.elapsedRealtime();
        AndroidUtilities.cancelRunOnUIThread(next);
        if (!Watch.tracker.on() && !Watch.special.on()) return;
        AndroidUtilities.runOnUIThread(next, FRONT * 1000);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            final int every = every(!ApplicationLoader.mainInterfacePaused, Ghost.hidesOnline(), waits[a]);
            if (every == 0 || now - asked[a] < every * 1000L || !canAsk(a)) continue;
            asked[a] = now;
            waits[a] = true;
            ask(a);
        }
    }

    /** Seconds from one request to the next, 0 for none. */
    static int every(boolean front, boolean hidden, boolean waits) {
        return !front || hidden && waits ? BACK : hidden ? FRONT : 0;
    }

    private static boolean canAsk(int account) {
        final ContactsController contacts = ContactsController.getInstance(account);
        // the answer has only contacts
        if (!UserConfig.getInstance(account).isClientActivated() || Accounts.isOff(account) || contacts.contactsDict.isEmpty()) return false;
        if (Watch.tracker.on() && whose.get() == EVERYBODY) return true;
        for (Map.Entry<Long, Watch> one : Watch.ALL.of(account).entrySet()) {
            final Watch w = one.getValue();
            if ((Watch.tracker.on() && w.trackedSince != 0 || Watch.special.on() && (w.kinds & PersonEvents.PRESENCE) != 0) && contacts.isContact(one.getKey())) return true;
        }
        return false;
    }

    private static void ask(int account) {
        final ConnectionsManager server = ConnectionsManager.getInstance(account);
        server.resumeNetworkMaybe();
        server.sendRequest(new TLMethod_contacts_getStatuses(), (answer, error) -> AndroidUtilities.runOnUIThread(() -> {
            waits[account] = false;
            if (answer instanceof Vector) answered(account, (Vector<?>) answer);
        }));
    }

    /** What has changed goes the way of all updates, so Telegram shows it too. The rest may still be new here: the tracker was off when it came. */
    private static void answered(int account, Vector<?> statuses) {
        final MessagesController mc = MessagesController.getInstance(account);
        final ArrayList<TLGen_Update> changed = new ArrayList<>();
        for (Object one : statuses.objects) {
            if (!(one instanceof TLGen_ContactStatus)) continue;
            final TLGen_Update_updateUserStatus a = answer((TLGen_ContactStatus) one);
            final TLGen_User user = mc.getUser(a.user_id);
            if (user == null || !isSame(user.status, a.status)) {
                ASKED.add(a);
                changed.add(a);
            } else PersonEvents.told(account, a.user_id, user, a.status);
        }
        Utilities.stageQueue.postRunnable(() -> mc.processUpdateArray(changed, null, null, false, 0));
    }

    /** Telegram marks a status without a time with a number of its own. */
    private static boolean isSame(TLGen_UserStatus known, TLGen_UserStatus told) {
        return known != null && known.getClass() == told.getClass() && (told.expires == 0 || known.expires == told.expires);
    }

    // endregion
}
