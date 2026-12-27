package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import org.nekograph.core.NekoDb;
import org.nekograph.core.Setting;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_update;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** What other people change or do, as Telegram tells it. Contact changes, the tracker and special contacts all live from this; everything stays on the phone. */
public final class PersonEvents {

    public static final int PHOTO = 1, PHOTO_GONE = 2, PHONE = 4, NAME = 8, USERNAME = 16, BLOCKED = 32, UNBLOCKED = 64, ADDED = 128, REMOVED = 256, ONLINE = 512, OFFLINE = 1024, READ = 2048;
    public static final int CHANGES = 511, PRESENCE = ONLINE | OFFLINE;
    static final int[] CHANGE_NAMES = {R.string.NekoPePhoto, R.string.NekoPePhotoGone, R.string.NekoPePhone, R.string.NekoPeName, R.string.NekoPeUsername, R.string.NekoPeBlocked, R.string.NekoPeUnblocked, R.string.NekoPeAdded, R.string.NekoPeRemoved};

    private static final int ALL = 0, CONTACTS = 1, MUTUAL = 2, SPECIAL = 3, NOBODY = 4;
    /** Rows of an account; older ones go. */
    static final int MOST = 5000;

    public static final Setting unseenFirst = Setting.toggle("changes_unseen_first", R.string.NekoPeUnseenFirst, true).info(R.string.NekoPeUnseenFirstInfo);
    public static final Setting view = Setting.pick("changes_view", R.string.NekoPeView, 0, R.string.NekoPeViewPeople, R.string.NekoPeViewAll).info(R.string.NekoPeViewInfo);
    public static final Setting kinds = Setting.flags("changes_kinds", R.string.NekoPeKinds, CHANGES, CHANGE_NAMES);
    public static final Setting whose = Setting.pick("changes_whose", R.string.NekoPeWhose, ALL, R.string.NekoPeAllUsers, R.string.NekoPeContacts, R.string.NekoPeMutual, R.string.NekoPeSpecial, R.string.NekoPeNobody).info(R.string.NekoPeWhoseInfo);

    /** The newest value of each kind for each person: the same news often comes twice. */
    private static final Map<String, String> last = new ConcurrentHashMap<>();
    /** For special contacts: until when the last "online" holds, 0 after an "offline". */
    private static final Map<String, Integer> online = new ConcurrentHashMap<>();
    /** People who were not in memory when they came. What they were before stands only in Telegram's database. */
    private static final Set<String> unknown = ConcurrentHashMap.newKeySet();
    private static final Set<Runnable> listeners = new HashSet<>();

    private PersonEvents() {
    }

    public static void listen(Runnable listener) {
        listeners.add(listener);
    }

    public static void unlisten(Runnable listener) {
        listeners.remove(listener);
    }

    static void tell() {
        AndroidUtilities.runOnUIThread(() -> {
            for (Runnable r : new HashSet<>(listeners)) r.run();
        });
    }

    /** Every update of the server, before Telegram applies it. */
    public static void update(int account, TLRPC.Update update) {
        org.nekograph.feature.notify.ToastNotice.update(account, update);
        final MessagesController mc = MessagesController.getInstance(account);
        final int now = ConnectionsManager.getInstance(account).getCurrentTime();
        if (update instanceof TL_update.TL_updateUserStatus) {
            final TL_update.TL_updateUserStatus u = (TL_update.TL_updateUserStatus) update;
            OnlineTimes.status(account, u.user_id, u.status);
            presence(account, mc.getUser(u.user_id), u.status, !(u instanceof OnlineTimes.Answer), now);
        } else if (update instanceof TL_update.TL_updateUserName) {
            final TL_update.TL_updateUserName u = (TL_update.TL_updateUserName) update;
            final TLRPC.User user = mc.getUser(u.user_id);
            if (user == null) return;
            final String name = UserObject.getUserName(user), other = org.telegram.messenger.ContactsController.formatName(u.first_name, u.last_name);
            final String login = text(UserObject.getPublicUsername(user)), otherLogin = u.usernames.stream().filter(n -> n.active).map(n -> n.username).findFirst().orElse("");
            if (!name.equals(other) && !other.isEmpty() && !UserObject.isContact(user)) add(account, user, NAME, name, other, now, null);
            if (!login.equals(otherLogin)) add(account, user, USERNAME, login, otherLogin, now, null);
        } else if (update instanceof TL_update.TL_updateUserPhoto) {
            final TLRPC.User user = mc.getUser(((TL_update.TL_updateUserPhoto) update).user_id);
            if (user != null) photo(account, user, user.photo, ((TL_update.TL_updateUserPhoto) update).photo, ((TL_update.TL_updateUserPhoto) update).previous, now);
        } else if (update instanceof TL_update.TL_updateUserPhone) {
            final TLRPC.User user = mc.getUser(((TL_update.TL_updateUserPhone) update).user_id);
            final String phone = text(((TL_update.TL_updateUserPhone) update).phone);
            if (user != null && !text(user.phone).equals(phone)) add(account, user, PHONE, text(user.phone), phone, now, null);
        } else if (update instanceof TL_update.TL_updatePeerBlocked) {
            final TL_update.TL_updatePeerBlocked u = (TL_update.TL_updatePeerBlocked) update;
            final TLRPC.User user = mc.getUser(MessageObject.getPeerId(u.peer_id));
            if (user != null && u.blocked != mc.blockePeers.indexOfKey(user.id) >= 0) add(account, user, u.blocked ? BLOCKED : UNBLOCKED, "", "", now, null);
        } else if (update instanceof TL_update.TL_updateReadHistoryOutbox) {
            final TL_update.TL_updateReadHistoryOutbox u = (TL_update.TL_updateReadHistoryOutbox) update;
            if (u.peer instanceof TLRPC.TL_peerUser) add(account, mc.getUser(u.peer.user_id), READ, "", "" + u.max_id, now, null);
        }
    }

