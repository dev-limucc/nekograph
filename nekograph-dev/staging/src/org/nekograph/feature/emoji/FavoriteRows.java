package org.nekograph.feature.emoji;

import android.os.SystemClock;
import android.view.ViewConfiguration;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** The favourites in one list of emojis: a header and one cell each, before the recently used ones. */
public final class FavoriteRows {

    private final Runnable reload;
    private List<String> emojis = Collections.emptyList();
    public int header = -1, recentHeader = -1;
    private long since;
    private int color;

    public FavoriteRows(Runnable reload) {
        this.reload = reload;
        FavoriteEmojis.lists.add(this);
    }

    void reload() {
        reload.run();
    }

    /** headed: the header of the recent ones is already counted; it moves behind the favourites. */
    public int add(int count, boolean headed, boolean recent, boolean animated, List<Integer> hashes) {
        final boolean on = FavoriteEmojis.shown.on();
        if (headed) {
            count--;
            hashes.remove(hashes.size() - 1);
        }
        emojis = on ? FavoriteEmojis.all() : Collections.emptyList();
        if (!animated) emojis.removeIf(FavoriteEmojis::isAnimated);
        header = emojis.isEmpty() ? -1 : count;
        if (header >= 0) {
            hashes.add(Objects.hash(43245, -2));
            for (String emoji : emojis) hashes.add(Objects.hash(-43264, emoji));
        }
        count += rows();
        recentHeader = recent && (headed || on) ? count++ : -1;
        if (recentHeader >= 0) hashes.add(929132);
        return count;
    }

    public int rows() {
        return emojis.isEmpty() ? 0 : emojis.size() + 1;
    }

    public String at(int position) {
        return emojis.get(position - header - 1);
    }

    public boolean contains(int position) {
        return header >= 0 && position < header + rows();
    }

    /** Where the list stands after a tap on the tab of the favourites or of the recent ones. */
    public int start(boolean favorites, int top) {
        return favorites || header < 0 ? top : header + rows();
    }

    public void press(int color) {
        since = SystemClock.elapsedRealtime();
        this.color = color;
    }

    public void move(int color) {
        if (color != this.color) press(color);
    }

    /** The finger rested on one skin colour. */
    public boolean held() {
        return FavoriteEmojis.shown.on() && SystemClock.elapsedRealtime() - since > ViewConfiguration.getLongPressTimeout();
    }
}
