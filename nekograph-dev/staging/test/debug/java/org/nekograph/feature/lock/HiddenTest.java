package org.nekograph.feature.lock;

import android.accounts.Account;
import android.database.Cursor;
import android.media.browse.MediaBrowser;
import android.os.Handler;
import android.os.Message;
import android.provider.ContactsContract;
import android.provider.ContactsContract.RawContacts;
import android.util.Log;
import android.util.SparseArray;

import androidx.collection.LongSparseArray;

import org.nekograph.Hook;
import org.nekograph.core.ChatFlags;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.tabs.TabMenu;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BirthdayController;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.DispatchQueue2;
import org.telegram.messenger.HashtagSearchController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.TelegramMediaSession;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLEnumObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_chatlists;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Premium.LimitReachedBottomSheet;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.FilterChatlistActivity;
import org.telegram.ui.FilterCreateActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.StoriesController;
import org.telegram.ui.Stories.StoryViewer;
import org.telegram.ui.UsersSelectActivity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Debug build only. On the made-up home screen a person, an own channel and an archived group are hidden:
 * what the server is asked then, and what is saved. What pages show of them: {@link HiddenPagesTest}, what counts or names them: {@link HiddenSignsTest}, what they leave behind: {@link HiddenRestTest}, and more of all three: {@link HiddenMoreTest}.
 */
public final class HiddenTest {

    interface Step {
        void run() throws Exception;
    }

    /** Three are hidden, each has one beside it that is not. */
    static final long PERSON = 880_000_002L, OWN = -990_008L, GROUP = -990_007L, FRIEND = 880_000_001L, CHANNEL = -990_016L, ARCHIVED = -990_011L, OTHER = -990_003L, SIXTH = 880_000_005L;
    static final int WORK = 2;
    static final Consumer<Runnable> STAGE = Utilities.stageQueue::postRunnable, UI = AndroidUtilities::runOnUIThread;

    private static final Class<TLMethod_messages_searchGlobal> SEARCH = TLMethod_messages_searchGlobal.class;
    private static final Class<TLMethod_messages_reorderPinnedDialogs> ORDER = TLMethod_messages_reorderPinnedDialogs.class;
    private static final Ear ear = new Ear();

    private HiddenTest() {
    }

    /** Stands before the queue that sends the requests and notes them; without a login the server never sees one. */
    private static final class Ear extends DispatchQueue2 {

        final List<Object> asked = Collections.synchronizedList(new ArrayList<>());
        private final DispatchQueue2 real = Utilities.stageQueue;

        Ear() {
            super("ear", false);
        }

        @Override
        public boolean postRunnable(Runnable task) {
            if (held(task, ConnectionsManager.class) != null && held(task, TLObject.class) != null) asked.add(task);
            return real.postRunnable(task);
        }

        @Override
        public boolean postRunnable(Runnable task, long delay) {
            return real.postRunnable(task, delay);
        }

        @Override
        public boolean postToFrontRunnable(Runnable task) {
            return real.postToFrontRunnable(task);
        }

        @Override
        public void sendMessage(Message message, int delay) {
            real.sendMessage(message, delay);
        }

        @Override
        public void cancelRunnable(Runnable task) {
            real.cancelRunnable(task);
        }

        @Override
        public void cleanupQueue() {
            real.cleanupQueue();
        }

        @Override
        public long getLastTaskTime() {
            return real.getLastTaskTime();
        }

        @Override
        public boolean isReady() {
            // the debug build compares a thread with this queue
            return false;
        }

        @Override
        public Handler getHandlerSync() {
            return real.getHandlerSync();
        }
    }

