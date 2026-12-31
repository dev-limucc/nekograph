package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenTest.CHANNEL;
import static org.nekograph.feature.lock.HiddenTest.FRIEND;
import static org.nekograph.feature.lock.HiddenTest.GROUP;
import static org.nekograph.feature.lock.HiddenTest.OTHER;
import static org.nekograph.feature.lock.HiddenTest.OWN;
import static org.nekograph.feature.lock.HiddenTest.PERSON;
import static org.nekograph.feature.lock.HiddenTest.UI;
import static org.nekograph.feature.lock.HiddenTest.WORK;
import static org.nekograph.feature.lock.HiddenTest.answer;
import static org.nekograph.feature.lock.HiddenTest.asked;
import static org.nekograph.feature.lock.HiddenTest.attempt;
import static org.nekograph.feature.lock.HiddenTest.both;
import static org.nekograph.feature.lock.HiddenTest.call;
import static org.nekograph.feature.lock.HiddenTest.chats;
import static org.nekograph.feature.lock.HiddenTest.in;
import static org.nekograph.feature.lock.HiddenTest.is;
import static org.nekograph.feature.lock.HiddenTest.next;
import static org.nekograph.feature.lock.HiddenTest.of;
import static org.nekograph.feature.lock.HiddenTest.set;
import static org.nekograph.feature.lock.HiddenTest.until;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.collection.LongSparseArray;

import org.nekograph.TestReceiver;
import org.nekograph.core.NekoDb;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategoriesActivity;
import org.nekograph.feature.categories.CategoriesTest;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.chatbar.PinnedChatsActivity;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.feature.download.DownloadItem;
import org.nekograph.feature.download.DownloadQueue;
import org.nekograph.feature.download.Downloads;
import org.nekograph.feature.download.QueuePage;
import org.nekograph.feature.download.QueueStatus;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.favorite.FavoriteChatsActivity;
import org.nekograph.feature.favorite.FavoriteMessages;
import org.nekograph.feature.favorite.FavoritesPage;
import org.nekograph.feature.files.FilesPage;
import org.nekograph.feature.links.QuickLink;
import org.nekograph.feature.links.QuickLinks;
import org.nekograph.feature.timeline.TimelinePage;
import org.telegram.messenger.CacheByChatsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FilePathDatabase;
import org.telegram.messenger.LocationController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.SaveToGallerySettingsHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.CacheChatsExceptionsFragment;
import org.telegram.ui.CacheControlActivity;
import org.telegram.ui.CallLogActivity;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatLinkActivity;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.Components.BackButtonMenu;
import org.telegram.ui.Components.FolderBottomSheet;
import org.telegram.ui.Components.GroupCreateSpan;
import org.telegram.ui.Components.GroupVoipInviteAlert;
import org.telegram.ui.Components.InviteMembersBottomSheet;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.SearchDownloadsContainer;
import org.telegram.ui.Components.SharingLocationsAlert;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.FilterCreateActivity;
import org.telegram.ui.FilteredSearchView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.NotificationsCustomSettingsActivity;
import org.telegram.ui.NotificationsSettingsActivity;
import org.telegram.ui.PrivacyUsersActivity;
import org.telegram.ui.SaveToGallerySettingsActivity;
import org.telegram.ui.Storage.CacheModel;
import org.telegram.ui.Stories.recorder.StoryPrivacyBottomSheet;
import org.telegram.ui.UserInfoActivity;
import org.telegram.ui.UsersSelectActivity;
import org.telegram.ui.community.CommunityCreateActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Debug build only. Each page and sheet with chats or people in it is opened twice, while the hidden section is closed and while it is open: whose names are on it. */
final class HiddenPagesTest {

    interface Act<T> {
        void on(T page) throws Exception;
    }

    interface Look<T> {
        Object at(T page) throws Exception;
    }

    static final Pattern NAME = Pattern.compile("(Person|Test group|Test channel) \\d+");
    static final String FRIENDS = "[Person 1]", PEOPLE = "[Person 1, Person 2]";
    private static final Pattern FILE = Pattern.compile("Archive \\d+\\.zip"), COUNT = Pattern.compile("\\d+ chats?");
    private static final String GROUPS = "[Test group 3]", ALL_GROUPS = "[Test group 3, Test group 7]";
    private static final String ONE_FILE = "[Archive 2.zip]", BOTH_FILES = "[Archive 2.zip, Archive 5.zip]";
    private static final int FILE_SIZE = 300_000, START_ALL = 1005, STOP_ALL = 1006;

