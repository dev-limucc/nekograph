package org.nekograph.feature.download;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.nekograph.core.Peers;
import org.nekograph.design.Ask;
import org.nekograph.design.glass.GlassRim;
import org.nekograph.feature.multichat.MultiChatPage;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.ChatActivityTopPanelLayout;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Download Manager: the files of one queue as a chat. */
public final class QueuePage extends MultiChatPage implements Downloads.Listener {

    private static final int DOTS = 1001, QUEUES = 1002, START = 1003, STOP = 1004, START_ALL = 1005, STOP_ALL = 1006, DELETE_DONE = 1007, DELETE_ALL = 1008, SETTING = 1009;
    private static final int START_SELECTED = 1050, STOP_SELECTED = 1051;

    private int queueId;
    private boolean queuesLoaded;
    /** As far from the edge of the bar on every side. */
    private static final int BAR_ICON = 44;
    private TextView strip, barText;
    private ImageView barIcon;
    private FrameLayout barView;
    private int barIconShown;
    private boolean resumed;
    private final Runnable tick = this::refresh;
    /** What the page has got, each with its place at that time: after a move it belongs to the end. */
    private final Map<DownloadItem, Long> handed = new HashMap<>();

    public QueuePage(int queueId) {
        this.queueId = queueId;
    }

    // region list

    private Downloads downloads() {
        return Downloads.get(currentAccount);
    }

    private List<DownloadItem> visible() {
        return downloads().visible(queueId);
    }

    @Override
    protected List<MessageObject> pageMessages() {
        final List<MessageObject> result = new ArrayList<>();
        for (DownloadItem item : visible()) {
            handed.put(item, item.position);
            result.add(item.message);
        }
        return result;
    }

    @Override
    protected int pageDate(int index, MessageObject message) {
        final DownloadItem item = downloads().find(message.getDialogId(), message.getRealId());
        return item == null || item.added == 0 ? message.messageOwner.date : item.added;
    }

    @Override
    public MessageObject original(MessageObject shown) {
        final DownloadItem item = downloads().find(shown.getDialogId(), shown.getRealId());
        return item == null ? null : item.message;
    }

    /** The page may open before the queues are read, and before the chats are in memory; a link may name a queue that is gone. */
    @Override
    protected void whenReady(Runnable action) {
        downloads().whenLoaded(() -> {
            queuesLoaded = true;
            if (Downloads.queue(queueId) == null) queueId = DownloadQueue.MAIN;
            refresh();
            final Set<Long> chats = new HashSet<>();
            final List<TLRPC.Message> inside = new ArrayList<>();
            for (DownloadItem item : visible()) {
                chats.add(item.dialogId);
                inside.add(item.message.messageOwner);
            }
            Peers.load(currentAccount, chats, inside, action);
        });
    }

    @Override
    protected boolean canQueue() {
        return false;
    }

    private List<DownloadItem> items(List<MessageObject> shown) {
        final List<DownloadItem> result = new ArrayList<>();
        for (MessageObject m : shown) {
            final DownloadItem item = downloads().find(m.getDialogId(), m.getRealId());
            if (item != null && item.queueId == queueId) result.add(item);
        }
        return result;
    }

    @Override
    protected MultiChatPage again() {
        return new QueuePage(queueId);
    }

    @Override
    public boolean onFragmentCreate() {
        downloads().addListener(this);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        downloads().removeListener(this);
        AndroidUtilities.cancelRunOnUIThread(tick);
        super.onFragmentDestroy();
    }

    @Override
    public void onResume() {
        super.onResume();
        resumed = true;
        AndroidUtilities.runOnUIThread(this::checkList);
        refresh();
        downloads().whenLoaded(this::look);
    }

    @Override
    public void onBecomeFullyVisible() {
        super.onBecomeFullyVisible();
        AndroidUtilities.runOnUIThread(this::checkList);
    }

    @Override
    public void onPause() {
        super.onPause();
        resumed = false;
        AndroidUtilities.cancelRunOnUIThread(tick);
    }

    @Override
    public void onDownloadsChanged(boolean onlyProgress) {
        if (!onlyProgress) checkList();
        refresh();
    }

    /** Telegram resumes a page in the middle of the way to it: it cannot close or open anew there. */
    private boolean isAtRest() {
        final INavigationLayout layout = getParentLayout();
        return resumed && layout != null && layout.getLastFragment() == this && !layout.isTransitionAnimationInProgress() && !layout.isSwipeInProgress();
    }

