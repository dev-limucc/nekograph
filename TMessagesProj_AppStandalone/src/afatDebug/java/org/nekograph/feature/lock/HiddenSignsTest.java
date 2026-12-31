package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenTest.ARCHIVED;
import static org.nekograph.feature.lock.HiddenTest.FRIEND;
import static org.nekograph.feature.lock.HiddenTest.GROUP;
import static org.nekograph.feature.lock.HiddenTest.OWN;
import static org.nekograph.feature.lock.HiddenTest.PERSON;
import static org.nekograph.feature.lock.HiddenTest.SIXTH;
import static org.nekograph.feature.lock.HiddenTest.STAGE;
import static org.nekograph.feature.lock.HiddenTest.UI;
import static org.nekograph.feature.lock.HiddenTest.asked;
import static org.nekograph.feature.lock.HiddenTest.both;
import static org.nekograph.feature.lock.HiddenTest.call;
import static org.nekograph.feature.lock.HiddenTest.held;
import static org.nekograph.feature.lock.HiddenTest.hidden;
import static org.nekograph.feature.lock.HiddenTest.hide;
import static org.nekograph.feature.lock.HiddenTest.ids;
import static org.nekograph.feature.lock.HiddenTest.in;
import static org.nekograph.feature.lock.HiddenTest.is;
import static org.nekograph.feature.lock.HiddenTest.of;
import static org.nekograph.feature.lock.HiddenTest.set;
import static org.nekograph.feature.lock.HiddenTest.until;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.service.notification.StatusBarNotification;

import org.nekograph.TestReceiver;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.MusicPlayerService;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.support.LongSparseIntArray;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BottomSheetTabs;
import org.telegram.ui.Components.AudioPlayerAlert;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.bots.WebViewRequestProps;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Debug build only. Numbers, rows and notifications that could give a hidden chat away; {@link HiddenTest} has hidden three before. */
final class HiddenSignsTest {

    private static final long TOWN = 990_500L;

    private HiddenSignsTest() {
    }

    static void signs(int account) throws Exception {
        unread(account);
        community(account);
        player(account);
        apps(account);
    }

    /** Each of the three has unread messages, and so have one chat of the list and one of the archive. */
    private static void unread(int account) throws Exception {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        in(database(account), () -> {
            storage.getDatabase().executeFast("UPDATE dialogs SET unread_count = 0").stepThis().dispose();
            storage.getDatabase().executeFast("UPDATE dialogs SET unread_count = 5, folder_id = did IN (" + GROUP + "," + ARCHIVED + ") WHERE did IN ("
                    + FRIEND + "," + PERSON + "," + OWN + "," + GROUP + "," + ARCHIVED + ")").stepThis().dispose();
        });
        in(UI, () -> Locks.refresh(account));
        final String closed = numbers(account);
        in(UI, () -> Locks.open(account));
        final String open = numbers(account);
        in(UI, Locks::close);
        is("The numbers of unread chats leave the hidden ones out", "1 and 1 archived, in the section 1 and 1 archived", closed + ", in the section " + open);
        final LongSparseIntArray news = new LongSparseIntArray();
        for (long id : new long[]{SIXTH, PERSON}) news.put(id, 1);
        in(database(account), () -> call(storage, "updateFiltersReadCounter", news, null, false));
        is("A new message in one of them adds nothing", "2 and 1 archived", numbers(account));

        is("\"Mark all as read\" leaves them out, and in the section all others", ids(FRIEND), read(account));
        in(UI, () -> Locks.open(account));
        final Object section = read(account);
        in(UI, () -> {
            Locks.close();
            for (long id : new long[]{PERSON, OWN, GROUP}) hide(account, id, false);
        });
        is("and reads them there", new TreeSet<>(Arrays.asList(PERSON, OWN, GROUP)), section);
        in(database(account), () -> storage.getDatabase().executeFast("UPDATE dialogs SET unread_count = 5 WHERE did IN (" + PERSON + "," + GROUP + ")").stepThis().dispose());
        in(UI, () -> Locks.refresh(account));
        is("Who is shown again counts again", "1 and 2 archived", numbers(account));
        in(UI, () -> {
            for (long id : new long[]{PERSON, OWN, GROUP}) hide(account, id, true);
        });
    }

    private static Consumer<Runnable> database(int account) {
        return MessagesStorage.getInstance(account).getStorageQueue()::postRunnable;
    }

    private static String numbers(int account) throws Exception {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        in(database(account), () -> { });
        return of(UI, () -> storage.getMainUnreadCount() + " and " + storage.getArchiveUnreadCount() + " archived");
    }

    /** The chats that the server is told to be read. */
    private static TreeSet<Long> read(int account) throws Exception {
        final Class<TLMethod_messages_readHistory> people = TLMethod_messages_readHistory.class;
        final Class<TLMethod_channels_readHistory> channels = TLMethod_channels_readHistory.class;
        asked(people);
        asked(channels);
        in(UI, () -> MessagesStorage.getInstance(account).readAllDialogs(0));
        in(database(account), () -> { });
        in(UI, () -> { });
        in(STAGE, () -> { });
        final TreeSet<Long> ids = new TreeSet<>();
        for (Object one : asked(people)) ids.add(DialogObject.getPeerDialogId(held(one, people).peer));
        for (Object one : asked(channels)) ids.add(-held(one, channels).channel.channel_id);
        return ids;
    }

