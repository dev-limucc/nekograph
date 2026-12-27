package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.net.Uri;
import android.text.TextUtils;

import org.nekograph.design.Notes;
import org.nekograph.design.Progress;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.lock.Locks;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.SQLite.SQLitePreparedStatement;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * All chats of a bot with their messages in one file, a small database with the tables of Telegram: a bot cannot load old messages again.
 * What stands in locked and hidden chats is never written, and never put back.
 */
final class BotBackup {

    /** Each with its column for the chat. */
    private static final String[][] TABLES = {
            {"dialogs", "did"}, {"dialog_settings", "did"}, {"messages_v2", "uid"}, {"messages_topics", "uid"}, {"topics", "did"},
            {"media_v4", "uid"}, {"media_topics", "uid"}, {"chat_pinned_v2", "uid"}, {"chat_pinned_count", "uid"}, {"polls_v2", "uid"}};
    /** Notes about what is missing between stored messages. They would hide what comes back; Telegram makes new ones. */
    private static final String[] HOLES = {"messages_holes", "messages_holes_topics", "media_holes_v2", "media_holes_topics"};
    private static final String[] PEOPLE = {"users", "chats"};
    private static final String ARCHIVE = " WHERE did = " + DialogObject.makeFolderDialogId(1);
    /** So many chats in one go. */
    private static final int PIECE = 20;

    private final int account;
    private final MessagesStorage storage;
    private final Progress progress;
    private final File file = new File(FileLoader.getInternalCacheDir(), "chats" + System.currentTimeMillis() + ".db");
    private List<Long> chats;
    private int added, messages;

    private BotBackup(BaseFragment page) {
        account = page.getCurrentAccount();
        storage = MessagesStorage.getInstance(account);
        progress = new Progress(page);
    }

    /** For {@link BotFiles}. With a connection of its own: nobody has to wait for it. */
    static String write(int account, File file, Progress progress) throws Exception {
        final SQLiteDatabase store = BotChats.open(account);
        try {
            run(store, "ATTACH DATABASE '" + file.getPath() + "' AS copy");
            run(store, "PRAGMA copy.synchronous = OFF");
            for (String[] table : TABLES) run(store, "CREATE TABLE copy." + table[0] + " AS SELECT * FROM main." + table[0] + " WHERE 0");
            final List<Long> chats = chats(store, account, "main");
            if (chats.isEmpty()) return null;
            for (int i = 0; i < chats.size(); i += PIECE) {
                if (progress.stopped) return null;
                for (String[] table : TABLES) run(store, "INSERT INTO copy." + table[0] + " SELECT * FROM main." + table[0] + where(table, chats, i));
                say(progress, i, chats.size());
            }
            run(store, "INSERT INTO copy.dialogs SELECT * FROM main.dialogs" + ARCHIVE);
            for (String[] table : TABLES) run(store, "CREATE INDEX copy.of_" + table[0] + " ON " + table[0] + "(" + table[1] + ")");
            for (String table : PEOPLE) people(store, account, table);
            run(store, "CREATE TABLE copy.about AS SELECT " + UserConfig.getInstance(account).getClientUserId() + " AS bot");
            return formatString(R.string.NekoBotSavedMessages, chats.size(), store.executeInt("SELECT COUNT(*) FROM copy.messages_v2"));
        } finally {
            store.close();
        }
    }

    /** Everybody this phone knows, but nobody whose chat is locked or hidden. */
    private static void people(SQLiteDatabase store, int account, String table) throws Exception {
        final List<Long> left = new ArrayList<>();
        final SQLiteCursor row = store.queryFinalized("SELECT uid FROM main." + table);
        try {
            while (row.next()) {
                final long id = row.longValue(0);
                if (Locks.isGuarded(account, table.equals("users") ? id : -id)) left.add(id);
            }
        } finally {
            row.dispose();
        }
        run(store, "CREATE TABLE copy." + table + " AS SELECT * FROM main." + table + " WHERE uid NOT IN (" + TextUtils.join(",", left) + ")");
    }

    /** Puts the chats of a file back. What is on the phone already stays as it is. */
    static void restore(BaseFragment page, Uri uri) {
        final BotBackup back = new BotBackup(page);
        back.progress.say(getString(R.string.Loading));
        MediaFile.disk.postRunnable(() -> back.copy(uri));
    }

    private void copy(Uri uri) {
        try (InputStream in = BotFiles.open(uri)) {
            AndroidUtilities.copyFile(in, file);
        } catch (Exception e) {
            FileLog.e(e);
            file.delete();
            finish(() -> Notes.HERE.bad(getString(R.string.NekoBackupFailed)));
            return;
        }
        storage.getStorageQueue().postRunnable(this::start);
    }

    // on the thread of the storage from here on