    /** Files may leave or enter the queue from anywhere, also while this page is behind another one. */
    private void checkList() {
        if (list == null || !queuesLoaded || !isAtRest()) return;
        if (Downloads.queue(queueId) == null) {
            finishFragment();
            return;
        }
        final Set<DownloadItem> visible = new HashSet<>(visible());
        handed.keySet().retainAll(visible);
        for (DownloadItem item : visible) {
            if (!loaded || Long.valueOf(item.position).equals(handed.get(item))) continue;
            loaded = false;
            reopen();
            return;
        }
        final List<MessageObject> gone = new ArrayList<>();
        for (MessageObject m : messages) {
            if (m.messageOwner.realId == 0) continue; // a date
            final DownloadItem item = downloads().find(m.getDialogId(), m.getRealId());
            if (!visible.contains(item)) gone.add(m);
            // the bubbles on the screen see it by themselves
            else if (item.state == DownloadItem.State.DONE) tell(m, true);
        }
        removeShown(gone);
    }

    /** The files may have changed while nobody has looked. */
    private void look() {
        downloads().look(downloads().items(queueId), () -> {
            boolean changed = false;
            for (MessageObject m : shown()) {
                final DownloadItem item = downloads().find(m.getDialogId(), m.getRealId());
                if (item != null && item.state != DownloadItem.State.LOADING) changed |= tell(m, item.state == DownloadItem.State.DONE);
            }
            if (changed) redraw();
        });
    }

    /** A bubble is a copy: it does not learn from its message that the file has come or gone. */
    private static boolean tell(MessageObject bubble, boolean onPhone) {
        if (DownloadItem.isMissing(bubble) != onPhone) return false;
        bubble.mediaExists = onPhone;
        bubble.attachPathExists = false;
        bubble.updateQualitiesCached(true);
        return true;
    }