    /** a = the step. "begin" hides the three; every other step leaves them so. */
    public static String run(int account, String a) {
        switch (a) {
            case "begin":
                return start(a, () -> begin(account));
            case "lists":
                return start(a, () -> lists(account));
            case "pins":
                return start(a, () -> pins(account));
            case "link":
                return start(a, () -> link(account));
            case "group":
                return start(a, () -> group(account));
            case "search":
                return start(a, () -> search(account));
            case "outside":
                return start(a, () -> outside(account));
            case "stories":
                return start(a, () -> stories(account));
            case "signs":
                return start(a, () -> HiddenSignsTest.signs(account));
            case "pages":
                return start(a, () -> HiddenPagesTest.pages(account));
            case "sheets":
                return start(a, () -> HiddenPagesTest.sheets(account));
            case "own":
                return start(a, () -> HiddenPagesTest.own(account));
            case "kept":
                return start(a, () -> HiddenRestTest.kept(account));
            case "calls":
                return start(a, () -> HiddenRestTest.calls(account));
            case "named":
                return start(a, () -> HiddenRestTest.named(account));
            case "ends":
                return start(a, () -> HiddenRestTest.ends(account));
            case "kin":
                return start(a, () -> HiddenRestTest.kin(account));
            case "music":
                return start(a, () -> HiddenRestTest.music(account));
            case "senders":
                return start(a, () -> HiddenMoreTest.senders(account));
            case "money":
                return start(a, () -> HiddenMoreTest.money(account));
            case "saved":
                return start(a, () -> HiddenMoreTest.saved(account));
            case "links":
                return start(a, () -> HiddenMoreTest.links(account));
            case "rings":
                return start(a, () -> HiddenMoreTest.rings(account));
            case "panel":
                return start(a, () -> HiddenMoreTest.panel(account));
            case "windows":
                return start(a, () -> HiddenMoreTest.windows(account));
        }
        return "FAIL no step " + a;
    }

    private static void begin(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final ContactsController people = ContactsController.getInstance(account);
        Utilities.stageQueue = ear;
        Vault.HIDDEN.set("5678", SharedConfig.PASSCODE_TYPE_PIN);
        in(UI, () -> {
            for (long id : new long[]{GROUP, ARCHIVED}) mc.dialogs_dict.get(id).folder_id = 1;
            final ArrayList<Object> book = new ArrayList<>();
            for (long id : new long[]{FRIEND, PERSON}) {
                final TLGen_Contact one = new TLGen_Contact();
                one.user_id = id;
                people.contacts.add(one);
                people.contactsDict.put(id, one);
                book.add(mc.getUser(id));
            }
            people.phoneBookSectionsDict.put("P", book);
            people.phoneBookSectionsArray.add("P");
            for (long id : new long[]{PERSON, OWN, GROUP}) hide(account, id, true);
        });
        is("Three chats are hidden", "true true true", isHidden(account, PERSON, OWN, GROUP));
    }

    /** The chat lists, the open section, the row of the archive, and what is kept of a folder for the next start. */
    private static void lists(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        both(account, "The folders leave the hidden chats out, and in the section all others", "[] and others, [] and others", ids(PERSON, OWN) + ", " + ids(GROUP), () -> hidden(mc.getDialogs(0)) + ", " + hidden(mc.getDialogs(1)));
        both(account, "The section is one list, with the archived chat, and nothing else is in it", "[] and others", ids(PERSON, OWN, GROUP), () -> hidden(page.getDialogsArray(account, DialogsActivity.DIALOGS_TYPE_DEFAULT, 0, false)));
        both(account, "In the section a swipe archives nothing", "true", "false", () -> Hook.swipesChats(account));

        final long row = DialogObject.makeFolderDialogId(1);
        in(UI, () -> {
            hide(account, ARCHIVED, true);
            mc.checkArchiveFolder();
        });
        is("An archive of hidden chats only has no row", false, of(UI, () -> mc.dialogs_dict.get(row) != null));
        in(UI, () -> hide(account, ARCHIVED, false));
        is("Its row is back with the first chat that is shown again", true, of(UI, () -> mc.getDialogs(0).contains(mc.dialogs_dict.get(row))));

        final MessagesController.DialogFilter work = mc.dialogFiltersById.get(WORK);
        final ArrayList<Long> before = work.alwaysShow;
        final String shown = new TreeSet<>(Arrays.asList(FRIEND, OTHER)).toString();
        in(UI, () -> {
            work.alwaysShow = new ArrayList<>(Arrays.asList(FRIEND, PERSON, OTHER, OWN));
            set(mc, "filterCachePreloaded", true);
            ((SparseArray<?>) SaveTest.field(mc, "lastFilterCacheSavedHash")).clear();
            mc.selectDialogFilter(work, 0);
        });
        is("A folder is kept in the database without the hidden chats", shown, kept(account));
        in(UI, () -> {
            Locks.open(account);
            mc.updateFilterDialogs(work);
        });
        is("Also while the section is open", shown, kept(account));
        in(UI, () -> {
            Locks.close();
            mc.updateFilterDialogs(work);
        });
        final TreeSet<Long> listed = new TreeSet<>();
        in(UI, () -> {
            for (TLGen_Dialog d : work.dialogs) listed.add(d.id);
        });
        is("The page of a folder link lists none of them", shown, listed);
        in(UI, () -> {
            mc.selectDialogFilter(null, 0);
            work.alwaysShow = before;
        });
    }

