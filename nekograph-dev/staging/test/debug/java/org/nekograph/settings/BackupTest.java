package org.nekograph.settings;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import org.nekograph.Check;
import org.nekograph.core.BackupPart;
import org.nekograph.core.NekoBackup;
import org.nekograph.core.NekoDb;
import org.nekograph.design.Holiday;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.drafts.DraftTexts;
import org.nekograph.feature.general.General;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.links.QuickLinks;
import org.nekograph.feature.lock.Guard;
import org.nekograph.feature.lock.HiddenAccounts;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.tabs.Tabs;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** The backup in parts: what goes into the file, what comes back, what stays as it is. Nobody is logged in, so the account has the user id 0. */
public final class BackupTest {

    private static final long OTHER = 880_000_500L, SECRET = -990_003L, CHAT = -990_005L;
    private static final String LINKS = "[{\"id\":1,\"type\":2,\"name\":\"Mine\",\"data\":\"general\",\"parent\":0,\"show\":true}]";
    private static final String[] TABLES = {"download_queue", "download_item", "category", "category_chat", "chat_flags", "bookmark", "favorite_message", "person_watch", "person_event", "online_time"};

    private BackupTest() {
    }

    public static String run(int account) {
        new Thread(() -> {
            try {
                parts(account);
                secrets(account);
                files(account);
            } catch (Throwable e) {
                Check.say("FAIL backup: " + Log.getStackTraceString(e));
            }
            Check.say("backup finished");
        }).start();
        return "backup";
    }