    private HiddenPagesTest() {
    }

    static void pages(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);

        final ArrayList<MessageObject> calls = new ArrayList<>(Arrays.asList(phoned(account, FRIEND), phoned(account, PERSON)));
        page(account, "Calls", FRIENDS, PEOPLE, CallLogActivity::new, page -> in(UI, () -> {
            set(page, "firstLoaded", true);
            page.didReceivedNotification(NotificationCenter.didReceiveNewMessages, account, 0L, calls, false);
        }), HiddenPagesTest::names);

        final SharedPreferences.Editor sounds = MessagesController.getNotificationsSettings(account).edit();
        for (long id : new long[]{FRIEND, PERSON}) sounds.putInt("notify2_" + id, 2); // muted for ever
        sounds.commit();
        page(account, "Exceptions of notifications", FRIENDS, PEOPLE, () -> new NotificationsCustomSettingsActivity(NotificationsController.TYPE_PRIVATE, null, null, true), HiddenPagesTest::nothing, HiddenPagesTest::names);
        page(account, "and those counted on the page before", FRIENDS, PEOPLE, NotificationsSettingsActivity::new, HiddenPagesTest::nothing, page -> {
            final TreeSet<String> names = new TreeSet<>();
            final List<?> found = (List<?>) SaveTest.field(page, "exceptionUsers");
            if (found != null) for (Object one : found) names.add(mc.getPeerName(((NotificationsSettingsActivity.NotificationException) one).did));
            return names;
        });

        files(account);

        in(UI, () -> {
            for (long id : new long[]{FRIEND, PERSON}) {
                mc.blockePeers.put(id, 1);
                final SaveToGallerySettingsHelper.DialogException saves = new SaveToGallerySettingsHelper.DialogException();
                saves.dialogId = id;
                UserConfig.getInstance(account).getSaveGalleryExceptions(SharedConfig.SAVE_TO_GALLERY_FLAG_PEER).put(id, saves);
            }
            mc.totalBlockedCount = 2;
        });
        page(account, "Blocked people", FRIENDS, PEOPLE, PrivacyUsersActivity::new, HiddenPagesTest::nothing, HiddenPagesTest::names);
        page(account, "Exceptions of privacy", FRIENDS, PEOPLE, () -> new PrivacyUsersActivity(PrivacyUsersActivity.TYPE_PRIVACY, new ArrayList<>(Arrays.asList(FRIEND, PERSON)), false, true), HiddenPagesTest::nothing, HiddenPagesTest::names);
        page(account, "Exceptions of saving to the gallery", FRIENDS, PEOPLE, () -> new SaveToGallerySettingsActivity(with("type", SharedConfig.SAVE_TO_GALLERY_FLAG_PEER)), HiddenPagesTest::nothing, HiddenPagesTest::names);
        page(account, "Exceptions of kept files", FRIENDS, PEOPLE, () -> {
            final CacheChatsExceptionsFragment page = new CacheChatsExceptionsFragment(with("type", CacheByChatsController.KEEP_MEDIA_TYPE_USER));
            final ArrayList<CacheByChatsController.KeepMediaException> some = new ArrayList<>();
            for (long id : new long[]{FRIEND, PERSON}) some.add(new CacheByChatsController.KeepMediaException(id, CacheByChatsController.KEEP_MEDIA_ONE_DAY));
            page.setExceptions(some);
            return page;
        }, HiddenPagesTest::nothing, HiddenPagesTest::names);
        in(UI, () -> {
            mc.blockePeers.clear();
            UserConfig.getInstance(account).getSaveGalleryExceptions(SharedConfig.SAVE_TO_GALLERY_FLAG_PEER).clear();
        });