    private static String kept(int account) throws Exception {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        return of(storage.getStorageQueue()::postRunnable, () -> {
            final TreeSet<Long> ids = new TreeSet<>();
            final SQLiteCursor c = storage.getDatabase().queryFinalized("SELECT did FROM dialog_filter_cache WHERE filter_id = " + WORK);
            while (c.next()) ids.add(c.longValue(0));
            c.dispose();
            return ids.toString();
        });
    }

    private static void pins(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        in(UI, () -> pin(mc, OTHER, PERSON, FRIEND));
        is("The order of the pins holds the hidden chat at its place", ids(FRIEND, PERSON, OTHER), order(account));
        in(UI, () -> Locks.open(account));
        is("From the section it holds the others", ids(FRIEND, PERSON, OTHER), order(account));
        in(UI, () -> {
            Locks.close();
            pin(mc, OTHER, FRIEND, PERSON);
            mc.pinDialog(CHANNEL, true, null, -1);
        });
        is("A new pin stands above a hidden one", ids(CHANNEL, PERSON, FRIEND, OTHER), order(account));

        // five are allowed, the list shows three of them
        in(UI, () -> {
            pin(mc, OTHER, PERSON, FRIEND, OWN, CHANNEL);
            set(page, "canPinCount", 1);
            call(page, "performSelectedDialogsAction", new ArrayList<>(Collections.singletonList(SIXTH)), SaveTest.field(DialogsActivity.class, "pin"), true, false);
        });
        is("Hidden pins count in the limit", "true false", of(UI, () -> (page.getVisibleDialog() instanceof LimitReachedBottomSheet) + " " + mc.dialogs_dict.get(SIXTH).pinned));
        in(UI, () -> {
            if (page.getVisibleDialog() != null) page.getVisibleDialog().dismiss();
            set(page, "canPinCount", 0);
            for (long id : new long[]{OTHER, PERSON, FRIEND, OWN, CHANNEL, SIXTH}) mc.dialogs_dict.get(id).pinned = false;
            mc.sortDialogs(null);
        });
    }

    /** From below to the top. */
    private static void pin(MessagesController mc, long... dialogs) {
        for (int i = 0; i < dialogs.length; i++) {
            final TLGen_Dialog d = mc.dialogs_dict.get(dialogs[i]);
            d.pinned = true;
            d.pinnedNum = i + 1;
        }
        mc.sortDialogs(null);
    }

    private static String order(int account) throws Exception {
        asked(ORDER);
        in(UI, () -> MessagesController.getInstance(account).reorderPinnedDialogs(0, null, 0));
        final List<Long> ids = new ArrayList<>();
        for (TLGen_InputDialogPeer one : held(next(ORDER), ORDER).order) ids.add(DialogObject.getPeerDialogId(((TLGen_InputDialogPeer_inputDialogPeer) one).peer));
        return ids.toString();
    }

