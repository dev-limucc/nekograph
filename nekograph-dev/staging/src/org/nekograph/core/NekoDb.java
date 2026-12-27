package org.nekograph.core;

import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLog;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;

import java.util.function.Consumer;

/** Our own database file. Rows of an account carry its user id, not its slot number, so they cannot leak to another login. */
public final class NekoDb extends SQLiteOpenHelper {

    private static final int VERSION = 13;
    private static NekoDb instance;
    /** All reads and writes run here. */
    public static final DispatchQueue queue = new DispatchQueue("nekoDb");

    private NekoDb() {
        super(ApplicationLoader.applicationContext, "neko.db", null, VERSION);
        setWriteAheadLoggingEnabled(true);
    }

    /** Only from {@link #queue}. */
    public static synchronized SQLiteDatabase db() {
        if (instance == null) instance = new NekoDb();
        return instance.getWritableDatabase();
    }

    public static void write(Consumer<SQLiteDatabase> work) {
        queue.postRunnable(() -> {
            // on a full disk only the end of it fails
            try {
                final SQLiteDatabase db = db();
                db.beginTransaction();
                try {
                    work.accept(db);
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    public static byte[] pack(TLRPC.Message message) {
        final SerializedData data = new SerializedData();
        message.serializeToStream(data);
        final byte[] bytes = data.toByteArray();
        data.cleanup();
        return bytes;
    }

    /** null if it cannot be read. */
    public static TLRPC.Message unpack(byte[] bytes, long dialogId) {
        final SerializedData data = new SerializedData(bytes);
        final TLRPC.Message message = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
        data.cleanup();
        if (message != null) message.dialog_id = dialogId;
        return message;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE download_queue(id INTEGER PRIMARY KEY, name TEXT, position INTEGER, scheduled INTEGER, start_min INTEGER, stop_min INTEGER, days INTEGER, parallel INTEGER, start_wifi INTEGER, stop_wifi INTEGER)");
        db.execSQL("CREATE TABLE download_item(user_id INTEGER, dialog_id INTEGER, msg_id INTEGER, queue_id INTEGER, position INTEGER, added INTEGER, data BLOB, PRIMARY KEY(user_id, dialog_id, msg_id))");
        db.execSQL("CREATE INDEX download_item_queue ON download_item(user_id, queue_id, position)");
        createFlags(db);
        createCategories(db);
        createFavorites(db);
        createBookmarks(db);
        createPeople(db);
        createAnswers(db);
        createAi(db);
        createKept(db);
        createOnline(db);
        createIcons(db);
        createGhost(db);
    }

    private static void createFlags(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE chat_flags(user_id INTEGER, dialog_id INTEGER, flags INTEGER, PRIMARY KEY(user_id, dialog_id))");
    }

    private static void createCategories(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE category(id INTEGER PRIMARY KEY, name TEXT, icon INTEGER, position INTEGER)");
        db.execSQL("CREATE TABLE category_chat(user_id INTEGER, category_id INTEGER, dialog_id INTEGER, PRIMARY KEY(user_id, category_id, dialog_id))");
    }

    private static void createFavorites(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE favorite_message(user_id INTEGER, dialog_id INTEGER, msg_id INTEGER, date INTEGER, added INTEGER, data BLOB, seen INTEGER DEFAULT 0, PRIMARY KEY(user_id, dialog_id, msg_id))");
    }

    private static void createBookmarks(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE bookmark(user_id INTEGER, dialog_id INTEGER, msg_id INTEGER, PRIMARY KEY(user_id, dialog_id))");
    }

    private static void createAnswers(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE auto_answer(user_id INTEGER, person_id INTEGER, PRIMARY KEY(user_id, person_id))");
    }

    private static void createAi(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE ai_chat(id INTEGER PRIMARY KEY, user_id INTEGER, title TEXT, system TEXT, date INTEGER, dialog_id INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE ai_turn(id INTEGER PRIMARY KEY, chat_id INTEGER, user INTEGER, date INTEGER, content TEXT)");
        db.execSQL("CREATE INDEX ai_turn_chat ON ai_turn(chat_id)");
    }

    /** kind: 1 deleted, 2 an earlier text */
    private static void createKept(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE kept_message(id INTEGER PRIMARY KEY, user_id INTEGER, dialog_id INTEGER, msg_id INTEGER, kind INTEGER, date INTEGER, data BLOB)");
        db.execSQL("CREATE INDEX kept_message_place ON kept_message(user_id, dialog_id, msg_id)");
    }

    /** start = end: only known as last seen. end 0: was online at seen, and nothing newer is known. */
    private static void createOnline(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE online_time(id INTEGER PRIMARY KEY, user_id INTEGER, person_id INTEGER, start INTEGER, end INTEGER, seen INTEGER)");
        db.execSQL("CREATE INDEX online_time_start ON online_time(user_id, person_id, start)");
    }

    /** The tracker kept single events before: 512 online, 1024 offline. What follows an "online" is its end. The plus signs keep the index out: it would sort all rows of a person each time. */
    private static void moveOnline(SQLiteDatabase db) {
        db.execSQL("INSERT INTO online_time(user_id, person_id, start, end, seen) SELECT user_id, person_id, date, till, till FROM (SELECT e.user_id, e.person_id, e.date, IFNULL((SELECT CASE n.type WHEN 1024 THEN MAX(n.date, e.date) END FROM person_event n WHERE +n.user_id=e.user_id AND +n.person_id=e.person_id AND n.type IN(512, 1024) AND n.id>e.id ORDER BY n.id LIMIT 1), e.date) AS till FROM person_event e WHERE e.type=512 ORDER BY e.id)");
        db.execSQL("DELETE FROM person_event WHERE type IN(512, 1024)");
    }

    /** The icons of the cloud folders. */
    private static void createIcons(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE folder_icon(user_id INTEGER, folder_id INTEGER, emoji TEXT, PRIMARY KEY(user_id, folder_id))");
    }

    /** From the first to the last message of a chat that was read in Ghost mode. */
    private static void createGhost(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE ghost_read(user_id INTEGER, dialog_id INTEGER, topic_id INTEGER, first INTEGER, last INTEGER)");
        db.execSQL("CREATE INDEX ghost_read_chat ON ghost_read(user_id, dialog_id)");
    }

    private static void createPeople(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE person_watch(user_id INTEGER, person_id INTEGER, special INTEGER, special_since INTEGER, tracked_since INTEGER, PRIMARY KEY(user_id, person_id))");
        db.execSQL("CREATE TABLE person_event(id INTEGER PRIMARY KEY, user_id INTEGER, person_id INTEGER, type INTEGER, date INTEGER, old TEXT, now TEXT, photo BLOB, seen INTEGER)");
        db.execSQL("CREATE INDEX person_event_date ON person_event(user_id, person_id, date)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int from, int to) {
        if (from >= 2) {
            if (from < 3) createFlags(db);
            if (from < 4) createCategories(db);
            if (from < 5) createFavorites(db);
            else if (from < 6) db.execSQL("ALTER TABLE favorite_message ADD COLUMN seen INTEGER DEFAULT 0");
            if (from < 6) createBookmarks(db);
            if (from < 7) createPeople(db);
            if (from < 8) createAnswers(db);
            if (from < 9) createAi(db);
            else if (from < 12) db.execSQL("ALTER TABLE ai_chat ADD COLUMN dialog_id INTEGER DEFAULT 0");
            if (from < 10) createKept(db);
            if (from < 11) {
                createOnline(db);
                moveOnline(db);
                createIcons(db);
            }
            if (from < 13) createGhost(db);
            return;
        }
        // version 1 never left the test phone
        db.execSQL("DROP TABLE IF EXISTS download_queue");
        db.execSQL("DROP TABLE IF EXISTS download_item");
        onCreate(db);
    }
}