    /** A user that came along with an answer of the server. */
    public static void changed(int account, TLRPC.User old, TLRPC.User user) {
        // Telegram's own two come while the controllers are still being made: nothing may be asked then
        if (old == user || user.min || isIgnored(user)) return;
        told(account, user.id, user, user.status);
        if (old != null && !old.min) compare(account, old, user, ConnectionsManager.getInstance(account).getCurrentTime());
        else if (isOn()) unknown.add(key(account, user.id));
    }

    /** A status in an answer of the server: it may be old. user can be null. */
    public static void told(int account, long person, TLRPC.User user, TLRPC.UserStatus status) {
        OnlineTimes.status(account, person, status);
        presence(account, user, status, false, ConnectionsManager.getInstance(account).getCurrentTime());
    }

    /** Telegram's database is about to forget how this person was before. On its own thread; memory may have the new state already, or none. */
    public static void saved(int account, TLRPC.User user) {
        if (user.min || !isOn()) return;
        final TLRPC.User here = MessagesController.getInstance(account).getUser(user.id);
        if (!unknown.remove(key(account, user.id)) && here != null && !here.min) return;
        final TLRPC.User old = MessagesStorage.getInstance(account).getUser(user.id);
        if (old != null && !old.min) compare(account, old, user, ConnectionsManager.getInstance(account).getCurrentTime());
    }

    private static boolean isOn() {
        return Watch.special.on() || kinds.get() != 0 && whose.get() != NOBODY;
    }

    private static String key(int account, long person) {
        return UserConfig.getInstance(account).getClientUserId() + "_" + person;
    }

    private static void compare(int account, TLRPC.User old, TLRPC.User user, int now) {
        final String name = UserObject.getUserName(old), other = UserObject.getUserName(user), login = text(UserObject.getPublicUsername(old)), otherLogin = text(UserObject.getPublicUsername(user));
        // the name of a contact is the one I gave
        if (!name.equals(other) && !other.isEmpty() && !UserObject.isContact(old) && !UserObject.isContact(user)) add(account, user, NAME, name, other, now, null);
        if (!login.equals(otherLogin)) add(account, user, USERNAME, login, otherLogin, now, null);
        if (old.contact == user.contact && !text(old.phone).equals(text(user.phone))) add(account, user, PHONE, text(old.phone), text(user.phone), now, null);
        if (old.contact && user.contact && old.mutual_contact != user.mutual_contact) add(account, user, user.mutual_contact ? ADDED : REMOVED, "", "", now, null);
        photo(account, user, old.photo, user.photo, false, now);
    }

    /** older: the newest was removed and one from before shows again. */
    private static void photo(int account, TLRPC.User user, TLRPC.UserProfilePhoto old, TLRPC.UserProfilePhoto now, boolean older, int date) {
        // I chose that photo myself
        if (old != null && old.personal || now != null && now.personal) return;
        final long before = old == null ? 0 : old.photo_id, after = now == null ? 0 : now.photo_id;
        final boolean gone = older || after == 0;
        if (before != after) add(account, user, gone ? PHOTO_GONE : PHOTO, "", "" + after, date, gone ? old : now);
    }

    private static String text(String s) {
        return s == null ? "" : s;
    }

    /** Nobody whose changes or times say anything. */
    public static boolean isIgnored(TLRPC.User user) {
        return user == null || user.self || user.bot || UserObject.isDeleted(user) || MessagesController.isSupportUser(user);
    }