    /** A folder with a hidden channel: its link, a link that had the channel before, and the page where its chats are chosen. */
    private static void link(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final MessagesController.DialogFilter work = mc.dialogFiltersById.get(WORK);
        final ArrayList<Long> before = work.alwaysShow;
        in(UI, () -> work.alwaysShow = new ArrayList<>(Arrays.asList(CHANNEL, OWN)));

        final FilterCreateActivity page = new FilterCreateActivity(work);
        in(UI, () -> {
            show(page);
            call(page, "onClickCreateLink", page.getFragmentView());
        });
        final Object saved = next(TLMethod_messages_updateDialogFilter.class);
        is("The saved folder keeps the hidden channel", ids(CHANNEL, OWN), peers(held(saved, TLMethod_messages_updateDialogFilter.class).filter.include_peers));
        answer(saved, new TLEnumObject<>(TLGen_Bool.boolTrue));
        final Class<TLMethod_chatlists_exportChatlistInvite> made = TLMethod_chatlists_exportChatlistInvite.class;
        is("Its link does not tell it", ids(CHANNEL), peers(held(next(made), made).peers));
        in(UI, () -> page.finishFragment(false));

        final TL_chatlists.TL_exportedChatlistInvite invite = new TL_chatlists.TL_exportedChatlistInvite();
        invite.title = "Link";
        invite.url = "https://t.me/addlist/abc";
        for (long id : new long[]{CHANNEL, OWN}) invite.peers.add(mc.getPeer(id));
        final FilterChatlistActivity old = new FilterChatlistActivity(work, invite);
        in(UI, () -> {
            show(old);
            set(old, "peersChanged", true);
            call(old, "save");
        });
        final Class<TLMethod_chatlists_editExportedInvite> edited = TLMethod_chatlists_editExportedInvite.class;
        is("A link that had it keeps it when it is saved", ids(CHANNEL, OWN), peers(held(next(edited), edited).peers));
        in(UI, () -> old.finishFragment(false));

        final TreeSet<Long> all = new TreeSet<>(Arrays.asList(CHANNEL, OWN, PERSON)), chosen = new TreeSet<>();
        final UsersSelectActivity picker = new UsersSelectActivity(true, new ArrayList<>(all), 0);
        picker.setDelegate((ids, flags) -> chosen.addAll(ids));
        in(UI, () -> {
            show(picker);
            call(picker, "onDonePressed", true);
        });
        is("The page of chosen chats gives back those that it does not show", all, chosen);
        until(() -> of(UI, () -> LaunchActivity.getLastFragment() != picker));

        final BaseFragment list = LaunchActivity.getLastFragment();
        in(UI, () -> work.alwaysShow = new ArrayList<>(Collections.singletonList(OWN)));
        final Object nothing = of(UI, () -> call(TabMenu.class, "hasNothingToShare", list, work));
        in(UI, () -> work.alwaysShow.add(CHANNEL));
        is("A folder with hidden channels only has nothing to share", "true false", nothing + " " + of(UI, () -> call(TabMenu.class, "hasNothingToShare", list, work)));
        in(UI, () -> work.alwaysShow = before);
    }

    private static String peers(Collection<TLGen_InputPeer> peers) {
        final List<Long> ids = new ArrayList<>();
        for (TLGen_InputPeer peer : peers) ids.add(DialogObject.getPeerDialogId(peer));
        return ids.toString();
    }

    /** A group that is hidden, locked and a favorite becomes a supergroup. */
    private static void group(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final long group = -990_100L, grown = -990_101L;
        final Callable<String> marks = () -> "hidden " + isHidden(account, group, grown) + ", locked " + Locks.isLocked(account, group) + " " + Locks.isLocked(account, grown);
        Vault.LOCKS.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
        in(UI, () -> {
            Vault.HIDDEN.mark(account, group, true);
            Vault.LOCKS.mark(account, group, true);
            ChatFlags.set(account, Collections.singleton(group), ChatFlags.FAVORITE, true);
        });
        in(STAGE, () -> mc.putChat(upgraded(group, grown), false));
        is("The supergroup is hidden and locked at once", "hidden true true, locked true true", marks.call());
        until(() -> of(UI, () -> ChatFlags.has(account, grown, ChatFlags.FAVORITE)));
        is("Its other marks move to it", "false true", of(UI, () -> ChatFlags.has(account, group, ChatFlags.FAVORITE) + " " + ChatFlags.has(account, grown, ChatFlags.FAVORITE)));
        in(UI, () -> hide(account, grown, false));
        is("It is no longer hidden, and the group neither", "hidden false false, locked true true", marks.call());
        in(STAGE, () -> mc.putChat(upgraded(group, grown), false));
        is("The next news about the group hide nothing again", "hidden false false, locked true true", marks.call());
        in(UI, () -> {
            Vault.LOCKS.mark(account, grown, false);
            Vault.LOCKS.clear();
            ChatFlags.set(account, Collections.singleton(grown), ChatFlags.FAVORITE, false);
            Locks.refresh(account);
        });
    }

    private static TLGen_Chat upgraded(long group, long supergroup) {
        final TLGen_Chat_chat chat = new TLGen_Chat_chat();
        chat.id = -group;
        chat.title = "Old group";
        chat.photo = new TLRPC.TL_chatPhotoEmpty();
        chat.deactivated = true;
        chat.migrated_to = new TLGen_InputChannel_inputChannel();
        chat.migrated_to.channel_id = -supergroup;
        return chat;
    }

