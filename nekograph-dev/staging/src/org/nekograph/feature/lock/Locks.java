package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.getString;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;

import androidx.collection.LongSparseArray;

import org.nekograph.core.OwnChannel;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.chatmenu.ChatSettings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatsWidgetProvider;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.ContactsWidgetProvider;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;
import java.util.function.ToLongFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Which chats are locked or hidden, and what lists, searches, notifications and widgets may show of them. */
public final class Locks {

    static final String CHANNEL = "neko_hidden", CHANNEL_SILENT = "neko_hidden_silent";
    /** What Telegram calls a channel that it made for one chat: the account, the chat, a number. */
    private static final Pattern OF_CHAT = Pattern.compile("(\\d+)channel_(-?\\d+)_.*");

    private static final List<Runnable> listeners = new ArrayList<>();
    /** The account whose hidden section is on screen. */
    private static volatile int opened = -1;

    private Locks() {
    }

    /** Asks for a code each time it is opened. */
    public static boolean isLocked(int account, long dialog) {
        return Vault.LOCKS.has(account, dialog);
    }

    public static boolean isHidden(int account, long dialog) {
        return Vault.HIDDEN.has(account, dialog);
    }

    /** Either of them: nothing outside the app may show it. */
    public static boolean isGuarded(int account, long dialog) {
        return isLocked(account, dialog) || isHidden(account, dialog);
    }

    /** The lists show the hidden chats now, and only them. */
    public static boolean isOpen(int account) {
        return opened == account;
    }

    public static boolean isOpen() {
        return opened >= 0;
    }

    /** Hidden, and the hidden section is closed. */
    public static boolean sealed(int account, long dialog) {
        return isHidden(account, dialog) && !isOpen(account);
    }

    /** Does not belong into the chat list or the contacts now. */
    public static boolean excludes(int account, long dialog) {
        return isHidden(account, dialog) != isOpen(account);
    }

    /** Its messages may not be found from outside. */
    public static boolean covers(int account, long dialog) {
        return (isLocked(account, dialog) || sealed(account, dialog)) && !Gate.isInside(account, dialog);
    }

    /** Hidden, and its messages make no notification and do not count. */
    public static boolean silent(int account, long dialog) {
        return isHidden(account, dialog) && !LockSettings.notify.on();
    }

    // lists

    public static ArrayList<TLGen_Dialog> dialogs(int account, ArrayList<TLGen_Dialog> all) {
        return LockLists.shown(account, all, d -> d.id);
    }

    /** Whether it may be a target of forwarding: not a hidden chat, unless it is allowed, and never one where nothing can be written. */
    public static boolean canForward(int account, long dialog) {
        return (!sealed(account, dialog) || LockSettings.inForward.on()) && !ChatSettings.isReadOnly(account, dialog);
    }

    public static ArrayList<TLGen_Dialog> shareDialogs(int account) {
        return without(MessagesController.getInstance(account).nekoAllDialogs(), d -> d.id, id -> !canForward(account, id));
    }

    public static ArrayList<TLGen_Dialog> counted(int account, ArrayList<TLGen_Dialog> all) {
        return without(all, d -> d.id, id -> silent(account, id));
    }

    public static ArrayList<TLGen_Contact> contacts(int account) {
        return without(ContactsController.getInstance(account).contacts, c -> c.user_id, id -> excludes(account, id));
    }

    public static ArrayList<TLGen_TopPeer> hints(int account, ArrayList<TLGen_TopPeer> hints) {
        return without(hints, h -> DialogObject.getPeerDialogId(h.peer), id -> isGuarded(account, id));
    }

    public static void drop(int account, TLGen_contacts_Found found) {
        found.my_results = without(found.my_results, DialogObject::getPeerDialogId, id -> sealed(account, id));
        found.results = without(found.results, DialogObject::getPeerDialogId, id -> sealed(account, id));
    }

    static <T> ArrayList<T> without(ArrayList<T> all, ToLongFunction<T> dialog, LongPredicate unwanted) {
        final ArrayList<T> left = new ArrayList<>(all.size());
        for (T one : new ArrayList<>(all)) {
            if (one == null || !unwanted.test(dialog.applyAsLong(one))) left.add(one);
        }
        return left;
    }

    /** What stands in the place of the last message; null when that may be shown. */
    public static String preview(int account, long dialog) {
        return !isLocked(account, dialog) ? null : LockSettings.quote.on() ? getString(R.string.NekoLockedChat) : "";
    }

    /** Changes together with {@link #preview}, for cells that compare before they draw anew. */
    public static long look(int account, long dialog) {
        return !isLocked(account, dialog) ? 0 : LockSettings.quote.on() ? 1L << 61 : 1L << 60;
    }

    // notifications

    /** The text in the place of the message; null when that may be shown. */
    public static String veil(int account, long dialog) {
        return isHidden(account, dialog) ? getString(R.string.NekoHiddenMessage) : isLocked(account, dialog) ? getString(R.string.NekoLockedMessage) : null;
    }

