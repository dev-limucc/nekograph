package org.nekograph.core;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.TextUtils;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongPredicate;

/** The rows of one table in a backup. The user id is not among them: they become rows of the account that loads them. */
public final class BackupRows {

    final String table;
    private String where = "", clear, then;
    private List<String> only;
    private boolean missing;

    private BackupRows(String table) {
        this.table = table;
        clear = "DELETE FROM " + table;
    }

    public static BackupRows of(String table) {
        return new BackupRows(table);
    }

    /** Some columns of a table with one row for each person, which two parts share. clear: the statement that empties them. */
    public BackupRows only(String where, String clear, String... columns) {
        this.where = " AND " + where;
        this.clear = clear;
        only = Arrays.asList(columns);
        return this;
    }

    /** Adds rows whose id is free and leaves the others alone. where: the ones an account needs, with "?" for its user id. */
    public BackupRows missing(String where) {
        this.where = " AND " + where;
        missing = true;
        return this;
    }

    /** What has to follow a change of these rows. */
    public BackupRows then(String sql) {
        then = sql;
        return this;
    }

    /** The names of the columns with their types. */
    private Map<String, String> columns(SQLiteDatabase db) {
        final Map<String, String> columns = new LinkedHashMap<>();
        try (Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null)) {
            while (c.moveToNext()) columns.put(c.getString(1), c.getString(2));
        }
        return columns;
    }

    private static String mine(Map<String, String> columns, long user) {
        return columns.containsKey("user_id") ? " WHERE user_id=" + user : " WHERE 1";
    }

    private static String chat(Map<String, String> columns) {
        return columns.containsKey("dialog_id") ? "dialog_id" : columns.containsKey("person_id") ? "person_id" : null;
    }

    /** null when there are none; those of the chats that skip names stay out. */
    JSONObject save(SQLiteDatabase db, long user, LongPredicate skip) throws JSONException {
        final Map<String, String> columns = columns(db);
        final List<String> names = only != null ? only : new ArrayList<>(columns.keySet());
        // a number that is only counted up belongs to this phone, one that other rows name does not
        if (only == null && names.remove("user_id")) names.remove("id");
        final int chat = names.indexOf(chat(columns));
        final JSONArray rows = new JSONArray();
        final String sql = "SELECT " + TextUtils.join(",", names) + " FROM " + table + mine(columns, user) + where.replace("?", String.valueOf(user)) + " ORDER BY rowid";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                if (chat >= 0 && skip.test(c.getLong(chat))) continue;
                final JSONArray row = new JSONArray();
                for (int i = 0; i < names.size(); i++) row.put(value(c, i));
                rows.put(row);
            }
        }
        return rows.length() == 0 ? null : new JSONObject().put("columns", new JSONArray(names)).put("rows", rows);
    }

    private static Object value(Cursor c, int column) {
        switch (c.getType(column)) {
            case Cursor.FIELD_TYPE_NULL:
                return JSONObject.NULL;
            case Cursor.FIELD_TYPE_INTEGER:
                return c.getLong(column);
            case Cursor.FIELD_TYPE_BLOB:
                return Base64.encodeToString(c.getBlob(column), Base64.NO_WRAP);
            default:
                return c.getString(column);
        }
    }

    /** Puts the saved rows in the place of those that are there. Rows of a chat for which keep is true go only when the file has other ones of it. */
    void load(SQLiteDatabase db, long user, JSONObject saved, LongPredicate keep, LongPredicate skip) throws JSONException {
        final Map<String, String> columns = columns(db);
        final JSONArray names = saved.has("columns") ? saved.getJSONArray("columns") : new JSONArray();
        final JSONArray rows = saved.has("rows") ? saved.getJSONArray("rows") : new JSONArray();
        final String chat = chat(columns);
        int place = -1;
        for (int i = 0; i < names.length(); i++) if (names.getString(i).equals(chat)) place = i;
        final Set<Long> stay = chat == null ? new HashSet<>() : kept(db, chat, mine(columns, user), keep);
        final List<ContentValues> added = new ArrayList<>();
        for (int r = 0; r < rows.length(); r++) {
            final JSONArray row = rows.getJSONArray(r);
            if (chat != null) {
                final long id = row.getLong(place);
                if (skip.test(id)) continue;
                stay.remove(id);
            }
            final ContentValues values = new ContentValues();
            for (int i = 0; i < names.length(); i++) put(values, names.getString(i), columns.get(names.getString(i)), row.get(i));
            if (columns.containsKey("user_id")) values.put("user_id", user);
            added.add(values);
        }
        if (!missing) db.execSQL(clear + mine(columns, user) + (stay.isEmpty() ? "" : " AND " + chat + " NOT IN(" + TextUtils.join(",", stay) + ")"));
        for (ContentValues values : added) store(db, values);
        if (then != null) db.execSQL(then);
    }

    private Set<Long> kept(SQLiteDatabase db, String chat, String mine, LongPredicate keep) {
        final Set<Long> kept = new HashSet<>();
        try (Cursor c = db.rawQuery("SELECT DISTINCT " + chat + " FROM " + table + mine, null)) {
            while (c.moveToNext()) if (keep.test(c.getLong(0))) kept.add(c.getLong(0));
        }
        return kept;
    }

    /** A column that this version does not know is left out. */
    private static void put(ContentValues values, String name, String type, Object value) {
        if (type == null) return;
        if (value == JSONObject.NULL) values.putNull(name);
        else if (type.equals("BLOB")) values.put(name, Base64.decode(value.toString(), Base64.NO_WRAP));
        else if (value instanceof Number) values.put(name, ((Number) value).longValue());
        else values.put(name, value.toString());
    }

    private void store(SQLiteDatabase db, ContentValues values) {
        if (only != null && db.update(table, values, "user_id=? AND person_id=?", new String[]{values.getAsString("user_id"), values.getAsString("person_id")}) > 0) return;
        db.insertWithOnConflict(table, null, values, missing ? SQLiteDatabase.CONFLICT_IGNORE : SQLiteDatabase.CONFLICT_REPLACE);
    }
}
