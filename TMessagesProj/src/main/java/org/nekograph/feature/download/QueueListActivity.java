package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.telegram.messenger.R;

import java.util.List;

/** "Download queues". */
public final class QueueListActivity extends ManagePage<DownloadQueue> implements Downloads.Listener {

    @Override
    public boolean onFragmentCreate() {
        Downloads.get(currentAccount).addListener(this);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        Downloads.get(currentAccount).removeListener(this);
        super.onFragmentDestroy();
    }

    @Override
    public void onDownloadsChanged(boolean onlyProgress) {
        if (!onlyProgress && list != null && list.getScrollState() != RecyclerView.SCROLL_STATE_DRAGGING) refresh();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoDmQueues);
    }

    @Override
    protected int infoText() {
        return R.string.NekoDmQueuesInfo;
    }

    @Override
    protected List<DownloadQueue> rows() {
        return Downloads.queues();
    }

    @Override
    protected void saveOrder() {
        Downloads.saveQueueOrder();
    }

    @Override
    protected void bind(ManageCell cell, DownloadQueue q, boolean divider) {
        final boolean main = q.id == Downloads.defaultQueue();
        cell.set(0, q.title(), formatString(R.string.NekoDmDownloads, Downloads.get(currentAccount).visible(q.id).size()), main ? R.drawable.msg_mini_closefriends : 0,
                getString(R.string.NekoDmDefault), q.id != DownloadQueue.MAIN, divider);
    }

    @Override
    protected void onTap(DownloadQueue q) {
        presentFragment(new QueuePage(q.id), true);
    }

    @Override
    protected void onGear(DownloadQueue q, View anchor) {
        if (q.id == Downloads.defaultQueue()) {
            presentFragment(new QueueSettingsActivity(q));
            return;
        }
        new Choices()
                .add(getString(R.string.NekoDmQueueSetting), () -> presentFragment(new QueueSettingsActivity(q)))
                .add(getString(R.string.NekoDmSetDefault), () -> Downloads.setDefaultQueue(q.id))
                .show(this, q.title());
    }

    @Override
    protected void onBin(DownloadQueue q) {
        Ask.confirm(this, getString(R.string.NekoDmRemoveQueue), getString(R.string.NekoDmRemoveQueueInfo), getString(R.string.OK), false, () -> Downloads.deleteQueue(q));
    }

    @Override
    protected void onAdd(View anchor) {
        Downloads.get(currentAccount).whenLoaded(() -> {
            if (Downloads.createQueue() != null) scrollToEnd();
        });
    }
}