    private static void search(int account) throws Exception {
        final HashtagSearchController tags = HashtagSearchController.getInstance(account);
        in(UI, () -> tags.searchHashtag("#neko", 0, ChatActivity.SEARCH_MY_MESSAGES, 0));
        final long[] first = new long[21];
        Arrays.fill(first, PERSON);
        answer(next(SEARCH), found(account, 41, first));
        final Object next = next(SEARCH);
        final TLMethod_messages_searchGlobal more = held(next, SEARCH);
        is("After an answer with hidden messages only the search goes on behind them", "77 21 " + PERSON, more.offset_rate + " " + more.offset_id + " " + DialogObject.getPeerDialogId(more.offset_peer));
        answer(next, found(account, 20, PERSON, FRIEND));
        final List<Long> ids = new ArrayList<>();
        in(UI, () -> {
            for (MessageObject m : tags.getMessages(ChatActivity.SEARCH_MY_MESSAGES)) ids.add(m.getDialogId());
            tags.clearSearchResults(ChatActivity.SEARCH_MY_MESSAGES);
        });
        is("and finds only the message of the chat that is not hidden", ids(FRIEND), ids);
    }

    /** One message of each of these people, the first one with this id, the others below it. */
    static TLGen_messages_Messages_messagesSlice found(int account, int id, long... people) {
        final TLGen_messages_Messages_messagesSlice found = new TLGen_messages_Messages_messagesSlice();
        found.next_rate = 77;
        found.count = 50;
        for (long one : people) {
            final TLRPC.TL_message m = new TLRPC.TL_message();
            m.id = id--;
            m.date = 1766600000 + id;
            m.message = "#neko";
            m.media = new TLRPC.TL_messageMediaEmpty();
            m.dialog_id = one;
            m.peer_id = MessagesController.getInstance(account).getPeer(one);
            m.from_id = m.peer_id;
            m.flags |= 256;
            found.messages.add(m);
        }
        return found;
    }