    private static void parts(int account) throws Exception {
        final long me = UserConfig.getInstance(account).getClientUserId();
        inDb(db -> {
            for (String table : TABLES) db.execSQL("DELETE FROM " + table);
            db.execSQL("INSERT INTO download_queue VALUES(1, 'Main', 0, 0, 0, 0, 0, 2, 0, 0)");
            db.execSQL("INSERT INTO download_queue VALUES(4, 'Night', 1, 1, 60, 300, 127, 3, 1, 1)");
            db.execSQL("INSERT INTO category VALUES(2, 'Work', 3, 0)");
            db.execSQL("INSERT INTO category VALUES(5, 'Home', 1, 1)");
            for (long user : new long[]{me, OTHER}) {
                db.execSQL("INSERT INTO download_item VALUES(?, ?, 7, 4, 0, 99, x'0102ff')", new Object[]{user, CHAT});
                db.execSQL("INSERT INTO category_chat VALUES(?, 5, ?)", new Object[]{user, CHAT});
                db.execSQL("INSERT INTO chat_flags VALUES(?, ?, 5)", new Object[]{user, CHAT});
                db.execSQL("INSERT INTO chat_flags VALUES(?, ?, 9)", new Object[]{user, SECRET});
                db.execSQL("INSERT INTO bookmark VALUES(?, ?, 12)", new Object[]{user, CHAT});
                db.execSQL("INSERT INTO favorite_message VALUES(?, ?, 8, 1700000000, 1700000001, x'00ff10', 1)", new Object[]{user, CHAT});
                db.execSQL("INSERT INTO favorite_message VALUES(?, ?, 9, 1700000000, 1700000001, x'aa', 0)", new Object[]{user, SECRET});
                db.execSQL("INSERT INTO person_watch VALUES(?, 880000001, 3, 1700000000, NULL)", new Object[]{user});
                db.execSQL("INSERT INTO person_watch VALUES(?, 880000002, 0, 0, 1700000002)", new Object[]{user});
                db.execSQL("INSERT INTO person_watch VALUES(?, 880000003, 5, 1700000000, 1700000003)", new Object[]{user});
                db.execSQL("INSERT INTO person_event(user_id, person_id, type, date, old, now, photo, seen) VALUES(?, 880000001, 1, 1700000005, 'O''Ann', 'Ё', NULL, 0)", new Object[]{user});
                db.execSQL("INSERT INTO online_time(user_id, person_id, start, end, seen) VALUES(?, 880000002, 1700000000, 1700000060, 1700000060)", new Object[]{user});
            }
        });
        final SharedPreferences main = MessagesController.getGlobalMainSettings();
        onScreen(() -> {
            Guard.hide(account, SECRET);
            QuickLinks.store.setText(account, LINKS);
            DraftTexts.store.setText(account, "the drafts");
            Tabs.order.setText(account, "user,group");
            Tabs.pins.setText(account, "user:" + CHAT + ":0,group:" + SECRET + ":1");
            ChatBars.pinned.setText(account, CHAT + "," + SECRET);
            General.seconds.set(true);
            LockSettings.fakeName.setText(account, "Somebody");
            HiddenAccounts.onLeave.set(true);
        });
        main.edit().putBoolean("send_by_enter", true).putInt("fons_size", 21).commit();
        final String before = dump(me), others = dump(OTHER);
        final String app = write(account, false), ofAccount = write(account, true);
        Check.same("a hidden chat is in no part", false, (app + ofAccount).contains("990003"));
        Check.same("the file of the app says nothing of the account", false, app.contains("user,group") || app.contains(String.valueOf(CHAT)));
        Check.same("nor that there is something hidden", false, app.contains(LockSettings.fakeName.key) || app.contains(HiddenAccounts.onLeave.key));
        inDb(db -> {
            for (String table : TABLES) {
                if (table.equals("category") || table.equals("download_queue")) db.execSQL("DELETE FROM " + table);
                else if (table.startsWith("person") || table.startsWith("online")) db.execSQL("DELETE FROM " + table + " WHERE user_id=" + me);
                else db.execSQL("DELETE FROM " + table + " WHERE user_id=" + me + " AND dialog_id!=" + SECRET);
            }
            db.execSQL("INSERT INTO category VALUES(9, 'New', 0, 0)");
            db.execSQL("INSERT INTO chat_flags VALUES(?, 77, 1)", new Object[]{me});
            db.execSQL("INSERT INTO person_watch VALUES(?, 880000009, 1, 1700000000, 1700000000)", new Object[]{me});
        });
        onScreen(() -> {
            QuickLinks.store.setText(account, "");
            DraftTexts.store.setText(account, "newer drafts");
            Tabs.order.setText(account, "");
            Tabs.pins.setText(account, "user:77:0,group:" + SECRET + ":1");
            ChatBars.pinned.setText(account, SECRET + ",77");
            General.seconds.set(false);
        });
        main.edit().remove("send_by_enter").putInt("fons_size", 14).putBoolean("raise_to_speak", false).commit();

        Check.same("the file of the app is restored", true, load(account, app, false, "drafts"));
        Check.same("the file of the account is restored", true, load(account, ofAccount, true, ""));
        Check.same("all rows are back as they were, with those of the hidden chat", before, dump(me));
        Check.same("the rows of another user stay", others, dump(OTHER));
        Check.same("settings of the app", LINKS + " true", QuickLinks.store.getText(account) + " " + General.seconds.on());
        Check.same("what it does not say of the hidden section stays", "Somebody true", LockSettings.fakeName.getText(account) + " " + HiddenAccounts.onLeave.on());
        Check.same("a part without a tick stays", "newer drafts", DraftTexts.store.getText(account));
        Check.same("settings of the account", "user,group", Tabs.order.getText(account));
        Check.same("pinned chats too, and the hidden one keeps its pins", "user:" + CHAT + ":0,group:" + SECRET + ":1 " + CHAT + "," + SECRET, Tabs.pins.getText(account) + " " + ChatBars.pinned.getText(account));
        Check.same("Telegram's settings; what the file has not is the default again", "true 21 false", main.getBoolean("send_by_enter", false) + " " + main.getInt("fons_size", 0) + " " + main.contains("raise_to_speak"));
    }

