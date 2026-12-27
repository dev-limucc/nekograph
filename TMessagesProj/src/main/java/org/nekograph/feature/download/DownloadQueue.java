package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.getString;

import android.content.ContentValues;
import android.database.Cursor;
import android.text.TextUtils;

import org.nekograph.core.NekoDb;
import org.telegram.messenger.R;

/** A named list of downloads with its own schedule and number of files at once. Shared by all accounts. */
public final class DownloadQueue {

    public static final int MAIN = 1;
    public static final int ALL_DAYS = 127, MAX_PARALLEL = 5;

    public int id;
    /** Empty for the main queue: its name follows the app language. */
    public String name = "";
    public int position;
    public boolean scheduled;
    public int startMinute = 2 * 60, stopMinute = 8 * 60;
    /** bit 0 = Monday ... bit 6 = Sunday */
    public int days = ALL_DAYS;
    public int parallel = 1;
    /** Kept as in Telegraph; Android 10 and newer do not let apps switch the WiFi. */
    public boolean startWifi, stopWifi;

    DownloadQueue(int id, String name, int position) {
        this.id = id;
        this.name = name;
        this.position = position;
    }

    static DownloadQueue read(Cursor c) {
        final DownloadQueue q = new DownloadQueue(c.getInt(0), c.getString(1), c.getInt(2));
        q.scheduled = c.getInt(3) != 0;
        q.startMinute = c.getInt(4);
        q.stopMinute = c.getInt(5);
        q.days = c.getInt(6);
        q.parallel = c.getInt(7);
        q.startWifi = c.getInt(8) != 0;
        q.stopWifi = c.getInt(9) != 0;
        return q;
    }

    void save() {
        final ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("name", name);
        v.put("position", position);
        v.put("scheduled", scheduled ? 1 : 0);
        v.put("start_min", startMinute);
        v.put("stop_min", stopMinute);
        v.put("days", days);
        v.put("parallel", parallel);
        v.put("start_wifi", startWifi ? 1 : 0);
        v.put("stop_wifi", stopWifi ? 1 : 0);
        NekoDb.write(db -> db.replace("download_queue", null, v));
    }

    public void copySettings(DownloadQueue from) {
        scheduled = from.scheduled;
        startMinute = from.startMinute;
        stopMinute = from.stopMinute;
        days = from.days;
        parallel = from.parallel;
        startWifi = from.startWifi;
        stopWifi = from.stopWifi;
    }

    public String title() {
        return TextUtils.isEmpty(name) ? getString(R.string.NekoQueueMain) : name;
    }
}
