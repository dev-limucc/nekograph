package org.nekograph.feature.forward;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.URLSpan;
import android.util.SparseBooleanArray;
import android.util.SparseIntArray;
import android.view.View;

import androidx.collection.LongSparseArray;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.core.Setting;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategoriesTest;
import org.nekograph.feature.categories.Category;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.select.MessageActions;
import org.nekograph.feature.select.PeopleActions;
import org.nekograph.feature.tabs.TabBorder;
import org.nekograph.feature.tabs.TabLook;
import org.nekograph.feature.tabs.Tabs;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AudioPlayerAlert;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ChatAttachAlert;
import org.telegram.ui.Components.ChatAttachAlertDocumentLayout;
import org.telegram.ui.Components.EditTextEmoji;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.TextStyleSpan;
import org.telegram.ui.Components.URLSpanReplacement;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PhotoViewer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/** What is sent again as new, the forward sheet with its tabs and categories, and every menu that leads to it. The chat {@link #FIRST} is open with 12 messages. */
public final class ForwardTest {

    private static final long FIRST = 880_000_001L, OTHER = 880_000_006L, ROBOT = 880_000_009L, CLOSED = -990_003L, GROUP = -990_007L, CHANNEL = -990_008L;
    /** The first is only in the storage, the second is in no list. */
    private static final long LATE = 880_000_040L, FOUND = 880_000_041L;
    private static final long TOWN = 990_060L;
    /** Nothing else is sent to this one. */
    private static final long LIVE = 880_000_014L;
    private static final int LONG = 1500;
    private static final int DAY = 24 * 60 * 60;
    private static final int WORK = 2, SEEN_ONCE = 0x7FFFFFFF, HAS_TIMER = 4, TEXT = 11, ARROW = 11;
    private static final String DICE = "\uD83C\uDFB2";

    private ForwardTest() {
    }

    // region sent again as new