    /** news: it happens now, so an "online" after one that has run out counts again. Everything else may be old and only counts when it was different before. */
    private static void presence(int account, TLRPC.User user, TLRPC.UserStatus status, boolean news, int now) {
        final int told = user == null || !Watch.special.on() ? 0 : Watch.of(account, user.id).kinds & PRESENCE;
        if (told == 0 || isIgnored(user)) return;
        final int type = OnlineTimes.isOnline(status, now) ? ONLINE : OnlineTimes.seen(status, now) != 0 ? OFFLINE : 0;
        if (type == 0) return;
        final Integer before = online.put(key(account, user.id), type == ONLINE ? status.expires : 0);
        final boolean same = before != null && (type == OFFLINE ? before == 0 : before > (news ? now - OnlineTimes.SAME : 0));
        if ((told & type) != 0 && !same && (news || before != null)) SpecialNotice.show(account, user, type, "");
    }

    private static void add(int account, TLRPC.User user, int type, String old, String now, int date, TLRPC.UserProfilePhoto photo) {
        if (isIgnored(user)) return;
        final Watch watch = Watch.of(account, user.id);
        final boolean tell = Watch.special.on() && (watch.kinds & type) != 0;
        final boolean keep = (type & CHANGES & kinds.get()) != 0 && (wanted(user, watch) || type == REMOVED && whose.get() == MUTUAL);
        if (!tell && !keep) return;
        final int kind = (type & (PHOTO | PHOTO_GONE)) != 0 ? PHOTO : (type & (BLOCKED | UNBLOCKED)) != 0 ? BLOCKED : (type & (ADDED | REMOVED)) != 0 ? ADDED : type;
        final String value = type + now;
        if (value.equals(last.put(key(account, user.id) + "_" + kind, value))) return;
        if (tell) SpecialNotice.show(account, user, type, now);
        if (!keep) return;
        final long me = UserConfig.getInstance(account).getClientUserId();
        final byte[] picture = photo == null ? null : pack(photo);
        NekoDb.write(db -> {
            db.execSQL("INSERT INTO person_event(user_id, person_id, type, date, old, now, photo, seen) VALUES(?,?,?,?,?,?,?,0)", new Object[]{me, user.id, type, date, old, now, picture});
            trim(db, me);
        });
        NekoDb.queue.postRunnable(PersonEvents::tell);
    }

    static void trim(SQLiteDatabase db, long me) {
        final long over = DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM person_event WHERE user_id=?", new String[]{"" + me}) - MOST;
        if (over > 0) db.execSQL("DELETE FROM person_event WHERE id IN (SELECT id FROM person_event WHERE user_id=? ORDER BY id LIMIT ?)", new Object[]{me, over});
    }

    private static boolean wanted(TLRPC.User user, Watch watch) {
        switch (whose.get()) {
            case ALL: return true;
            case CONTACTS: return user.contact || user.mutual_contact;
            case MUTUAL: return user.mutual_contact;
            case SPECIAL: return watch.kinds != 0;
            default: return false;
        }
    }

    private static byte[] pack(TLRPC.UserProfilePhoto photo) {
        final SerializedData data = new SerializedData();
        photo.serializeToStream(data);
        final byte[] bytes = data.toByteArray();
        data.cleanup();
        return bytes;
    }

    static TLRPC.UserProfilePhoto unpack(byte[] bytes) {
        if (bytes == null) return null;
        final SerializedData data = new SerializedData(bytes);
        final TLRPC.UserProfilePhoto photo = TLRPC.UserProfilePhoto.TLdeserialize(data, data.readInt32(false), false);
        data.cleanup();
        return photo;
    }

    /** "Name change: Ann to Anna". */
    static String describe(int type, String old, String now) {
        switch (type) {
            case NAME: return formatString(R.string.NekoPeNameTo, old, now);
            case USERNAME: return formatString(R.string.NekoPeUsernameTo, login(old), login(now));
            case PHONE: return now.isEmpty() ? formatString(R.string.NekoPePhoneHid, phone(old)) : old.isEmpty() ? formatString(R.string.NekoPePhoneShows, phone(now)) : formatString(R.string.NekoPePhoneTo, phone(old), phone(now));
            case PHOTO: return getString(R.string.NekoPePhoto);
            case PHOTO_GONE: return getString(isCleared(now) ? R.string.NekoPePhotoCleared : R.string.NekoPePhotoGone);
            case BLOCKED: return getString(R.string.NekoPeBlocked);
            case UNBLOCKED: return getString(R.string.NekoPeUnblocked);
            case ADDED: return getString(R.string.NekoPeAdded);
            case REMOVED: return getString(R.string.NekoPeRemoved);
            default: return getString(R.string.NekoPeRead);
        }
    }

    /** No photo is left; otherwise one from before shows again. */
    static boolean isCleared(String now) {
        return now.equals("0");
    }

    private static String login(String s) {
        return s.isEmpty() ? "-" : "@" + s;
    }

    private static String phone(String s) {
        return org.telegram.PhoneFormat.PhoneFormat.getInstance().format("+" + s);
    }
}