    public static String shownName(int account, long dialog, String name) {
        if (!isHidden(account, dialog)) return name;
        final String fake = LockSettings.fakeName.getText(account);
        return fake.isEmpty() ? getString(R.string.NekoHiddenName) : fake;
    }

    public static void dropSilent(int account, ArrayList<MessageObject> messages) {
        if (messages == null || Vault.HIDDEN.isEmpty(account)) return;
        for (int i = messages.size() - 1; i >= 0; i--) {
            final MessageObject m = messages.get(i);
            if (m != null && (silent(account, m.getDialogId()) || m.isStoryPush && isHidden(account, m.getDialogId()))) messages.remove(i);
        }
    }

    public static void dropSilent(int account, LongSparseArray<Integer> dialogs, ArrayList<TLRPC.Message> messages, ArrayList<MessageObject> pushes) {
        dropSilent(account, pushes);
        if (Vault.HIDDEN.isEmpty(account)) return;
        for (int i = dialogs == null ? -1 : dialogs.size() - 1; i >= 0; i--) {
            if (silent(account, dialogs.keyAt(i))) dialogs.removeAt(i);
        }
        for (int i = messages == null ? -1 : messages.size() - 1; i >= 0; i--) {
            if (silent(account, MessageObject.getDialogId(messages.get(i)))) messages.remove(i);
        }
    }

    /** The channels of Telegram carry the name of the chat, which anyone can read in Android's settings. */
    public static String channel(boolean loud) {
        final String id = loud ? CHANNEL : CHANNEL_SILENT;
        OwnChannel.create(id, getString(loud ? R.string.NekoHiddenSection : R.string.NekoHiddenSilent), loud);
        return id;
    }

    /** Those that were made before the chat was hidden. Telegram makes a new one when it needs it. */
    public static void dropChannels() {
        if (Vault.HIDDEN.isSet()) OwnChannel.delete(id -> {
            final Matcher chat = OF_CHAT.matcher(id);
            return chat.matches() && isHidden(Integer.parseInt(chat.group(1)), Long.parseLong(chat.group(2)));
        });
    }

    // state

    static void open(int account) {
        opened = account;
        refresh(account);
    }

    public static void close() {
        final int account = opened;
        if (account < 0) return;
        opened = -1;
        refresh(account);
        endSearch(account);
    }

    /** The lists end their search and their selection, which would go on naming what is hidden now. */
    static void endSearch(int account) {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.closeSearchByActiveAction, account);
    }

    public static void listen(Runnable changed) {
        listeners.add(changed);
    }

    /** The group became a supergroup, which stays locked and hidden like it. Any thread. */
    public static void moved(int account, long group, long supergroup) {
        final boolean locked = Vault.LOCKS.join(account, group, supergroup), hidden = Vault.HIDDEN.join(account, group, supergroup);
        if (locked || hidden) followed(account, supergroup);
    }

    /** This chat stands in the lists under the name of the other one, as a secret chat does under that of its person, and is hidden like it. Any thread. */
    public static void follow(int account, long dialog, long other) {
        if (!isHidden(account, other) || isHidden(account, dialog)) return;
        Vault.HIDDEN.mark(account, dialog, true);
        followed(account, dialog);
    }

    private static void followed(int account, long dialog) {
        AndroidUtilities.runOnUIThread(() -> {
            if (isHidden(account, dialog)) LockSettings.forget(account, dialog);
            refresh(account);
        });
    }

    static void refreshAll() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (UserConfig.getInstance(a).isClientActivated()) refresh(a);
    }

    static void refresh(int account) {
        MessagesController.getInstance(account).sortDialogs(new LongSparseArray<>());
        ContactsController.getInstance(account).nekoRebuildSections();
        MediaDataController.getInstance(account).nekoLoadHintsAgain();
        Accounts.updateShortcut(account);
        final NotificationsController notifications = NotificationsController.getInstance(account);
        notifications.showNotifications();
        notifications.updateBadge();
        final NotificationCenter center = NotificationCenter.getInstance(account);
        center.postNotificationName(NotificationCenter.dialogFiltersUpdated);
        center.postNotificationName(NotificationCenter.dialogsNeedReload);
        center.postNotificationName(NotificationCenter.contactsDidLoad);
        center.postNotificationName(NotificationCenter.reloadHints);
        LockLists.refresh(account);
        dropChannels();
        // the window decides anew whether it may be photographed
        RecentsCard.update();
        for (Runnable changed : listeners) changed.run();
        widgets(ChatsWidgetProvider.class);
        widgets(ContactsWidgetProvider.class);
    }

    private static void widgets(Class<?> provider) {
        final Context context = ApplicationLoader.applicationContext;
        final AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager != null) manager.notifyAppWidgetViewDataChanged(manager.getAppWidgetIds(new ComponentName(context, provider)), R.id.list_view);
    }
}