    /** Birthdays, the contacts of the attach menu, common groups, what a car or a watch may browse, and the address book of the phone. */
    private static void outside(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final BirthdayController days = BirthdayController.getInstance(account);
        final BirthdayController.BirthdayState today = BirthdayController.BirthdayState.from(new TLGen_contacts_ContactBirthdays());
        in(UI, () -> {
            for (long id : new long[]{FRIEND, PERSON}) today.today.add(mc.getUser(id));
            set(days, "state", today);
        });
        both(account, "Birthdays", ids(FRIEND), ids(FRIEND, PERSON), () -> {
            final List<Long> ids = new ArrayList<>();
            for (TLGen_User one : days.getState().today) ids.add(one.id);
            return ids;
        });
        in(UI, () -> set(days, "state", null));

        both(account, "Contacts in the attach menu", ids(FRIEND), ids(FRIEND, PERSON), () -> {
            final List<Long> ids = new ArrayList<>();
            for (Object one : new PhoneBook(account).sections().get("P")) ids.add(PhoneBook.id(one));
            return ids;
        });

        final String closed = common(account);
        in(UI, () -> Locks.open(account));
        final String open = common(account);
        in(UI, Locks::close);
        is("Groups in common", ids(OTHER) + ", in the section " + ids(OTHER, GROUP), closed + ", in the section " + open);

        final TelegramMediaSession session = of(UI, () -> TelegramMediaSession.getInstance(ApplicationLoader.applicationContext));
        @SuppressWarnings("unchecked") final ArrayList<Long> music = (ArrayList<Long>) SaveTest.field(session, "dialogs");
        in(UI, () -> music.addAll(Arrays.asList(FRIEND, PERSON)));
        both(account, "Music for a car or a watch, never of a hidden chat", "[__CHAT_" + FRIEND + "] " + ids(FRIEND), "[__CHAT_" + FRIEND + "] " + ids(FRIEND), () -> {
            final List<String> items = new ArrayList<>();
            for (Object item : (List<?>) call(session, "loadChildrenSync", "__ROOT__")) items.add(((MediaBrowser.MediaItem) item).getMediaId());
            return items + " " + session.getMusicDialogsSortedByVisibleOrder();
        });
        in(UI, music::clear);

        final ContactsController people = ContactsController.getInstance(account);
        final Account owner = new Account("Test", "app.nekograph");
        in(UI, () -> set(people, "systemAccount", owner));
        final Step toggle = () -> LockSettings.toggleHidden(LaunchActivity.getLastFragment(), Collections.singletonList(PERSON), () -> { });
        is("The address book of the phone gets no hidden person, and has her again when she is shown", ids(FRIEND) + ", then " + ids(FRIEND, PERSON) + ", then " + ids(FRIEND),
                written(owner, people::performWriteContactsToPhoneBook) + ", then " + written(owner, toggle) + ", then " + written(owner, toggle));
        in(UI, () -> set(people, "systemAccount", null));
        ApplicationLoader.applicationContext.getContentResolver().delete(RawContacts.CONTENT_URI.buildUpon().appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true").build(), RawContacts.ACCOUNT_NAME + "=?", new String[]{owner.name});
    }

    /** Who stands in the address book of the phone after a step. */
    static String written(Account owner, Step step) throws Exception {
        in(UI, step);
        in(Utilities.phoneBookQueue::postRunnable, () -> { });
        final TreeSet<Long> ids = new TreeSet<>();
        try (Cursor c = ApplicationLoader.applicationContext.getContentResolver().query(RawContacts.CONTENT_URI, new String[]{RawContacts.SYNC2},
                RawContacts.ACCOUNT_NAME + "=? AND " + RawContacts.DELETED + "=0", new String[]{owner.name}, null)) {
            while (c.moveToNext()) ids.add(c.getLong(0));
        }
        return ids.toString();
    }

    private static String common(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final MessagesController.CommonChatsList list = of(UI, () -> mc.getCommonChats(FRIEND));
        answer(next(TLMethod_messages_getCommonChats.class), chats(account, OTHER, GROUP));
        final List<Long> ids = new ArrayList<>();
        in(UI, () -> {
            for (TLGen_Chat chat : list.chats) ids.add(-chat.id);
        });
        return ids.toString();
    }

    private static void stories(int account) throws Exception {
        final StoriesController stories = MessagesController.getInstance(account).getStoriesController();
        SharedConfig.storiesIntroShown = true;
        in(STAGE, () -> {
            for (long id : new long[]{FRIEND, PERSON, OWN, CHANNEL}) stories.processUpdate(story(account, id));
        });
        final Callable<String> circles = () -> {
            final TreeSet<Long> ids = new TreeSet<>();
            for (TLGen_PeerStories one : stories.getDialogListStories()) ids.add(DialogObject.getPeerDialogId(one.peer));
            return ids + " of " + stories.getTotalStoriesCount(false);
        };
        both(account, "Story circles, and all of them in the section", new TreeSet<>(Arrays.asList(FRIEND, CHANNEL)) + " of 2", new TreeSet<>(Arrays.asList(FRIEND, PERSON, OWN, CHANNEL)) + " of 4", circles);

        in(UI, () -> Locks.open(account));
        final StoryViewer viewer = open(account, PERSON, FRIEND);
        final Object before = SaveTest.field(viewer, "isShowing");
        in(UI, Locks::close);
        is("An open story of a hidden chat closes with the section", "true false", before + " " + SaveTest.field(viewer, "isShowing"));
        final StoryViewer other = open(account, FRIEND);
        in(UI, () -> Locks.refresh(account));
        is("Another story stays open", true, SaveTest.field(other, "isShowing"));
        in(UI, other::instantClose);

        final String closed = foundStories(account);
        in(UI, () -> Locks.open(account));
        final String open = foundStories(account);
        in(UI, Locks::close);
        is("Stories that a search finds", ids(FRIEND) + " of 1, in the section " + ids(FRIEND, PERSON) + " of 2", closed + ", in the section " + open);
        announced(account);
    }

    private static String foundStories(int account) throws Exception {
        final StoriesController.SearchStoriesList list = of(UI, () -> new StoriesController.SearchStoriesList(account, null, "#neko"));
        in(UI, () -> list.load(true, 10, null));
        final TLGen_stories_FoundStories found = new TLGen_stories_FoundStories();
        for (long id : new long[]{FRIEND, PERSON}) {
            final TLGen_FoundStory one = new TLGen_FoundStory();
            one.peer = MessagesController.getInstance(account).getPeer(id);
            one.storyItem = story(account, id).story;
            found.stories.add(one);
        }
        found.count = found.stories.size();
        answer(next(TLMethod_stories_searchPosts.class), found);
        return of(UI, () -> {
            final List<Long> ids = new ArrayList<>();
            for (MessageObject m : list.messageObjects) ids.add(m.storyItem.dialogId);
            return ids + " of " + list.getCount();
        });
    }

    /** The story of a person stands in a notification, then the person gets hidden. */
    private static void announced(int account) throws Exception {
        final NotificationsController news = NotificationsController.getInstance(account);
        final Consumer<Runnable> queue = ((DispatchQueue2) SaveTest.field(news, "notificationsQueue"))::postRunnable;
        final Callable<String> named = () -> {
            final LongSparseArray<?> all = (LongSparseArray<?>) SaveTest.field(news, "storyPushMessagesDict");
            final TreeSet<Long> ids = new TreeSet<>();
            for (int i = 0; i < all.size(); i++) ids.add(all.keyAt(i));
            return ids.toString();
        };
        in(UI, () -> {
            hide(account, PERSON, false);
            final ArrayList<MessageObject> pushes = new ArrayList<>();
            for (TLRPC.Message m : found(account, 5, FRIEND, PERSON).messages) {
                m.date = (int) (System.currentTimeMillis() / 1000); // a story is announced for one day
                final MessageObject push = new MessageObject(account, m, false, false);
                push.isStoryPush = true;
                pushes.add(push);
            }
            news.processNewMessages(pushes, true, false, null);
        });
        final String before = of(queue, named);
        in(UI, () -> LockSettings.toggleHidden(LaunchActivity.getLastFragment(), Collections.singletonList(PERSON), () -> { }));
        is("Who gets hidden is taken out of the notification of new stories", ids(FRIEND, PERSON) + ", then " + ids(FRIEND), before + ", then " + of(queue, named));
        news.processIgnoreStories();
    }

    public static TLGen_Update_updateStory story(int account, long dialog) {
        final TL_stories.TL_storyItem story = new TL_stories.TL_storyItem();
        story.id = 5;
        story.dialogId = dialog;
        story.date = ConnectionsManager.getInstance(account).getCurrentTime() - 600;
        story.expire_date = story.date + 86400;
        story.media = ProtectedTest.photo(790000 + Math.abs(dialog % 1000));
        final TLGen_Update_updateStory update = new TLGen_Update_updateStory();
        update.peer = MessagesController.getInstance(account).getPeer(dialog);
        update.story = story;
        return update;
    }

    private static StoryViewer open(int account, Long... dialogs) throws Exception {
        final StoryViewer viewer = of(UI, () -> {
            final StoryViewer one = LaunchActivity.getLastFragment().getOrCreateStoryViewer();
            one.open(account, LaunchActivity.instance, null, new ArrayList<>(Arrays.asList(dialogs)), 0, null, null, null, false);
            return one;
        });
        until(() -> SaveTest.field(viewer, "progressToOpen").equals(1f));
        return viewer;
    }

    // what the steps have in common

    static String start(String name, Step test) {
        new Thread(() -> {
            attempt(name, test);
            Log.i("NekoTest", name + " is through");
        }).start();
        return name;
    }

    /** What cannot be tried is told, and does not stop what comes after it. */
    static void attempt(String name, Step test) {
        try {
            test.run();
        } catch (Throwable e) {
            Log.e("NekoTest", "FAIL " + name + ": " + (e.getCause() == null ? e : e.getCause()), e);
        }
    }

    static void is(String claim, Object expected, Object got) {
        Log.i("NekoTest", String.valueOf(expected).equals(String.valueOf(got)) ? "ok: " + claim : "FAIL " + claim + ": " + got + " instead of " + expected);
    }

    /** What is seen while the section is closed, and while it is open. */
    static void both(int account, String claim, String closed, String open, Callable<?> look) throws Exception {
        final Object first = of(UI, look);
        in(UI, () -> Locks.open(account));
        final Object then = of(UI, look);
        in(UI, Locks::close);
        is(claim, closed + ", in the section " + open, first + ", in the section " + then);
    }

    static void in(Consumer<Runnable> thread, Step step) throws Exception {
        of(thread, () -> {
            step.run();
            return null;
        });
    }

    static <T> T of(Consumer<Runnable> thread, Callable<T> step) throws Exception {
        final FutureTask<T> task = new FutureTask<>(step);
        thread.accept(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    static void until(Callable<Boolean> so) throws Exception {
        for (int i = 0; i < 50 && !so.call(); i++) Thread.sleep(100);
    }

    static void show(BaseFragment page) {
        LaunchActivity.getLastFragment().presentFragment(page, false, true);
    }

    static void hide(int account, long dialog, boolean on) {
        Vault.HIDDEN.mark(account, dialog, on);
        Locks.refresh(account);
    }

    /** For the test with the real server. @return false when the user has a section of their own, which stays as it is */
    public static boolean secret(int account, long dialog, boolean on) {
        if (on && Vault.HIDDEN.isSet()) return false;
        if (on) Vault.HIDDEN.set("5678", SharedConfig.PASSCODE_TYPE_PIN);
        hide(account, dialog, on);
        if (!on) Vault.HIDDEN.clear();
        return true;
    }

    /** Whether the chat stands in a list of the app, and whether the list on the screen shows it; nothing of other chats. */
    public static String listed(int account, long dialog) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final boolean there = mc.getDialogs(0).stream().anyMatch(d -> d.id == dialog) || mc.getDialogs(1).stream().anyMatch(d -> d.id == dialog);
        final ArrayList<TLGen_Dialog> all = new ArrayList<>(mc.getAllDialogs());
        return (there ? "in one" : "in none") + ", " + Locks.dialogs(account, all).stream().anyMatch(d -> d.id == dialog);
    }

    static String isHidden(int account, long... dialogs) {
        final StringBuilder all = new StringBuilder();
        for (long id : dialogs) all.append(all.length() == 0 ? "" : " ").append(Locks.isHidden(account, id));
        return all.toString();
    }

    static String ids(Long... ids) {
        return Arrays.toString(ids);
    }

    /** Those of the three that are in the list, and whether it has others; the row of the archive is no chat. */
    static String hidden(List<TLGen_Dialog> list) {
        final List<Long> ids = new ArrayList<>();
        for (long id : new long[]{PERSON, OWN, GROUP}) if (list.stream().anyMatch(d -> d.id == id)) ids.add(id);
        return ids + (list.stream().filter(d -> !(d instanceof TLGen_Dialog_dialogFolder)).count() > ids.size() ? " and others" : "");
    }

    /** The requests of this kind that were sent since the last question, oldest first. */
    static List<Object> asked(Class<?> kind) {
        final List<Object> some = new ArrayList<>();
        synchronized (ear.asked) {
            for (Object one : ear.asked) if (held(one, kind) != null) some.add(one);
            ear.asked.removeAll(some);
        }
        return some;
    }

    /** The next request of this kind. Not from the UI thread. */
    static Object next(Class<?> kind) throws Exception {
        for (int i = 0; i < 50; i++) {
            final List<Object> some = asked(kind);
            if (!some.isEmpty()) return some.get(0);
            Thread.sleep(100);
        }
        throw new IllegalStateException("not asked: " + kind.getSimpleName());
    }

    /** Lets the server answer. Not from the UI thread. */
    static void answer(Object asked, TLObject answer) throws Exception {
        in(STAGE, () -> held(asked, RequestDelegate.class).run(answer, null));
        in(UI, () -> { });
    }

    /** What a lambda has taken with it of this type. */
    static <T> T held(Object lambda, Class<T> type) {
        try {
            for (Field one : lambda.getClass().getDeclaredFields()) {
                one.setAccessible(true);
                final Object value = one.get(Modifier.isStatic(one.getModifiers()) ? null : lambda);
                if (type.isInstance(value)) return type.cast(value);
            }
        } catch (IllegalAccessException ignore) {
        }
        return null;
    }

    static TLGen_messages_Chats_chats chats(int account, long... dialogs) {
        final TLGen_messages_Chats_chats some = new TLGen_messages_Chats_chats();
        for (long id : dialogs) some.chats.add(MessagesController.getInstance(account).getChat(-id));
        return some;
    }

    static void set(Object of, String name, Object value) throws Exception {
        final Field field = of.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(of, value);
    }

    /** Calls what a class keeps to itself, found by its name and the number of its arguments. of = an object, or a class for something static. */
    static Object call(Object of, String name, Object... with) throws Exception {
        for (Class<?> c = of instanceof Class ? (Class<?>) of : of.getClass(); c != null; c = c.getSuperclass()) {
            for (Method one : c.getDeclaredMethods()) {
                if (!one.getName().equals(name) || one.getParameterCount() != with.length) continue;
                one.setAccessible(true);
                return one.invoke(of instanceof Class ? null : of, with);
            }
        }
        throw new NoSuchMethodException(name);
    }
}
