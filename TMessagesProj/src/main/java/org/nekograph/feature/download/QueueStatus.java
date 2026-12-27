package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.os.SystemClock;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

import java.util.Collections;
import java.util.List;

/** The numbers and texts of one queue, the same for the page and the notification. */
public final class QueueStatus {

    /** With several active files the shown one changes this often. */
    public static final int ROTATION = 3000;

    public final int total, done, active;
    public final long size, doneSize;
    public final boolean running;
    /** Place of the shown file in the running order, from 1; 0 = nothing is loading yet. */
    public final int place;
    public final int percent;
    private final DownloadItem shown;

    /** What the page shows: only the files that it may list. */
    public static QueueStatus shown(Downloads downloads, int queueId) {
        return new QueueStatus(downloads, queueId, downloads.visible(queueId));
    }

    /** What the notification shows: all files, without a name. */
    public static QueueStatus all(Downloads downloads, int queueId) {
        return new QueueStatus(downloads, queueId, downloads.items(queueId));
    }

    private QueueStatus(Downloads downloads, int queueId, List<DownloadItem> items) {
        int done = 0;
        long size = 0, doneSize = 0;
        for (DownloadItem item : items) {
            size += item.total;
            if (item.state == DownloadItem.State.DONE) {
                done++;
                doneSize += item.total;
            }
        }
        this.done = done;
        this.size = size;
        this.doneSize = doneSize;
        total = items.size();
        final List<DownloadItem> loading = downloads.active(queueId);
        loading.retainAll(items);
        active = loading.size();
        running = downloads.isRunning(queueId) || active > 0;
        shown = active == 0 ? null : loading.get((int) (SystemClock.elapsedRealtime() / ROTATION % active));
        Collections.reverse(items);
        place = shown == null ? 0 : items.indexOf(shown) + 1;
        percent = shown == null || shown.total <= 0 ? 0 : (int) Math.min(100, shown.loaded * 100 / shown.total);
    }

    /** The pill under the header. */
    public String strip(DownloadQueue q) {
        return formatString(R.string.NekoDmStrip, q.title(), total, done);
    }

    /** The bar at the bottom. */
    public String bar() {
        if (total == 0) return getString(R.string.NekoDmBarEmpty);
        if (!running) return formatString(R.string.NekoDmBarStart, AndroidUtilities.formatFileSize(size), AndroidUtilities.formatFileSize(doneSize));
        if (shown == null) return getString(R.string.Loading);
        return formatString(R.string.NekoDmBarRunning, place, total, active, percent + "%", AndroidUtilities.formatFileSize(shown.loaded), AndroidUtilities.formatFileSize(shown.total));
    }

    public String notification() {
        if (shown == null) return getString(R.string.Loading);
        return formatString(R.string.NekoDmNotification, active, place, total, percent + "%", AndroidUtilities.formatFileSize(shown.loaded), AndroidUtilities.formatFileSize(shown.total));
    }

    public boolean isLoading() {
        return shown == null;
    }
}