        final UserInfoActivity.AdminedChannelsFetcher own = new UserInfoActivity.AdminedChannelsFetcher(account, true);
        own.loaded = true;
        own.chats.addAll(chats(account, CHANNEL, OWN).chats);
        final Constructor<?> choice = Class.forName("org.telegram.ui.ChooseChannelFragment").getDeclaredConstructors()[0];
        choice.setAccessible(true);
        page(account, "The channel for the own profile", "[Test channel 16]", "[Test channel 16, Test channel 8]", () -> (BaseFragment) choice.newInstance(own, 0L, (Utilities.Callback<TLGen_Chat>) chat -> { }), HiddenPagesTest::nothing, HiddenPagesTest::names);
        page(account, "The group for the discussion of a channel", GROUPS, ALL_GROUPS, () -> {
            final ChatLinkActivity page = new ChatLinkActivity(-CHANNEL);
            final TLGen_ChatFull_channelFull about = new TLGen_ChatFull_channelFull();
            about.id = -CHANNEL;
            page.setInfo(about);
            return page;
        }, page -> answer(next(TLMethod_channels_getGroupsForDiscussion.class), chats(account, OTHER, GROUP)), HiddenPagesTest::names);
        page(account, "The community for a channel", GROUPS, ALL_GROUPS, () -> new CommunityCreateActivity(with("dialog_id", CHANNEL)), page -> in(UI, () -> {
            set(page, "joinedCommunities", chats(account, OTHER, GROUP).chats);
            ((UniversalRecyclerView) SaveTest.field(page, "listView")).adapter.update(false);
        }), HiddenPagesTest::names);

        final MessagesController.DialogFilter work = mc.dialogFiltersById.get(WORK);
        final ArrayList<Long> before = work.alwaysShow, chosen = new ArrayList<>(Arrays.asList(FRIEND, PERSON, OTHER, OWN));
        in(UI, () -> work.alwaysShow = new ArrayList<>(chosen));
        page(account, "A folder", "[Person 1, Test group 3]", "[Person 1, Person 2, Test channel 8, Test group 3]", () -> new FilterCreateActivity(work), HiddenPagesTest::nothing, HiddenPagesTest::names);
        in(UI, () -> work.alwaysShow = before);
        page(account, "Its chosen chats", new TreeSet<>(Arrays.asList(FRIEND, OTHER)).toString(), new TreeSet<>(chosen).toString(), () -> new UsersSelectActivity(true, new ArrayList<>(chosen), 0), HiddenPagesTest::nothing, page -> {
            final ViewGroup chips = (ViewGroup) SaveTest.field(page, "spansContainer");
            final TreeSet<Long> there = new TreeSet<>();
            for (int i = 0; i < chips.getChildCount(); i++) if (chips.getChildAt(i) instanceof GroupCreateSpan) there.add(((GroupCreateSpan) chips.getChildAt(i)).getUid());
            return there.toString();
        });

