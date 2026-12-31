package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.getString;

import androidx.collection.LongSparseArray;

import org.nekograph.core.Peers;
import org.nekograph.feature.links.QuickLinks;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteException;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BirthdayController;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocationController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SavedMessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.support.LongSparseIntArray;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.tlgen.*;
import org.telegram.utils.pip.PipCoordinator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongPredicate;
import java.util.function.ToLongFunction;

/** What pages and sheets show of locked and hidden chats. What they send or save stays complete. */
public final class LockLists {

    private LockLists() {
    }

    /** No chat has to be left out now. */
    public static boolean isComplete(int account) {
        return Locks.isOpen(account) || Vault.HIDDEN.isEmpty(account);
    }

    /** Without the chats that may not be seen now; the same list when there are none. */
    public static <T> ArrayList<T> shown(int account, ArrayList<T> all, ToLongFunction<T> dialog) {
        return all == null || isComplete(account) ? all : Locks.without(all, dialog, id -> Locks.sealed(account, id));
    }

    /** What was chosen on a page that uses {@link #shown}, and those that it left out: they stay chosen, about where they were. */
    public static <T> ArrayList<Long> withUnseen(int account, ArrayList<Long> chosen, ArrayList<T> before, ToLongFunction<T> dialog) {
        return with(chosen, before, dialog, id -> Locks.sealed(account, id));
    }

    private static <T> ArrayList<Long> with(ArrayList<Long> chosen, ArrayList<T> before, ToLongFunction<T> dialog, LongPredicate unseen) {
        final ArrayList<Long> all = new ArrayList<>(chosen);
        for (int i = 0; before != null && i < before.size(); i++) {
            final long id = dialog.applyAsLong(before.get(i));
            if (unseen.test(id) && !all.contains(id)) all.add(Math.min(i, all.size()), id);
        }
        return all;
    }

    /** What is stored for a widget. Its editor does not show locked and hidden chats; they stay in it. On the queue of the storage. */
    public static ArrayList<MessagesStorage.TopicKey> ofWidget(int account, int widget, ArrayList<MessagesStorage.TopicKey> chosen) throws SQLiteException {
        if (Vault.LOCKS.isEmpty(account) && Vault.HIDDEN.isEmpty(account)) return chosen;
        final ArrayList<Long> before = new ArrayList<>(), ids = new ArrayList<>();
        final SQLiteCursor stored = MessagesStorage.getInstance(account).getDatabase().queryFinalized("SELECT did FROM shortcut_widget WHERE id = " + widget + " ORDER BY ord ASC");
        while (stored.next()) before.add(stored.longValue(0));
        stored.dispose();
        for (MessagesStorage.TopicKey one : chosen) ids.add(one.dialogId);
        final ArrayList<MessagesStorage.TopicKey> all = new ArrayList<>();
        for (long id : with(ids, before, Long::longValue, id -> Locks.isGuarded(account, id))) all.add(MessagesStorage.TopicKey.of(id, 0));
        return all;
    }

    /** Somebody is selected who may not be seen any more. */
    public static boolean holdsUnseen(int account, LongSparseArray<?> selected) {
        for (int i = 0; i < selected.size(); i++) if (Locks.sealed(account, selected.keyAt(i))) return true;
        return false;
    }

    /** The chat whose name and photo this one has: the person of a secret chat, the channel of its direct messages. 0: it has its own, or is not loaded. */
    static long namesake(int account, long dialog) {
        final MessagesController controller = MessagesController.getInstance(account);
        if (DialogObject.isEncryptedDialog(dialog)) {
            final TLRPC.EncryptedChat secret = controller.getEncryptedChat(DialogObject.getEncryptedChatId(dialog));
            return secret == null ? 0 : secret.user_id;
        }
        final TLGen_Chat chat = dialog < 0 ? controller.getChat(-dialog) : null;
        return ChatObject.isMonoForum(chat) ? -chat.linked_monoforum_id : 0;
    }

    // as whom the user writes, speaks and posts

    /** May not be named now: the section is closed, and the user is not in this chat either. "Saved Messages" may be hidden, the user himself is not. */
    public static boolean isUnseen(int account, long dialog) {
        return Locks.sealed(account, dialog) && dialog != UserConfig.getInstance(account).getClientUserId() && !Gate.isInside(account, dialog);
    }

    public static boolean isUnseen(int account, TLGen_Peer one) {
        return isUnseen(account, DialogObject.getPeerDialogId(one));
    }

    /** As whom the user may write, speak or post: without his hidden channels. The chosen one stays, and {@link #sender} stands for it. */
    public static <T> ArrayList<T> senders(int account, ArrayList<T> all, ToLongFunction<T> dialog, long chosen) {
        return all == null || isComplete(account) ? all : Locks.without(all, dialog, id -> id != chosen && isUnseen(account, id));
    }

