package org.nekograph.feature.select;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.LayoutTransition;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.design.Notes;
import org.nekograph.feature.download.DownloadAdder;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.favorite.FavoriteMessages;
import org.nekograph.feature.forward.ForwardMenu;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.links.LinkExtractor;
import org.nekograph.feature.message.BlockedPeople;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The selection bar of a chat: "Select between" first, then the icons and the three dots in the order the user has chosen.
 * Official buttons stay in the bar, because the official code decides when they are shown. One that belongs into the three dots
 * or is hidden gets no width there; its entry in the three dots follows its visibility.
 */
public final class ChatSelection {

    public static final int BETWEEN = 403;
    private static final int COPY = 10, FORWARD = 11, DELETE = 12, MORE = 9410, DOWNLOAD = 9412, SHARE = 9413, LINK = 9414, SAVED = 9415, TRANSLATE = 9416, FAVORITE = 9417, SAVE = 9418;

    public static final ItemSet ITEMS = new ItemSet("selection", R.string.NekoSelectionItems, R.string.NekoZoneBar, R.string.NekoZoneMenu)
            .add("save", R.string.Save, R.drawable.msg_download)
            .add("edit", R.string.Edit, R.drawable.msg_edit)
            .add("tag", R.string.AccDescrTagMessage, R.drawable.menu_tag_edit)
            .add("copy", R.string.Copy, R.drawable.msg_copy)
            .add("sticker", R.string.NekoFavouriteSticker, R.drawable.msg_sticker)
            .add("forward", R.string.NekoFwdMenu, R.drawable.msg_forward)
            .add("forward_plain", R.string.Forward, R.drawable.msg_forward, false, null)
            .add("forward_quote", R.string.NekoFwdQuote, R.drawable.neko_forward_quote, false, null)
            .add("forward_special", R.string.NekoSf, R.drawable.neko_forward_special, false, null)
            .add("delete", R.string.Delete, R.drawable.msg_delete)
            .nextZone()
            .add("share", R.string.ShareFile, R.drawable.msg_shareout)
            .add("download", R.string.NekoDmAdd, R.drawable.neko_download_manager)
            .add("favorite", R.string.NekoFavoriteAdd, R.drawable.msg_fave)
            .add("saved", R.string.NekoSendToSaved, R.drawable.neko_cloud, false, null)
            .add("link", R.string.CopyLink, R.drawable.msg_link)
            .add("translate", R.string.TranslateMessage, R.drawable.msg_translate)
            .lock("edit", "copy", "delete");

    /** Ids of the official buttons; 69 is the official "Share" for one voice message, ours does more. */
    private static final Map<String, Integer> IDS = new LinkedHashMap<>();
    private static final int OFFICIAL_SHARE = 69;

    static {
        IDS.put("save", SAVE);
        IDS.put("tag", 28);
        IDS.put("edit", 23);
        IDS.put("copy", COPY);
        IDS.put("sticker", 22);
        IDS.put("forward", FORWARD);
        IDS.put("forward_plain", ForwardMenu.PLAIN);
        IDS.put("forward_quote", ForwardMenu.QUOTE);
        IDS.put("forward_special", ForwardMenu.SPECIAL);
        IDS.put("delete", DELETE);
        IDS.put("download", DOWNLOAD);
        IDS.put("share", SHARE);
        IDS.put("link", LINK);
        IDS.put("saved", SAVED);
        IDS.put("translate", TRANSLATE);
        IDS.put("favorite", FAVORITE);
    }

    private ChatSelection() {
    }

    /** The first icon after the number of selected messages. */
    public static void addBetween(ActionBarMenu bar, List<View> views) {
        final ActionBarMenuItem item = bar.addItemWithWidth(BETWEEN, R.drawable.neko_between, dp(44), getString(R.string.NekoSelectBetween));
        final View first = views.isEmpty() ? null : views.get(0);
        if (first != null) {
            final int at = bar.indexOfChild(first);
            bar.removeView(item);
            bar.addView(item, at);
        }
        item.setVisibility(View.GONE);
        views.add(0, item);
    }