    /** A photo that can be seen once and lies on this phone, locked as Telegram keeps it. */
    public static String once(int account) throws Exception {
        final TLRPC.TL_message m = message(account, FIRST, 71, ProtectedTest.photo(761_071));
        m.media.ttl_seconds = SEEN_ONCE;
        m.media.flags |= HAS_TIMER;
        final ByteArrayOutputStream picture = new ByteArrayOutputStream();
        Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, picture);
        SaveTest.lock(FileLoader.getInstance(account).getPathToAttach(m.media.photo.sizes.get(0), true), picture.toByteArray());
        final MessageObject photo = new MessageObject(account, m, false, false);
        Protection.once.set(false);
        Protection.saving.set(false);
        final String official = photo.canForwardMessage() + " " + FileSave.can(photo);
        Protection.saving.set(true);
        Check.same("what can be seen once is forwarded and saved by hand where the app opens what is forbidden", "false false | true true", official + " | " + photo.canForwardMessage() + " " + FileSave.can(photo));
        Proof.that(!Protection.keepsOpened(photo.getDialogId()), "that alone does not keep it after it was seen", "it does");
        Protection.once.set(true);
        final MessageCopies copies = MessageCopies.of(true, false, true, 0, 0, null, 0, 0);
        final boolean[] sent = new boolean[1];
        copies.sent = any -> sent[0] = any;
        copies.send(account, Collections.singletonList(photo), OTHER);
        return new Proof("once")
                .until(8000, () -> sent[0])
                .then(1500, () -> {
                    final List<TLRPC.Message> waiting = waiting(account, OTHER);
                    final TLRPC.Message copy = waiting.isEmpty() ? null : waiting.get(0);
                    final boolean right = copy != null && copy.media.photo != null && copy.media.photo.id == 0 && copy.media.ttl_seconds == 0 && copy.fwd_from == null && copy.attachPath != null && new File(copy.attachPath).exists();
                    Proof.that(right, "it waits in the other chat as a new photo with its file, without the limit", copy == null ? "nothing waits" : copy.media.getClass().getSimpleName() + " " + copy.media.ttl_seconds + " " + copy.attachPath);
                    Protection.once.reset(0);
                })
                .run();
    }

    /** Changed on the page for special forwarding: the words under a live photo, a text that is too long for a caption, and an address under the same words. */
    public static String changed(int account) throws Exception {
        final TLRPC.TL_message m = message(account, FIRST, 79, ProtectedTest.photo(761_079));
        m.message = "Old words";
        m.media.live_photo = true;
        m.media.document = new TLRPC.TL_document();
        m.media.document.id = 761_080;
        m.media.document.dc_id = 2;
        m.media.document.mime_type = "video/mp4";
        m.media.document.size = 3;
        m.media.document.file_reference = new byte[0];
        final TLRPC.TL_documentAttributeVideo motion = new TLRPC.TL_documentAttributeVideo();
        motion.w = 800;
        motion.h = 600;
        motion.duration = 2;
        m.media.document.attributes.add(motion);
        final MessageObject photo = new MessageObject(account, m, false, false);
        final ByteArrayOutputStream picture = new ByteArrayOutputStream();
        Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, picture);
        write(FileLoader.getInstance(account).getPathToAttach(m.media.photo.sizes.get(0), true), picture.toByteArray());
        write(MediaFile.moving(photo).place(), new byte[]{1, 2, 3});
        MessageText.set(account, photo, "New words");
        final MessageCopies copies = MessageCopies.of(true, false, true, 0, 0, null, 0, 0);
        final boolean[] sent = new boolean[1];
        copies.sent = any -> sent[0] = any;
        copies.send(account, Collections.singletonList(photo), LIVE);

        final TLRPC.TL_message card = message(account, FIRST, 78, new TLRPC.TL_messageMediaWebPage());
        card.media.webpage = new TLGen_WebPage_webPageEmpty();
        card.message = "Read this";
        final TLRPC.TL_messageEntityTextUrl under = new TLRPC.TL_messageEntityTextUrl();
        under.offset = 5;
        under.length = 4;
        under.url = "https://one.example/";
        card.entities.add(under);
        final MessageObject link = new MessageObject(account, card, false, false);
        final SpannableStringBuilder text = MessageText.get(link);
        final TextStyleSpan.TextStyleRun bold = new TextStyleSpan.TextStyleRun();
        bold.flags |= TextStyleSpan.FLAG_STYLE_BOLD;
        text.setSpan(new TextStyleSpan(bold), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        MessageText.set(account, link, text);
        final String kept = card.media.getClass().getSimpleName();
        for (URLSpan old : text.getSpans(0, text.length(), URLSpan.class)) text.removeSpan(old);
        text.setSpan(new URLSpanReplacement("https://two.example/"), 5, 9, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        MessageText.set(account, link, text);
        Check.same("a link keeps its card while only the look of the words changes, not with another address under them", "TL_messageMediaWebPage TL_messageMediaEmpty", kept + " " + card.media.getClass().getSimpleName());

        final TLRPC.TL_message caption = message(account, FIRST, 77, ProtectedTest.photo(761_077));
        caption.message = new String(new char[LONG]).replace('\0', 'a');
        return new Proof("changed")
                .until(8000, () -> sent[0])
                .then(1500, () -> {
                    final StringBuilder now = new StringBuilder();
                    for (TLRPC.Message copy : waiting(account, LIVE)) now.append(copy.message).append(copy.fwd_from == null ? "" : " forwarded").append(copy.attachPath != null && new File(copy.attachPath).exists() ? " with its file, " : " without a file, ");
                    Check.same("a live photo goes out with the text that was changed", "New words with its file, ", now);
                    Proof.show(new SpecialForwardPage(Collections.singletonList(new MessageObject(account, caption, false, false))));
                })
                .then(1200, () -> {
                    final CharSequence typed = Proof.chat().getChatActivityEnterView().getFieldText();
                    Proof.that(typed != null && typed.length() == LONG, "a long text under a photo is there to its end", typed == null ? null : typed.length());
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .run();
    }

    private static void write(File file, byte[] what) throws Exception {
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), what);
    }

    /** Where polls and lists are made anew, what a new one keeps, and a poll and a dice of a protected group on their way into another one. */
    public static String polls(int account) {
        final TLRPC.TL_messageMediaPoll open = poll(false), pictures = poll(false), quiz = poll(true), known = poll(true);
        pictures.attached_media = new TLRPC.TL_messageMediaPhoto();
        final StringBuilder can = new StringBuilder();
        for (long chat : new long[]{GROUP, CHANNEL, ROBOT, FIRST, DialogObject.makeEncryptedDialogId(5)}) can.append(PollCopy.can(account, open, chat)).append(' ');
        Check.same("a poll is made anew in groups, channels and with bots; not for a person, in a secret chat or with pictures, and no list without Premium", "true true true false false false false",
                can + "" + PollCopy.can(account, pictures, GROUP) + " " + PollCopy.can(account, new TLRPC.TL_messageMediaToDo(), GROUP));
        final TLGen_PollAnswerVoters_pollAnswerVoters votes = new TLGen_PollAnswerVoters_pollAnswerVoters();
        votes.correct = true;
        votes.option = known.poll.answers.get(1).option;
        known.results.results.add(votes);
        known.results.solution = "Because";
        Check.same("a quiz stays one when its right answer is known here, and nobody sees who votes in a channel", "quiz false, voters true, [], options 01 null | quiz true, voters false, [1], options 01 Because",
                line(quiz, PollCopy.poll(quiz, false)) + " | " + line(known, PollCopy.poll(known, true)));
        final TLRPC.TL_messageMediaDice dice = new TLRPC.TL_messageMediaDice();
        dice.emoticon = DICE;
        dice.value = 4;
        final TLGen_Chat closed = MessagesController.getInstance(account).getChat(-CLOSED), group = MessagesController.getInstance(account).getChat(-GROUP);
        closed.noforwards = group.creator = true;
        MessageCopies.of(true, false, true, 0, 0, null, 0, 0).send(account, Arrays.asList(new MessageObject(account, message(account, CLOSED, 72, open), false, false), new MessageObject(account, message(account, CLOSED, 73, dice), false, false)), GROUP);
        return new Proof("polls")
                .then(1500, () -> {
                    closed.noforwards = group.creator = false;
                    final List<TLRPC.Message> waiting = waiting(account, GROUP);
                    final StringBuilder now = new StringBuilder();
                    for (TLRPC.Message m : waiting) now.append(m.media instanceof TLRPC.TL_messageMediaPoll ? ((TLRPC.TL_messageMediaPoll) m.media).poll.question.text : m.media instanceof TLRPC.TL_messageMediaDice ? "dice " + ((TLRPC.TL_messageMediaDice) m.media).value : m.message + " with " + m.media).append(m.fwd_from == null ? ", " : " forward, ");
                    Check.same("a poll and a dice of a protected group wait in the other one as new ones", "dice -1, Tea or coffee?, ", now);
                })
                .run();
    }

    private static TLRPC.TL_messageMediaPoll poll(boolean quiz) {
        final TLRPC.TL_messageMediaPoll media = new TLRPC.TL_messageMediaPoll();
        media.results = new TLGen_PollResults_pollResults();
        media.poll = new TLGen_Poll_poll();
        media.poll.id = 5;
        media.poll.quiz = quiz;
        media.poll.public_voters = true;
        media.poll.question.text = "Tea or coffee?";
        for (String text : new String[]{"Tea", "Coffee"}) {
            final TLRPC.TL_pollAnswer answer = new TLRPC.TL_pollAnswer();
            answer.text = new TLRPC.TL_textWithEntities();
            answer.text.text = text;
            answer.option = text.getBytes();
            media.poll.answers.add(answer);
        }
        return media;
    }

    private static String line(TLRPC.TL_messageMediaPoll from, TLRPC.TL_messageMediaPoll copy) {
        final StringBuilder options = new StringBuilder();
        for (TLRPC.PollAnswer answer : copy.poll.answers) options.append(new String(answer.option));
        return "quiz " + copy.poll.quiz + ", voters " + copy.poll.public_voters + ", " + PollCopy.right(from) + ", options " + options + " " + copy.results.solution;
    }

    private static TLRPC.TL_message message(int account, long chat, int id, TLRPC.MessageMedia media) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = id;
        m.date = 1766600000;
        m.dialog_id = chat;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(chat);
        m.message = "";
        m.media = media;
        m.flags |= 256 | 512;
        return m;
    }

    /** What waits to be sent in this chat, the newest first. */
    private static List<TLRPC.Message> waiting(int account, long dialog) throws Exception {
        return rows(account, "messages_v2", dialog);
    }

    private static List<TLRPC.Message> rows(int account, String table, long dialog) throws Exception {
        final List<TLRPC.Message> all = new ArrayList<>();
        final SQLiteCursor c = MessagesStorage.getInstance(account).getDatabase().queryFinalized("SELECT data FROM " + table + " WHERE mid < 0 AND uid = ? ORDER BY mid ASC", dialog);
        while (c.next()) {
            final NativeByteBuffer data = c.byteBufferValue(0);
            final TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
            m.readAttachPath(data, 0);
            data.reuse();
            all.add(m);
        }
        c.dispose();
        return all;
    }

    // endregion
    // region nothing is lost or refused on the way

    /** A poll whose votes are public: "Select all" of the sheet, and the official list of chats when the sheet is switched off. */
    public static String every(int account) {
        final ChatActivity chat = Proof.chat();
        final ArrayList<MessageObject> open = new ArrayList<>(Collections.singletonList(new MessageObject(account, message(account, FIRST, 76, poll(false)), false, false)));
        ForwardSheet.open(chat, open, null, () -> {});
        return new Proof("every")
                .then(900, () -> Check.press(sheet().getWindow().getDecorView(), getString(R.string.AccDescrMoreOptions)))
                .then(600, () -> Proof.tap(getString(R.string.SelectAll)))
                .then(600, () -> {
                    final TreeSet<Long> wanted = shown(), channels = chats(account, ChatObject::isChannelAndNotMegaGroup);
                    Proof.that(wanted.removeAll(channels) && !wanted.isEmpty(), "the sheet has groups, people and own channels", shown());
                    Check.same("Select all leaves out the channels, which take no poll with public votes", wanted, chosen());
                    sheet().dismiss();
                    ForwardSheet.many.set(false);
                    ForwardSheet.start(chat, open, null, () -> {});
                })
                .then(1200, () -> {
                    final BaseFragment page = LaunchActivity.getLastFragment();
                    Check.same("without the sheet the official list of chats is told that the votes are public", 2, SaveTest.field(page, "hasPoll"));
                    page.finishFragment(false);
                    ForwardSheet.many.reset(account);
                })
                .run();
    }

    /** One chat of the folder "Work" lies further down than what is loaded so far; another one was found by the search. */
    public static String more(int account) throws Exception {
        final MessagesController controller = MessagesController.getInstance(account);
        final MessagesController.DialogFilter work = controller.dialogFiltersById.get(WORK);
        ForwardSheet.startTab.set(1);
        TabLook.FORWARD.local.set(false);
        controller.putUser(person(FOUND), false);
        store(account, LATE);
        work.alwaysShow.add(LATE);
        ((SparseBooleanArray) SaveTest.field(controller, "loadingDialogs")).put(0, false);
        ((SparseIntArray) SaveTest.field(controller, "nextDialogsCacheOffset")).put(0, 0);
        ((SparseBooleanArray) SaveTest.field(controller, "dialogsEndReached")).put(0, false);
        for (String end : new String[]{"dialogsEndReached", "serverDialogsEndReached"}) ((SparseBooleanArray) SaveTest.field(controller, end)).put(1, true);
        return new Proof("more")
                .then(600, ForwardTest::open)
                .then(900, () -> strip().scrollToTab(strip().getTab(2), 2))
                .until(6000, () -> shown().contains(LATE))
                .then(300, () -> {
                    Check.same("a tab loads on until the chats of its folder are there", ids(Arrays.asList(CLOSED, LATE, FIRST)), shown());
                    strip().scrollToTab(strip().getTab(0), 0);
                    tick(FOUND);
                })
                .then(500, () -> strip().scrollToTab(strip().getTab(2), 2))
                .then(500, () -> strip().scrollToTab(strip().getTab(0), 0))
                .then(500, () -> {
                    Proof.that(shown().contains(FOUND), "a chosen chat that the search has found stays in the list when the tab changes", shown());
                    sheet().dismiss();
                    work.alwaysShow.remove(LATE);
                    ForwardSheet.startTab.reset(account);
                    TabLook.FORWARD.local.reset(account);
                })
                .run();
    }

    /** A person with one message whom only the storage knows. */
    private static void store(int account, long person) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        final TLGen_messages_Messages_messages last = new TLGen_messages_Messages_messages();
        final TLRPC.TL_message m = message(account, person, 1, new TLRPC.TL_messageMediaEmpty());
        m.date = 1766000000;
        m.message = "Long ago";
        last.messages.add(m);
        storage.putUsersAndChats(new ArrayList<>(Collections.singletonList(person(person))), new ArrayList<>(), true, true);
        storage.putMessages(last, person, -1, 0, false, 0, 0);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                storage.getDatabase().executeFast("REPLACE INTO dialogs(did, date, unread_count, last_mid, inbox_max, outbox_max, last_mid_i, unread_count_i, pts, date_i, pinned, flags, folder_id, data, unread_reactions, last_mid_group, ttl_period, unread_poll_votes) VALUES("
                        + person + "," + m.date + ",0,1,0,0,0,0,0,0,0,0,0,NULL,0,NULL,0,0)").stepThis().dispose();
            } catch (Exception e) {
                Proof.say("FAIL a chat is not stored: " + e);
            }
        });
    }

    private static TLGen_User person(long id) {
        final TLGen_User_user user = new TLGen_User_user();
        user.id = user.access_hash = id;
        user.first_name = "Late";
        user.flags = 1 | 2;
        return user;
    }

    /** The chats that are chosen in the sheet. */
    @SuppressWarnings("unchecked")
    private static TreeSet<Long> chosen() throws Exception {
        final LongSparseArray<TLGen_Dialog> all = (LongSparseArray<TLGen_Dialog>) SaveTest.field(sheet(), "selectedDialogs");
        final TreeSet<Long> ids = new TreeSet<>();
        for (int i = 0; i < all.size(); i++) ids.add(all.keyAt(i));
        return ids;
    }

    /** Chooses a chat that is not in the list, as the search does. */
    @SuppressWarnings("unchecked")
    private static void tick(long person) throws Exception {
        final TLGen_Dialog_dialog d = new TLGen_Dialog_dialog();
        d.id = person;
        d.peer = new TLGen_Peer_peerUser();
        d.peer.user_id = person;
        ((LongSparseArray<TLGen_Dialog>) SaveTest.field(sheet(), "selectedDialogs")).put(person, d);
    }

    /** Planned for tomorrow and then every week, with a comment. */
    public static String weekly(int account) {
        final int tomorrow = ConnectionsManager.getInstance(account).getCurrentTime() + DAY, week = 7 * DAY;
        open();
        return new Proof("weekly")
                .then(900, () -> {
                    final List<?> dialogs = (List<?>) SaveTest.field(sheet(), "shown");
                    int at = 0;
                    while (((TLGen_Dialog) dialogs.get(at)).id != OTHER) at++;
                    // the first row is the place under the title
                    ((RecyclerListView) SaveTest.field(sheet(), "gridView")).getOnItemClickListener().onItemClick(null, at + 1);
                    ((EditTextEmoji) SaveTest.field(sheet(), "commentTextView")).setText("Every week");
                })
                .then(600, () -> {
                    final Method send = ForwardSheet.class.getDeclaredMethod("send", boolean.class, int.class, int.class);
                    send.setAccessible(true);
                    send.invoke(sheet(), true, tomorrow, week);
                })
                .then(1500, () -> {
                    asked(account, "a planned message that comes again every week is forwarded as such", false, tomorrow, week);
                    final StringBuilder comments = new StringBuilder();
                    for (TLRPC.Message m : rows(account, "scheduled_messages_v2", OTHER)) if (m.message.equals("Every week")) comments.append(m.date).append(' ').append(m.schedule_repeat_period);
                    Check.same("and so is its comment", tomorrow + " " + week, comments);
                    open();
                })
                .then(900, ForwardTest::intoSecret)
                .run();
    }

    /** A secret chat is chosen beside a usual one. */
    @SuppressWarnings("unchecked")
    private static void intoSecret() throws Exception {
        final ForwardSheet sheet = sheet();
        final LongSparseArray<TLGen_Dialog> chosen = (LongSparseArray<TLGen_Dialog>) SaveTest.field(sheet, "selectedDialogs");
        final ActionBarPopupWindow.ActionBarPopupWindowLayout menu = new ActionBarPopupWindow.ActionBarPopupWindowLayout(LaunchActivity.instance);
        final ArrayList<MessageObject> messages = new ArrayList<>(Collections.singletonList(cell().getMessageObject()));
        Proof.put(sheet, "captioned", false);
        Proof.put(sheet, "grouped", false);
        Proof.put(sheet, "noPreview", false);
        chosen.put(OTHER, new TLGen_Dialog_dialog());
        sheet.addSchedule(menu, () -> {});
        final String usual = menu.getItemsCount() + " " + sheet.canSendCopies(messages);
        chosen.put(DialogObject.makeEncryptedDialogId(5), new TLGen_Dialog_dialog());
        sheet.addSchedule(menu, () -> {});
        Check.same("nothing is planned when a secret chat is among the chosen ones, and without captions it gets copies", "1 false, 1 true", usual + ", " + menu.getItemsCount() + " " + sheet.canSendCopies(messages));
        chosen.clear();
        sheet.dismiss();
    }

    /** The official list of chats, opened by the viewer and by the music player: its button was held, for tomorrow without a sound and then every week. */
    public static String held(int account) throws Exception {
        final int tomorrow = ConnectionsManager.getInstance(account).getCurrentTime() + DAY, week = 7 * DAY;
        final MessageObject photo = new MessageObject(account, message(account, FIRST, 78, ProtectedTest.photo(761_078)), false, false);
        final PhotoViewer viewer = PhotoViewer.getInstance();
        ForwardSheet.many.set(false);
        viewer.setParentActivity(LaunchActivity.instance);
        viewer.openPhoto(photo, FIRST, 0, 0, new PhotoViewer.EmptyPhotoViewerProvider(), true);
        return new Proof("held")
                .then(1200, () -> ((View) SaveTest.field(viewer, "sendItem")).performClick())
                .then(1500, () -> choose(OTHER, null, false, tomorrow, week))
                .then(1500, () -> {
                    asked(account, "what the viewer forwards goes without a sound, at the chosen time and again", true, tomorrow, week);
                    ForwardSheet.many.reset(account);
                    final Method forward = AudioPlayerAlert.class.getDeclaredMethod("forward", MessageObject.class);
                    forward.setAccessible(true);
                    forward.invoke(new AudioPlayerAlert(LaunchActivity.instance, null), photo);
                })
                .then(1500, () -> choose(OTHER, null, false, tomorrow, week))
                .then(1500, () -> asked(account, "and so does what the music player forwards", true, tomorrow, week))
                .run();
    }

    /** Answers the list of chats in front the way its own button does. */
    private static void choose(long chat, String comment, boolean sound, int date, int repeat) throws Exception {
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        ((DialogsActivity.DialogsActivityDelegate) SaveTest.field(page, "delegate")).didSelectDialogs(page, new ArrayList<>(Collections.singletonList(MessagesStorage.TopicKey.of(chat, 0))), comment, false, sound, date, repeat, null);
    }

    /** What Telegram is asked to forward, and how. */
    private static void asked(int account, String claim, boolean silent, int date, int repeat) throws Exception {
        final Map.Entry<Integer, TLMethod_messages_forwardMessages> waits = Proof.asked(account, TLMethod_messages_forwardMessages.class);
        final TLMethod_messages_forwardMessages now = waits == null ? new TLMethod_messages_forwardMessages() : waits.getValue();
        Check.same(claim, "silent " + silent + ", " + date + ", " + repeat, "silent " + now.silent + ", " + now.schedule_date + ", " + now.schedule_repeat_period);
        Proof.forget(account, TLMethod_messages_forwardMessages.class);
    }

    /** What the special forward and "Repeat" ask of a chat, and what is written while a chat is chosen for a contact. */
    public static String ways(int account) throws Exception {
        final ChatActivity chat = Proof.chat();
        final MessageObject refused = new MessageObject(account, message(account, FIRST, 77, ProtectedTest.photo(761_077)), false, false);
        refused.wasProtected = true;
        Proof.that(Protection.all(new SpecialForwardPage(Collections.singletonList(refused)).pageMessages()), "what the server does not forward is still known as such in the special forward, so that its file is sent anew", "it would go as the server has it");
        final List<MessageObject> one = Collections.singletonList(cell().getMessageObject());
        final int before = waiting(account, FIRST).size();
        final TLGen_Chat group = MessagesController.getInstance(account).getChat(-GROUP);
        final ChatActivity direct = new ChatActivity(new Bundle()) {
            @Override
            public long getDialogId() {
                return GROUP;
            }

            @Override
            public boolean checkSlowModeAlert() {
                return true;
            }

            @Override
            public long getSendMonoForumPeerId() {
                return OTHER;
            }
        };
        group.creator = true;
        MessageActions.repeat(direct, one);
        chat.getChatActivityEnterView().setSlowModeTimer(ConnectionsManager.getInstance(account).getCurrentTime() + 60);
        MessageActions.repeat(chat, one);
        return new Proof("ways")
                .then(1500, () -> {
                    group.creator = false;
                    Proof.that(waiting(account, FIRST).size() == before && Proof.screen().contains(getString(R.string.Slowmode) + "|"), "Repeat sends nothing while slow mode counts down and says how long it takes", waiting(account, FIRST).size() - before + " sent, " + Proof.screen());
                    Proof.tap(getString(R.string.OK));
                    chat.getChatActivityEnterView().setSlowModeTimer(0);
                    final List<TLRPC.Message> sent = waiting(account, GROUP);
                    Check.same("among the messages to a channel Repeat names the person whose talk is open", OTHER, sent.isEmpty() ? "nothing is sent" : DialogObject.getPeerDialogId(sent.get(0).saved_peer_id));
                    final TLGen_User other = MessagesController.getInstance(account).getUser(OTHER);
                    // Telegram sends nobody without a number
                    other.phone = "12025550123";
                    PeopleActions.share(chat, new ArrayList<>(Collections.singletonList(other)), () -> {});
                })
                .then(1200, () -> choose(ROBOT, "Call her", true, 0, 0))
                .then(1500, () -> {
                    final StringBuilder now = new StringBuilder();
                    for (TLRPC.Message m : waiting(account, ROBOT)) now.append(m.media instanceof TLRPC.TL_messageMediaContact ? "contact " + m.media.user_id : m.message).append(", ");
                    Check.same("the comment that is written for a contact is sent behind it", "Call her, contact " + OTHER + ", ", now);
                })
                .run();
    }

    /** What another app gives, in the official list of chats: what stands in its field goes along, to every chosen chat, and nothing that was taken out of it. */
    public static String given(int account) throws Exception {
        final int tomorrow = ConnectionsManager.getInstance(account).getCurrentTime() + DAY, week = 7 * DAY;
        final File file = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "given.jpg");
        try (FileOutputStream out = new FileOutputStream(file)) {
            Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, out);
        }
        final ArrayList<String> files = new ArrayList<>(Collections.singletonList(file.getPath()));
        final SendMessagesHelper.SendingMediaInfo picture = new SendMessagesHelper.SendingMediaInfo();
        picture.path = file.getPath();
        final String much = String.join("", Collections.nCopies(1100, "a"));
        final long[] opened = new long[1];
        share("sendingText", "Read this");
        return new Proof("given")
                .then(1200, () -> answer(text -> text + ", it is good"))
                .then(1500, () -> {
                    Check.same("a shared text goes together with what is written to it", "Read this, it is good|Read this, it is good|", newest(account, 1));
                    share("documentsPathsArray", files, "documentsOriginalPathsArray", files, "sendingText", "Made with another app");
                })
                .then(1200, () -> answer(text -> ""))
                .then(1500, () -> {
                    Check.same("a text that was taken out of the field does not go with the file", "file |file |", newest(account, 1));
                    share("voicePath", file.getPath());
                })
                .then(1200, () -> answer(text -> "Listen"))
                .then(1500, () -> {
                    Check.same("what is written to a shared voice message goes to every chosen chat", "file Listen|file Listen|", newest(account, 1));
                    share("photoPathsArray", new ArrayList<>(Collections.singletonList(picture)), "sendingText", much);
                })
                .then(1200, () -> answer(text -> text))
                .then(3000, () -> {
                    Check.same("a text that is too long for a picture goes as its own message", much + "|" + much + "|", newest(account, 2).replace("photo |", ""));
                    share("documentsPathsArray", files, "documentsOriginalPathsArray", files);
                })
                .then(1200, () -> choose(OTHER, null, false, tomorrow, week))
                .then(1500, () -> {
                    final StringBuilder planned = new StringBuilder();
                    for (TLRPC.Message m : rows(account, "scheduled_messages_v2", OTHER)) if (m.media instanceof TLRPC.TL_messageMediaDocument) planned.append(m.silent).append(' ').append(m.date).append(' ').append(m.schedule_repeat_period);
                    Check.same("a shared file is planned without a sound and again every week", "true " + tomorrow + " " + week, planned);
                    town(account, true);
                    share("sendingText", "Read this");
                })
                .then(1200, ForwardTest::visit)
                .then(1200, () -> {
                    opened[0] = ((DialogsActivity) LaunchActivity.getLastFragment()).getCommunityId();
                    LaunchActivity.instance.onBackPressed();
                })
                .then(1200, () -> {
                    final BaseFragment page = LaunchActivity.getLastFragment();
                    Check.same("Back from the list of a community leads to the list before it", TOWN + " Read this", opened[0] + " " + (page instanceof DialogsActivity ? ((DialogsActivity) page).getSharedMediaCaption() : page));
                    visit();
                })
                .then(1200, () -> {
                    opened[0] = ((DialogsActivity) LaunchActivity.getLastFragment()).getCommunityId();
                    answer(text -> text + ", neighbours");
                })
                .then(1500, () -> {
                    Check.same("in the list of a community the shared text stands in the field as well", TOWN + " Read this, neighbours|Read this, neighbours|", opened[0] + " " + newest(account, 1));
                    town(account, false);
                })
                .run();
    }

    /** Taps the row of the community in the list in front. */
    private static void visit() throws Exception {
        final RecyclerListView list = ((DialogsActivity.ViewPage[]) SaveTest.field(LaunchActivity.getLastFragment(), "viewPages"))[0].listView;
        for (int i = 0; i < list.getChildCount(); i++) {
            final View row = list.getChildAt(i);
            if (!(row instanceof DialogCell) || ((DialogCell) row).getDialogId() != -TOWN) continue;
            ((RecyclerListView.OnItemClickListenerExtended) SaveTest.field(list, "onItemClickListenerExtended")).onItemClick(row, list.getChildAdapterPosition(row), 0, 0);
            return;
        }
    }

    /** Two people belong to a community whose chats share one row, or no longer. */
    private static void town(int account, boolean together) {
        final MessagesController controller = MessagesController.getInstance(account);
        final TLGen_Chat_community town = new TLGen_Chat_community();
        town.id = TOWN;
        town.title = "Town";
        town.photo = new TLRPC.TL_chatPhotoEmpty();
        town.collapsed_in_dialogs = together;
        controller.putChat(town, false);
        for (long id : new long[]{OTHER, ROBOT}) controller.getUser(id).linked_community_id = together ? TOWN : 0;
        if (!together) controller.dialogs_dict.remove(-TOWN);
        controller.sortDialogs(null);
    }

    /** Fields of the activity, each with what the other app gave. */
    private static void share(Object... given) throws Exception {
        for (int i = 0; i < given.length; i += 2) {
            final Field field = LaunchActivity.class.getDeclaredField((String) given[i]);
            field.setAccessible(true);
            field.set(LaunchActivity.instance, given[i + 1]);
        }
        final Method open = LaunchActivity.class.getDeclaredMethod("openDialogsToSend", boolean.class);
        open.setAccessible(true);
        open.invoke(LaunchActivity.instance, false);
    }

    /** Chooses two chats in the list, changes what stands in its field and presses the button. */
    private static void answer(UnaryOperator<CharSequence> text) throws Exception {
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        final Method count = DialogsActivity.class.getDeclaredMethod("updateSelectedCount");
        count.setAccessible(true);
        for (long chat : new long[]{OTHER, ROBOT}) {
            page.addOrRemoveSelectedDialog(chat, null);
            count.invoke(page);
        }
        final ChatActivityEnterView field = (ChatActivityEnterView) SaveTest.field(page, "commentView");
        field.setFieldText(text.apply(field.getFieldText()));
        ((View) SaveTest.field(page, "writeButton")).performClick();
    }

    /** The newest messages that wait in these two chats, each with what it carries and its words. */
    private static String newest(int account, int count) throws Exception {
        final StringBuilder all = new StringBuilder();
        for (long chat : new long[]{OTHER, ROBOT}) {
            for (TLRPC.Message m : waiting(account, chat).subList(0, count)) {
                all.append(m.media instanceof TLRPC.TL_messageMediaPhoto ? "photo " : m.media instanceof TLRPC.TL_messageMediaDocument ? "file " : "").append(m.message).append('|');
            }
        }
        return all.toString();
    }

    // endregion
    // region the sheet

    /** The folders of the sheet and of the main list, the categories, the width and the margin of the tabs, and the sheet without tabs. */
    public static String sheet(int account) {
        final MessagesController controller = MessagesController.getInstance(account);
        final MessagesController.DialogFilter work = controller.dialogFiltersById.get(WORK);
        final TLGen_Chat helped = controller.getChat(-GROUP);
        final TabLook look = TabLook.FORWARD;
        final String all = getString(R.string.FilterAllChats) + ", ", people = getString(R.string.Contacts), creator = getString(R.string.NekoFwdCreator), admin = getString(R.string.NekoFwdAdmin);
        final int[] width = new int[1];
        ForwardSheet.startTab.set(1);
        look.local.set(false);
        Tabs.setPlaces(account, work, Tabs.IN_LIST);
        open();
        return new Proof("sheet")
                .then(900, () -> {
                    Check.same("a folder can be hidden in the forward sheet alone", all + people + ", in the main list true", tabs() + ", in the main list " + controller.getDialogFilters().contains(work));
                    Tabs.setPlaces(account, work, Tabs.IN_FORWARD);
                    open();
                })
                .then(900, () -> {
                    Check.same("a folder can be hidden in the main list alone", all + people + ", Work, in the main list false", tabs() + ", in the main list " + controller.getDialogFilters().contains(work));
                    Tabs.setPlaces(account, work, Tabs.IN_LIST | Tabs.IN_FORWARD);
                    strip().scrollToTab(strip().getTab(2), 2);
                })
                .then(500, () -> {
                    Check.same("a tab of the sheet shows the chats of its folder", ids(Arrays.asList(CLOSED, FIRST)), shown());
                    strip().scrollToTab(strip().getTab(0), 0);
                    categories();
                })
                .then(600, () -> {
                    Proof.that(Proof.screen().contains(String.join("|", Categories.title(Categories.ALL), creator, admin) + "|"), "its category button begins with All, Only creator and Only admin", Proof.screen());
                    Proof.tap(creator);
                })
                .then(500, () -> {
                    Check.same("Only creator leaves the groups and channels of this account", chats(account, chat -> chat.creator), shown());
                    categories();
                })
                .then(600, () -> Proof.tap(admin))
                .then(500, () -> {
                    Proof.that(shown().isEmpty() && Proof.dialog().contains(getString(R.string.FilterNoChats)), "a list without chats says that there are none", shown() + Proof.dialog());
                    helped.admin_rights = new TLRPC.TL_chatAdminRights();
                    helped.admin_rights.flags = 1;
                    categories();
                })
                .then(600, () -> Proof.tap(admin))
                .then(500, () -> {
                    helped.admin_rights = null;
                    Check.same("Only admin leaves those that this account helps to run", ids(Collections.singletonList(GROUP)), shown());
                    look.width.set(0);
                    open();
                })
                .then(900, () -> {
                    width[0] = rest();
                    look.width.set(1);
                    open();
                })
                .then(900, () -> {
                    Proof.that(Math.abs(width[0]) < strip().getTabsCount() && Math.abs(rest()) >= strip().getTabsCount(), "tabs that share the width fill the bar of the sheet to the last pixel, others take what they need", width[0] + " and " + rest() + " are left");
                    width[0] = number("allTabsWidth");
                    look.margin.set(30);
                    open();
                })
                .then(900, () -> {
                    Check.same("the tab margin of the sheet counts on both sides of each tab", strip().getTabsCount() * (dp(60) - dp(10)), number("allTabsWidth") - width[0]);
                    ForwardSheet.tabs.set(false);
                    open();
                })
                .then(900, () -> Proof.that(strip() == null && categories(), "without tabs the category button stands beside the switches", strip()))
                .then(600, () -> Proof.tap(creator))
                .then(500, () -> {
                    Check.same("it works there as well", chats(account, chat -> chat.creator), shown());
                    sheet().dismiss();
                    Tabs.hidden.reset(account);
                    Tabs.hiddenInForward.reset(account);
                    for (Setting s : new Setting[]{ForwardSheet.tabs, ForwardSheet.startTab, look.width, look.margin, look.local}) s.reset(account);
                })
                .run();
    }

    private static void open() {
        ForwardSheet.open(Proof.chat(), new ArrayList<>(Collections.singletonList(cell().getMessageObject())), null, () -> {});
    }

    /** The sheet over the page in front, null without one. */
    private static ForwardSheet sheet() {
        final Dialog dialog = LaunchActivity.getLastFragment().getVisibleDialog();
        return dialog instanceof ForwardSheet && dialog.isShowing() ? (ForwardSheet) dialog : null;
    }

    private static FilterTabsView strip() throws Exception {
        return (FilterTabsView) SaveTest.field(sheet(), "strip");
    }

    private static String tabs() throws Exception {
        final StringBuilder names = new StringBuilder();
        for (int i = 0; i < strip().getTabsCount(); i++) names.append(i == 0 ? "" : ", ").append(strip().getTab(i).title);
        return names.toString();
    }

    private static int number(String field) throws Exception {
        return (int) SaveTest.field(strip(), field);
    }

    /** What the tabs leave free of their bar. */
    private static int rest() throws Exception {
        return strip().getMeasuredWidth() - 2 * number("listViewPaddingH") - number("allTabsWidth") - strip().getTabsCount() * number("additionalTabWidth") - TabBorder.room(strip());
    }

    /** Presses the category button; the next step can choose. */
    private static boolean categories() {
        return Check.press(sheet().getWindow().getDecorView(), getString(R.string.NekoCategories));
    }

    private static TreeSet<Long> shown() throws Exception {
        return of((List<?>) SaveTest.field(sheet(), "shown"));
    }

    private static TreeSet<Long> of(List<?> dialogs) {
        final TreeSet<Long> ids = new TreeSet<>();
        for (Object d : dialogs) ids.add(((TLGen_Dialog) d).id);
        return ids;
    }

    private static TreeSet<Long> ids(Collection<Long> chats) {
        return new TreeSet<>(chats);
    }

    private static TreeSet<Long> chats(int account, Predicate<TLGen_Chat> which) {
        final TreeSet<Long> ids = new TreeSet<>();
        for (TLGen_Dialog d : MessagesController.getInstance(account).getAllDialogs()) {
            final TLGen_Chat chat = MessagesController.getInstance(account).getChat(-d.id);
            if (chat != null && which.test(chat)) ids.add(d.id);
        }
        return ids;
    }

    /** The official page where a chat is chosen: with a category it shows only the chats of that. */
    public static String chooser(int account) {
        CategoriesTest.fill(account, new String[]{"Shop"}, 3);
        final int shop = category(account, "Shop");
        final TreeSet<Long> wanted = ids(Categories.chats(account, shop));
        wanted.retainAll(of(MessagesController.getInstance(account).dialogsForward));
        Categories.activate(account, shop);
        final Bundle args = new Bundle();
        args.putBoolean("onlySelect", true);
        args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
        final DialogsActivity page = new DialogsActivity(args);
        LaunchActivity.getLastFragment().presentFragment(page);
        return new Proof("chooser")
                .then(1200, () -> {
                    Proof.that(!wanted.isEmpty(), "the category has chats that take messages", Categories.chats(account, shop));
                    Check.same("where a chat is chosen only those of the category are shown, with its name under the title", wanted + " Shop", chosen(account, page) + " " + page.getActionBar().getSubtitle());
                    Check.press(page.getActionBar(), getString(R.string.NekoCategories));
                })
                .then(700, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoCatSelect)) && Proof.dialog().contains("Shop (3)"), "its button lets choose another one", Proof.dialog());
                    page.getVisibleDialog().dismiss();
                    Categories.activate(account, Categories.ALL);
                })
                .then(500, () -> {
                    Proof.that(chosen(account, page).size() > 3 && page.getActionBar().getSubtitle() == null, "with All every chat is there again", chosen(account, page) + " " + page.getActionBar().getSubtitle());
                    page.finishFragment(false);
                    CategoriesTest.fill(account, new String[0], 0);
                })
                .run();
    }

    private static int category(int account, String name) {
        for (Category c : Categories.sorted(account)) if (name.equals(c.name)) return c.id;
        throw new IllegalStateException("no category " + name);
    }

    private static TreeSet<Long> chosen(int account, DialogsActivity page) {
        return of(page.getDialogsArray(account, DialogsActivity.DIALOGS_TYPE_FORWARD, 0, false));
    }

    // endregion
    // region the ways to it

    /** The arrow of the selection bar, the message menu and the share button beside a message. */
    public static String menus(int account) {
        final ChatActivity chat = Proof.chat();
        final String plain = getString(R.string.Forward), quoted = getString(R.string.NekoFwdQuote), special = getString(R.string.NekoSf);
        ForwardSheet.quote.set(false);
        MessageMenu.ITEMS.setting.setText(account, "forward_quote");
        return new Proof("menus")
                .then(0, () -> cell().getDelegate().didLongPress(cell(), 200, 60))
                .then(900, () -> arrow(chat).performClick())
                .then(600, () -> {
                    Proof.that(Proof.screen().contains(String.join("|", plain, quoted, special) + "|"), "the arrow of the selection bar offers three ways", Proof.screen());
                    Proof.choose(quoted);
                })
                .then(900, () -> {
                    author("Forward with quote names the author, however the switch was left", true);
                    ForwardSheet.quote.set(true);
                })
                .then(600, () -> arrow(chat).performClick())
                .then(600, () -> Proof.choose(plain))
                .then(900, () -> author("plain Forward of the bar leaves the author out, however the switch was left", false))
                .then(600, () -> arrow(chat).performClick())
                .then(600, () -> Proof.choose(special))
                .then(900, () -> {
                    final BaseFragment page = LaunchActivity.getLastFragment();
                    Proof.that(page instanceof SpecialForwardPage && !chat.getActionBar().isActionModeShowed(), "Special forward opens its page and ends the selection", page);
                    page.finishFragment(false);
                })
                .then(700, () -> cell().getDelegate().didPressOther(cell(), 200, 60))
                .then(800, () -> Proof.choose(plain))
                .then(900, () -> {
                    author("Forward of the message menu begins as the switch was left", true);
                    ForwardSheet.quote.set(false);
                })
                .then(600, () -> cell().getDelegate().didPressOther(cell(), 200, 60))
                .then(800, () -> Proof.choose(quoted))
                .then(900, () -> author("Forward with quote can be an entry of the message menu", true))
                .then(600, () -> cell().getDelegate().didPressSideButton(cell()))
                .then(900, () -> {
                    author("the share button beside a message opens the same sheet", false);
                    ForwardSheet.quote.reset(account);
                    MessageMenu.ITEMS.setting.reset(account);
                })
                .run();
    }

    /** Our sheet is open and names the author or not; closes it. */
    private static void author(String claim, boolean named) {
        final ForwardSheet sheet = sheet();
        Proof.that(sheet != null && sheet.isOurs() && sheet.hidesSender() != named, claim, sheet == null ? Proof.screen() : "hides " + sheet.hidesSender());
        if (sheet != null) sheet.dismiss();
    }

    private static View arrow(ChatActivity chat) {
        return chat.getActionBar().getActionMode().getItem(ARROW);
    }

    private static ChatMessageCell cell() {
        return Proof.cell(TEXT);
    }

    /** The row "Web file" of the file page: address, tick, send. The server gets nothing without a login. */
    public static String webfile(int account) throws Exception {
        final ChatActivity chat = Proof.chat();
        final Method attach = ChatActivity.class.getDeclaredMethod("openAttachMenu"), files = ChatAttachAlert.class.getDeclaredMethod("openDocumentsLayout", boolean.class);
        attach.setAccessible(true);
        files.setAccessible(true);
        final boolean camera = SharedConfig.inappCamera;
        // it would ask for its permission first
        SharedConfig.inappCamera = false;
        attach.invoke(chat);
        return new Proof("webfile")
                .then(900, () -> files.invoke(chat.chatAttachAlert, true))
                .then(1200, () -> {
                    final List<?> rows = (List<?>) SaveTest.field(SaveTest.field(page(chat), "listAdapter"), "items");
                    int at = 0;
                    while (at < rows.size() && !getString(R.string.NekoWebFile).equals(SaveTest.field(rows.get(at), "title"))) at++;
                    Proof.that(at < rows.size(), "the file page of the attach sheet has the row Web file", rows.size() + " rows");
                    final RecyclerListView list = (RecyclerListView) SaveTest.field(page(chat), "listView");
                    list.getOnItemClickListener().onItemClick(list.getChildAt(at), at);
                })
                .then(700, () -> {
                    Proof.write("example.com/made_up.jpg");
                    Proof.tap(getString(R.string.NekoPaintPhoto));
                    Proof.tap(getString(R.string.OK));
                })
                .then(700, () -> {
                    Check.same("the address is chosen like a file", 1, page(chat).getSelectedItemsCount());
                    ((View) SaveTest.field(chat.chatAttachAlert, "writeButton")).performClick();
                })
                .then(900, () -> {
                    final Map.Entry<Integer, TLMethod_messages_uploadMedia> asked = Proof.asked(account, TLMethod_messages_uploadMedia.class);
                    final TLRPC.InputMedia media = asked == null ? null : asked.getValue().media;
                    Check.same("Telegram is asked to fetch it as a photo, and the sheet waits for that", "https://example.com/made_up.jpg, open true",
                            (media instanceof TLRPC.TL_inputMediaPhotoExternal ? ((TLRPC.TL_inputMediaPhotoExternal) media).url : media) + ", open " + chat.chatAttachAlert.isShowing());
                    Proof.tap(getString(R.string.Cancel));
                    Proof.forget(account, TLMethod_messages_uploadMedia.class);
                    chat.chatAttachAlert.dismiss(true);
                    SharedConfig.inappCamera = camera;
                })
                .run();
    }

    private static ChatAttachAlertDocumentLayout page(ChatActivity chat) throws Exception {
        return (ChatAttachAlertDocumentLayout) SaveTest.field(chat.chatAttachAlert, "documentLayout");
    }

    /** One photo in the media viewer. It stays open with the sheet over it. */
    public static String viewer(int account) throws Exception {
        final PhotoViewer viewer = PhotoViewer.getInstance();
        viewer.setParentActivity(LaunchActivity.instance);
        viewer.openPhoto(new MessageObject(account, message(account, FIRST, 74, ProtectedTest.photo(761_074)), false, false), FIRST, 0, 0, new PhotoViewer.EmptyPhotoViewerProvider(), true);
        final ActionBarMenuItem dots = (ActionBarMenuItem) SaveTest.field(viewer, "menuItem");
        return new Proof("viewer")
                .then(1200, dots::toggleSubMenu)
                .then(700, () -> {
                    Proof.that(Proof.screen().contains(getString(R.string.NekoSf) + "|"), "the three dots of the media viewer have Special forward", Proof.screen());
                    dots.toggleSubMenu();
                    ((View) SaveTest.field(viewer, "sendItem")).performClick();
                })
                .then(1200, () -> Proof.that(Proof.screen().contains(getString(R.string.Quote) + "|" + getString(R.string.Caption) + "|"), "its forward button opens the same sheet, also for one message", Proof.screen()))
                .run();
    }

    // endregion
}
