package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.List;

/** Puts messages into a queue from any screen, with one clear answer to the user. */
public final class DownloadAdder {

    /** One by one a queue takes this many; many at once are not limited. */
    private static final int MAX_FOR_SINGLE = 500;

    private DownloadAdder() {
    }

    public static boolean canAddAny(Iterable<MessageObject> messages) {
        for (MessageObject m : messages) {
            if (DownloadItem.canAdd(m) && DownloadItem.isMissing(m)) return true;
        }
        return false;
    }

    public static void add(BaseFragment fragment, Iterable<MessageObject> messages) {
        final List<MessageObject> files = new ArrayList<>();
        int asked = 0;
        for (MessageObject m : messages) {
            asked++;
            if (DownloadItem.canAdd(m) && DownloadItem.isMissing(m)) files.add(m);
        }
        if (files.isEmpty()) {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.error, getString(R.string.NekoDmNothingAdded)).show();
            return;
        }
        files.sort((a, b) -> a.messageOwner.date != b.messageOwner.date ? a.messageOwner.date - b.messageOwner.date : a.getId() - b.getId());
        final boolean single = asked == 1;
        final Downloads downloads = Downloads.get(files.get(0).currentAccount);
        downloads.whenLoaded(() -> {
            if (fragment.getParentActivity() == null) return;
            if (Downloads.queues().size() > 1) pickQueue(fragment, queueId -> add(fragment, downloads, queueId, files, single));
            else add(fragment, downloads, DownloadQueue.MAIN, files, single);
        });
    }

    private static void pickQueue(BaseFragment fragment, Utilities.Callback<Integer> picked) {
        final List<DownloadQueue> queues = new ArrayList<>(Downloads.queues());
        final CharSequence[] names = new CharSequence[queues.size()];
        for (int i = 0; i < names.length; i++) names[i] = queues.get(i).title();
        fragment.showDialog(new BottomSheet.Builder(fragment.getParentActivity(), false, fragment.getResourceProvider())
                .setTitle(getString(R.string.NekoDmSelectQueue)).setItems(names, (d, i) -> picked.run(queues.get(i).id)).create());
    }

    private static void add(BaseFragment fragment, Downloads downloads, int queueId, List<MessageObject> files, boolean single) {
        final BulletinFactory factory = BulletinFactory.of(fragment);
        if (single && downloads.count(queueId, null) >= MAX_FOR_SINGLE) {
            factory.createSimpleBulletin(R.raw.error, getString(R.string.NekoDmQueueFull)).show();
            return;
        }
        final Downloads.AddResult result = downloads.add(queueId, files);
        if (single && result.added == 0) {
            factory.createSimpleBulletin(R.raw.error, getString(R.string.NekoDmExists)).show();
            return;
        }
        final String title = single ? getString(R.string.NekoDmAddedOne)
                : result.added == 0 ? getString(R.string.NekoDmNothingAdded) : formatString(R.string.NekoDmAddedMany, result.added);
        final List<String> more = new ArrayList<>();
        if (result.existing > 0) more.add(formatString(R.string.NekoDmExistMany, result.existing));
        if (Downloads.queues().size() == 1) more.add(getString(R.string.NekoDmAddQueueHint));
        final int icon = result.added == 0 ? R.raw.error : R.raw.contact_check;
        (more.isEmpty() ? factory.createSimpleBulletin(icon, title) : factory.createSimpleBulletin(icon, title, TextUtils.join("\n", more))).show();
    }
}