    public static TLGen_channels_SendAsPeers senders(int account, TLGen_channels_SendAsPeers all, TLGen_Peer chosen) {
        if (all == null || isComplete(account)) return all;
        final TLGen_channels_SendAsPeers some = new TLGen_channels_SendAsPeers();
        some.peers = senders(account, all.peers, one -> DialogObject.getPeerDialogId(one.peer), DialogObject.getPeerDialogId(chosen));
        return some;
    }

    /** As whom the user may speak in the calls of this chat. */
    public static ArrayList<TLGen_Peer> speakers(int account, long dialog, ArrayList<TLGen_Peer> all) {
        final TLGen_ChatFull chat = MessagesController.getInstance(account).getChatFull(-dialog);
        return senders(account, all, DialogObject::getPeerDialogId, chat == null ? 0 : DialogObject.getPeerDialogId(chat.groupcall_default_join_as));
    }

    /** What rows and avatars show of the channel that the user writes or speaks as: of a hidden one neither the name nor the photo. */
    public static TLGen_Chat sender(int account, TLGen_Chat chat) {
        return chat == null || !isUnseen(account, -chat.id) ? chat : Caller.inside(account, chat);
    }

    public static TLObject sender(int account, TLObject one) {
        return one instanceof TLGen_Chat ? sender(account, (TLGen_Chat) one) : one;
    }

    /** Chats that the user could leave because he is in too many; each has its date at the same place. */
    public static void dropInactive(int account, TLGen_messages_InactiveChats found) {
        for (int i = found.chats.size() - 1; i >= 0; i--) {
            if (!Locks.sealed(account, -found.chats.get(i).id)) continue;
            found.chats.remove(i);
            if (i < found.dates.size()) found.dates.remove(i);
        }
    }

    // saved messages

    /** The chats that something was saved from. */
    public static ArrayList<SavedMessagesController.SavedDialog> saved(int account, ArrayList<SavedMessagesController.SavedDialog> all) {
        return isComplete(account) ? all : Locks.without(all, one -> one.dialogId, id -> isUnseen(account, id));
    }

    /** How many of them are not shown now. */
    public static int unseenSaved(int account) {
        final ArrayList<SavedMessagesController.SavedDialog> all = MessagesController.getInstance(account).getSavedMessagesController().allDialogs;
        return all.size() - saved(account, all).size();
    }

    /** The chat whose name and photo a saved message gets in a list. From a hidden one it is an own note. */
    public static long savedFrom(int account, long dialog) {
        return isUnseen(account, dialog) ? UserConfig.getInstance(account).getClientUserId() : dialog;
    }

    // stories

    /** Who has seen an own story. */
    public static ArrayList<TLGen_StoryView> viewers(int account, ArrayList<TLGen_StoryView> all) {
        return shown(account, all, one -> one.peer_id == null && one.message == null ? one.user_id : from(one.peer_id, one.message));
    }

    /** Who has reacted to a story of an own channel. */
    public static ArrayList<TL_stories.StoryReaction> reactors(int account, ArrayList<TL_stories.StoryReaction> all) {
        return shown(account, all, one -> from(one.peer_id, one.message));
    }

    /** A story that was forwarded comes from the chat of the message. */
    private static long from(TLGen_Peer peer, TLRPC.Message forwarded) {
        return DialogObject.getPeerDialogId(forwarded == null ? peer : forwarded.peer_id);
    }

    // stars

    /** Payments without those to and from hidden chats. */
    public static ArrayList<TL_stars.StarsTransaction> payments(int account, ArrayList<TL_stars.StarsTransaction> all) {
        return shown(account, all, one -> one.peer == null ? 0 : DialogObject.getPeerDialogId(one.peer.peer));
    }

    /** Whether a page has such a list. While more of it can be loaded it has one, so that it is loaded. */
    public static boolean hasPayments(int account, ArrayList<TL_stars.StarsTransaction> all, boolean loaded) {
        return !(loaded ? payments(account, all) : all).isEmpty();
    }

    /** Who gave a gift that is shown on a profile. A hidden one is nobody. */
    public static long giver(int account, TLGen_Peer from) {
        return isUnseen(account, from) ? UserObject.ANONYMOUS : DialogObject.getPeerDialogId(from);
    }

    /** By whom and to whom a unique gift was given first, and with which words. */
    public static TLGen_StarGiftAttribute_starGiftAttributeOriginalDetails details(int account, TLGen_StarGiftAttribute_starGiftAttributeOriginalDetails all) {
        return all == null || isUnseen(account, all.sender_id) || isUnseen(account, all.recipient_id) ? null : all;
    }

