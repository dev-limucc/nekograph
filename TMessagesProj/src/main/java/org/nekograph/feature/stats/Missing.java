package org.nekograph.feature.stats;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesStorage;

import java.util.ArrayList;
import java.util.List;

/** What this phone does not have of a chat, by the holes that the app itself notes down. */
final class Missing {

    /** Older messages than the stored ones; parts between them. */
    boolean start, middle;
    private boolean empty;

    /** On the thread of the storage. Only what was written from one moment until before the other counts. */
    static Missing of(Source source, int from, int to) {
        final Missing missing = new Missing();
        try {
            for (int[] hole : holes(source)) {
                if (date(source, hole[1], true) < from || hole[0] > 0 && date(source, hole[0], false) >= to) continue;
                missing.start |= hole[0] == 0;
                missing.middle |= hole[0] > 0;
            }
            missing.empty = date(source, 0, true) == Integer.MAX_VALUE;
        } catch (Exception e) {
            FileLog.e(e);
            missing.start = true;
        }
        return missing;
    }

    boolean any() {
        return start || middle;
    }

    /** An older part of the same chat comes before this one. */
    void addBefore(Missing older) {
        middle |= older.middle || start && !older.empty;
        start = older.start || start && older.empty;
    }

    /** Each from the message before it to the message after it. A row 1, 1 says that the first message is here, 0 that it is not; no such row is no proof. */
    private static List<int[]> holes(Source source) throws Exception {
        final List<int[]> holes = new ArrayList<>();
        final SQLiteCursor row = MessagesStorage.getInstance(source.account).getDatabase().queryFinalized("SELECT start, end FROM " + source.holes());
        boolean known = false;
        try {
            while (row.next()) {
                final int[] hole = {row.intValue(0), row.intValue(1)};
                known |= hole[0] <= 1;
                if (hole[1] > 1) holes.add(hole);
            }
        } finally {
            row.dispose();
        }
        if (!known) holes.add(new int[]{0, 0});
        return holes;
    }

    /** When the first stored message from this id on was sent, or the last one up to it. */
    private static int date(Source source, int id, boolean next) throws Exception {
        final SQLiteCursor row = MessagesStorage.getInstance(source.account).getDatabase().queryFinalized("SELECT date FROM " + source.messages()
                + (next ? " AND mid >= ? ORDER BY mid LIMIT 1" : " AND mid > 0 AND mid <= ? ORDER BY mid DESC LIMIT 1"), id);
        try {
            return row.next() ? row.intValue(0) : next ? Integer.MAX_VALUE : 0;
        } finally {
            row.dispose();
        }
    }
}