    private boolean loaded;

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        super.didReceivedNotification(id, account, args);
        if (id == org.telegram.messenger.NotificationCenter.messagesDidLoad && args.length > 10 && (Integer) args[10] == classGuid) {
            loaded = true;
            AndroidUtilities.runOnUIThread(this::checkList);
        }
    }

    // endregion
    // region header, strip, bottom bar

    @Override
    protected boolean hasProxyButton() {
        return true;
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoDm);
    }

    @Override
    protected void onPageCreated(Context context, ChatActivityTopPanelLayout top) {
        setAvatar(R.drawable.msg_download);
        avatarContainer.hideSubtitle();

        final ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(QUEUES, R.drawable.neko_queue).setContentDescription(getString(R.string.NekoDmQueues));
        final ActionBarMenuItem dots = menu.addItem(DOTS, R.drawable.ic_ab_other);
        dots.setContentDescription(getString(R.string.AccDescrMoreOptions));
        dots.addSubItem(START, R.drawable.neko_start, getString(R.string.NekoDmStart));
        dots.addSubItem(STOP, R.drawable.neko_stop, getString(R.string.NekoDmStop));
        dots.addSubItem(START_ALL, R.drawable.neko_start, getString(R.string.NekoDmStartAll));
        dots.addSubItem(STOP_ALL, R.drawable.neko_stop, getString(R.string.NekoDmStopAll));
        dots.addSubItem(DELETE_DONE, R.drawable.msg_delete, getString(R.string.NekoDmDeleteDownloaded));
        dots.addSubItem(DELETE_ALL, R.drawable.neko_delete_all, getString(R.string.NekoDmDeleteAll));
        dots.addSubItem(SETTING, R.drawable.msg_settings, getString(R.string.NekoDmQueueSetting));

        strip = new TextView(context);
        strip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        strip.setTypeface(AndroidUtilities.bold());
        ThemeBind.textColor(strip, Theme.key_chat_topPanelTitle, getResourceProvider());
        strip.setGravity(Gravity.CENTER);
        strip.setSingleLine();
        strip.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        strip.setPadding(dp(14), 0, dp(14), 0);
        if (top != null) {
            top.addView(strip, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 36));
            top.setPriority(strip, 9);
            top.setViewVisible(strip, true, false);
        }
        refresh();
    }

    @Override
    protected void onBarCreated(FrameLayout bar) {
        barView = bar;
        bar.getLayoutParams().height = dp(BAR_HEIGHT);
        barIcon = new ImageView(getContext());
        barIconShown = 0;
        barIcon.setScaleType(ImageView.ScaleType.CENTER);
        barIcon.setBackground(Theme.createCircleDrawable(dp(BAR_ICON), 0xFFFFFFFF));
        ThemeBind.drawableColorFilter(barIcon, barIcon.getBackground(), Theme.key_windowBackgroundWhiteBlackText, getResourceProvider(), PorterDuff.Mode.SRC_IN);
        ThemeBind.colorFilter(barIcon, Theme.key_windowBackgroundWhite, getResourceProvider(), PorterDuff.Mode.SRC_IN);
        bar.addView(barIcon, LayoutHelper.createFrame(BAR_ICON, BAR_ICON, Gravity.LEFT | Gravity.CENTER_VERTICAL, (BAR_HEIGHT - BAR_ICON) / 2f, 0, 0, 0));
        barText = new TextView(getContext());
        barText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        ThemeBind.textColor(barText, Theme.key_windowBackgroundWhiteBlackText, getResourceProvider());
        barText.setGravity(Gravity.CENTER);
        barText.setMaxLines(2);
        barText.setEllipsize(TextUtils.TruncateAt.END);
        bar.addView(barText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.LEFT | Gravity.TOP, BAR_HEIGHT + 4, 0, 20, 0));
        bar.setOnClickListener(v -> {
            final QueueStatus status = QueueStatus.shown(downloads(), queueId);
            if (status.running) downloads().stop(queueId);
            else downloads().start(queueId);
        });
    }

    private void refresh() {
        AndroidUtilities.cancelRunOnUIThread(tick);
        final DownloadQueue q = Downloads.queue(queueId);
        if (q == null || barText == null) return;
        final QueueStatus status = QueueStatus.shown(downloads(), queueId);
        if (strip != null) strip.setText(status.strip(q));
        GlassRim.bar(barView, barIcon);
        barText.setText(status.bar());
        barView.setContentDescription(status.bar());
        barView.setEnabled(status.total > 0);
        final int icon = status.total == 0 ? R.drawable.msg_round_file_s : status.running ? R.drawable.msg_round_cancel_m : R.drawable.msg_round_load_m;
        if (icon != barIconShown) {
            barIconShown = icon;
            AndroidUtilities.updateImageViewImageAnimated(barIcon, icon);
        }
        if (resumed && status.active > 1) AndroidUtilities.runOnUIThread(tick, QueueStatus.ROTATION);
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        refresh();
    }

    @Override
    protected void onEmptyViewCreated(FrameLayout container) {
        addEmptyText(container, R.string.NekoDmEmpty);
    }

    // endregion
    // region selection

    @Override
    protected void addSelectionIcons(ActionBarMenu bar, List<View> views) {
        icon(bar, views, START_SELECTED, R.drawable.neko_start, R.string.NekoDmStartSelected);
        icon(bar, views, STOP_SELECTED, R.drawable.neko_stop, R.string.NekoDmStopSelected);
    }

    /** A long list takes a moment to be read. */
    @Override
    protected boolean onIconClick(int id) {
        if (queuesLoaded || id < START || id > SETTING) return click(id);
        downloads().whenLoaded(() -> {
            if (getParentActivity() != null) click(id);
        });
        return true;
    }

    private boolean click(int id) {
        final List<MessageObject> selected = selected();
        switch (id) {
            case QUEUES:
                presentFragment(new QueueListActivity());
                return true;
            case DOTS:
                return true;
            case START:
                downloads().start(queueId);
                return true;
            case STOP:
                downloads().stop(queueId);
                return true;
            case START_ALL:
                downloads().startItems(queueId, visible());
                return true;
            case STOP_ALL:
                downloads().stop(queueId);
                downloads().stopItems(visible());
                return true;
            case DELETE_DONE:
                confirmDelete(R.string.NekoDmDeleteDownloaded, () -> {
                    final List<DownloadItem> done = visible();
                    done.removeIf(item -> item.state != DownloadItem.State.DONE);
                    downloads().remove(done, true, false);
                });
                return true;
            case DELETE_ALL:
                confirmDelete(R.string.NekoDmDeleteAll, () -> downloads().remove(visible(), true, false));
                return true;
            case SETTING:
                presentFragment(new QueueSettingsActivity(Downloads.queue(queueId)));
                return true;
            case START_SELECTED:
                clearSelectionMode();
                downloads().startItems(queueId, items(selected));
                return true;
            case STOP_SELECTED:
                clearSelectionMode();
                downloads().stopRun(queueId);
                downloads().stopItems(items(selected));
                return true;
        }
        return super.onIconClick(id);
    }

    private void confirmDelete(int title, Runnable action) {
        if (visible().isEmpty()) return;
        Ask.confirm(this, getString(title), getString(R.string.NekoDmSure), getString(R.string.OK), false, () -> {
            downloads().stopRun(queueId);
            action.run();
        });
    }

    /** Nothing ticked: only out of the queue. The Telegram message always stays. */
    @Override
    protected void delete(List<MessageObject> shown) {
        boolean onDisk = false;
        for (MessageObject m : shown) onDisk |= !DownloadItem.isMissing(m);
        Ask.choose(this, getString(R.string.NekoDmDelete), getString(R.string.NekoDmSure), box -> {
            clearSelectionMode();
            downloads().stopRun(queueId);
            downloads().remove(items(shown), box != 1, box >= 0);
            if (box == 1) look();
        }, onDisk ? new int[]{R.string.NekoDmDeleteFile, R.string.NekoDmDeleteOnlyFile} : new int[0]);
    }

    // endregion
}
