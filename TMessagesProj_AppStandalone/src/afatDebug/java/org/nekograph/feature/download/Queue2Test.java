package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.database.Cursor;
import android.graphics.Bitmap;
import android.view.View;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.NekoDb;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PhotoViewer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The page of a queue works on the real messages in their chats; what may come into a queue and what the note says, how a run ends, moves and the chosen queue. Needs the made-up chat list. */
public final class Queue2Test {

    private static final long CHAT = -990_003L, OTHER = -990_007L, PERSON = 777_000L;
    private static final int FILE = 41, PHOTO = 42, ROUND = 43, SERVICE = 44, LATER = 40, FIRST = 45, SECOND = 46;
    private static final int MAIN = DownloadQueue.MAIN;
    /** as in QueuePage, MessageMenu and PhotoViewer */
    private static final int DELETE_ALL = 1008, START_SELECTED = 1050, STOP_SELECTED = 1051, MENU_ADD = 9400, SHOW_IN_CHAT = 5, DELETE = 7;

    private Queue2Test() {
    }

    /** part: 0 the page, 1 the rules, 2 after a restart */
    public static String run(int account, int part) throws Exception {
        final Downloads d = Downloads.get(account);
        return (part == 0 ? page(account, d) : part == 1 ? rules(account, d) : restarted(account, d)).run();
    }

    // region the page

