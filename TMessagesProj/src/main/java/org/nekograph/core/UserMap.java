package org.nekograph.core;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.IntConsumer;

/** A small table kept in memory. By user id, so a new login in the same slot starts empty. */
public final class UserMap<K, V> {

    public interface Loader<K, V> {
        /** On the database thread. What is in the map already was set meanwhile and is newer. */
        void load(long user, ConcurrentMap<K, V> into) throws Exception;
    }

    private final Map<Long, ConcurrentMap<K, V>> users = new HashMap<>();
    private final Set<IntConsumer> listeners = new HashSet<>();
    private final Loader<K, V> loader;

    public UserMap(Loader<K, V> loader) {
        this.loader = loader;
    }

    /** Called on the main thread with the account that has changed. */
    public void listen(IntConsumer listener) {
        listeners.add(listener);
    }

    public void unlisten(IntConsumer listener) {
        listeners.remove(listener);
    }

    public void tell(int account) {
        for (IntConsumer l : new HashSet<>(listeners)) l.accept(account);
    }

    /** Not as a ConcurrentHashMap: the phone's copy of that class has no keySet() of its own type, and the call would end the app. */
    public ConcurrentMap<K, V> of(int account) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        synchronized (users) {
            final ConcurrentMap<K, V> old = users.get(user);
            if (old != null) return old;
            final ConcurrentMap<K, V> map = new ConcurrentHashMap<>();
            users.put(user, map);
            NekoDb.queue.postRunnable(() -> {
                try {
                    loader.load(user, map);
                } catch (Exception e) {
                    FileLog.e(e);
                }
                if (!map.isEmpty()) AndroidUtilities.runOnUIThread(() -> tell(account));
            });
            return map;
        }
    }
}
