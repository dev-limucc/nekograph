package org.nekograph.feature.select;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.view.ViewGroup;

import org.nekograph.feature.download.DownloadAdder;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.forward.ForwardMenu;
import org.nekograph.feature.links.LinkExtractor;
import org.nekograph.feature.message.MessageDetailsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Selecting in lists other than a chat: chat list, topics, proxies, shared media, search. */
public final class ListSelection {

    public static final int BETWEEN = 9430, ALL = 9431;
    public static final int MORE = 9432, DOWNLOAD = 9434, DETAILS = 9438;
    private static final int SAVE = 9433, LINK = 9435, COPY = 9436, TRANSLATE = 9437;
    /** The marks of official icons. */
    public static final int DELETE = 9439, FORWARD = 9449;
    private static Runnable later;

    private ListSelection() {
    }

    // region icons

    public static void icons(ActionBarMenu bar, List<View> views) {
        final View between = mark(bar.addItemWithWidth(BETWEEN, R.drawable.neko_between, dp(44), getString(R.string.NekoSelectBetween)), BETWEEN);
        between.setVisibility(View.GONE);
        final View all = bar.addItemWithWidth(ALL, R.drawable.neko_select_all, dp(44), getString(R.string.NekoSelectAll));
        if (views == null) return;
        views.add(between);
        views.add(all);
    }

    public static void icons(SimpleActionBarMenu bar) {
        between(bar);
        all(bar);
    }

    public static void between(SimpleActionBarMenu bar) {
        final View between = mark(bar.addItemWithWidth(BETWEEN, R.drawable.neko_between, dp(48)), BETWEEN);
        between.setContentDescription(getString(R.string.NekoSelectBetween));
        between.setVisibility(View.GONE);
    }

    public static void all(SimpleActionBarMenu bar) {
        bar.addItemWithWidth(ALL, R.drawable.neko_select_all, dp(48)).setContentDescription(getString(R.string.NekoSelectAll));
    }

    /** The order of topics and proxies: "Select all" before "Select between". */
    public static void allFirst(ViewGroup bar) {
        find(bar, BETWEEN).bringToFront();
    }

    /** Remembers which of our icons it is; the official tag of an item is its id in some bars only. */
    public static <T extends View> T mark(T icon, int id) {
        icon.setTag(R.id.neko_icon, id);
        return icon;
    }

    static View find(ViewGroup bar, int id) {
        for (int i = 0; bar != null && i < bar.getChildCount(); i++) {
            final Object tag = bar.getChildAt(i).getTag(R.id.neko_icon);
            if (tag instanceof Integer && (Integer) tag == id) return bar.getChildAt(i);
        }
        return null;
    }

    public static void count(ViewGroup bar, int count) {
        show(bar, BETWEEN, count > 1);
        show(bar, DETAILS, count == 1);
    }

    private static void show(ViewGroup bar, int id, boolean shown) {
        final View icon = find(bar, id);
        if (icon != null) icon.setVisibility(shown ? View.VISIBLE : View.GONE);
    }

    // endregion

    /** True when the click was one of ours. */
    public static <T> boolean click(int id, List<? extends T> list, Utilities.CallbackReturn<T, Boolean> selected, Utilities.Callback<T> select) {
        if (id == BETWEEN) Between.select(list, selected, select);
        else if (id == ALL) Between.all(list, selected, select);
        else return false;
        return true;
    }

    // region messages

    public static void dots(ActionBarMenuItem item) {
        mark(item, MORE);
        Hold.on(item.addSubItem(SAVE, R.drawable.msg_download, getString(R.string.SaveToDownloads)));
        item.addSubItem(DOWNLOAD, R.drawable.neko_download_manager, getString(R.string.NekoDmAdd));
        item.addSubItem(LINK, R.drawable.msg_link, getString(R.string.CopyLink));
        Hold.on(item.addSubItem(COPY, R.drawable.msg_copy, getString(R.string.Copy)));
        item.addSubItem(TRANSLATE, R.drawable.msg_translate, getString(R.string.TranslateMessage));
    }