    /** With the hidden section open its chats can be saved too. */
    private static void secrets(int account) throws Exception {
        final String closed = titles(account);
        onScreen(() -> Guard.open(account, true));
        final String open = titles(account);
        Check.same("the hidden chats are offered only while their section is open", "false true", closed.contains("locks") + " " + open.contains("locks"));
        final String made = write(account, true);
        Check.same("then the file has them", true, made.contains("990003"));
        onScreen(() -> {
            Guard.open(account, false);
            Guard.show(account, SECRET);
        });
        inDb(db -> db.execSQL("DELETE FROM favorite_message WHERE user_id=0 AND dialog_id=" + SECRET));
        load(account, made, true, "");
        Check.same("restored with the section closed: nothing of them is told", "false 0", Locks.isHidden(account, SECRET) + " " + count(SECRET));
        onScreen(() -> Guard.open(account, true));
        load(account, made, true, "");
        Check.same("and with it open they are hidden again", "true 1", Locks.isHidden(account, SECRET) + " " + count(SECRET));
        onScreen(() -> Guard.open(account, false));
    }

    private static void files(int account) throws Exception {
        final String first = "{\"nekograph\":1,\"app\":{\"draft_texts\":\"of old\",\"time_seconds\":0,\"chat_effect\":1,\"hidden_name\":\"\",\"accounts_hide_on_leave\":0},\"account\":{\"tabs_order\":\"bot\"}}";
        final NekoBackup old = NekoBackup.open(first);
        Check.same("a file of the first version is for the app and the account", "true true true", old.isFor(false) + " " + old.isFor(true) + " " + old.belongsTo(account));
        Check.same("and offers what it has", "settings drafts folders settings ", titles(old, account));
        final String before = dump(0);
        onScreen(() -> Kept.deleted.set(true));
        Check.same("a backup of ours says that deleted messages are kept, though that is the default", true, write(account, false).contains("\"keep_deleted\":1"));
        restore(account, first);
        Check.same("an older one without a word about it means off", false, Kept.deleted.on());
        onScreen(() -> Kept.deleted.set(true));
        Check.same("its settings are taken, an effect by what it meant then", "of old bot 2", DraftTexts.store.getText(account) + " " + Tabs.order.getText(account) + " " + Holiday.chat.get());
        Check.same("what it says of the hidden section is not taken, because that has a code", "Somebody false", LockSettings.fakeName.getText(account) + " " + HiddenAccounts.onLeave.on());
        onScreen(() -> Holiday.chat.set(0));
        Check.same("no row is lost", before, dump(0));
        Check.same("a file of a later version", true, NekoBackup.open("{\"nekograph\":3}").isNewer());
        Check.same("a file of another user", false, NekoBackup.open("{\"nekograph\":2,\"kind\":\"account\",\"user\":5,\"parts\":{}}").belongsTo(account));
        Check.same("a file of the app where one of the account is asked for", false, NekoBackup.open("{\"nekograph\":2,\"kind\":\"app\",\"parts\":{}}").isFor(true));
        for (String wrong : new String[]{"", "[1]", "{\"a\":1}", "{\"nekograph\":0}", "{\"nekograph\":2}", "{\"nekograph\":1,\"app\":3}"}) Check.same("no backup: " + wrong, null, NekoBackup.open(wrong));
        final String broken = "{\"nekograph\":2,\"kind\":\"account\",\"user\":0,\"parts\":{\"chats\":{\"rows\":{\"chat_flags\":{\"columns\":[\"flags\"],\"rows\":[[1]]}}}}}";
        Check.same("a broken one changes nothing", "false true", load(account, broken, true, "") + " " + before.equals(dump(0)));
    }

    // region tools

    /** All that this file has, as somebody takes it who ticks every part. Waits for the end, so not on the main thread. */
    public static boolean restore(int account, String text) throws Exception {
        return load(account, NekoBackup.open(text), "");
    }

    private static String titles(int account) {
        final StringBuilder keys = new StringBuilder();
        for (BackupPart part : BackupParts.of(account, true)) keys.append(part.key).append(' ');
        return keys.toString();
    }