    private static Proof page(int account, Downloads d) throws Exception {
        // made-up groups allow nothing to a mere member
        for (long own : new long[]{CHAT, OTHER}) MessagesController.getInstance(account).getChat(-own).creator = true;
        // the chat loads round videos and photos by itself; only what the queue does is looked at
        final DownloadController official = DownloadController.getInstance(account);
        official.mobilePreset.enabled = official.wifiPreset.enabled = official.roamingPreset.enabled = false;
        final MessageObject file = file(account), photo = object(account, message(account, PHOTO, photo(PHOTO))), service = object(account, service(account));
        final TLRPC.Message unheard = message(account, ROUND, document(ROUND, "video/mp4", round()));
        unheard.media_unread = true;
        final MessageObject round = object(account, unheard);
        store(account, file, photo, round);
        picture(photo);
        final QueuePage[] page = {null};
        return new Proof("queue2")
                .then(0, () -> d.whenLoaded(() -> {
                    // an older version has let the service message in
                    d.add(MAIN, Arrays.asList(round, service, file, photo));
                    page[0] = open();
                }))
                .until(6000, () -> page[0] != null && bubbles(page[0]) == 3)
                .then(1500, () -> {
                    Proof.that(LaunchActivity.getLastFragment() == page[0] && bubbles(page[0]) == 3, "a service message of an older list does not open the page again and again", LaunchActivity.getLastFragment() + ", " + bubbles(page[0]));
                    menu(page[0], FILE, "menu of a file with a text", R.string.NekoDmGoTo, R.string.Copy, R.string.NekoCopyPiece, R.string.TranslateMessage, R.string.NekoAiTools, R.string.NekoAiAsk, R.string.SaveToDownloads,
                            R.string.Forward, R.string.NekoSf, R.string.Delete, R.string.NekoCopyFileName, R.string.NekoDetails);
                    menu(page[0], PHOTO, "menu of a photo on the phone", R.string.NekoDmGoTo, R.string.SaveToDownloads, R.string.ShareFile, R.string.Forward, R.string.NekoSf, R.string.Delete, R.string.NekoDetails);
                    final String beside = beside(cell(page[0], FILE));
                    Proof.that("save share ".equals(beside), "beside a bubble stand only the cloud and the arrow", beside);
                    ask(account, page[0]);
                    // its picture would be loaded by the page itself; a photo that is not on the phone takes its place
                    d.remove(Collections.singletonList(d.find(CHAT, SERVICE)), true, false);
                    d.add(MAIN, Collections.singletonList(object(account, message(account, LATER, photo(LATER)))));
                })
                .until(4000, () -> Proof.asked(account, TLMethod_messages_forwardMessages.class) != null && Proof.asked(account, TLMethod_channels_readMessageContents.class) != null)
                .then(0, () -> {
                    final TLMethod_messages_forwardMessages sent = Proof.asked(account, TLMethod_messages_forwardMessages.class).getValue();
                    Proof.that(sent.id.equals(Collections.singletonList(FILE)) && sent.from_peer.channel_id == -CHAT, "a bubble is forwarded with its real number from its real chat", sent.id + " from " + sent.from_peer.channel_id);
                    final List<Integer> read = Proof.asked(account, TLMethod_channels_readMessageContents.class).getValue().id;
                    Proof.that(read.equals(Collections.singletonList(ROUND)) && !bubble(page[0], ROUND).isContentUnread(), "a round video that was played is read in its chat and here", read + ", unread " + bubble(page[0], ROUND).isContentUnread());
                })
                // a new file opens the page anew
                .until(4000, () -> LaunchActivity.getLastFragment() instanceof QueuePage && bubble(page[0] = (QueuePage) LaunchActivity.getLastFragment(), LATER) != null)
                .then(700, () -> view(page[0]))
                .until(4000, () -> PhotoViewer.getInstance().isVisible())
                .then(700, () -> {
                    Proof.that(offers(SHOW_IN_CHAT) && offers(DELETE), "the viewer offers Show in Chat and Delete", offers(SHOW_IN_CHAT) + ", " + offers(DELETE));
                    press(SHOW_IN_CHAT);
                })
                .until(4000, () -> LaunchActivity.getLastFragment() instanceof ChatActivity && !(LaunchActivity.getLastFragment() instanceof QueuePage))
                .then(700, () -> {
                    final ChatActivity chat = Proof.chat();
                    Proof.that(chat.getDialogId() == CHAT && chat.getArguments().getInt("message_id") == PHOTO, "Show in Chat goes to the real message", chat.getDialogId() + ", " + chat.getArguments().getInt("message_id"));
                    album(account, d, chat);
                    page[0] = open();
                })
                .until(6000, () -> bubbles(page[0]) == 4)
                .then(700, () -> view(page[0]))
                .until(4000, () -> PhotoViewer.getInstance().isVisible())
                .then(700, () -> press(DELETE))
                .until(3000, () -> Proof.dialog().contains(getString(R.string.NekoDmDelete)))
                .then(400, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoDmDeleteOnlyFile)), "Delete of the viewer asks as the list does", Proof.dialog());
                    Proof.forget(account, TLMethod_channels_deleteMessages.class);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(3000, () -> d.find(CHAT, PHOTO) == null)
                .then(500, () -> {
                    Proof.that(d.find(CHAT, PHOTO) == null && bubbles(page[0]) == 3 && MediaFile.of(photo).file() != null, "it takes the photo off the list, the file stays", states(d.items(MAIN)) + ", " + MediaFile.of(photo).file());
                    Proof.that(Proof.asked(account, TLMethod_channels_deleteMessages.class) == null, "nothing is deleted in the chat", "asked");
                    d.start(MAIN);
                })
                .until(3000, () -> is(d, CHAT, FILE, DownloadItem.State.LOADING))
                .then(700, () -> select(page[0], FILE, START_SELECTED))
                .then(500, () -> {
                    Proof.that(!d.isRunning(MAIN) && ids(d.active(MAIN)).equals("41 "), "Start selected ends the run, only the chosen file loads", d.isRunning(MAIN) + ", " + states(d.items(MAIN)));
                    d.start(MAIN);
                })
                .until(3000, () -> d.active(MAIN).size() == 2)
                .then(700, () -> select(page[0], FILE, STOP_SELECTED))
                .then(500, () -> {
                    Proof.that(!d.isRunning(MAIN) && d.active(MAIN).isEmpty() && is(d, CHAT, FILE, DownloadItem.State.PAUSED), "Cancel selected ends the run too, nothing loads any more", d.isRunning(MAIN) + ", " + states(d.items(MAIN)));
                    arrives(account, file);
                })
                .then(300, () -> {
                    Proof.that(!DownloadItem.isMissing(bubble(page[0], FILE)), "a file that comes in is seen by its bubble", "still missing");
                    menu(page[0], FILE, "menu of the same file on the phone", R.string.NekoDmGoTo, R.string.Copy, R.string.NekoCopyPiece, R.string.TranslateMessage, R.string.NekoAiTools, R.string.NekoAiAsk, R.string.SaveToDownloads,
                            R.string.ShareFile, R.string.Forward, R.string.NekoSf, R.string.Delete, R.string.NekoCopyFileName, R.string.NekoDetails);
                    click(page[0], DELETE_ALL);
                })
                .until(3000, () -> Proof.dialog().contains(getString(R.string.NekoDmSure)))
                .then(400, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .until(3000, () -> d.count(MAIN, null) == 0)
                .then(500, () -> {
                    Proof.that(d.count(MAIN, null) == 0 && page[0].messages.stream().allMatch(m -> m.messageOwner.realId == 0), "Delete all empties the list and the page", states(d.items(MAIN)) + bubbles(page[0]));
                    click(page[0], DELETE_ALL);
                })
                .then(500, () -> {
                    Proof.that(Proof.dialog().isEmpty(), "an empty list is not asked about", Proof.dialog());
                    page[0].finishFragment();
                });
    }

    private static QueuePage open() {
        final QueuePage page = new QueuePage(MAIN);
        LaunchActivity.getLastFragment().presentFragment(page);
        return page;
    }

    private static MessageObject bubble(ChatActivity page, int id) {
        for (MessageObject m : page.messages) if (m.contentType == ChatItemType.MESSAGE && m.getRealId() == id) return m;
        return null;
    }

    private static int bubbles(ChatActivity page) {
        int n = 0;
        for (MessageObject m : page.messages) if (m.contentType == ChatItemType.MESSAGE) n++;
        return n;
    }

    private static ChatMessageCell cell(ChatActivity page, int id) {
        for (int i = 0; i < page.getChatListView().getChildCount(); i++) {
            final View v = page.getChatListView().getChildAt(i);
            if (v instanceof ChatMessageCell && ((ChatMessageCell) v).getMessageObject().getRealId() == id) return (ChatMessageCell) v;
        }
        throw new IllegalStateException(id + " is not on the screen");
    }

    private static void menu(QueuePage page, int id, String claim, int... names) {
        final ArrayList<CharSequence> has = new ArrayList<>();
        page.fillMenu(bubble(page, id), new ArrayList<>(), has, new ArrayList<>());
        final List<String> wanted = new ArrayList<>();
        for (int name : names) wanted.add(getString(name));
        Proof.that(wanted.equals(has), claim, has);
    }

    @SuppressWarnings("unchecked")
    private static String beside(ChatMessageCell cell) throws Exception {
        final StringBuilder keys = new StringBuilder();
        for (ItemSet.Item item : (List<ItemSet.Item>) SaveTest.field(cell.nekoSide, "items")) keys.append(item.key).append(' ');
        return keys.toString();
    }

    /** The official places get the bubble itself. */
    private static void ask(int account, QueuePage page) throws Exception {
        Proof.forget(account, TLMethod_messages_forwardMessages.class);
        Proof.forget(account, TLMethod_channels_readMessageContents.class);
        SendMessagesHelper.getInstance(account).sendMessage(new ArrayList<>(Collections.singletonList(bubble(page, FILE))), OTHER, false, false, true, 0, 0);
        MessagesController.getInstance(account).markMessageContentAsRead(bubble(page, ROUND));
    }

    private static void view(QueuePage page) {
        final ChatMessageCell cell = cell(page, PHOTO);
        cell.getDelegate().didPressImage(cell, cell.getPhotoImage().getCenterX(), cell.getPhotoImage().getCenterY(), false);
    }

    private static boolean offers(int entry) throws Exception {
        return ((ActionBarMenuItem) SaveTest.field(PhotoViewer.getInstance(), "menuItem")).isSubItemVisible(entry);
    }

    private static void press(int entry) throws Exception {
        ((ActionBar) SaveTest.field(PhotoViewer.getInstance(), "actionBar")).actionBarMenuOnItemClick.onItemClick(entry);
    }

    static void click(BaseFragment page, int icon) {
        page.getActionBar().actionBarMenuOnItemClick.onItemClick(icon);
    }

    /** Holds the bubble, then taps an icon of the bar over the selection. */
    private static void select(QueuePage page, int id, int icon) throws Exception {
        final ChatMessageCell cell = cell(page, id);
        final Method hold = ChatActivity.class.getDeclaredMethod("createMenu", View.class, boolean.class, boolean.class, float.class, float.class, boolean.class);
        hold.setAccessible(true);
        hold.invoke(page, cell, false, true, cell.getWidth() / 2f, cell.getHeight() / 2f, true);
        click(page, icon);
    }

    private static void album(int account, Downloads d, ChatActivity chat) {
        final MessageObject.GroupedMessages group = new MessageObject.GroupedMessages();
        for (int id : new int[]{FIRST, SECOND}) group.messages.add(object(account, message(account, id, photo(id))));
        MessageMenu.click(chat, MENU_ADD, group.messages.get(1), group);
        Proof.that(d.find(CHAT, FIRST) == null && d.find(CHAT, SECOND) != null, "of an album only the held message comes into the queue", states(d.items(MAIN)));
        d.items(MAIN).forEach(item -> {
            if (item.messageId >= FIRST) d.remove(Collections.singletonList(item), true, false);
        });
    }

    // endregion
    // region rules

    private static Proof rules(int account, Downloads d) {
        final List<MessageObject> m = new ArrayList<>();
        for (int i = 1; i <= 5; i++) m.add(TestReceiver.message(account, i));
        final boolean[] looked = {false}, written = {false};
        final DownloadQueue[] two = {null};
        final String[] row = {null};
        return new Proof("queue2")
                .then(0, () -> {
                    allowed(account);
                    schedule();
                    TestReceiver.open(account, CHAT);
                })
                .then(1800, () -> add(m.get(0)))
                .then(300, () -> says("the note about one file", R.string.NekoDmAddedOne, getString(R.string.NekoDmAddQueueHint)))
                .then(0, () -> add(m.get(0), m.get(1), m.get(2)))
                .then(300, () -> says("about three with one that is there already", formatString(R.string.NekoDmAddedMany, 2), formatString(R.string.NekoDmExistMany, 1), getString(R.string.NekoDmAddQueueHint)))
                .then(0, () -> add(m.get(0), m.get(1)))
                .then(300, () -> says("about two that are both there", R.string.NekoDmNothingAdded, formatString(R.string.NekoDmExistMany, 2), getString(R.string.NekoDmAddQueueHint)))
                .then(0, () -> add(m.get(0)))
                .then(300, () -> says("about one that is there", R.string.NekoDmExists))
                .then(0, () -> add(object(account, service(account))))
                .then(300, () -> {
                    says("about a service message", R.string.NekoDmNothingAdded);
                    for (int i = 0; i < 3; i++) put(m.get(i));
                    d.look(d.items(MAIN), () -> looked[0] = true);
                })
                .until(3000, () -> looked[0])
                .then(0, () -> {
                    Proof.that(d.count(MAIN, DownloadItem.State.DONE) == 3, "files that came without a word count as downloaded", states(d.items(MAIN)));
                    d.start(MAIN);
                })
                .until(3000, () -> !d.isRunning(MAIN))
                .then(0, () -> {
                    Proof.that(!d.isRunning(MAIN), "a finished queue has nothing to start", states(d.items(MAIN)));
                    MediaFile.of(m.get(1)).place().delete();
                    d.start(MAIN);
                })
                .until(3000, () -> is(d, PERSON, 2, DownloadItem.State.LOADING))
                .then(0, () -> {
                    Proof.that(is(d, PERSON, 2, DownloadItem.State.LOADING) && QueueStatus.shown(d, MAIN).done == 2, "Start brings back a file that was cleared", states(d.items(MAIN)));
                    Downloads.queue(MAIN).parallel = 2;
                    d.add(MAIN, m.subList(3, 5));
                })
                .until(3000, () -> is(d, PERSON, 5, DownloadItem.State.LOADING))
                .then(0, () -> d.startItems(MAIN, Collections.singletonList(d.find(PERSON, 4))))
                .until(3000, () -> is(d, PERSON, 4, DownloadItem.State.LOADING))
                .then(200, () -> {
                    Proof.that(!d.isRunning(MAIN) && ids(d.active(MAIN)).equals("4 "), "a file started by hand loads alone, the two of the run wait", states(d.items(MAIN)));
                    Downloads.queue(MAIN).parallel = 1;
                    two[0] = Downloads.createQueue();
                    move(d, two[0], m.get(2));
                    stored(1, row);
                })
                .until(3000, () -> row[0] != null)
                .then(0, () -> {
                    Proof.that((two[0].id + " now").equals(row[0]), "its place and time are stored", row[0]);
                    d.remove(d.items(MAIN), true, true);
                    d.remove(d.items(two[0].id), true, true);
                    choose(d, two[0], file(account));
                    NekoDb.queue.postRunnable(() -> written[0] = true);
                })
                .until(3000, () -> written[0]);
    }

    private static void add(MessageObject... messages) {
        DownloadAdder.add(Proof.chat(), Arrays.asList(messages));
    }

    private static void says(String claim, int first, String... more) {
        says(claim, getString(first), more);
    }

    private static void says(String claim, String first, String... more) {
        final String note = Proof.note().replace('\n', '|');
        final StringBuilder wanted = new StringBuilder(first).append('|');
        for (String line : more) wanted.append(line).append('|');
        Proof.that(note.contentEquals(wanted), claim, note);
    }

    private static void allowed(int account) {
        final TLGen_Chat chat = MessagesController.getInstance(account).getChat(-CHAT);
        may(account, "a file", true, document(50, "application/pdf", name("Contract.pdf")));
        may(account, "a round video", true, document(51, "video/mp4", round()));
        may(account, "a voice message", true, document(52, "audio/ogg", voice()));
        may(account, "a link with a file", true, link(document(53, "video/mp4", name("Film.mp4")).document, null));
        may(account, "a link with a picture", false, link(null, photo(54).photo));
        may(account, "a text", false, new TLRPC.TL_messageMediaEmpty());
        may(account, "a sticker", false, document(55, "image/webp", sticker()));
        may(account, "a round video that is seen once", false, once(document(56, "video/mp4", round())));
        may(account, "a voice message that is heard once", false, once(document(57, "audio/ogg", voice())));
        Proof.that(!DownloadItem.canAdd(object(account, service(account))), "not for a queue: a new picture of the group", "allowed");
        chat.noforwards = true;
        may(account, "a file of a protected chat", true, document(58, "application/pdf", name("Closed.pdf")));
        Protection.saving.set(false);
        may(account, "the same with the switch off", false, document(58, "application/pdf", name("Closed.pdf")));
        Protection.saving.set(true);
        chat.noforwards = false;
    }

    private static void may(int account, String what, boolean allowed, TLRPC.MessageMedia media) {
        final TLRPC.TL_message m = message(account, 50, media);
        m.noforwards = MessagesController.getInstance(account).getChat(-CHAT).noforwards;
        Proof.that(DownloadItem.canAdd(object(account, m)) == allowed, (allowed ? "for a queue: " : "not for a queue: ") + what, !allowed);
    }

    /** 28 December 2026 is a Monday; no other day is ticked. */
    private static void schedule() {
        final DownloadQueue q = new DownloadQueue(9, "", 9);
        q.days = 1;
        rings("02:00 to 08:00 on Mondays", q, "start 28, stop 28");
        q.startMinute = 22 * 60;
        q.stopMinute = 6 * 60;
        rings("22:00 to 06:00 on Mondays: it ends on Tuesday", q, "start 28, stop 29");
    }

    private static void rings(String claim, DownloadQueue q, String wanted) {
        final List<String> on = new ArrayList<>();
        for (boolean start : new boolean[]{true, false}) {
            for (int day = 27; day < 31; day++) {
                final Calendar at = Calendar.getInstance();
                at.clear();
                at.set(2026, Calendar.DECEMBER, day, (start ? q.startMinute : q.stopMinute) / 60, 0);
                if (DownloadSchedule.isTicked(q, start, at.getTimeInMillis())) on.add((start ? "start " : "stop ") + day);
            }
        }
        Proof.that(String.join(", ", on).equals(wanted), claim, on);
    }

    private static void move(Downloads d, DownloadQueue to, MessageObject third) {
        final DownloadItem one = d.find(PERSON, 1);
        one.added = 1000;
        d.move(Collections.singletonList(one), to.id);
        Proof.that(one.queueId == to.id && one.added > 1_700_000_000, "a file that moves counts as added now", one.queueId + ", " + one.added);
        final Downloads.AddResult result = d.add(to.id, Collections.singletonList(third));
        Proof.that(result.added == 1 && result.existing == 0 && ids(d.items(to.id)).equals("1 3 "), "added to another queue it moves to the end of that one", result.added + ", " + result.existing + ", " + ids(d.items(to.id)));
    }

    private static void stored(int id, String[] row) {
        NekoDb.queue.postRunnable(() -> {
            try (Cursor c = NekoDb.db().rawQuery("SELECT queue_id, added FROM download_item WHERE dialog_id = " + PERSON + " AND msg_id = " + id, null)) {
                row[0] = !c.moveToFirst() ? "no row" : c.getInt(0) + (c.getInt(1) > 1_700_000_000 ? " now" : " then");
            }
        });
    }

    /** The queue that is left is the chosen one after the restart, with one file of a group. */
    private static void choose(Downloads d, DownloadQueue two, MessageObject file) {
        Downloads.setDefaultQueue(two.id);
        Proof.that(Downloads.defaultQueue() == two.id, "another queue is the chosen one", Downloads.defaultQueue());
        Downloads.deleteQueue(two);
        final DownloadQueue next = Downloads.createQueue();
        Proof.that(next.id == two.id && Downloads.defaultQueue() == MAIN, "it is deleted: the main queue takes its place, also when a new one gets the same number", next.id + ", " + Downloads.defaultQueue());
        Downloads.setDefaultQueue(next.id);
        d.add(next.id, Collections.singletonList(file));
    }

    // endregion
    // region after a restart

    private static Proof restarted(int account, Downloads d) throws Exception {
        final int chosen = Downloads.defaultQueue();
        final MessagesController messages = MessagesController.getInstance(account);
        ((Map<?, ?>) SaveTest.field(messages, "chats")).remove(-CHAT);
        final QueuePage page = new QueuePage(chosen);
        return new Proof("queue2")
                .then(0, () -> {
                    Proof.that(chosen > MAIN, "the chosen queue is known at once after a start", chosen);
                    LaunchActivity.getLastFragment().presentFragment(page);
                })
                .until(6000, () -> bubble(page, FILE) != null)
                .then(1000, () -> {
                    final String strip = Downloads.queue(chosen) == null ? "no queue " + chosen : QueueStatus.shown(d, chosen).strip(Downloads.queue(chosen));
                    Proof.that(Proof.texts(page.getFragmentView()).contains(strip) && bubbles(page) == 1, "its page shows it, with its file", strip + " in " + Proof.texts(page.getFragmentView()));
                    Proof.that(messages.getChat(-CHAT) != null, "the chat of the file was not in memory: it is read with the page", messages.getChat(-CHAT));
                });
    }

    // endregion
    // region made-up messages

    static TLRPC.TL_message message(int account, int id, TLRPC.MessageMedia media) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.media = media;
        m.flags |= TLRPC.MESSAGE_FLAG_HAS_MEDIA;
        return placed(account, id, m);
    }

    private static <T extends TLRPC.Message> T placed(int account, int id, T m) {
        m.id = id;
        m.date = 1766600000 + id * 60;
        m.dialog_id = CHAT;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(CHAT);
        m.message = "";
        m.flags |= TLRPC.MESSAGE_FLAG_HAS_FROM_ID;
        return m;
    }

    static MessageObject object(int account, TLRPC.Message m) {
        return new MessageObject(account, m, false, false);
    }

    private static MessageObject file(int account) {
        final TLRPC.TL_message m = message(account, FILE, document(FILE, "application/pdf", name("Contract.pdf")));
        m.message = "Made-up text of a file";
        return object(account, m);
    }

    /** "changed the group photo" */
    private static TLRPC.Message service(int account) {
        final TLRPC.TL_messageService m = new TLRPC.TL_messageService();
        m.action = new TLGen_MessageAction_messageActionChatEditPhoto();
        m.action.photo = photo(SERVICE).photo;
        return placed(account, SERVICE, m);
    }

    private static TLRPC.MessageMedia photo(int id) {
        final TLRPC.TL_photoSize size = new TLRPC.TL_photoSize();
        size.type = "x";
        size.w = 800;
        size.h = 600;
        size.size = 90_000;
        size.location = new TLRPC.TL_fileLocationToBeDeprecated();
        size.location.volume_id = -(880_000 + id);
        size.location.local_id = 'x';
        final TLRPC.TL_messageMediaPhoto media = new TLRPC.TL_messageMediaPhoto();
        media.flags |= 1;
        media.photo = new TLRPC.TL_photo();
        media.photo.id = 880_000 + id;
        media.photo.dc_id = 2;
        media.photo.file_reference = new byte[0];
        media.photo.sizes.add(size);
        return media;
    }

    static TLRPC.MessageMedia document(int id, String type, TLRPC.DocumentAttribute attribute) {
        final TLRPC.TL_messageMediaDocument media = new TLRPC.TL_messageMediaDocument();
        media.flags |= 1;
        media.document = new TLRPC.TL_document();
        media.document.id = 880_000 + id;
        media.document.dc_id = 2;
        media.document.size = 5_000_000;
        media.document.file_reference = new byte[0];
        media.document.mime_type = type;
        media.document.attributes.add(attribute);
        return media;
    }

    private static TLRPC.MessageMedia link(TLRPC.Document document, TLRPC.Photo photo) {
        final TLRPC.TL_messageMediaWebPage media = new TLRPC.TL_messageMediaWebPage();
        media.webpage = new TLGen_WebPage_webPage();
        media.webpage.url = "https://example.com/film";
        media.webpage.type = document == null ? "photo" : "video";
        media.webpage.document = document;
        media.webpage.photo = photo;
        return media;
    }

    private static TLRPC.MessageMedia once(TLRPC.MessageMedia media) {
        media.ttl_seconds = 0x7FFFFFFF;
        media.flags |= 4;
        return media;
    }

    static TLRPC.DocumentAttribute name(String name) {
        final TLRPC.TL_documentAttributeFilename attribute = new TLRPC.TL_documentAttributeFilename();
        attribute.file_name = name;
        return attribute;
    }

    static TLRPC.DocumentAttribute round() {
        final TLRPC.TL_documentAttributeVideo attribute = new TLRPC.TL_documentAttributeVideo();
        attribute.round_message = true;
        attribute.w = attribute.h = 384;
        attribute.duration = 3;
        return attribute;
    }

    private static TLRPC.DocumentAttribute voice() {
        final TLRPC.TL_documentAttributeAudio attribute = new TLRPC.TL_documentAttributeAudio();
        attribute.voice = true;
        attribute.duration = 3;
        return attribute;
    }

    private static TLRPC.DocumentAttribute sticker() {
        final TLRPC.TL_documentAttributeSticker attribute = new TLRPC.TL_documentAttributeSticker();
        attribute.alt = "";
        attribute.stickerset = new TLGen_InputStickerSet_inputStickerSetEmpty();
        return attribute;
    }

    private static void store(int account, MessageObject... messages) {
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (MessageObject m : messages) list.messages.add(m.messageOwner);
        MessagesStorage.getInstance(account).putMessages(list, CHAT, -1, 0, false, 0, 0);
    }

    // endregion
    // region files

    private static File place(MessageObject m) {
        final File place = MediaFile.of(m).place();
        place.getParentFile().mkdirs();
        return place;
    }

    private static void put(MessageObject m) throws Exception {
        Files.write(place(m).toPath(), new byte[]{1, 2, 3});
    }

    private static void picture(MessageObject m) throws Exception {
        final Bitmap image = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888);
        image.eraseColor(0xFF3366AA);
        try (OutputStream out = new FileOutputStream(place(m))) {
            image.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }
    }

    /** As when Telegram has loaded it. */
    static void arrives(int account, MessageObject m) throws Exception {
        put(m);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.fileLoaded, MediaFile.of(m).name, place(m));
    }

    private static boolean is(Downloads d, long dialog, int id, DownloadItem.State state) {
        final DownloadItem item = d.find(dialog, id);
        return item != null && item.state == state;
    }

    private static String ids(Collection<DownloadItem> items) {
        final StringBuilder all = new StringBuilder();
        for (DownloadItem item : items) all.append(item.messageId).append(' ');
        return all.toString();
    }

    static String states(Collection<DownloadItem> items) {
        final StringBuilder all = new StringBuilder();
        for (DownloadItem item : items) all.append(item.messageId).append(' ').append(item.state).append(item.manual ? " by hand, " : ", ");
        return all.toString();
    }

    // endregion
}