    private void start() {
        final SQLiteDatabase store = storage.getDatabase();
        try {
            run(store, "ATTACH DATABASE '" + file.getPath() + "' AS copy");
            if (bot(store) != UserConfig.getInstance(account).getClientUserId()) {
                end(R.string.NekoBotOther);
                return;
            }
            for (String table : PEOPLE) put(store, table, "");
            put(store, "dialogs", ARCHIVE);
            chats = chats(store, account, "copy");
            piece(0);
        } catch (Exception e) {
            FileLog.e(e);
            end(R.string.NekoBotOther);
        }
    }

    private static long bot(SQLiteDatabase store) throws Exception {
        final SQLiteCursor row = store.queryFinalized("SELECT bot FROM copy.about");
        try {
            return row.next() ? row.longValue(0) : 0;
        } finally {
            row.dispose();
        }
    }

    private void piece(int from) {
        if (from >= chats.size() || progress.stopped) {
            end(R.string.NekoBotNothing);
            return;
        }
        if (!putAll(from)) {
            end(R.string.NekoBackupFailed);
            return;
        }
        say(progress, from, chats.size());
        storage.getStorageQueue().postRunnable(() -> piece(from + PIECE));
    }

    private boolean putAll(int from) {
        final SQLiteDatabase store = storage.getDatabase();
        if (store == null) return false;
        try {
            store.beginTransaction();
            // an empty chat, as one from a list of people, would stay without its last message
            run(store, "DELETE FROM main.dialogs WHERE last_mid = 0 AND did IN (SELECT did FROM copy.dialogs" + where("did", chats, from) + " AND last_mid != 0)");
            for (String[] table : TABLES) {
                final int put = put(store, table[0], where(table, chats, from));
                if (table[0].equals("dialogs")) added += put;
                if (table[0].equals("messages_v2")) messages += put;
            }
            for (String table : HOLES) run(store, "DELETE FROM main." + table + where("uid", chats, from));
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        } finally {
            store.commitTransaction();
        }
    }

    /** nothing: what to say when no chat and no message has come back. */
    private void end(int nothing) {
        try {
            run(storage.getDatabase(), "DETACH DATABASE copy");
        } catch (Exception e) {
            FileLog.e(e);
        }
        file.delete();
        final boolean back = added + messages > 0;
        if (back) BotChats.show(account);
        finish(() -> {
            if (back) Notes.HERE.good(formatString(R.string.NekoBotRestored, added, messages));
            else if (!progress.stopped) Notes.HERE.bad(getString(nothing));
        });
    }

    private void finish(Runnable note) {
        AndroidUtilities.runOnUIThread(() -> {
            progress.hide();
            note.run();
        });
    }

    // both ways

    private static void say(Progress progress, int done, int of) {
        AndroidUtilities.runOnUIThread(() -> progress.say(getString(R.string.Loading), done, of));
    }

    private static void run(SQLiteDatabase store, String sql) throws Exception {
        final SQLitePreparedStatement statement = store.executeFast(sql);
        try {
            statement.stepThis();
        } finally {
            statement.dispose();
        }
    }

    /** Takes over the columns that both have, because the file can come from an older or a newer version. Gives back how many rows are new. */
    private static int put(SQLiteDatabase store, String table, String where) throws Exception {
        final List<String> columns = columns(store, "main", table);
        columns.retainAll(columns(store, "copy", table));
        if (columns.isEmpty()) return 0;
        final String names = TextUtils.join(",", columns);
        run(store, "INSERT OR IGNORE INTO main." + table + "(" + names + ") SELECT " + names + " FROM copy." + table + where);
        return store.executeInt("SELECT changes()");
    }

    private static List<String> columns(SQLiteDatabase store, String where, String table) throws Exception {
        final List<String> names = new ArrayList<>();
        final SQLiteCursor row = store.queryFinalized("PRAGMA " + where + ".table_info(" + table + ")");
        try {
            while (row.next()) names.add(row.stringValue(1));
        } finally {
            row.dispose();
        }
        return names;
    }

    private static List<Long> chats(SQLiteDatabase store, int account, String where) throws Exception {
        final List<Long> chats = new ArrayList<>();
        final SQLiteCursor row = store.queryFinalized("SELECT did FROM " + where + ".dialogs");
        try {
            while (row.next()) {
                final long id = row.longValue(0);
                if (!DialogObject.isEncryptedDialog(id) && !DialogObject.isFolderDialogId(id) && !Locks.isGuarded(account, id)) chats.add(id);
            }
        } finally {
            row.dispose();
        }
        return chats;
    }

    /** Without the messages that are still on their way: Telegram would send them once more. */
    private static String where(String[] table, List<Long> chats, int from) {
        return where(table[1], chats, from) + (table[0].startsWith("messages") ? " AND mid > 0 AND send_state != 3" : "");
    }

    private static String where(String column, List<Long> chats, int from) {
        return " WHERE " + column + " IN (" + TextUtils.join(",", chats.subList(from, Math.min(chats.size(), from + PIECE))) + ")";
    }
}