    // business

    /** The bot that answers for the user, null without one. A hidden one counts as none: then a page sends nothing about it either. */
    public static TLGen_account_ConnectedBots connected(int account, TLGen_account_ConnectedBots all) {
        if (all == null || isComplete(account)) return all;
        final TLGen_account_ConnectedBots some = new TLGen_account_ConnectedBots();
        some.connected_bots = shown(account, all.connected_bots, one -> one.bot_id);
        return some;
    }

    // calls

    /** "Delete all calls" while the page leaves some out: those stay. False: there are none, so Telegram's own request deletes everything. */
    public static boolean deleteCalls(int account, boolean forAll) {
        if (isComplete(account)) return false;
        deleteCalls(account, forAll, new HashSet<>(Vault.HIDDEN.all(account)), 0);
        return true;
    }

    private static void deleteCalls(int account, boolean forAll, Set<Long> kept, int before) {
        final TLMethod_messages_search request = new TLMethod_messages_search();
        request.peer = new TLGen_InputPeer_inputPeerEmpty();
        request.filter = new TLGen_MessagesFilter_inputMessagesFilterPhoneCalls();
        request.q = "";
        request.limit = 100;
        request.offset_id = before;
        ConnectionsManager.getInstance(account).sendRequest(request, (answer, error) -> AndroidUtilities.runOnUIThread(() -> {
            final ArrayList<TLRPC.Message> calls = answer instanceof TLGen_messages_Messages ? ((TLGen_messages_Messages) answer).messages : new ArrayList<>();
            if (calls.isEmpty()) return;
            final ArrayList<Integer> ids = new ArrayList<>();
            for (TLRPC.Message call : calls) if (Collections.disjoint(kept, named(call))) ids.add(call.id);
            if (!ids.isEmpty()) MessagesController.getInstance(account).deleteMessages(ids, null, null, 0, 0, forAll, 0);
            deleteCalls(account, forAll, kept, calls.get(calls.size() - 1).id);
        }));
    }

    /** Whom the page of calls names for this one. */
    private static List<Long> named(TLRPC.Message call) {
        final List<Long> all = new ArrayList<>();
        all.add(MessageObject.getDialogId(call));
        if (call.action instanceof TLGen_MessageAction_messageActionConferenceCall) {
            for (TLGen_Peer one : ((TLGen_MessageAction_messageActionConferenceCall) call.action).other_participants) all.add(DialogObject.getPeerDialogId(one));
        }
        return all;
    }

    // people

    /** The contacts to choose from; the open section hides nobody there. */
    public static ArrayList<TLGen_Contact> people(int account) {
        return shown(account, ContactsController.getInstance(account).contacts, c -> c.user_id);
    }

    /** Everybody can read the address book of the phone, so this person does not stand there. */
    public static boolean isUnwritten(int account, long person) {
        return HiddenAccounts.isHidden(account) || Locks.isHidden(account, person);
    }

    /** The contacts that Telegram writes into the address book of the phone. */
    public static ArrayList<TLGen_Contact> written(int account) {
        return Locks.without(ContactsController.getInstance(account).contacts, c -> c.user_id, id -> isUnwritten(account, id));
    }

    public static ArrayList<Long> blocked(int account) {
        final LongSparseIntArray all = MessagesController.getInstance(account).blockePeers;
        final ArrayList<Long> ids = new ArrayList<>(all.size());
        for (int i = 0; i < all.size(); i++) ids.add(all.keyAt(i));
        return shown(account, ids, Long::longValue);
    }

    /** How many are blocked, without those that the page leaves out. Below 0: nobody knows yet. */
    public static int blockedCount(int account) {
        final MessagesController controller = MessagesController.getInstance(account);
        return Math.max(Math.min(controller.totalBlockedCount, 0), controller.totalBlockedCount - controller.blockePeers.size() + blocked(account).size());
    }

    public static BirthdayController.BirthdayState birthdays(int account, BirthdayController.BirthdayState all) {
        if (isComplete(account)) return all;
        final BirthdayController.BirthdayState some = BirthdayController.BirthdayState.from(new TLGen_contacts_ContactBirthdays());
        some.yesterday.addAll(shown(account, all.yesterday, u -> u.id));
        some.today.addAll(shown(account, all.today, u -> u.id));
        some.tomorrow.addAll(shown(account, all.tomorrow, u -> u.id));
        return some;
    }

    /** The chats whose music a car or another app may browse. */
    public static ArrayList<Long> outside(int account, ArrayList<Long> dialogs) {
        return Locks.without(dialogs, Long::longValue, id -> Locks.isGuarded(account, id));
    }

