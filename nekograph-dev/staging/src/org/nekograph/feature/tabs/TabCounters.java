package org.nekograph.feature.tabs;

import android.text.TextUtils;

import org.nekograph.core.ChatFlags;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.lock.Locks;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.Components.FilterTabsView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.LongPredicate;

/** The numbers on the tabs. Counted in the database, because the list in memory holds only the chats that were scrolled to. */
public final class TabCounters implements NotificationCenter.NotificationCenterDelegate {

    /** One chat with something unread. */
    private static final class Row {
        long id;
        int folder, unread, mentions;
        boolean mark, muted;
        TLGen_User user;
        TLGen_Chat chat;
    }

    private static final TabCounters[] accounts = new TabCounters[UserConfig.MAX_ACCOUNT_COUNT];

    private final int account;
    private final Set<FilterTabsView> bars = Collections.newSetFromMap(new WeakHashMap<>());
    /** Those of the main list, then those above the archive. */
    private List<Map<DialogFilter, Integer>> numbers = Arrays.asList(new HashMap<>(), new HashMap<>());
    private boolean planned;

    private TabCounters(int account) {
        this.account = account;
        final NotificationCenter center = NotificationCenter.getInstance(account);
        for (int event : new int[]{NotificationCenter.dialogsUnreadCounterChanged, NotificationCenter.updateInterfaces, NotificationCenter.notificationsSettingsUpdated,
                NotificationCenter.dialogFiltersUpdated, NotificationCenter.dialogsNeedReload}) {
            center.addObserver(this, event);
        }
    }

    static TabCounters of(int account) {
        if (accounts[account] == null) accounts[account] = new TabCounters(account);
        return accounts[account];
    }

    static void refreshAll() {
        for (TabCounters c : accounts) {
            if (c != null) c.refresh();
        }
    }

    /** Is it the bar of the chat list? Other pages have tabs too. */
    public static boolean knows(FilterTabsView bar) {
        for (TabCounters c : accounts) {
            if (c != null && c.bars.contains(bar)) return true;
        }
        return false;
    }

    public static int get(FilterTabsView bar, int account, int tab, boolean archive) {
        final TabCounters c = of(account);
        if (c.bars.add(bar)) c.refresh();
        final ArrayList<DialogFilter> tabs = MessagesController.getInstance(account).getDialogFilters();
        if (tab < 0 || tab >= tabs.size() || !Tabs.counter.on()) return 0;
        final Integer n = c.numbers.get(archive ? 1 : 0).get(tabs.get(tab));
        return n == null ? 0 : Tabs.countChats.on() ? n : Math.min(n, 9999);
    }

    static boolean hasUnread(int account, DialogFilter tab, boolean archive) {
        return Tabs.counter.on() && of(account).numbers.get(archive ? 1 : 0).containsKey(tab);
    }

