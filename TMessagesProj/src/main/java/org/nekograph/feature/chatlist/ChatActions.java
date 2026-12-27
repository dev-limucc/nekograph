package org.nekograph.feature.chatlist;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.view.ViewGroup;

import org.nekograph.core.ChatFlags;
import org.nekograph.design.Clip;
import org.nekograph.design.Pages;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategorySheet;
import org.nekograph.feature.chatmenu.ChatSettingsPage;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.select.PeopleActions;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;

/** What can be done with selected chats: icons in the bar and rows under the three dots, arranged by the user. */
public final class ChatActions {

    /** Entries of Telegram keep its ids (constants of DialogsActivity), so it does the work itself. */
    private static final int PIN = 100, READ = 101, DELETE = 102, CLEAR = 103, MUTE = 104, ARCHIVE = 105, BLOCK = 106, TO_FOLDER = 109, FROM_FOLDER = 110;
    public static final int FAVORITE = 9460, TO_CATEGORY = 9466, FROM_CATEGORY = 9467, HIDE = 9468;
    private static final int HOME = 9461, GROUP = 9462, LINK = 9463, PREVIEW = 9464, DOTS = 9465, SETTINGS = 9469, CACHE = 9470, LOCK = 9479;
    /** Of an icon, and of everything in the bar that is always there. */
    private static final int WIDTH = 42, OTHERS = 237;

    public static final ItemSet SET = new ItemSet("chat_actions", R.string.NekoChatActions, R.string.NekoZoneBar, R.string.NekoZoneMenu)
            .add("favorite", R.string.NekoFavoriteAdd, R.drawable.msg_fave)
            .add("pin", R.string.DialogPin, R.drawable.msg_pin)
            .add("mute", R.string.ChatsMute, R.drawable.msg_mute).lock()
            .add("delete", R.string.Delete, R.drawable.msg_delete).lock()
            .nextZone()
            .add("archive", R.string.Archive, R.drawable.msg_archive)
            .add("read", R.string.MarkAsRead, R.drawable.msg_markread).lock()
            .add("clear", R.string.ClearHistory, R.drawable.msg_clear)
            .add("block", R.string.BlockUser, R.drawable.msg_block)
            .add("to_folder", R.string.FilterAddTo, R.drawable.msg_addfolder)
            .add("from_folder", R.string.FilterRemoveFrom, R.drawable.msg_removefolder)
            .add("home", R.string.NekoAddHome, R.drawable.neko_add_home)
            .add("to_category", R.string.NekoCatAddDialog, R.drawable.neko_category_add)
            .add("from_category", R.string.NekoCatRemoveDialog, R.drawable.neko_categories_off)
            .add("group", R.string.NekoAddToChat, R.drawable.msg_addcontact)
            .add("hide", R.string.Hide, R.drawable.neko_hide)
            .add("link", R.string.CopyLink, R.drawable.msg_link)
            .add("cache", R.string.ClearCache, R.drawable.msg_clearcache)
            .add("settings", R.string.NekoChatSettings, R.drawable.msg_settings_old)
            .add("preview", R.string.NekoChatPreview, R.drawable.neko_preview)
            .add("lock", R.string.NekoLockChat, R.drawable.msg_secret);

    static {
        SET.setting.icon(R.drawable.msg_list).keywords("select chat hold menu").onChange(Pages::rebuild);
    }

    /** What makes no sense for a chat that Telegram puts into everybody's list. */
    private static final String[] NOT_PROMOTED = {"favorite", "home", "to_category", "from_category", "group", "hide", "cache", "settings", "preview", "lock"};

    private final Map<String, View> views = new HashMap<>();
    private ActionBarMenuItem dots;

    private ChatActions() {
    }

    private static int id(String key) {
        switch (key) {
            case "favorite": return FAVORITE;
            case "pin": return PIN;
            case "mute": return MUTE;
            case "delete": return DELETE;
            case "archive": return ARCHIVE;
            case "read": return READ;
            case "clear": return CLEAR;
            case "block": return BLOCK;
            case "to_folder": return TO_FOLDER;
            case "from_folder": return FROM_FOLDER;
            case "home": return HOME;
            case "to_category": return TO_CATEGORY;
            case "from_category": return FROM_CATEGORY;
            case "group": return GROUP;
            case "link": return LINK;
            case "hide": return HIDE;
            case "cache": return CACHE;
            case "settings": return SETTINGS;
            case "lock": return LOCK;
            default: return PREVIEW;
        }
    }