    /** The three dots follow when the last of many was selected: whether something can be saved is asked for every message. */
    public static void changed(BaseFragment page, ViewGroup bar, List<MessageObject> selected) {
        final List<MessageObject> messages = hasStories(selected) ? new ArrayList<>() : selected;
        count(bar, messages.size());
        show(bar, FORWARD, !MessageActions.isSecret(messages));
        final View delete = find(bar, DELETE);
        // with no file there the hold becomes a tap
        if (delete != null) delete.setOnLongClickListener(v -> MessageActions.deleteFiles(page, messages));
        if (later != null) AndroidUtilities.cancelRunOnUIThread(later);
        AndroidUtilities.runOnUIThread(later = () -> {
            later = null;
            show(page, bar, messages);
        });
    }

    private static boolean hasStories(List<MessageObject> messages) {
        for (MessageObject m : messages) if (m.storyItem != null || m.messageOwner == null) return true;
        return false;
    }

    /** The queue is an icon of its own in the search and an entry of the three dots elsewhere. */
    private static void show(BaseFragment page, ViewGroup bar, List<MessageObject> messages) {
        final boolean add = DownloadAdder.canAddAny(messages), icon = find(bar, DOWNLOAD) != null;
        if (icon) show(bar, DOWNLOAD, add);
        final View found = find(bar, MORE);
        if (!(found instanceof ActionBarMenuItem)) return;
        final ActionBarMenuItem more = (ActionBarMenuItem) found;
        final boolean open = !MessageActions.isProtected(page, messages);
        final boolean text = MessageActions.text(messages).length() > 0, translate = text && !MessageActions.isSecret(messages);
        final boolean save = open && MessageActions.canSave(messages), link = MessageActions.hasLinks(page, messages);
        more.setSubItemShown(SAVE, save);
        more.setSubItemShown(DOWNLOAD, add && !icon);
        more.setSubItemShown(LINK, link);
        more.setSubItemShown(COPY, open && text);
        more.setSubItemShown(TRANSLATE, translate);
        more.setVisibility(save || add && !icon || link || open && text || translate ? View.VISIBLE : View.GONE);
    }

    public static boolean isOurs(int id) {
        return id >= BETWEEN && id <= DETAILS || ForwardMenu.has(id);
    }

    public static boolean messageClick(BaseFragment page, int id, Iterable<MessageObject> selected, Runnable close) {
        final boolean forward = ForwardMenu.has(id);
        if (!forward && (id < SAVE || id > DETAILS)) return id == MORE;
        final ArrayList<MessageObject> messages = new ArrayList<>();
        for (MessageObject m : selected) messages.add(m);
        if (messages.isEmpty()) return true; // the bar is on its way out
        messages.sort(Comparator.comparingInt((MessageObject m) -> m.messageOwner.date).thenComparingInt(MessageObject::getId));
        if (Hold.now() && id == COPY) {
            LinkExtractor.show(page, messages);
            return true;
        }
        if (forward) {
            ForwardMenu.click(page, id, messages, close);
            return true;
        }
        close.run();
        switch (id) {
            case SAVE:
                if (Hold.now() && messages.size() == 1) MessageActions.saveAs(page, messages.get(0), FileSave.Place.DOWNLOADS);
                else MessageActions.saveToDownloads(messages);
                break;
            case DOWNLOAD:
                DownloadAdder.add(page, messages);
                break;
            case LINK:
                MessageActions.copyLinks(page, messages, 0);
                break;
            case COPY:
                MessageActions.copyText(page, messages);
                break;
            case TRANSLATE:
                MessageActions.translate(page, messages);
                break;
            case DETAILS:
                page.presentFragment(new MessageDetailsActivity(messages.get(0), null));
                break;
        }
        return true;
    }

    // endregion
}