    public static void create(ChatActivity chat, ActionBarMenu bar, ArrayList<View> views) {
        final LayoutTransition transition = bar.getLayoutTransition();
        bar.setLayoutTransition(null);
        addBetween(bar, views);
        final boolean secret = chat.getCurrentEncryptedChat() != null;
        final List<List<ItemSet.Item>> zones = ITEMS.resolve();
        final List<Integer> left = new ArrayList<>(Arrays.asList(25, 28, 23, COPY, 22, FORWARD, DELETE, OFFICIAL_SHARE));
        for (ItemSet.Item entry : zones.get(0)) {
            final int id = IDS.get(entry.key);
            ActionBarMenuItem item = bar.getItem(id);
            if (item != null) {
                bar.removeView(item);
                bar.addView(item);
                left.remove((Integer) id);
                if (id == FORWARD) ForwardMenu.fill(item);
            } else if (fits(id, secret)) {
                views.add(item = bar.addItemWithWidth(id, entry.icon, dp(48), getString(entry.title)));
            }
            if (item != null && canHold(id)) Hold.on(item);
        }
        for (int id : left) {
            final View item = bar.getItem(id);
            if (item == null) continue;
            final ViewGroup.LayoutParams p = item.getLayoutParams();
            p.width = 0;
            item.setLayoutParams(p);
        }
        final ActionBarMenuItem more = bar.addItemWithWidth(MORE, R.drawable.ic_ab_other, dp(44), getString(R.string.AccDescrMoreOptions));
        for (ItemSet.Item entry : zones.get(1)) {
            final int id = IDS.get(entry.key);
            if (!(id > 9000 ? fits(id, secret) : bar.getItem(id) != null)) continue;
            final View row = more.addSubItem(id, entry.icon, getString(id == FORWARD ? R.string.Forward : entry.title));
            if (canHold(id)) Hold.on(row);
        }
        views.add(more);
        bar.setLayoutTransition(transition);
    }

    /** In a secret chat ours can only save. */
    private static boolean fits(int id, boolean secret) {
        return id == SAVE || id > 9000 && !secret;
    }

    private static boolean canHold(int id) {
        return id == COPY || id == DELETE || id == SAVE;
    }

    /** Held, "Copy" shows the links, "Delete" takes only the files and "Save" asks for a name. @return false when there is nothing for that: then it is a tap */
    private static boolean held(ChatActivity chat, int id, List<MessageObject> messages) {
        if (id == COPY) {
            LinkExtractor.show(chat, messages);
        } else if (id == DELETE && MessageActions.hasLoaded(messages)) {
            MessageActions.deleteFiles(chat, messages);
        } else if (id == SAVE && messages.size() == 1) {
            chat.clearSelectionMode();
            MessageActions.saveAs(chat, messages.get(0), FileSave.Place.FITTING);
        } else {
            return false;
        }
        return true;
    }

    public static void update(ChatActivity chat, ActionBarMenu bar, SparseArray<MessageObject>[] selected) {
        final List<MessageObject> messages = all(selected);
        final View between = bar.getItem(BETWEEN);
        if (between != null) between.setVisibility(messages.size() > 1 ? View.VISIBLE : View.GONE);
        // the official code sets its buttons after this call
        AndroidUtilities.runOnUIThread(() -> {
            final ActionBarMenuItem more = bar.getItem(MORE);
            if (more == null || messages.isEmpty()) return;
            final List<List<ItemSet.Item>> zones = ITEMS.resolve();
            final boolean secret = chat.getCurrentEncryptedChat() != null;
            for (ItemSet.Item entry : zones.get(0)) {
                final int id = IDS.get(entry.key);
                if (id > 9000) bar.setItemVisibility(id, shown(chat, bar, id, messages) ? View.VISIBLE : View.GONE);
            }
            boolean any = false;
            for (ItemSet.Item entry : zones.get(1)) {
                final int id = IDS.get(entry.key);
                final View official = bar.getItem(id);
                final boolean shown = id > 9000 ? fits(id, secret) && shown(chat, bar, id, messages) : official != null && official.getVisibility() == View.VISIBLE;
                more.setSubItemShown(id, shown);
                any |= shown;
            }
            more.setVisibility(any ? View.VISIBLE : View.GONE);
        });
    }