    /** Fills the new bar and gives back a menu nobody sees: Telegram builds its own buttons there, and {@link #update} reads from them what is possible. */
    public static ActionBarMenu build(ActionBarMenu bar, List<View> animated, org.telegram.ui.ActionBar.ActionBar parent, Runnable muteHold) {
        final ChatActions a = new ChatActions();
        bar.setTag(R.id.neko_actions, a);
        final List<List<ItemSet.Item>> zones = SET.resolve();
        final List<ItemSet.Item> icons = zones.get(0), rows = zones.get(1);
        final int room = Math.min(icons.size(), room(parent));
        rows.addAll(0, icons.subList(room, icons.size()));
        for (ItemSet.Item item : icons.subList(0, room)) {
            final ActionBarMenuItem icon = bar.addItemWithWidth(id(item.key), item.icon, dp(WIDTH), getString(item.title));
            if (item.key.equals("mute")) {
                icon.setOnLongClickListener(v -> {
                    muteHold.run();
                    return true;
                });
            }
            a.views.put(item.key, icon);
            animated.add(icon);
        }
        a.dots = bar.addItemWithWidth(DOTS, R.drawable.ic_ab_other, dp(WIDTH), getString(R.string.AccDescrMoreOptions));
        animated.add(a.dots);
        for (ItemSet.Item item : rows) a.views.put(item.key, a.dots.addSubItem(id(item.key), item.icon, getString(item.title)));
        return new ActionBarMenu(bar.getContext(), parent);
    }

