package org.nekograph.core;

import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongPredicate;

/** The backup file: a JSON text with the parts that were chosen, either of the app or of one account. Of the settings only those are written that differ from the default. */
public final class NekoBackup {

    /** 1 had the settings alone, those of the app and of the account together. */
    private static final int VERSION = 2;

    private final JSONObject root;
    private final int version;

    private NekoBackup(JSONObject root) throws JSONException {
        this.root = root;
        version = root.getInt("nekograph");
        if (version == 1) {
            root.getJSONObject("app");
            root.getJSONObject("account");
        } else if (version == VERSION) {
            root.getString("kind");
            root.getJSONObject("parts");
        } else if (version < 1) {
            throw new JSONException("no version");
        }
    }

    /** null when the text is no backup of ours. */
    public static NekoBackup open(String text) {
        try {
            return new NekoBackup(new JSONObject(text));
        } catch (JSONException | OutOfMemoryError e) {
            return null;
        }
    }

    public boolean isNewer() {
        return version > VERSION;
    }

    /** Whether it can hold parts of this kind: of an account, or of the app. */
    public boolean isFor(boolean ofAccount) {
        return version == 1 || (ofAccount ? "account" : "app").equals(root.optString("kind"));
    }

    /** False for the data of another user. */
    public boolean belongsTo(int account) {
        return version == 1 || isFor(false) || root.optLong("user", -1) == UserConfig.getInstance(account).getClientUserId();
    }

    public boolean has(BackupPart part) {
        if (version > 1) return isFor(part.ofAccount) && root.optJSONObject("parts").optJSONObject(part.key) != null;
        if (part.rest) return true;
        for (Setting s : SettingsRegistry.all()) if (part.has(s) && settings(part).has(s.key)) return true;
        return false;
    }

    /** What the keeper of this name saved in the part. */
    public JSONObject own(BackupPart part, String name) {
        return in(in(in(root, "parts"), part.key, "own"), name);
    }

    private JSONObject settings(BackupPart part) {
        return version == 1 ? in(root, part.ofAccount ? "account" : "app") : in(in(root, "parts"), part.key, "settings");
    }

    private static JSONObject in(JSONObject from, String key, String then) {
        return in(in(from, key), then);
    }

    private static JSONObject in(JSONObject from, String key) {
        final JSONObject found = from.optJSONObject(key);
        return found != null ? found : new JSONObject();
    }

    /** The chats that skip names stay out. done gets the text on the main thread, or null when it could not be made. */
    public static void write(int account, boolean ofAccount, List<BackupPart> chosen, LongPredicate skip, Consumer<String> done) {
        NekoDb.queue.postRunnable(() -> {
            String made = null;
            try {
                made = text(account, ofAccount, chosen, skip);
            } catch (JSONException | SQLException | OutOfMemoryError e) {
                FileLog.e(e);
            }
            final String text = made;
            AndroidUtilities.runOnUIThread(() -> done.accept(text));
        });
    }

    private static String text(int account, boolean ofAccount, List<BackupPart> chosen, LongPredicate skip) throws JSONException {
        final long user = UserConfig.getInstance(account).getClientUserId();
        final SQLiteDatabase db = NekoDb.db();
        final JSONObject parts = new JSONObject();
        for (BackupPart part : chosen) {
            final JSONObject settings = new JSONObject(), rows = new JSONObject(), own = new JSONObject();
            for (Setting s : SettingsRegistry.all()) if (part.has(s) && !part.isSilentAbout(s)) settings.putOpt(s.key, s.export(account, skip));
            for (BackupRows one : part.rows) rows.putOpt(one.table, one.save(db, user, skip));
            for (Map.Entry<String, BackupPart.Own> one : part.own.entrySet()) own.putOpt(one.getKey(), one.getValue().save(account));
            // an empty part would only empty things when it is restored; that all settings are the default is worth a word
            if (part.rest || settings.length() + rows.length() + own.length() > 0) {
                parts.put(part.key, new JSONObject().put("settings", settings).put("rows", rows).put("own", own));
            }
        }
        final JSONObject root = new JSONObject().put("nekograph", VERSION).put("kind", ofAccount ? "account" : "app");
        if (ofAccount) root.put("user", user);
        return root.put("parts", parts).toString();
    }

    /**
     * Puts what the file has in the place of what these parts hold now.
     * Rows of the chats that keep names go only when the file has other ones of them; rows of the chats that skip names are not taken.
     * done runs on the main thread, with false when nothing was changed.
     */
    public void load(int account, List<BackupPart> chosen, LongPredicate keep, LongPredicate skip, Consumer<Boolean> done) {
        NekoDb.queue.postRunnable(() -> {
            final boolean taken = version == 1 || loadRows(account, chosen, keep, skip);
            AndroidUtilities.runOnUIThread(() -> {
                if (!taken) {
                    done.accept(false);
                    return;
                }
                loadSettings(account, chosen, keep, skip);
                NekoDb.queue.postRunnable(() -> {
                    if (version > 1) loadOwn(account, chosen);
                    Setting.flush(account);
                    AndroidUtilities.runOnUIThread(() -> done.accept(true));
                });
            });
        });
    }

    /** All or nothing. */
    private boolean loadRows(int account, List<BackupPart> chosen, LongPredicate keep, LongPredicate skip) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        try {
            final SQLiteDatabase db = NekoDb.db();
            db.beginTransaction();
            try {
                for (BackupPart part : chosen) {
                    final JSONObject rows = in(in(root, "parts"), part.key, "rows");
                    for (BackupRows one : part.rows) one.load(db, user, in(rows, one.table), keep, skip);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            return true;
        } catch (JSONException | SQLException | IllegalArgumentException e) {
            // the message could quote the file
            FileLog.e("backup not restored: " + e.getClass().getSimpleName());
            return false;
        }
    }

    private void loadSettings(int account, List<BackupPart> chosen, LongPredicate keep, LongPredicate skip) {
        for (BackupPart part : chosen) {
            final JSONObject saved = settings(part);
            for (Setting s : SettingsRegistry.all()) {
                // a closed section is not weakened
                if (part.has(s) && s.takes(saved.opt(s.key)) && !s.restore(account, saved, keep, skip) && !part.isSilentAbout(s)) s.clear(account);
            }
        }
    }

    private void loadOwn(int account, List<BackupPart> chosen) {
        for (BackupPart part : chosen) {
            for (Map.Entry<String, BackupPart.Own> one : part.own.entrySet()) {
                try {
                    one.getValue().load(account, own(part, one.getKey()));
                } catch (JSONException e) {
                    FileLog.e("part of a backup not restored: " + part.key);
                }
            }
        }
    }
}