    /** The chats whose messages may not be found from outside now, for a query. */
    public static List<Long> covered(int account) {
        final List<Long> ids = new ArrayList<>(Vault.LOCKS.all(account));
        ids.addAll(Vault.HIDDEN.all(account));
        ids.removeIf(id -> !Locks.covers(account, id));
        return ids;
    }

    /** Who speaks in the message that plays, as the bar above the chats tells it. */
    public static String speaker(MessageObject playing) {
        final boolean voice = playing.isVoice();
        if (!voice && !playing.isRoundVideo() || !isNameless(playing)) return playing.getMusicAuthor();
        return getString(voice ? R.string.AttachAudio : R.string.AttachRound);
    }

    /** Its chat is hidden, or its account while another one is in use. */
    private static boolean isNameless(MessageObject playing) {
        return Locks.sealed(playing.currentAccount, playing.getDialogId()) || HiddenAccounts.isUnseen(playing.currentAccount);
    }

    /** The live locations of this account that the screen may tell of. */
    public static ArrayList<LocationController.SharingLocationInfo> sharing(int account) {
        return HiddenAccounts.isUnseen(account) ? new ArrayList<>() : LocationController.getInstance(account).sharingLocationsUI;
    }

    /** Whether any account shares its location; then the service goes on, whatever is shown of it. */
    public static boolean isSharing() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (!LocationController.getInstance(a).sharingLocationsUI.isEmpty()) return true;
        return false;
    }

    /** For the notification that Android wants while a location is shared: hidden accounts count only when no other one shares. */
    public static ArrayList<LocationController.SharingLocationInfo> told(ArrayList<LocationController.SharingLocationInfo> all) {
        final ArrayList<LocationController.SharingLocationInfo> some = Locks.without(all, info -> info.account, account -> HiddenAccounts.isHidden((int) account));
        return some.isEmpty() ? all : some;
    }

    /** What is on screen looks again: the archive, common groups, often used bots, the last chats of the search, stories, the birthdays above the chats, News, the calls, payments, saved messages, the business bot, live locations, the bar of the player, the numbers of unread chats. The address book of the phone is written anew. */
    static void refresh(int account) {
        final MessagesController controller = MessagesController.getInstance(account);
        controller.commonChats.clear();
        // its row went away while all chats in it were hidden
        if (!Locks.isOpen(account) && !controller.getDialogs(1).isEmpty()) controller.checkArchiveFolder();
        final NotificationCenter center = NotificationCenter.getInstance(account);
        center.postNotificationName(NotificationCenter.reloadInlineHints);
        center.postNotificationName(NotificationCenter.reloadWebappsHints);
        center.postNotificationName(NotificationCenter.needReloadRecentDialogsSearch);
        center.postNotificationName(NotificationCenter.storiesUpdated);
        center.postNotificationName(NotificationCenter.premiumPromoUpdated);
        center.postNotificationName(NotificationCenter.newsSettingsUpdated);
        center.postNotificationName(NotificationCenter.activeGroupCallsUpdated);
        center.postNotificationName(NotificationCenter.starTransactionsLoaded);
        center.postNotificationName(NotificationCenter.starSubscriptionsLoaded);
        center.postNotificationName(NotificationCenter.savedMessagesDialogsUpdate);
        center.postNotificationName(NotificationCenter.updatedChatbot);
        for (int changed : new int[]{NotificationCenter.liveLocationsChanged, NotificationCenter.didSetPasscode}) NotificationCenter.getGlobalInstance().postNotificationName(changed);
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> storage.resetAllUnreadCounters(false));
        ContactsController.getInstance(account).performWriteContactsToPhoneBook();
        Viewers.closeUnseen();
        checkPlayer();
        Gate.nameSenders();
        // whether something may go on in the small window of Android was settled before the app is left
        PipCoordinator.getInstance().invalidateSystem();
    }

    /** The small window of a round video shows the person, and Android's notification of the player names whoever speaks. */
    private static void checkPlayer() {
        final MessageObject playing = MediaController.getInstance().getPlayingMessageObject();
        if (playing == null || !playing.isVoice() && !playing.isRoundVideo()) return;
        if (playing.isRoundVideo() && HiddenAccounts.isUnseen(playing.currentAccount)) MediaController.getInstance().cleanupPlayer(true, true);
        else NotificationCenter.getInstance(playing.currentAccount).postNotificationName(NotificationCenter.messagePlayingPlayStateChanged, playing.getId());
    }

    /** Hidden chats far down in the list are not in memory after the start; a quick link has only the username of one. */
    public static void meet() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated() && !Vault.HIDDEN.isEmpty(a)) Peers.load(a, Vault.HIDDEN.all(a), Collections.emptyList(), QuickLinks::remember);
        }
    }
}