    /** Marks the chats of a tab as read that are not in memory. */
    static void readRest(int account, DialogFilter tab, boolean archive) {
        final TabCounters c = of(account);
        final LongPredicate shown = Categories.snapshot(account);
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        final Set<Long> chats = new HashSet<>();
        storage.getStorageQueue().postRunnable(() -> {
            try {
                for (Row r : c.read(storage)) {
                    if ((archive ? r.folder == 1 : shown.test(r.id)) && c.matches(tab, r, archive)) chats.add(r.id);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
        storage.readAllDialogs(-1, chats::contains);
    }

    /** The database has marked a chat as read. Nobody else tells of a muted one that is not loaded. */
    public static void chatRead(int account) {
        AndroidUtilities.runOnUIThread(() -> {
            if (accounts[account] != null) accounts[account].refresh();
        });
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.updateInterfaces && ((Integer) args[0] & MessagesController.UPDATE_MASK_READ_DIALOG_MESSAGE) == 0) return;
        refresh();
    }

    /** Many events arrive together: they are counted once. */
    void refresh() {
        if (planned || bars.isEmpty() || !Tabs.counter.on() || !Tabs.show.on()) return;
        planned = true;
        AndroidUtilities.runOnUIThread(() -> {
            planned = false;
            final List<DialogFilter> tabs = new ArrayList<>(MessagesController.getInstance(account).getDialogFilters());
            final int type = Tabs.counterType.get();
            final boolean chats = Tabs.countChats.on();
            final LongPredicate shown = Categories.snapshot(account);
            final MessagesStorage storage = MessagesStorage.getInstance(account);
            storage.getStorageQueue().postRunnable(() -> {
                final List<Map<DialogFilter, Integer>> result = Arrays.asList(new HashMap<>(), new HashMap<>());
                try {
                    for (Row r : read(storage)) {
                        if (type == 1 && !r.muted || type == 2 && r.muted || Locks.isHidden(account, r.id)) continue;
                        final int add = chats ? 1 : Math.max(1, r.unread);
                        final boolean main = shown.test(r.id);
                        for (DialogFilter f : tabs) {
                            if (main && matches(f, r, false)) result.get(0).merge(f, add, Integer::sum);
                            if (r.folder == 1 && matches(f, r, true)) result.get(1).merge(f, add, Integer::sum);
                        }
                    }
                } catch (Exception e) {
                    FileLog.e(e);
                    return;
                }
                AndroidUtilities.runOnUIThread(() -> {
                    if (result.equals(numbers)) return;
                    numbers = result;
                    for (FilterTabsView bar : new ArrayList<>(bars)) bar.checkTabsCounter();
                });
            });
        }, 200);
    }

    private List<Row> read(MessagesStorage storage) throws Exception {
        final Map<Long, Row> rows = new HashMap<>();
        final List<Long> users = new ArrayList<>(), chats = new ArrayList<>();
        final List<Integer> secrets = new ArrayList<>();
        SQLiteCursor c = storage.getDatabase().queryFinalized("SELECT did, folder_id, unread_count, unread_count_i, flags FROM dialogs WHERE unread_count > 0 OR unread_count_i > 0 OR flags > 0");
        while (c.next()) {
            final Row r = new Row();
            r.id = c.longValue(0);
            r.folder = c.intValue(1);
            r.unread = c.intValue(2);
            r.mentions = c.intValue(3);
            r.mark = (c.intValue(4) & 1) != 0;
            if (DialogObject.isFolderDialogId(r.id) || r.unread == 0 && r.mentions == 0 && !r.mark) continue;
            rows.put(r.id, r);
            if (DialogObject.isEncryptedDialog(r.id)) secrets.add(DialogObject.getEncryptedChatId(r.id));
            else if (DialogObject.isUserDialog(r.id)) users.add(r.id);
            else chats.add(-r.id);
        }
        c.dispose();
        final Map<Long, Long> secretUsers = new HashMap<>();
        if (!secrets.isEmpty()) {
            final ArrayList<TLRPC.EncryptedChat> list = new ArrayList<>();
            final ArrayList<Long> more = new ArrayList<>();
            storage.getEncryptedChatsInternal(TextUtils.join(",", secrets), list, more);
            for (TLRPC.EncryptedChat e : list) secretUsers.put(DialogObject.makeEncryptedDialogId(e.id), e.user_id);
            for (long id : more) if (!users.contains(id)) users.add(id);
        }
        final Map<Long, TLGen_User> userById = new HashMap<>();
        if (!users.isEmpty()) {
            final ArrayList<TLGen_User> list = new ArrayList<>();
            storage.getUsersInternal(new ArrayList<>(users), list);
            for (TLGen_User u : list) userById.put(u.id, u);
        }
        final Map<Long, Integer> topics = new HashMap<>();
        if (!chats.isEmpty()) {
            final ArrayList<TLGen_Chat> list = new ArrayList<>();
            storage.getChatsInternal(TextUtils.join(",", chats), list);
            boolean forums = false;
            for (TLGen_Chat chat : list) {
                rows.get(-chat.id).chat = chat;
                forums |= ChatObject.isForum(chat);
            }
            if (forums) {
                c = storage.getDatabase().queryFinalized("SELECT did, SUM(unread_count) FROM topics WHERE unread_count > 0 GROUP BY did");
                while (c.next()) topics.put(c.longValue(0), c.intValue(1));
                c.dispose();
            }
        }
        final MessagesController mc = MessagesController.getInstance(account);
        final List<Row> out = new ArrayList<>();
        for (Row r : rows.values()) {
            final Long secret = secretUsers.get(r.id);
            r.user = userById.get(secret != null ? secret : r.id);
            if (r.user == null && r.chat == null) continue;
            if (r.chat != null && ChatObject.isForum(r.chat)) {
                // the row of a forum itself keeps an old number
                final Integer n = topics.get(r.id);
                r.unread = n == null ? 0 : n;
                if (r.unread == 0 && r.mentions == 0 && !r.mark) continue;
            }
            r.muted = mc.isDialogMuted(r.id, 0);
            out.add(r);
        }
        return out;
    }

    /** The rules of {@link DialogFilter#includesDialog} for a chat that is not in memory. Above the archive every tab takes archived chats. */
    private boolean matches(DialogFilter f, Row r, boolean archive) {
        if (f.isDefault()) return archive || r.folder == 0;
        final long id = r.user != null ? r.user.id : r.id;
        if (f instanceof LocalTab) {
            if (!archive && r.folder != 0) return false;
            switch (((LocalTab) f).type) {
                case FAVORITE: return ChatFlags.has(account, r.id, ChatFlags.FAVORITE);
                case SECRET: return DialogObject.isEncryptedDialog(r.id);
                case ADMIN: case ADMIN_GROUP: case ADMIN_CHANNEL: return ((LocalTab) f).isAdmin(r.chat);
            }
        } else {
            if (f.neverShow.contains(id)) return false;
            if (f.alwaysShow.contains(id)) return true;
        }
        final int flags = f.flags;
        if (!archive && r.folder != 0 && (flags & MessagesController.DIALOG_FILTER_FLAG_EXCLUDE_ARCHIVED) != 0) return false;
        if (r.muted && r.mentions == 0 && (flags & MessagesController.DIALOG_FILTER_FLAG_EXCLUDE_MUTED) != 0) return false;
        final int kind;
        if (r.user != null) {
            kind = r.user.bot ? MessagesController.DIALOG_FILTER_FLAG_BOTS : r.user.self || r.user.contact ? MessagesController.DIALOG_FILTER_FLAG_CONTACTS : MessagesController.DIALOG_FILTER_FLAG_NON_CONTACTS;
        } else {
            kind = ChatObject.isChannelAndNotMegaGroup(r.chat) ? MessagesController.DIALOG_FILTER_FLAG_CHANNELS : MessagesController.DIALOG_FILTER_FLAG_GROUPS;
        }
        return (flags & kind) != 0;
    }
}
