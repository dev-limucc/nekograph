package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.formatString;

import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.Toast;

import org.nekograph.core.NekoDb;
import org.nekograph.core.Setting;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The download manager of one account. A queue is a list of real messages; their files go to the normal Telegram cache.
 * All state lives on the UI thread, the database and the disk are only touched on {@link NekoDb#queue}.
 */
public final class Downloads implements NotificationCenter.NotificationCenterDelegate {

    public static final int MAX_QUEUES = 50;
    private static final int MAX_ATTEMPTS = 4;
    /** Why a load has ended, as FileLoader says it. */
    private static final int NO_SPACE = -1, LOST = 0, STOPPED = 1;
    private static final String DEFAULT_QUEUE = "downloads_default_queue", RUNNING = "downloads_running_";

    public interface Listener {
        /** The list, a state or the progress has changed. */
        void onDownloadsChanged(boolean onlyProgress);
    }

    public static final class AddResult {
        public int added, existing;
    }

    private static final Downloads[] instances = new Downloads[UserConfig.MAX_ACCOUNT_COUNT];
    private static final List<DownloadQueue> queues = new ArrayList<>();
    private static boolean started;

    public static Downloads get(int account) {
        if (instances[account] == null) instances[account] = new Downloads(account);
        return instances[account];
    }

    private final int account;
    private final List<DownloadItem> items = new ArrayList<>();
    private final Set<Integer> running = new HashSet<>();
    /** Of the running ones those that wait for an answer of the disk. */
    private final Set<Integer> asking = new HashSet<>();
    private final Set<Listener> listeners = new HashSet<>();
    private final List<Runnable> waitingForLoad = new ArrayList<>();
    /** What is loading for a queue, as FileLoader calls it. */
    private volatile Set<String> held = Collections.emptySet();
    private boolean loading;
    /** The user whose items are in memory; 0 = nobody is logged in, -1 = nothing loaded yet. */
    private long userId = -1;

    private Downloads(int account) {
        this.account = account;
        final NotificationCenter center = NotificationCenter.getInstance(account);
        center.addObserver(this, NotificationCenter.fileLoaded);
        center.addObserver(this, NotificationCenter.fileLoadFailed);
        center.addObserver(this, NotificationCenter.fileLoadProgressChanged);
        center.addObserver(this, NotificationCenter.didUpdateConnectionState);
        center.addObserver(this, NotificationCenter.replaceMessagesObjects);
        center.addObserver(this, NotificationCenter.appDidLogout);
    }

    // region loading

    /** Runs the callback on the UI thread as soon as queues and items are in memory; at once when they already are. */
    public void whenLoaded(Runnable done) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        if (userId == user) {
            done.run();
            return;
        }
        waitingForLoad.add(done);
        if (loading) return;
        loading = true;
        NekoDb.queue.postRunnable(() -> {
            final List<DownloadQueue> q = new ArrayList<>();
            final List<DownloadItem> list = new ArrayList<>();
            try {
                final SQLiteDatabase db = NekoDb.db();
                try (Cursor c = db.rawQuery("SELECT id, name, position, scheduled, start_min, stop_min, days, parallel, start_wifi, stop_wifi FROM download_queue ORDER BY position", null)) {
                    while (c.moveToNext()) q.add(DownloadQueue.read(c));
                }
                try (Cursor c = db.rawQuery("SELECT dialog_id, queue_id, position, data, added FROM download_item WHERE user_id = ? ORDER BY position", new String[]{String.valueOf(user)})) {
                    while (c.moveToNext()) {
                        final DownloadItem item = readItem(c, user);
                        if (item != null) list.add(item);
                    }
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> {
                loading = false;
                if (queues.isEmpty()) {
                    queues.addAll(q);
                    if (queue(DownloadQueue.MAIN) == null) {
                        final DownloadQueue main = new DownloadQueue(DownloadQueue.MAIN, "", 0);
                        queues.add(0, main);
                        main.save();
                    }
                }
                items.clear();
                running.clear();
                items.addAll(list);
                userId = user;
                for (DownloadItem item : items) {
                    if (item.state == DownloadItem.State.WAITING && item.file.isLoading()) {
                        item.state = DownloadItem.State.LOADING;
                        item.manual = true;
                    }
                }
                final List<Runnable> run = new ArrayList<>(waitingForLoad);
                waitingForLoad.clear();
                for (Runnable r : run) r.run();
                changed(false);
            });
        });
    }

    private DownloadItem readItem(Cursor c, long user) {
        try {
            final TLRPC.Message message = NekoDb.unpack(c.getBlob(3), c.getLong(0));
            if (message == null) return null;
            final DownloadItem item = new DownloadItem(new MessageObject(account, message, false, false), c.getLong(0), c.getInt(1), c.getLong(2));
            item.added = c.getInt(4);
            if (item.isOnDisk()) {
                item.state = DownloadItem.State.DONE;
                item.loaded = item.total;
            }
            return item;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    /** The process has started: continue what was running and set the alarms again. Costs nothing when there is neither. */
    public static void processStarted() {
        if (started) return;
        started = true;
        resume(prefs().getAll());
    }

    /** @param before what the process before has saved: the alarms and the runs write over it */
    static void resume(Map<String, ?> before) {
        boolean needed = DownloadSchedule.isUsed();
        for (Map.Entry<String, ?> e : before.entrySet()) needed |= e.getKey().startsWith(RUNNING) && !((Set<?>) e.getValue()).isEmpty();
        if (!needed) return;
        // a process that the phone has started by itself, after a reboot for one, does not know its accounts
        ApplicationLoader.postInitApplication();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) get(a).resumeRuns(before);
        }
        if (DownloadSchedule.isUsed() && UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated()) {
            get(UserConfig.selectedAccount).whenLoaded(DownloadSchedule::armAll);
        }
    }

    private void resumeRuns(Map<String, ?> before) {
        final Set<?> saved = (Set<?>) before.get(runningKey()), runs = saved == null ? Collections.emptySet() : saved;
        if (runs.isEmpty() && !DownloadSchedule.isUsed()) return;
        whenLoaded(() -> {
            for (DownloadQueue q : queues) {
                final int missed = DownloadSchedule.missed(q, before);
                if (missed > 0 || missed == 0 && runs.contains(String.valueOf(q.id))) start(q.id);
            }
            saveRunning();
        });
    }

    static SharedPreferences prefs() {
        return Setting.prefs();
    }

    private String runningKey() {
        return RUNNING + UserConfig.getInstance(account).getClientUserId();
    }

    private void saveRunning() {
        final Set<String> ids = new HashSet<>();
        for (int id : running) ids.add(String.valueOf(id));
        prefs().edit().putStringSet(runningKey(), ids).apply();
    }

    // endregion
    // region queues

    public static List<DownloadQueue> queues() {
        return queues;
    }

    public static DownloadQueue queue(int id) {
        for (DownloadQueue q : queues) {
            if (q.id == id) return q;
        }
        return null;
    }

    /** As long as the queues are not read, the chosen one: its page falls back to the main queue when it is gone. */
    public static int defaultQueue() {
        final int id = prefs().getInt(DEFAULT_QUEUE, DownloadQueue.MAIN);
        return queues.isEmpty() || queue(id) != null ? id : DownloadQueue.MAIN;
    }

    public static void setDefaultQueue(int id) {
        prefs().edit().putInt(DEFAULT_QUEUE, id).apply();
        changedEverywhere();
    }

    /** Null when there are already {@link #MAX_QUEUES}. */
    public static DownloadQueue createQueue() {
        if (queues.size() >= MAX_QUEUES) return null;
        int id = DownloadQueue.MAIN, position = 0;
        for (DownloadQueue q : queues) {
            id = Math.max(id, q.id);
            position = Math.max(position, q.position);
        }
        final DownloadQueue q = new DownloadQueue(id + 1, formatString(R.string.NekoQueueNumber, queues.size() + 1), position + 1);
        queues.add(q);
        q.save();
        changedEverywhere();
        return q;
    }

    public static void saveQueue(DownloadQueue q) {
        q.save();
        DownloadSchedule.arm(q);
        for (Downloads d : instances) {
            if (d != null) d.pump(q.id);
        }
        changedEverywhere();
    }

    public static void saveQueueOrder() {
        for (int i = 0; i < queues.size(); i++) {
            final DownloadQueue q = queues.get(i);
            if (q.position != i) {
                q.position = i;
                q.save();
            }
        }
    }

    /** Removes the queue with its list for every account. Files stay on the phone. */
    public static void deleteQueue(DownloadQueue q) {
        if (q.id == DownloadQueue.MAIN) return;
        // the next new queue can get the same number
        if (q.id == defaultQueue()) prefs().edit().remove(DEFAULT_QUEUE).apply();
        for (Downloads d : instances) {
            if (d == null) continue;
            d.stop(q.id);
            d.items.removeIf(item -> item.queueId == q.id);
        }
        DownloadSchedule.disarm(q);
        queues.remove(q);
        NekoDb.write(db -> {
            db.delete("download_item", "queue_id = ?", new String[]{String.valueOf(q.id)});
            db.delete("download_queue", "id = ?", new String[]{String.valueOf(q.id)});
        });
        changedEverywhere();
    }

    private static void changedEverywhere() {
        for (Downloads d : instances) {
            if (d != null) d.changed(false);
        }
    }

    // endregion
    // region items

    public List<DownloadItem> items(int queueId) {
        final List<DownloadItem> result = new ArrayList<>();
        for (DownloadItem item : items) {
            if (item.queueId == queueId) result.add(item);
        }
        return result;
    }

    /** Those of them that may be seen now, without the chats that are locked or hidden. */
    public List<DownloadItem> visible(int queueId) {
        final List<DownloadItem> result = items(queueId);
        result.removeIf(item -> Locks.covers(account, item.dialogId));
        return result;
    }

    public int count(int queueId, DownloadItem.State state) {
        int n = 0;
        for (DownloadItem item : items) {
            if (item.queueId == queueId && (state == null || item.state == state)) n++;
        }
        return n;
    }

    public DownloadItem find(long dialogId, int messageId) {
        for (DownloadItem item : items) {
            if (item.messageId == messageId && item.dialogId == dialogId) return item;
        }
        return null;
    }

    /** Adds the messages at the end of the queue. One that is in another queue moves here. */
    public AddResult add(int queueId, Collection<MessageObject> messages) {
        final AddResult result = new AddResult();
        long position = 0;
        for (DownloadItem item : items) position = Math.max(position, item.position);
        for (MessageObject m : messages) {
            DownloadItem old = find(m.getDialogId(), m.getRealId());
            if (old != null && old.isEditedTo(m)) {
                // edited since then: what it shows now takes the place of the old file
                final boolean active = old.state == DownloadItem.State.LOADING;
                old.state = DownloadItem.State.PAUSED;
                items.remove(old);
                if (active) cancel(Collections.singletonList(old));
                old = null;
            }
            if (old != null) {
                if (old.queueId == queueId) {
                    result.existing++;
                } else {
                    if (old.state != DownloadItem.State.LOADING) {
                        if (old.state == DownloadItem.State.DONE) old.loaded = 0;
                        old.state = DownloadItem.State.WAITING;
                        old.attempts = 0;
                    }
                    move(Collections.singletonList(old), queueId);
                    position = old.position;
                    result.added++;
                }
                continue;
            }
            final DownloadItem item = new DownloadItem(real(m), m.getDialogId(), queueId, ++position);
            item.added = now();
            items.add(item);
            result.added++;
            if (item.file.isLoading()) {
                item.state = DownloadItem.State.LOADING;
                item.manual = true;
            }
            final ContentValues v = new ContentValues();
            v.put("user_id", userId);
            v.put("dialog_id", item.dialogId);
            v.put("msg_id", item.messageId);
            v.put("queue_id", queueId);
            v.put("position", item.position);
            v.put("data", NekoDb.pack(item.message.messageOwner));
            v.put("added", item.added);
            NekoDb.write(db -> db.replace("download_item", null, v));
        }
        for (int id : new ArrayList<>(running)) pump(id);
        changed(false);
        return result;
    }

    private void edited(List<MessageObject> messages) {
        for (MessageObject m : messages) {
            final DownloadItem item = find(m.getDialogId(), m.getRealId());
            if (item != null && item.isEditedTo(m) && DownloadItem.canAdd(m)) add(item.queueId, Collections.singletonList(m));
        }
    }

    /** The results of a hashtag search have ids of their list. */
    private MessageObject real(MessageObject m) {
        final TLRPC.Message copy = m.getRealId() == m.getId() ? null : NekoDb.unpack(NekoDb.pack(m.messageOwner), m.getDialogId());
        if (copy == null) return m;
        copy.id = m.getRealId();
        copy.attachPath = m.messageOwner.attachPath;
        return new MessageObject(account, copy, false, true);
    }

    private static int now() {
        return (int) (System.currentTimeMillis() / 1000);
    }

    /** To the end of another queue, as if they were added now. */
    public void move(Collection<DownloadItem> list, int queueId) {
        long position = 0;
        for (DownloadItem item : items) position = Math.max(position, item.position);
        for (DownloadItem item : list) {
            item.queueId = queueId;
            item.position = ++position;
            item.added = now();
            savePlace(item);
        }
        items.sort((a, b) -> Long.compare(a.position, b.position));
        // the queue that has lost them has free places, or nothing left to do
        for (int id : new ArrayList<>(running)) pump(id);
        changed(false);
    }

    private void savePlace(DownloadItem item) {
        final long user = userId, position = item.position;
        final int queueId = item.queueId, added = item.added;
        NekoDb.write(db -> {
            final ContentValues v = new ContentValues();
            v.put("queue_id", queueId);
            v.put("position", position);
            v.put("added", added);
            db.update("download_item", v, "user_id = ? AND dialog_id = ? AND msg_id = ?", key(user, item));
        });
    }

    private static String[] key(long user, DownloadItem item) {
        return new String[]{String.valueOf(user), String.valueOf(item.dialogId), String.valueOf(item.messageId)};
    }

    /** Never touches the Telegram messages, only our list and, when asked, the files. */
    public void remove(Collection<DownloadItem> list, boolean fromQueue, boolean files) {
        final long user = userId;
        final List<DownloadItem> copy = new ArrayList<>(list), active = new ArrayList<>();
        for (DownloadItem item : copy) {
            if (item.state == DownloadItem.State.LOADING) active.add(item);
            if (files || item.state != DownloadItem.State.DONE) {
                item.state = DownloadItem.State.PAUSED;
                item.manual = false;
            }
            if (!files) continue;
            item.loaded = 0;
            FileWait.stop(account, item.file.name);
        }
        cancel(active);
        if (fromQueue) items.removeAll(copy);
        if (fromQueue) NekoDb.write(db -> {
            for (DownloadItem item : copy) db.delete("download_item", "user_id = ? AND dialog_id = ? AND msg_id = ?", key(user, item));
        });
        NekoDb.queue.postRunnable(() -> {
            if (files) for (DownloadItem item : copy) {
                MediaFile.deleteLoaded(item.message);
                item.isOnDisk();
            }
            AndroidUtilities.runOnUIThread(() -> changed(false));
        });
        for (int id : new ArrayList<>(running)) pump(id);
        changed(false);
    }

    // endregion
    // region running

    public boolean isRunning(int queueId) {
        return running.contains(queueId);
    }

    public boolean isAnythingActive() {
        if (!running.isEmpty()) return true;
        for (DownloadItem item : items) {
            if (item.state == DownloadItem.State.LOADING) return true;
        }
        return false;
    }

    /** What is loading in this queue, in running order. */
    public List<DownloadItem> active(int queueId) {
        final List<DownloadItem> result = new ArrayList<>();
        for (int i = items.size() - 1; i >= 0; i--) {
            final DownloadItem item = items.get(i);
            if (item.queueId == queueId && item.state == DownloadItem.State.LOADING) result.add(item);
        }
        return result;
    }

    /**
     * Files come and go without a word to us, with the cleaner or on another page: asks the disk, then runs the action.
     * A lost one waits for the next start; a queue that is running now does not bring it back.
     */
    public void look(Collection<DownloadItem> list, Runnable then) {
        final List<DownloadItem> lost = new ArrayList<>(), found = new ArrayList<>();
        for (DownloadItem item : list) {
            if (item.state == DownloadItem.State.DONE) lost.add(item);
            else if (item.state != DownloadItem.State.LOADING) found.add(item);
        }
        NekoDb.queue.postRunnable(() -> {
            lost.removeIf(DownloadItem::isOnDisk);
            found.removeIf(item -> !item.isOnDisk());
            AndroidUtilities.runOnUIThread(() -> {
                for (DownloadItem item : lost) {
                    if (item.state != DownloadItem.State.DONE) continue;
                    item.state = DownloadItem.State.PAUSED;
                    item.loaded = 0;
                }
                for (DownloadItem item : found) {
                    if (item.state == DownloadItem.State.LOADING) continue;
                    item.state = DownloadItem.State.DONE;
                    item.loaded = item.total;
                }
                then.run();
                changed(false);
            });
        });
    }

    public void start(int queueId) {
        start(queueId, () -> {
        });
    }

    /** The action runs when the first files are loading, or when there is nothing to load. */
    void start(int queueId, Runnable then) {
        if (queue(queueId) == null || count(queueId, null) == 0) {
            then.run();
            return;
        }
        running.add(queueId);
        asking.add(queueId);
        saveRunning();
        look(items(queueId), () -> {
            asking.remove(queueId);
            for (DownloadItem item : items) {
                if (item.queueId == queueId && (item.state == DownloadItem.State.PAUSED || item.state == DownloadItem.State.FAILED)) {
                    item.state = DownloadItem.State.WAITING;
                    item.attempts = 0;
                }
            }
            pump(queueId);
            then.run();
        });
        changed(false);
    }

    /** Stops the queue and its files. What is on the phone already is kept and continued later. */
    public void stop(int queueId) {
        stop(queueId, active(queueId));
    }

    /** Ends only the run: files that the user has started himself go on. */
    public void stopRun(int queueId) {
        final List<DownloadItem> active = active(queueId);
        active.removeIf(item -> item.manual);
        stop(queueId, active);
    }

    private void stop(int queueId, List<DownloadItem> active) {
        final DownloadQueue q = queue(queueId);
        if (running.remove(queueId) && q != null) toast(R.string.NekoQueueStopped, q);
        saveRunning();
        for (DownloadItem item : active) {
            item.state = DownloadItem.State.WAITING;
            item.manual = false;
            item.clearSpeed();
        }
        cancel(active);
        changed(false);
    }

    /** All these files at once, each by itself: the run of their queue ends. */
    public void startItems(int queueId, Collection<DownloadItem> list) {
        final Set<DownloadItem> chosen = new HashSet<>(list);
        for (DownloadItem item : chosen) if (item.state == DownloadItem.State.LOADING) item.manual = true;
        stopRun(queueId);
        look(chosen, () -> {
            for (DownloadItem item : items) {
                if (!chosen.contains(item) || item.state == DownloadItem.State.DONE || item.state == DownloadItem.State.LOADING) continue;
                item.manual = true;
                item.attempts = 0;
                begin(item);
            }
        });
    }

    public void stopItems(Collection<DownloadItem> list) {
        final Set<Integer> touched = new HashSet<>();
        final List<DownloadItem> active = new ArrayList<>();
        for (DownloadItem item : new ArrayList<>(list)) {
            if (item.state != DownloadItem.State.LOADING && item.state != DownloadItem.State.WAITING) continue;
            if (item.state == DownloadItem.State.LOADING) active.add(item);
            item.state = DownloadItem.State.PAUSED;
            item.manual = false;
            item.clearSpeed();
            touched.add(item.queueId);
        }
        for (DownloadItem item : active) FileWait.stop(account, item.file.name);
        cancel(active);
        for (int id : touched) pump(id);
        changed(false);
    }

    /** After their states have changed: what is held for a queue is not stopped. */
    private void cancel(Collection<DownloadItem> list) {
        hold();
        for (DownloadItem item : list) item.cancel(account);
    }

    private void hold() {
        final Set<String> names = new HashSet<>();
        for (DownloadItem item : items) if (item.state == DownloadItem.State.LOADING) names.add(item.file.name);
        held = names;
    }

    /** On any thread. */
    static boolean keeps(int account, String name) {
        return instances[account] != null && instances[account].held.contains(name);
    }

    /** The user has stopped it on another page. */
    static void stopLoading(int account, String name) {
        if (!keeps(account, name)) return;
        final List<DownloadItem> stopped = new ArrayList<>(instances[account].items);
        stopped.removeIf(item -> item.state != DownloadItem.State.LOADING || !name.equals(item.file.name));
        instances[account].stopItems(stopped);
    }

    /** Fills the free places of a running queue; ends the run when nothing is left. */
    private void pump(int queueId) {
        final DownloadQueue q = queue(queueId);
        if (q == null || !running.contains(queueId) || asking.contains(queueId)) return;
        int active = 0;
        boolean waiting = false, byHand = false;
        for (DownloadItem item : items) {
            if (item.queueId != queueId || item.state != DownloadItem.State.LOADING) continue;
            if (item.manual) byHand = true;
            else active++;
        }
        // the file added last is loaded first
        final List<DownloadItem> order = new ArrayList<>(items);
        Collections.reverse(order);
        for (DownloadItem item : order) {
            if (item.queueId != queueId || item.state != DownloadItem.State.WAITING) continue;
            if (active >= q.parallel) {
                waiting = true;
                break;
            }
            active++;
            begin(item);
        }
        if (active == 0 && !waiting && !byHand) {
            running.remove(queueId);
            saveRunning();
            toast(R.string.NekoQueueCompleted, q);
        }
    }

    private static void toast(int text, DownloadQueue q) {
        Toast.makeText(ApplicationLoader.applicationContext, formatString(text, q.title()), Toast.LENGTH_LONG).show();
    }

    private void begin(DownloadItem item) {
        item.state = DownloadItem.State.LOADING;
        item.clearSpeed();
        check(item, () -> item.file.load(FileLoader.PRIORITY_NORMAL));
    }

    /** Asks the disk whether it is there. What the user has done with it meanwhile counts more than the answer. */
    private void check(DownloadItem item, Runnable missing) {
        final DownloadItem.State state = item.state;
        item.checking = true;
        NekoDb.queue.postRunnable(() -> {
            final boolean exists = item.isOnDisk();
            AndroidUtilities.runOnUIThread(() -> {
                item.checking = false;
                if (item.state != state) return;
                if (exists) finished(item);
                else missing.run();
            });
        });
    }

    private void finished(DownloadItem item) {
        item.state = DownloadItem.State.DONE;
        item.manual = false;
        item.loaded = item.total;
        item.message.mediaExists = true;
        item.clearSpeed();
        pump(item.queueId);
        changed(false);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.appDidLogout) loggedOut();
        if (items.isEmpty()) return;
        if (id == NotificationCenter.replaceMessagesObjects) {
            edited((List<MessageObject>) args[1]);
            return;
        }
        if (id == NotificationCenter.didUpdateConnectionState) {
            for (int queueId : new ArrayList<>(running)) pump(queueId);
            changed(false);
            return;
        }
        if (!(args[0] instanceof String)) return;
        final String name = (String) args[0];
        for (DownloadItem item : new ArrayList<>(items)) {
            if (!item.file.name.equals(name)) continue;
            if (id == NotificationCenter.fileLoadProgressChanged) {
                if (item.state == DownloadItem.State.DONE) continue;
                if (item.state != DownloadItem.State.LOADING) {
                    // loaded to be saved or sent, or a late word about a load that was stopped
                    if (FileWait.keeps(account, name) || !item.file.isLoading()) continue;
                    // started from the chat
                    item.state = DownloadItem.State.LOADING;
                    item.manual = true;
                    changed(false);
                }
                item.progress((Long) args[1], (Long) args[2]);
                changed(true);
            } else if (id == NotificationCenter.fileLoaded) {
                if (item.state == DownloadItem.State.DONE) continue;
                if (args.length > 1 && args[1] instanceof File) item.file.loaded = (File) args[1];
                // a file that was deleted while it was loading is reported as well
                check(item, () -> {
                    if (item.state == DownloadItem.State.LOADING) failed(item, LOST);
                });
            } else if (item.state == DownloadItem.State.LOADING && (Integer) args[1] != STOPPED) {
                failed(item, (Integer) args[1]);
            }
        }
    }

    private void failed(DownloadItem item, int why) {
        item.clearSpeed();
        if (why == NO_SPACE || ++item.attempts >= MAX_ATTEMPTS) {
            item.state = DownloadItem.State.FAILED;
            item.manual = false;
        } else {
            // keeps its place while it waits for the next try
            AndroidUtilities.runOnUIThread(() -> {
                if (item.state == DownloadItem.State.LOADING && items.contains(item)) begin(item);
            }, 3000L * item.attempts);
            return;
        }
        pump(item.queueId);
        changed(false);
    }

    /** The cleaner stops every load, without a word about one that only waited for its turn: they begin again when it has deleted what it wanted. */
    public static void loadsStopped(int account) {
        final Downloads d = instances[account];
        if (d != null) AndroidUtilities.runOnUIThread(() -> {
            for (DownloadItem item : new ArrayList<>(d.items)) {
                if (item.state == DownloadItem.State.LOADING && !item.checking && !item.file.isLoading()) d.begin(item);
            }
        }, 3000);
    }

    /** Without an account no file comes and no error either. */
    private void loggedOut() {
        prefs().edit().remove(RUNNING + userId).apply();
        running.clear();
        stopItems(items);
        items.clear();
        userId = -1;
    }

    // endregion

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void changed(boolean onlyProgress) {
        if (!onlyProgress) hold();
        for (Listener l : new ArrayList<>(listeners)) l.onDownloadsChanged(onlyProgress);
        DownloadService.update(account);
    }
}