    private static String titles(NekoBackup backup, int account) {
        final StringBuilder keys = new StringBuilder();
        for (boolean ofAccount : new boolean[]{false, true}) for (BackupPart part : BackupParts.of(account, ofAccount)) if (backup.has(part)) keys.append(part.key).append(' ');
        return keys.toString();
    }

    /** Every part of it. */
    public static String write(int account, boolean ofAccount) throws Exception {
        final String[] made = {null};
        final CountDownLatch end = new CountDownLatch(1);
        final boolean open = Locks.isOpen(account);
        NekoBackup.write(account, ofAccount, BackupParts.of(account, ofAccount), chat -> !open && Locks.isGuarded(account, chat), text -> {
            made[0] = text;
            end.countDown();
        });
        end.await(10, TimeUnit.SECONDS);
        return made[0];
    }

    private static boolean load(int account, String text, boolean ofAccount, String without) throws Exception {
        final NekoBackup backup = NekoBackup.open(text);
        return backup.isFor(ofAccount) && load(account, backup, without);
    }

    private static boolean load(int account, NekoBackup backup, String without) throws Exception {
        final List<BackupPart> chosen = new ArrayList<>();
        for (boolean ofAccount : new boolean[]{false, true}) for (BackupPart part : BackupParts.of(account, ofAccount)) if (backup.has(part) && !part.key.equals(without)) chosen.add(part);
        final Set<Long> secret = Locks.isOpen(account) ? Collections.emptySet() : BackupParts.secret(backup);
        final boolean[] done = {false};
        final CountDownLatch end = new CountDownLatch(1);
        backup.load(account, chosen, chat -> Locks.isGuarded(account, chat), secret::contains, restored -> {
            done[0] = restored;
            end.countDown();
        });
        end.await(10, TimeUnit.SECONDS);
        return done[0];
    }

    static void inDb(Consumer<SQLiteDatabase> work) throws Exception {
        final CountDownLatch end = new CountDownLatch(1);
        NekoDb.write(work);
        NekoDb.queue.postRunnable(end::countDown);
        end.await(10, TimeUnit.SECONDS);
    }

    static void onScreen(Runnable step) throws Exception {
        final CountDownLatch end = new CountDownLatch(1);
        AndroidUtilities.runOnUIThread(() -> {
            step.run();
            end.countDown();
        });
        end.await(10, TimeUnit.SECONDS);
    }

    /** Everything of this user, with the names of queues and categories; numbers that are only counted up are left out. */
    static String dump(long user) throws Exception {
        final StringBuilder all = new StringBuilder();
        inDb(db -> {
            for (String table : TABLES) {
                final boolean owned = !table.equals("category") && !table.equals("download_queue");
                all.append('\n').append(table);
                try (Cursor c = db.rawQuery("SELECT * FROM " + table + (owned ? " WHERE user_id=" + user : "") + " ORDER BY 1, 2, 3", null)) {
                    while (c.moveToNext()) {
                        all.append(" [");
                        for (int i = 0; i < c.getColumnCount(); i++) {
                            if (owned && c.getColumnName(i).equals("id")) continue;
                            // not tracked, or not special: no row says 0, a new one says nothing
                            final String value = c.getType(i) == Cursor.FIELD_TYPE_BLOB ? java.util.Arrays.toString(c.getBlob(i)) : c.getString(i);
                            all.append(value == null && table.equals("person_watch") ? "0" : value).append(' ');
                        }
                        all.append(']');
                    }
                }
            }
        });
        return all.toString();
    }

    private static int count(long chat) throws Exception {
        final int[] count = {0};
        inDb(db -> {
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM favorite_message WHERE user_id=0 AND dialog_id=" + chat, null)) {
                if (c.moveToFirst()) count[0] = c.getInt(0);
            }
        });
        return count[0];
    }

    // endregion
}