        page(account, "People to make an admin", FRIENDS, PEOPLE, () -> new ChatUsersActivity(with("chat_id", -OTHER, "type", ChatUsersActivity.TYPE_USERS, "selectType", ChatUsersActivity.SELECT_TYPE_ADMIN)), page -> {
            in(UI, () -> page.getSimpleActionBar().openSearchField("person", false));
            final Object search = next(TLMethod_contacts_search.class);
            for (Object members : asked(TLMethod_channels_getParticipants.class)) answer(members, new TLGen_channels_ChannelParticipants_channelParticipants());
            answer(search, new TLGen_contacts_Found());
        }, HiddenPagesTest::names);
    }

    /** A message with a file from each person. */
    private static ArrayList<MessageObject> sent(int account) {
        final ArrayList<MessageObject> two = new ArrayList<>();
        for (long id : new long[]{FRIEND, PERSON}) {
            final MessageObject m = TestReceiver.message(account, id == FRIEND ? 2 : 5);
            m.messageOwner.dialog_id = id;
            m.messageOwner.peer_id = m.messageOwner.from_id = MessagesController.getInstance(account).getPeer(id);
            two.add(m);
        }
        return two;
    }

    /** These files in the storage, and in the list of downloads. */
    private static void files(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final ArrayList<MessageObject> loaded = sent(account);
        for (MessageObject m : loaded) {
            final File file = FileLoader.getInstance(account).getPathToMessage(m.messageOwner);
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(new byte[FILE_SIZE]);
            }
            final FilePathDatabase.FileMeta of = new FilePathDatabase.FileMeta();
            of.dialogId = m.getDialogId();
            of.messageId = m.getId();
            of.messageSize = FILE_SIZE;
            FileLoader.getInstance(account).getFileDatabase().saveFileDialogId(file, of);
        }
        CacheControlActivity.resetCalculatedTotalSIze();
        page(account, "The storage lists no hidden chat, and its files still count", FRIENDS + " with all files", PEOPLE + " with all files", CacheControlActivity::new, HiddenPagesTest::nothing, page -> {
            final CacheModel model = (CacheModel) SaveTest.field(page, "cacheModel");
            final TreeSet<String> names = new TreeSet<>();
            if (model != null) for (CacheControlActivity.DialogFileEntities one : model.entities) names.add(mc.getPeerName(one.dialogId));
            return names + ((long) SaveTest.field(page, "documentsSize") >= 2 * FILE_SIZE ? " with all files" : "");
        });

        in(UI, () -> DownloadController.getInstance(account).recentDownloadingFiles.addAll(loaded));
        page(account, "Downloads", ONE_FILE, BOTH_FILES, () -> {
            final SearchDownloadsContainer page = new SearchDownloadsContainer(LaunchActivity.getLastFragment(), account);
            page.setUiCallback(new Clicks());
            return page;
        }, page -> in(UI, () -> page.update(false)), page -> texts(page, FILE));
        in(UI, () -> DownloadController.getInstance(account).recentDownloadingFiles.removeAll(loaded));
        // the download manager takes a file that is there for a finished one
        for (MessageObject m : loaded) is("A file of the test is gone again", true, FileLoader.getInstance(account).getPathToMessage(m.messageOwner).delete());
    }

    static void sheets(int account) throws Exception {
        final LaunchActivity activity = LaunchActivity.instance;
        final TLGen_Chat_chat small = new TLGen_Chat_chat();
        small.id = 990_102;
        small.title = "Small group";
        small.photo = new TLRPC.TL_chatPhotoEmpty();
        final TLGen_ChatFull_chatFull about = new TLGen_ChatFull_chatFull();
        about.id = small.id;
        about.participants = new TLGen_ChatParticipants_chatParticipants();
        page(account, "People to invite to a call", FRIENDS, PEOPLE, () -> new GroupVoipInviteAlert(activity, account, small, about, new LongSparseArray<>(), new HashSet<>()), HiddenPagesTest::nothing, HiddenPagesTest::names);
        page(account, "People to invite to a group", FRIENDS, PEOPLE, () -> new InviteMembersBottomSheet(activity, account, null, -OTHER, LaunchActivity.getLastFragment(), null), HiddenPagesTest::nothing, HiddenPagesTest::names);
        page(account, "Chats to leave with a deleted folder", GROUPS, ALL_GROUPS, () -> new FolderBottomSheet(LaunchActivity.getLastFragment(), WORK, Collections.singletonList(GROUP)), HiddenPagesTest::nothing, HiddenPagesTest::names);

        final StoryPrivacyBottomSheet privacy = of(UI, () -> new StoryPrivacyBottomSheet(activity, 86400, null));
        both(account, "People and groups for a story", "[Person 1, Test group 3]", "[Person 1, Person 2, Test group 3, Test group 7]", () -> {
            final TreeSet<String> names = new TreeSet<>(Arrays.asList("Person 1", "Person 2", "Test group 3", "Test group 7")), found = new TreeSet<>();
            for (Object one : (List<?>) call(privacy, "getUsers", false, true)) found.add(DialogObject.getName(account, one instanceof TLGen_User ? ((TLGen_User) one).id : -((TLGen_Chat) one).id));
            names.retainAll(found);
            return names;
        });

        final ArrayList<LocationController.SharingLocationInfo> sharing = LocationController.getInstance(account).sharingLocationsUI;
        in(UI, () -> {
            for (long id : new long[]{FRIEND, PERSON}) sharing.add(location(account, id));
        });
        page(account, "Chats that see the own location", FRIENDS, PEOPLE, () -> new SharingLocationsAlert(activity, info -> { }, null), HiddenPagesTest::nothing, HiddenPagesTest::names);
        in(UI, () -> {
            sharing.clear();
            Locks.refresh(account);
        });
    }

    /** Our own pages with the chats and the messages of all chats. */
    static void own(int account) throws Exception {
        final ArrayList<MessageObject> two = sent(account);
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        for (MessageObject m : two) {
            final TLGen_messages_Messages_messages page = new TLGen_messages_Messages_messages();
            page.messages.add(m.messageOwner);
            storage.putMessages(page, m.getDialogId(), -1, 0, false, 0, 0);
        }
        in(storage.getStorageQueue()::postRunnable, () -> { });
        page(account, "Files of all chats", ONE_FILE, BOTH_FILES, () -> new FilesPage(), HiddenPagesTest::nothing, page -> texts(page.getFragmentView(), FILE));

        in(UI, () -> FavoriteMessages.set(account, two, true));
        page(account, "Favorite messages of all chats", ONE_FILE, BOTH_FILES, () -> new FavoritesPage(0), HiddenPagesTest::nothing, HiddenPagesTest::bubbles);
        page(account, "The chats that have some", FRIENDS, PEOPLE, () -> new FavoriteChatsActivity(), HiddenPagesTest::nothing, HiddenPagesTest::names);
        final FavoritesPage all = new FavoritesPage(0);
        in(UI, () -> {
            show(all);
            call(FavoriteMessages.class, "askDeleteAll", all, 0L);
            ((AlertDialog) all.getVisibleDialog()).getButton(Dialog.BUTTON_POSITIVE).performClick();
        });
        is("\"Delete all\" deletes only those that the page shows", "[" + PERSON + "]", of(NekoDb.queue::postRunnable, () -> {
            final TreeSet<Long> left = new TreeSet<>();
            try (Cursor c = NekoDb.db().rawQuery("SELECT dialog_id FROM favorite_message", null)) {
                while (c.moveToNext()) left.add(c.getLong(0));
            }
            return left;
        }));
        in(UI, () -> {
            hide(all);
            FavoriteMessages.set(account, two, false);
        });

        final Downloads downloads = of(UI, () -> Downloads.get(account));
        in(UI, () -> downloads.whenLoaded(() -> downloads.add(DownloadQueue.MAIN, two)));
        page(account, "The download manager, which does not open its page again and again for a hidden file", ONE_FILE, BOTH_FILES, () -> new QueuePage(DownloadQueue.MAIN), page -> {
            until(() -> of(UI, () -> !bubbles(page).equals("[]")));
            in(UI, () -> call(page, "checkList"));
        }, page -> bubbles(page) + (LaunchActivity.getLastFragment() == page ? "" : " opened again"));
        both(account, "The number of files of a queue", "1", "2", () -> String.valueOf(QueueStatus.shown(downloads, DownloadQueue.MAIN).total));
        final QueuePage queue = new QueuePage(DownloadQueue.MAIN);
        in(UI, () -> show(queue));
        until(() -> of(UI, () -> !bubbles(queue).equals("[]")));
        in(UI, () -> call(queue, "onIconClick", START_ALL));
        until(() -> of(UI, () -> !loading(downloads).isEmpty()));
        final Object started = of(UI, () -> loading(downloads));
        in(UI, () -> call(queue, "onIconClick", STOP_ALL));
        is("\"Start all\" and \"Stop all\" of the page leave a hidden file alone", "[" + FRIEND + "] []", started + " " + of(UI, () -> loading(downloads)));
        in(UI, () -> hide(queue));
        in(UI, () -> downloads.remove(downloads.items(DownloadQueue.MAIN), true, false));

        final String pinned = PERSON + "," + FRIEND;
        in(UI, () -> ChatBars.pinned.setText(account, pinned));
        page(account, "Chats that stand first in the bar of recent chats", FRIENDS, PEOPLE, () -> new PinnedChatsActivity(), page -> in(UI, () -> call(page, "saveOrder")), HiddenPagesTest::names);
        is("Their new order keeps the hidden one", pinned, ChatBars.pinned.getText(account));
        in(UI, () -> ChatBars.pinned.setText(account, ""));

        until(() -> of(UI, () -> CategoriesTest.fill(account, new String[]{"Work"}, 1).endsWith("Work:1")));
        in(UI, () -> Categories.add(account, Categories.sorted(account).get(0).id, Collections.singletonList(PERSON)));
        page(account, "The number of chats of a category", "[1 chat]", "[2 chats]", () -> new CategoriesActivity(), HiddenPagesTest::nothing, page -> texts(page.getFragmentView(), COUNT));
        in(UI, () -> CategoriesTest.fill(account, new String[0], 0));

        final BaseFragment list = LaunchActivity.getLastFragment();
        in(UI, () -> {
            for (long id : new long[]{FRIEND, PERSON}) BackButtonMenu.addToPulledDialogs(list, 1, null, MessagesController.getInstance(account).getUser(id), null, id, 0, 0);
        });
        both(account, "The menu of the back button", FRIENDS, PEOPLE, () -> {
            final TreeSet<String> names = new TreeSet<>();
            for (BackButtonMenu.PulledDialog one : BackButtonMenu.getStackedHistoryDialogs(list, 0)) names.add(DialogObject.getName(account, (long) SaveTest.field(one, "dialogId")));
            return names;
        });
        in(UI, () -> BackButtonMenu.clearPulledDialogs(list, 0));

        final ArrayList<TLGen_AttachMenuBot> bots =MediaDataController.getInstance(account).getAttachMenuBots().bots;
        in(UI, () -> {
            for (long id : new long[]{FRIEND, PERSON}) {
                final TLGen_AttachMenuBot_attachMenuBot bot = new TLGen_AttachMenuBot_attachMenuBot();
                bot.bot_id = id;
                bot.short_name = DialogObject.getName(account, id);
                bot.show_in_side_menu = true;
                bots.add(bot);
            }
        });
        both(account, "The apps of bots in the main menu", FRIENDS, PEOPLE, () -> {
            final ItemOptions menu = ItemOptions.makeOptions(list, list.getFragmentView());
            MainMenu.addBots(list, menu);
            return texts(menu.getLayout(), NAME);
        });
        in(UI, bots::clear);

        final List<QuickLink> links = Arrays.asList(new QuickLink(1, QuickLink.CHAT, "", "tester_1"), new QuickLink(2, QuickLink.CHAT, "", "tester_2"), new QuickLink(3, QuickLink.LINK, "", "https://t.me/tester_2"));
        both(account, "Quick links to chats", "[1]", "[1, 2, 3]", () -> {
            final List<Integer> ids = new ArrayList<>();
            for (Object link : (List<?>) call(QuickLinks.class, "level", links, 0)) ids.add(((QuickLink) link).id);
            return ids;
        });

        final Callable<Object> posts = () -> ((List<?>) call(new TimelinePage(), "channels")).contains(CHANNEL);
        final Object before = of(UI, posts);
        in(UI, () -> {
            Vault.LOCKS.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
            Vault.LOCKS.mark(account, CHANNEL, true);
        });
        is("The posts of all channels leave out those of a locked one", "true false", before + " " + of(UI, posts));
        in(UI, () -> {
            Vault.LOCKS.mark(account, CHANNEL, false);
            Vault.LOCKS.clear();
        });
    }

    static MessageObject phoned(int account, long person) {
        final TLRPC.TL_messageService m = new TLRPC.TL_messageService();
        m.id = (int) (person % 1000);
        m.date = 1766600000;
        m.dialog_id = person;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(person);
        m.action = new TLGen_MessageAction_messageActionPhoneCall();
        m.action.reason = new TLGen_PhoneCallDiscardReason_phoneCallDiscardReasonHangup();
        return new MessageObject(account, m, false, false);
    }

    static LocationController.SharingLocationInfo location(int account, long person) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = 7;
        m.date = (int) (System.currentTimeMillis() / 1000);
        m.dialog_id = person;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(person);
        m.media = new TLRPC.TL_messageMediaGeoLive();
        m.media.geo = new TLGen_GeoPoint_geoPoint();
        m.media.period = 3600;
        final LocationController.SharingLocationInfo info = new LocationController.SharingLocationInfo();
        info.did = person;
        info.mid = m.id;
        info.account = account;
        info.period = m.media.period;
        info.stopTime = m.date + m.media.period;
        info.messageObject = new MessageObject(account, m, false, false);
        return info;
    }

    static Bundle with(Object... args) {
        final Bundle bundle = new Bundle();
        for (int i = 0; i < args.length; i += 2) {
            if (args[i + 1] instanceof Long) bundle.putLong((String) args[i], (Long) args[i + 1]);
            else if (args[i + 1] instanceof Boolean) bundle.putBoolean((String) args[i], (Boolean) args[i + 1]);
            else bundle.putInt((String) args[i], (Integer) args[i + 1]);
        }
        return bundle;
    }

    /** The list of downloads asks the page that it is on. */
    private static final class Clicks implements FilteredSearchView.UiCallback {

        @Override
        public void goToMessage(MessageObject message) {
        }

        @Override
        public boolean actionModeShowing() {
            return false;
        }

        @Override
        public void toggleItemSelection(MessageObject item, View view, int a) {
        }

        @Override
        public boolean isSelected(FilteredSearchView.MessageHashId message) {
            return false;
        }

        @Override
        public void showActionMode() {
        }

        @Override
        public int getFolderId() {
            return 0;
        }
    }

    // opening and looking

    /** closed, open: what is seen while the hidden section is closed, and while it is open. A page that cannot be tested does not stop the others. */
    static <T> void page(int account, String claim, String closed, String open, Callable<T> maker, Act<T> feed, Look<T> look) {
        attempt(claim, () -> is(claim, closed + ", in the section " + open, seen(maker, feed, look, closed) + ", in the section " + inSection(account, maker, feed, look, open)));
    }

    private static <T> String inSection(int account, Callable<T> maker, Act<T> feed, Look<T> look, String expected) throws Exception {
        in(UI, () -> Locks.open(account));
        try {
            return seen(maker, feed, look, expected);
        } finally {
            in(UI, Locks::close);
        }
    }

    private static <T> String seen(Callable<T> maker, Act<T> feed, Look<T> look, String expected) throws Exception {
        final T page = of(UI, () -> {
            final T one = maker.call();
            show(one);
            return one;
        });
        try {
            feed.on(page);
            final Callable<String> now = () -> of(UI, () -> String.valueOf(look.at(page)));
            until(() -> now.call().equals(expected));
            Thread.sleep(200); // something may still come
            return now.call();
        } finally {
            in(UI, () -> hide(page));
        }
    }

    private static void show(Object page) {
        if (page instanceof BaseFragment) HiddenTest.show((BaseFragment) page);
        else if (page instanceof Dialog) ((Dialog) page).show();
        else LaunchActivity.instance.addContentView((View) page, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** The chats whose files the main queue is loading. */
    private static TreeSet<Long> loading(Downloads downloads) {
        final TreeSet<Long> chats = new TreeSet<>();
        for (DownloadItem item : downloads.items(DownloadQueue.MAIN)) if (item.state == DownloadItem.State.LOADING) chats.add(item.dialogId);
        return chats;
    }

    private static void hide(Object page) {
        if (page instanceof BaseFragment) ((BaseFragment) page).finishFragment(false);
        else if (page instanceof Dialog) ((Dialog) page).dismiss();
        else ((ViewGroup) ((View) page).getParent()).removeView((View) page);
    }

    static void nothing(Object page) {
    }

    /** The people and chats that are named on a page. */
    static String names(Object page) {
        return texts(page instanceof BaseFragment ? ((BaseFragment) page).getFragmentView() : ((Dialog) page).getWindow().getDecorView(), NAME);
    }

    /** The files on a page that looks like a chat. */
    private static String bubbles(ChatActivity page) {
        final TreeSet<String> files = new TreeSet<>();
        for (MessageObject m : page.messages) if (m.getDocument() != null) files.add(m.getDocumentName());
        return files.toString();
    }

    static String texts(View in, Pattern kind) {
        final TreeSet<String> found = new TreeSet<>();
        look(in, kind, found);
        return found.toString();
    }

    /** What a view tells a screen reader is what it shows. */
    private static void look(View view, Pattern kind, TreeSet<String> found) {
        if (view == null || view.getVisibility() != View.VISIBLE) return;
        final AccessibilityNodeInfo info = view.createAccessibilityNodeInfo();
        if (info != null) {
            final Matcher m = kind.matcher(info.getText() + " " + info.getContentDescription());
            while (m.find()) found.add(m.group());
        }
        if (!(view instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) look(((ViewGroup) view).getChildAt(i), kind, found);
    }
}