    /** Icons that find room in the bar, however the phone is held. The others stand first under the three dots. */
    private static int room(View bar) {
        final int side = Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y), width = bar.getWidth() == 0 ? side : Math.min(side, bar.getWidth());
        return Math.max(4, (width - dp(OTHERS)) / dp(WIDTH));
    }

    /** can: the numbers of selected chats that can be pinned, unmuted, unarchived, read, and whose cache can be cleared. */
    public static void update(BaseFragment page, ViewGroup bar, List<Long> selected, int[] can, View pin, View pin2, View archive, View archive2, View delete, View read, View clear, View block, View toFolder, View fromFolder) {
        final Object tag = bar == null ? null : bar.getTag(R.id.neko_actions);
        if (!(tag instanceof ChatActions)) return;
        final ChatActions a = (ChatActions) tag;
        final MessagesController mc = page.getMessagesController();
        boolean notFavorite = false, categorized = false, people = true, links = true, guarded = false, secret = false;
        for (long id : selected) {
            guarded |= Locks.isGuarded(page.getCurrentAccount(), id);
            secret |= DialogObject.isEncryptedDialog(id);
            notFavorite |= !ChatFlags.has(page.getCurrentAccount(), id, ChatFlags.FAVORITE);
            categorized |= Categories.isCategorized(page.getCurrentAccount(), id);
            final TLRPC.User user = DialogObject.isUserDialog(id) ? mc.getUser(id) : null;
            people &= user != null && !UserObject.isUserSelf(user);
            links &= username(mc, id) != null;
        }
        a.set("favorite", true, notFavorite ? R.string.NekoFavoriteAdd : R.string.NekoFavoriteRemove, notFavorite ? R.drawable.msg_fave : R.drawable.msg_unfave);
        a.set("pin", on(pin) || on(pin2), can[0] != 0 ? R.string.DialogPin : R.string.DialogUnpin, can[0] != 0 ? R.drawable.msg_pin : R.drawable.msg_unpin);
        a.set("mute", true, can[1] != 0 ? R.string.ChatsUnmute : R.string.ChatsMute, can[1] != 0 ? R.drawable.msg_unmute : R.drawable.msg_mute);
        a.set("archive", on(archive) || on(archive2), can[2] != 0 ? R.string.Unarchive : R.string.Archive, can[2] != 0 ? R.drawable.msg_unarchive : R.drawable.msg_archive);
        a.set("read", on(read), can[3] != 0 ? R.string.MarkAsRead : R.string.MarkAsUnread, can[3] != 0 ? R.drawable.msg_markread : R.drawable.msg_markunread);
        a.set("clear", on(clear), can[4] != 0 ? R.string.ClearHistoryCache : R.string.ClearHistory, R.drawable.msg_clear);
        a.show("delete", on(delete));
        a.show("block", on(block));
        a.show("to_folder", on(toFolder));
        a.show("from_folder", on(fromFolder));
        a.show("home", !guarded);
        a.show("to_category", true);
        a.show("from_category", categorized);
        a.show("group", people);
        a.show("link", links);
        final boolean hide = LockSettings.hides(page.getCurrentAccount(), selected);
        // the row of a community is no chat, its chats are hidden one by one
        a.set("hide", !hide || selected.stream().noneMatch(mc::isCommunity), hide ? R.string.Hide : R.string.Unhide, hide ? R.drawable.neko_hide : R.drawable.neko_eye);
        a.show("cache", !guarded);
        a.show("settings", selected.size() == 1);
        a.show("preview", selected.size() == 1 && ChatPreviewSheet.canShow(page, selected.get(0)));
        final boolean lock = LockSettings.locks(page.getCurrentAccount(), selected);
        a.set("lock", !secret, lock ? R.string.NekoLockChat : R.string.NekoLockRemove, lock ? R.drawable.msg_secret : R.drawable.menu_unlock);
        if (selected.stream().anyMatch(id -> mc.isPromoDialog(id, true))) for (String key : NOT_PROMOTED) a.show(key, false);
        boolean more = false;
        for (View view : a.views.values()) more |= view instanceof ActionBarMenuSubItem && on(view);
        a.dots.setVisibility(more ? View.VISIBLE : View.GONE);
    }

    private static boolean on(View view) {
        return view != null && view.getVisibility() == View.VISIBLE;
    }

    private void show(String key, boolean visible) {
        final View view = views.get(key);
        if (view != null) view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void set(String key, boolean visible, int title, int icon) {
        show(key, visible);
        final View view = views.get(key);
        if (view instanceof ActionBarMenuSubItem) {
            ((ActionBarMenuSubItem) view).setTextAndIcon(getString(title), icon);
        } else if (view != null) {
            ((ActionBarMenuItem) view).setIcon(icon);
            view.setContentDescription(getString(title));
        }
    }

    private static String username(MessagesController mc, long id) {
        return DialogObject.isEncryptedDialog(id) ? null : DialogObject.getPublicUsername(mc.getUserOrChat(id));
    }

    /** True when the click was one of ours. */
    public static boolean click(BaseFragment page, int action, List<Long> selection, Runnable close, LongConsumer preview) {
        if (action != LOCK && (action < FAVORITE || action > CACHE)) return false;
        final ArrayList<Long> selected = new ArrayList<>(selection);
        if (selected.isEmpty()) return true;
        final int account = page.getCurrentAccount();
        final MessagesController mc = page.getMessagesController();
        switch (action) {
            case FAVORITE: {
                boolean add = false;
                for (long id : selected) add |= !ChatFlags.has(account, id, ChatFlags.FAVORITE);
                ChatFlags.set(account, selected, ChatFlags.FAVORITE, add);
                close.run();
                break;
            }
            case HOME:
                for (long id : selected) MediaDataController.getInstance(account).installShortcut(id, MediaDataController.SHORTCUT_TYPE_USER_OR_CHAT);
                close.run();
                break;
            case TO_CATEGORY:
                CategorySheet.add(page, selected, close);
                break;
            case FROM_CATEGORY:
                CategorySheet.remove(page, selected, close);
                break;
            case GROUP: {
                final ArrayList<TLRPC.User> users = new ArrayList<>();
                for (long id : selected) if (mc.getUser(id) != null) users.add(mc.getUser(id));
                PeopleActions.addToChat(page, users, close);
                break;
            }
            case LINK: {
                final List<String> links = new ArrayList<>();
                for (long id : selected) if (username(mc, id) != null) links.add("https://" + mc.linkPrefix + "/" + username(mc, id));
                Clip.links(page, links);
                close.run();
                break;
            }
            case HIDE:
                LockSettings.toggleHidden(page, selected, close);
                break;
            case LOCK:
                LockSettings.toggleLock(page, selected, close);
                break;
            case CACHE:
                close.run();
                Storage.cleanChats(page, selected);
                break;
            case SETTINGS:
                close.run();
                page.presentFragment(new ChatSettingsPage(selected.get(0)));
                break;
            case PREVIEW:
                close.run();
                preview.accept(selected.get(0));
                break;
        }
        return true;
    }
}
