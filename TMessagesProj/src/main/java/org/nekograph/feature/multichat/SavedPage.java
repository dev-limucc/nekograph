package org.nekograph.feature.multichat;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.nekograph.core.NekoDb;
import org.nekograph.core.Peers;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A page of messages that are kept whole in our own database. */
public abstract class SavedPage extends MultiChatPage {

    private final List<MessageObject> rows = new ArrayList<>();
    private final List<Integer> dates = new ArrayList<>();

    /** Gives dialog_id, data, the time to show and the id, the top one first. */
    protected abstract String query();

    /** On the database thread, after the rows were read. */
    protected void afterReading(SQLiteDatabase db) {
    }

    @Override
    protected void whenReady(Runnable action) {
        final String query = query();
        NekoDb.queue.postRunnable(() -> {
            final List<TLRPC.Message> found = new ArrayList<>();
            final List<Integer> times = new ArrayList<>();
            final Set<Long> chats = new HashSet<>();
            try (Cursor c = NekoDb.db().rawQuery(query, null)) {
                while (c.moveToNext()) {
                    final TLRPC.Message m = NekoDb.unpack(c.getBlob(1), c.getLong(0));
                    if (m == null) continue;
                    m.id = c.getInt(3);
                    found.add(m);
                    times.add(c.getInt(2));
                    chats.add(c.getLong(0));
                }
                afterReading(NekoDb.db());
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> Peers.load(currentAccount, chats, found, () -> {
                rows.clear();
                dates.clear();
                for (TLRPC.Message m : found) rows.add(new MessageObject(currentAccount, m, false, true));
                dates.addAll(times);
                action.run();
            }));
        });
    }

    @Override
    protected boolean hasProxyButton() {
        return true;
    }

    @Override
    protected List<MessageObject> pageMessages() {
        return rows;
    }

    @Override
    protected int pageDate(int index, MessageObject message) {
        return dates.get(index);
    }
}