    /** Two people belong to a community whose chats share one row: one of them is hidden, then both. */
    private static void community(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        final TLGen_Chat_community town = new TLGen_Chat_community();
        town.id = TOWN;
        town.title = "Town";
        town.photo = new TLRPC.TL_chatPhotoEmpty();
        town.collapsed_in_dialogs = true;
        in(UI, () -> {
            mc.putChat(town, false);
            for (long id : new long[]{FRIEND, PERSON}) {
                mc.getUser(id).linked_community_id = TOWN;
                mc.dialogs_dict.get(id).unread_count = 3;
            }
        });
        final Callable<String> row = () -> {
            mc.sortDialogs(null);
            final List<Long> chats = new ArrayList<>();
            for (TLGen_Dialog one : mc.getDialogsByCommunity(TOWN)) chats.add(one.id);
            return mc.dialogs_dict.get(-TOWN).unread_count + " of " + chats;
        };
        both(account, "The row of a community counts and names none of them", "3 of " + ids(FRIEND), "3 of " + ids(FRIEND, PERSON), row);
        both(account, "In the section they do not hide behind that row", "[] and others", ids(PERSON, OWN, GROUP), () -> hidden(page.getDialogsArray(account, DialogsActivity.DIALOGS_TYPE_DEFAULT, 0, false)));
        in(UI, () -> hide(account, FRIEND, true));
        is("A community of hidden chats only has nothing to tell", "0 of []", of(UI, row));
        in(UI, () -> {
            for (long id : new long[]{FRIEND, PERSON}) mc.getUser(id).linked_community_id = 0;
            town.collapsed_in_dialogs = false;
            hide(account, FRIEND, false);
            mc.dialogs_dict.remove(-TOWN);
        });
    }

    /** Messages of a hidden person and of another one "play", without a sound: the bar above the chats, the notification, the small window of a round video. */
    private static void player(int account) throws Exception {
        final MessageObject hidden = spoken(account, PERSON, false);
        final Object bar = SaveTest.field(LaunchActivity.getLastFragment(), "fragmentContextView");
        play(account, hidden);
        // while the bar slides in it hears nothing
        until(() -> of(UI, () -> SaveTest.field(bar, "animatorSet")) == null);
        both(account, "The bar of the player names a hidden person only in the section", LocaleController.getString(R.string.AttachAudio), "Person 2",
                () -> ((AudioPlayerAlert.ClippingTextViewSwitcher) SaveTest.field(bar, "titleTextView")).getTextView().getText().toString().replace(" " + hidden.getMusicTitle(), ""));

        final Context app = ApplicationLoader.applicationContext;
        final Intent service = new Intent(app, MusicPlayerService.class);
        play(account, spoken(account, FRIEND, false));
        in(UI, () -> app.startService(service));
        until(() -> "Person 1".equals(notified()));
        final String other = notified();
        in(UI, () -> Locks.open(account));
        play(account, hidden);
        until(() -> !"Person 1".equals(notified()));
        is("Its notification names other people, but never a hidden one", "Person 1, then " + hidden.getMusicTitle(), other + ", then " + notified());
        in(UI, () -> app.stopService(service));

        play(account, spoken(account, PERSON, true));
        final Object before = MediaController.getInstance().getPlayingMessageObject() != null;
        in(UI, Locks::close);
        is("A round video of a hidden person stops with the section", "true false", before + " " + (MediaController.getInstance().getPlayingMessageObject() != null));
    }

    /** Two mini apps were made small, one of a hidden bot: the row at the bottom names them. */
    private static void apps(int account) throws Exception {
        final BottomSheetTabs row = LaunchActivity.instance.getBottomSheetTabs();
        final Callable<String> named = () -> {
            final TreeSet<String> names = new TreeSet<>();
            for (BottomSheetTabs.WebTabData app : row.getTabs(account)) names.add(app.getTitle());
            return names.toString();
        };
        in(UI, () -> {
            Locks.open(account);
            for (long bot : new long[]{PERSON, FRIEND}) {
                final BottomSheetTabs.WebTabData app = new BottomSheetTabs.WebTabData();
                app.props = new WebViewRequestProps();
                app.props.currentAccount = account;
                app.props.botId = bot;
                row.pushTab(app);
            }
        });
        final String before = of(UI, named);
        in(UI, Locks::close);
        is("A small mini app of a hidden bot closes with the section", "[Person 1, Person 2], then [Person 1]", before + ", then " + of(UI, named));
        in(UI, () -> {
            for (BottomSheetTabs.WebTabData app : new ArrayList<>(row.getTabs(account))) row.removeTab(account, app, true);
        });
    }

    static MessageObject spoken(int account, long dialog, boolean round) {
        final TLRPC.Message m = TestReceiver.message(account, 9).messageOwner;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(dialog);
        m.dialog_id = dialog;
        final TLRPC.DocumentAttribute kind = round ? new TLRPC.TL_documentAttributeVideo() : new TLRPC.TL_documentAttributeAudio();
        kind.voice = !round;
        kind.round_message = round;
        kind.duration = 3;
        final TLRPC.Document file = m.media.document;
        file.mime_type = round ? "video/mp4" : "audio/ogg";
        file.attributes.clear();
        file.attributes.add(kind);
        return new MessageObject(account, m, false, false);
    }

    static void play(int account, MessageObject message) throws Exception {
        in(UI, () -> {
            set(MediaController.getInstance(), "playingMessageObject", message);
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.messagePlayingPlayStateChanged, message.getId());
        });
    }

    /** The title of the notification of the player. */
    static String notified() {
        final NotificationManager all = (NotificationManager) ApplicationLoader.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE);
        for (StatusBarNotification one : all.getActiveNotifications()) {
            final Notification n = one.getNotification();
            if (Notification.CATEGORY_TRANSPORT.equals(n.category)) return String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE));
        }
        return null;
    }
}