    private static boolean shown(ChatActivity chat, ActionBarMenu bar, int id, List<MessageObject> messages) {
        switch (id) {
            case ForwardMenu.PLAIN:
            case ForwardMenu.QUOTE:
            case ForwardMenu.SPECIAL:
                final View official = bar.getItem(FORWARD);
                return official != null && official.getVisibility() == View.VISIBLE && official.isEnabled() && !MessageActions.isProtected(chat, messages);
            case SAVE:
                return FileSave.canAll(messages);
            case DOWNLOAD:
                return DownloadAdder.canAddAny(messages);
            case SHARE:
                return MessageActions.hasFiles(chat, messages) && !MessageActions.isProtected(chat, messages);
            case LINK:
                return MessageActions.hasLinks(chat, messages);
            case SAVED:
                return MessageActions.canSendToSaved(chat, messages);
            case TRANSLATE:
                return MessageActions.text(messages).length() > 0;
            case FAVORITE:
                return FavoriteMessages.canMark(chat, messages);
        }
        return false;
    }

    /** {@code toggle} selects or deselects a message the official way; null means that all are done and the page can be drawn. */
    public static boolean click(ChatActivity chat, int id, SparseArray<MessageObject>[] selected, Utilities.Callback<MessageObject> toggle) {
        if (Hold.now() && held(chat, id, all(selected))) return true;
        if (id == BETWEEN) {
            // only real messages: no service rows, no dates, nothing that exists only on this phone, but our pages are made of that
            final boolean all = chat instanceof MultiChatPage, secret = chat.getCurrentEncryptedChat() != null;
            final List<MessageObject> list = new ArrayList<>();
            for (MessageObject m : chat.messages) {
                if (m.contentType == ChatItemType.MESSAGE && (secret ? m.isSent() : m.getId() > 0) && !m.isSponsored() && !BlockedPeople.hides(chat, m) && (all || !Kept.isDeleted(m))) list.add(m);
            }
            Between.select(list, m -> selected[m.getDialogId() == chat.getDialogId() ? 0 : 1].indexOfKey(m.getId()) >= 0, toggle);
            toggle.run(null);
            return true;
        }
        if (id == MORE) return true;
        if (!ForwardMenu.has(id) && (id < DOWNLOAD || id > SAVE)) return false;
        final ArrayList<MessageObject> messages = all(selected);
        if (ForwardMenu.has(id)) {
            ForwardMenu.click(chat, id, messages, chat::clearSelectionMode);
            return true;
        }
        final long topic = chat.isTopic ? chat.getTopicId() : 0;
        chat.clearSelectionMode();
        switch (id) {
            case SAVE:
                FileSave.save(messages, FileSave.Place.FITTING, Notes.HERE);
                break;
            case DOWNLOAD:
                DownloadAdder.add(chat, messages);
                break;
            case SHARE:
                MessageActions.share(chat, messages);
                break;
            case LINK:
                MessageActions.copyLinks(chat, messages, topic);
                break;
            case SAVED:
                MessageActions.sendToSaved(chat, messages);
                break;
            case TRANSLATE:
                MessageActions.translate(chat, messages);
                break;
            case FAVORITE:
                FavoriteMessages.toggle(chat, messages);
                chat.updateVisibleRows();
                break;
        }
        return true;
    }

    /** The oldest first. */
    public static ArrayList<MessageObject> all(SparseArray<MessageObject>[] selected) {
        final ArrayList<MessageObject> result = new ArrayList<>();
        for (int a = 1; a >= 0; a--) {
            for (int i = 0; i < selected[a].size(); i++) result.add(selected[a].valueAt(i));
        }
        Collections.sort(result, (a, b) -> a.messageOwner.date != b.messageOwner.date ? Integer.compare(a.messageOwner.date, b.messageOwner.date) : Integer.compare(a.getId(), b.getId()));
        return result;
    }
}
