package org.nekograph.feature.download;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Process;
import android.provider.MediaStore;
import android.view.MotionEvent;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.design.Notes;
import org.nekograph.feature.chatmenu.ExportTest;
import org.nekograph.feature.ghost.Ghost;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.lock.HiddenTest;
import org.nekograph.feature.send.SendConfirm;
import org.nekograph.feature.send.SendTest;
import org.nekograph.feature.stats.StatsPage;
import org.nekograph.settings.BackupTest;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SendMessagesHelper.SendMessageParams;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Reactions.ReactionsLayoutInBubble;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * With the real server. Everything goes only into the own Saved Messages and into two chats that this test makes itself: a channel that forbids saving and a group.
 * Whose account it is has logged in personally. The phones with made-up people refuse it. The files of the kinds have to be on the phone, see tools/real_test.sh.
 */
public final class RealTest {

    private static final int MAIN = DownloadQueue.MAIN, LONGEST = 100_000, BETWEEN = 3000;
    private static final int BIG = 24 << 20;
    private static final String BIG_NAME = "big.bin";
    private static final String DICE = "\uD83C\uDFB2", REMINDER = "Reminder of the test";
    private static final String KINDS = "[dice, file, gif, music, photo, picture file, place, poll, round, text, video, voice]";

    /** What the server has in the chat that is looked at, the oldest first, without what was there before {@link #newer}. */
    private static List<MessageObject> got = new ArrayList<>();
    private static int newer;
    private static long asked;
    /** What it has there to be sent later. */
    private static boolean planned;

    private RealTest() {
    }

    /**
     * part: 0 the two chats, 1 one of every kind into the channel, 2 saving out of it, 3 forwarding out of it, 4 the queue, 5 a reminder for a closed app,
     * 6 a big file that stops and goes on, 7 the app dies in the middle of it, 8 after the next start, 9 editing, answering, pinning, deleting,
     * 10 a voice message and a round video with a finger, 11 a link that becomes a video, 12 the chat as a page, 13 what others see of us, 14 the same while the app is closed,
     * 15 the second chat is hidden, 16 after the next start it is nowhere and comes back, 17 copies that are sent later, 18 a chat is counted completely, 19 a backup and back,
     * 20 what others see of us in Ghost mode while we do this and that, 21 the same after a start
     */
    public static String run(int account, int part) {
        final TLGen_User me = UserConfig.getInstance(account).getCurrentUser();
        final Proof proof = new Proof("real");
        final boolean real = me != null && me.id / 1000 != 880_000 && ApplicationLoader.isNetworkOnline();
        proof.then(0, () -> Proof.that(real, "somebody is logged in and there is a network", me == null ? "nobody" : "made up, or no network"));
        if (real) {
            got = new ArrayList<>();
            newer = 0;
            asked = 0;
            planned = false;
            if (part == 0) chats(proof, account);
            else if (part == 5) remind(proof, account, me.id);
            else {
                proof.then(0, () -> known(account));
                if (part == 1) fill(proof, account, chat(account, true));
                else if (part >= 6 && part <= 8) big(proof, account, chat(account, false), part);
                else if (part == 9) talk(proof, account, chat(account, false));
                else if (part == 10) record(proof, account, chat(account, false));
                else if (part == 11) link(proof, account, chat(account, false));
                else if (part == 12) export(proof, chat(account, true));
                else if (part == 13) seen(proof, account);
                else if (part == 20 || part == 21) gone(proof, account, chat(account, false), part == 21);
                else if (part == 14) status(proof, account, true, 5000, "always online: others see us although the app is closed");
                else if (part == 15 || part == 16) hidden(proof, account, chat(account, false), part == 16);
                else if (part == 18) count(proof, account, chat(account, true));
                else if (part == 19) backup(proof, account);
                else {
                    proof.until(LONGEST, () -> has(account, chat(account, true), 12));
                    if (part == 2) save(proof);
                    else if (part == 3) forward(proof, account, chat(account, false));
                    else if (part == 17) later(proof, account, chat(account, false));
                    else queue(proof, account);
                }
            }
        }
        return proof.run();
    }

    // region the two chats

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("neko_real", 0);
    }

    private static String key(int account, boolean closed) {
        return (closed ? "closed" : "open") + UserConfig.getInstance(account).getClientUserId();
    }

    private static long chat(int account, boolean closed) {
        return prefs().getLong(key(account, closed), 0);
    }

    private static void chats(Proof proof, int account) {
        for (boolean closed : new boolean[]{true, false}) {
            // the server wants a pause between two new chats
            proof.then(closed ? 0 : 9000, () -> { if (chat(account, closed) == 0) make(account, closed); }).until(LONGEST, () -> chat(account, closed) != 0);
        }
        proof.then(500, () -> Proof.that(chat(account, true) != 0 && chat(account, false) != 0, "the two chats of this test are there", chat(account, true) != 0));
    }

    private static void make(int account, boolean closed) {
        final NotificationCenter center = NotificationCenter.getInstance(account);
        final NotificationCenter.NotificationCenterDelegate[] once = {null};
        once[0] = (id, a, args) -> {
            center.removeObserver(once[0], NotificationCenter.chatDidCreated);
            prefs().edit().putLong(key(account, closed), -(long) args[0]).apply();
        };
        center.addObserver(once[0], NotificationCenter.chatDidCreated);
        MessagesController.getInstance(account).createChat(closed ? "Neko test closed" : "Neko test open", new ArrayList<>(), "Made by the test of the app", closed ? ChatObject.CHAT_TYPE_CHANNEL : ChatObject.CHAT_TYPE_MEGAGROUP, false, null, null, 0, LaunchActivity.getLastFragment());
    }

    /** After a start the chats may still be in the database only. */
    private static void known(int account) {
        final MessagesController chats = MessagesController.getInstance(account);
        for (boolean closed : new boolean[]{true, false}) {
            final long id = -chat(account, closed);
            if (chats.getChat(id) == null) chats.putChat(MessagesStorage.getInstance(account).getChatSync(id), true);
        }
    }

    // endregion
    // region what the server has

    /** Asks the server every few seconds. */
    private static boolean has(int account, long chat, int wanted) {
        final long now = System.currentTimeMillis();
        if (now - asked > BETWEEN) {
            asked = now;
            ConnectionsManager.getInstance(account).sendRequest(planned ? plan(account, chat) : history(account, chat), (answer, error) -> AndroidUtilities.runOnUIThread(() -> {
                if (answer instanceof TLGen_messages_Messages) got = messages(account, chat, ((TLGen_messages_Messages) answer).messages);
                else Proof.say("the server says " + (error == null ? "nothing" : error.text));
            }));
        }
        return got.size() >= wanted;
    }

    private static org.telegram.tgnet.TLMethod<?> history(int account, long chat) {
        final TLMethod_messages_getHistory all = new TLMethod_messages_getHistory();
        all.peer = MessagesController.getInstance(account).getInputPeer(chat);
        all.limit = 60;
        return all;
    }

    private static org.telegram.tgnet.TLMethod<?> plan(int account, long chat) {
        final TLMethod_messages_getScheduledHistory all = new TLMethod_messages_getScheduledHistory();
        all.peer = MessagesController.getInstance(account).getInputPeer(chat);
        return all;
    }

    private static List<MessageObject> messages(int account, long chat, List<TLRPC.Message> from) {
        final List<MessageObject> all = new ArrayList<>();
        for (TLRPC.Message m : from) {
            if (m instanceof TLRPC.TL_messageService || m.id <= newer) continue;
            m.dialog_id = chat;
            all.add(0, new MessageObject(account, m, false, false));
        }
        return all;
    }

    private static String kind(MessageObject m) {
        final TLRPC.MessageMedia media = m.messageOwner.media;
        return m.isDice() ? "dice" : m.isPoll() ? "poll" : media instanceof TLRPC.TL_messageMediaGeo ? "place" : m.isPhoto() ? "photo" : m.isRoundVideo() ? "round" : m.isVoice() ? "voice" : m.isMusic() ? "music"
                : m.isGif() ? "gif" : m.isVideo() ? "video" : m.getDocument() == null ? "text" : m.getMimeType().startsWith("image/") ? "picture file" : "file";
    }

    private static TreeSet<String> kinds() {
        final TreeSet<String> kinds = new TreeSet<>();
        for (MessageObject m : got) kinds.add(kind(m));
        return kinds;
    }

    private static List<MessageObject> files() {
        final List<MessageObject> files = new ArrayList<>();
        for (MessageObject m : got) if (FileSave.can(m)) files.add(m);
        return files;
    }

    /** As someone gets them who has only now come into the channel. */
    private static void empty() {
        final StringBuilder still = new StringBuilder();
        for (MessageObject m : files()) {
            MediaFile.deleteLoaded(m);
            if (MediaFile.of(m).file() != null) still.append(kind(m)).append(' ');
        }
        Proof.that(still.length() == 0 && files().size() >= SaveTest.FILES.length, "none of the files is on the phone", still + "of " + files().size());
    }

    // endregion

    private static void fill(Proof proof, int account, long to) {
        final MessagesController chats = MessagesController.getInstance(account);
        proof.until(8000, () -> has(account, to, 12))
                .then(0, () -> {
                    if (kinds().toString().equals(KINDS)) return;
                    chats.toggleChatNoForwards(to, false);
                    send(account, to, kinds());
                })
                .until(LONGEST, () -> has(account, to, 12) && kinds().toString().equals(KINDS))
                .then(0, () -> {
                    Proof.that(kinds().toString().equals(KINDS), "one of every kind is in the channel", kinds());
                    chats.toggleChatNoForwards(to, true);
                })
                .until(20_000, () -> Protection.isProtected(got.get(0)))
                .then(500, () -> {
                    int closed = 0;
                    for (MessageObject m : got) if (Protection.isProtected(m)) closed++;
                    Proof.that(closed == got.size(), "the channel forbids saving and forwarding", closed + " of " + got.size());
                });
    }

    private static void send(int account, long to, Set<String> there) throws Exception {
        final SendMessagesHelper sender = SendMessagesHelper.getInstance(account);
        final ArrayList<TLRPC.MessageEntity> bold = new ArrayList<>();
        bold.add(new TLRPC.TL_messageEntityBold());
        bold.get(0).offset = 12;
        bold.get(0).length = 4;
        if (!there.contains("text")) sender.sendMessage(SendMessageParams.of("A text with bold", to, null, null, null, true, bold, null, null, true, 0, 0, null, false));
        for (int i = 0; i < SaveTest.FILES.length; i++) {
            if (there.contains(SaveTest.NAMES[i])) continue;
            final String path = SaveTest.source(i).getPath();
            sender.sendMessage(i == 0 ? SendMessageParams.of(sender.generatePhotoSizes(path, null), path, to, null, null, SaveTest.NAMES[i], null, null, null, true, 0, 0, 0, null, false)
                    : SendMessageParams.of(SaveTest.local(account, i), null, path, to, null, null, SaveTest.NAMES[i], null, null, new HashMap<>(), true, 0, 0, 0, null, null, false));
        }
        final TLRPC.TL_messageMediaGeo place = new TLRPC.TL_messageMediaGeo();
        place.geo = new TLGen_GeoPoint_geoPoint();
        place.geo.lat = 41.3111;
        place.geo._long = 69.2797;
        if (!there.contains("place")) sender.sendMessage(SendMessageParams.of(place, to, null, null, null, null, true, 0, 0));
        if (!there.contains("dice")) sender.sendMessage(SendMessageParams.of(DICE, to, null, null, null, true, null, null, null, true, 0, 0, null, false));
        final TLRPC.TL_messageMediaPoll poll = new TLRPC.TL_messageMediaPoll();
        poll.results = new TLGen_PollResults_pollResults();
        poll.poll = new TLGen_Poll_poll();
        poll.poll.question.text = "Tea or coffee?";
        for (String text : new String[]{"Tea", "Coffee"}) {
            final TLRPC.TL_pollAnswer answer = new TLRPC.TL_pollAnswer();
            answer.text = new TLRPC.TL_textWithEntities();
            answer.text.text = text;
            answer.option = new byte[]{(byte) (48 + poll.poll.answers.size())};
            poll.poll.answers.add(answer);
        }
        if (!there.contains("poll")) sender.sendMessage(SendMessageParams.of(poll, to, null, null, null, null, true, 0, 0));
    }

    private static int inFolders() {
        try (Cursor c = ApplicationLoader.applicationContext.getContentResolver().query(MediaStore.Files.getContentUri("external"), new String[]{"_id"}, "relative_path LIKE '%/Telegram/' AND _size > 0", null, null)) {
            return c.getCount();
        }
    }

    private static void save(Proof proof) {
        final int[] before = {0};
        proof.then(0, () -> {
                    empty();
                    before[0] = inFolders();
                    Proof.that(FileSave.save(files(), FileSave.Place.FITTING, Notes.HERE), "every kind can be saved out of the closed channel", "refused");
                })
                .until(LONGEST, () -> inFolders() >= before[0] + files().size())
                .then(1500, () -> {
                    Proof.that(inFolders() == before[0] + files().size(), "all of them come into the folders of the phone", before[0] + " before, " + inFolders() + " now");
                    // the photo was made smaller by the sender, so it is another file
                    for (String line : SaveTest.saved().split("\n")) if (line.contains(":") && !line.startsWith("photo")) Proof.that(line.contains(": ok"), "saved byte by byte: " + line, "");
                });
    }

    private static void forward(Proof proof, int account, long to) {
        final List<MessageObject> closed = new ArrayList<>();
        proof.then(0, () -> {
                    empty();
                    closed.addAll(got);
                    got = new ArrayList<>();
                    asked = 0;
                })
                .until(10_000, () -> has(account, to, 1))
                .then(0, () -> {
                    for (MessageObject m : got) newer = Math.max(newer, m.getId());
                    got = new ArrayList<>();
                    SendMessagesHelper.getInstance(account).sendMessage(new ArrayList<>(closed), to, false, false, true, 0, 0);
                })
                .until(LONGEST, () -> has(account, to, closed.size()))
                .then(0, () -> {
                    Proof.that(kinds().toString().equals(KINDS), "one of every kind has come out of the closed channel", kinds());
                    final StringBuilder order = new StringBuilder();
                    for (int i = 0; i < Math.min(got.size(), closed.size()); i++) {
                        final MessageObject was = closed.get(i), now = got.get(i);
                        final String kind = kind(was);
                        if (!kind.equals(kind(now))) order.append(kind).append(" / ").append(kind(now)).append(", ");
                        else if (was.getDocument() != null && !was.isDice()) Proof.that(was.getDocument().size == now.getDocument().size && was.getDuration() == now.getDuration(), "the same " + kind, was.getDocument().size + " and " + now.getDocument().size);
                        if (now.messageOwner.fwd_from != null) order.append(kind).append(" names where it is from, ");
                        if (!was.isDice() && !String.valueOf(was.messageOwner.message).equals(now.messageOwner.message)) order.append(kind).append(" has another text, ");
                    }
                    Proof.that(order.length() == 0, "in the same order, with the same texts and without a name", order);
                });
    }

    private static void queue(Proof proof, int account) {
        final Downloads d = Downloads.get(account);
        proof.then(0, () -> {
                    empty();
                    d.whenLoaded(() -> {
                        d.add(MAIN, files());
                        d.start(MAIN);
                    });
                })
                .until(LONGEST, () -> d.count(MAIN, DownloadItem.State.DONE) >= files().size())
                .then(0, () -> {
                    final StringBuilder wrong = new StringBuilder();
                    for (MessageObject m : files()) {
                        final MediaFile file = MediaFile.of(m);
                        if (file.file() == null || m.getDocument() != null && file.file().length() != m.getDocument().size) wrong.append(kind(m)).append(' ');
                    }
                    Proof.that(d.count(MAIN, DownloadItem.State.DONE) == files().size() && wrong.length() == 0, "the queue has loaded all of them, each of its full size", d.count(MAIN, DownloadItem.State.DONE) + " done, wrong: " + wrong);
                    final List<DownloadItem> mine = new ArrayList<>();
                    for (MessageObject m : files()) mine.add(d.find(m.getDialogId(), m.getId()));
                    d.remove(mine, true, false);
                });
    }

    private static MessageObject big() {
        for (MessageObject m : got) if (BIG_NAME.equals(m.getDocumentName())) return m;
        return null;
    }

    private static File source() throws Exception {
        final File file = new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), BIG_NAME);
        if (file.length() != BIG) {
            final byte[] all = new byte[BIG];
            Utilities.random.nextBytes(all);
            Files.write(file.toPath(), all);
        }
        return file;
    }

    /** 6: stopped in the middle, it goes on from there. 7: the app dies in the middle. 8: after the next start it goes on by itself. */
    private static void big(Proof proof, int account, long to, int part) {
        final Downloads d = Downloads.get(account);
        final DownloadItem[] one = {null};
        final long[] at = {0, Long.MAX_VALUE};
        if (part != 8) proof.until(8000, () -> has(account, to, 1))
                .then(0, () -> {
                    if (big() == null) SendMessagesHelper.prepareSendingDocument(AccountInstance.getInstance(account), source().getPath(), source().getPath(), null, null, "application/octet-stream", to, null, null, null, null, null, true, 0, null, null, false);
                })
                .until(LONGEST, () -> has(account, to, 1) && big() != null)
                .then(0, () -> {
                    MediaFile.deleteLoaded(big());
                    Proof.that(MediaFile.of(big()).file() == null, "the big file is only on the server", big().getSize());
                    d.whenLoaded(() -> {
                        d.add(MAIN, Collections.singletonList(big()));
                        one[0] = d.find(to, big().getId());
                        d.start(MAIN);
                    });
                })
                .until(LONGEST, () -> one[0] != null && one[0].loaded > BIG / 5);
        else proof.then(0, () -> d.whenLoaded(() -> {
            for (DownloadItem item : d.items(MAIN)) if (BIG_NAME.equals(item.title())) one[0] = item;
        })).until(5000, () -> one[0] != null).then(0, () -> Proof.that(d.isRunning(MAIN) || one[0].state == DownloadItem.State.DONE, "after the next start the queue goes on by itself", one[0].state));
        if (part == 7) {
            proof.then(0, () -> Process.killProcess(Process.myPid()));
            return;
        }
        if (part == 6) proof.then(0, () -> {
                    d.stop(MAIN);
                    at[0] = one[0].loaded;
                })
                .then(2500, () -> {
                    Proof.that(!d.isRunning(MAIN) && one[0].state == DownloadItem.State.WAITING && !one[0].file.isLoading() && one[0].loaded < BIG / 5 * 4, "it stops in the middle", one[0].state + " " + at[0] + " " + one[0].loaded);
                    d.start(MAIN);
                });
        proof.until(LONGEST, () -> {
                    at[1] = Math.min(at[1], one[0].loaded);
                    return one[0].state == DownloadItem.State.DONE;
                })
                .then(500, () -> {
                    Proof.that(part == 8 || at[1] >= at[0] - (1 << 20), "it goes on from there", at[0] + " and then " + at[1]);
                    Proof.that(SaveTest.sum(new FileInputStream(MediaFile.of(one[0].message).file())).equals(SaveTest.sum(new FileInputStream(source()))), "the whole file is right, byte by byte", one[0].state);
                    d.remove(Collections.singletonList(one[0]), true, true);
                });
    }

    /** What Telegram itself does has to come through although we listen to it. */
    private static void talk(Proof proof, int account, long to) {
        final SendMessagesHelper sender = SendMessagesHelper.getInstance(account);
        final MessagesController chats = MessagesController.getInstance(account);
        final ArrayList<Integer> ids = new ArrayList<>();
        final String[] refused = {"no answer"};
        proof.until(8000, () -> has(account, to, 1))
                .then(0, () -> {
                    for (MessageObject m : got) newer = Math.max(newer, m.getId());
                    got = new ArrayList<>();
                    sender.sendMessage(SendMessageParams.of("First words of the test", to, null, null, null, true, null, null, null, true, 0, 0, null, false));
                })
                .until(LONGEST, () -> has(account, to, 1))
                .then(0, () -> sender.editMessage(got.get(0), "Other words of the test", false, LaunchActivity.getLastFragment(), null, 0, 0))
                .until(20_000, () -> has(account, to, 1) && got.get(0).messageOwner.message.startsWith("Other"))
                .then(0, () -> {
                    Proof.that(got.get(0).messageOwner.message.equals("Other words of the test") && got.get(0).messageOwner.edit_date != 0, "a message is edited", got.get(0).messageOwner.message);
                    final SendMessageParams answer = SendMessageParams.of("An answer", to, got.get(0), null, null, true, null, null, null, true, 0, 0, null, false);
                    answer.replyQuote = ChatActivity.ReplyQuote.from(got.get(0), 0, 11);
                    sender.sendMessage(answer);
                    final ReactionsLayoutInBubble.VisibleReaction thumb = ReactionsLayoutInBubble.VisibleReaction.fromEmojicon("\uD83D\uDC4D");
                    sender.sendReaction(got.get(0), new ArrayList<>(Collections.singletonList(thumb)), thumb, false, false, LaunchActivity.getLastFragment(), null);
                    final TLMethod_messages_updatePinnedMessage pin = new TLMethod_messages_updatePinnedMessage();
                    pin.peer = chats.getInputPeer(to);
                    pin.id = got.get(0).getId();
                    pin.silent = true;
                    ConnectionsManager.getInstance(account).sendRequest(pin, (done, error) -> refused[0] = error == null ? "no" : error.text);
                })
                .until(20_000, () -> has(account, to, 2) && got.get(0).messageOwner.pinned && got.get(0).messageOwner.reactions != null)
                .then(0, () -> {
                    final TLRPC.Message first = got.get(0).messageOwner, answer = got.get(got.size() - 1).messageOwner;
                    Proof.that(answer.reply_to != null && "Other words".equals(answer.reply_to.quote_text), "an answer carries its quote", answer.message);
                    Proof.that(first.reactions != null && first.reactions.results.size() == 1, "a reaction arrives", first.reactions);
                    Proof.that(first.pinned || "no".equals(refused[0]), "a message is pinned", first.pinned + ", refused: " + refused[0]);
                    for (MessageObject m : got) ids.add(m.getId());
                    chats.deleteMessages(ids, null, null, to, 0, true, 0);
                })
                .until(20_000, () -> has(account, to, 0) && got.isEmpty())
                .then(0, () -> Proof.that(got.isEmpty(), "both are deleted for everybody", got.size()));
    }

    /** Opens the chat; what is there already does not count. */
    private static void open(Proof proof, int account, long chat) {
        final Bundle which = new Bundle();
        which.putLong("chat_id", -chat);
        proof.until(8000, () -> has(account, chat, 1)).then(0, () -> {
            for (MessageObject m : got) newer = Math.max(newer, m.getId());
            got = new ArrayList<>();
            Proof.show(new ChatActivity(which));
        });
    }

    private static void close(Proof proof) {
        proof.then(0, () -> LaunchActivity.getLastFragment().finishFragment(false));
    }

    private static void record(Proof proof, int account, long to) {
        open(proof, account, to);
        for (boolean video : new boolean[]{false, true}) {
            proof.then(2500, () -> { if (Proof.chat().getChatActivityEnterView().isInVideoMode() != video) SendTest.touch(SendTest.button(Proof.chat())); })
                    .then(900, () -> SendTest.finger(SendTest.button(Proof.chat()), MotionEvent.ACTION_DOWN, 0))
                    // a camera needs its time to open
                    .until(20_000, () -> video ? Proof.chat().getChatActivityEnterView().getRecordTimerStartTime() != 0 : MediaController.getInstance().recordTimeCount > 0)
                    .then(3500, () -> SendTest.finger(SendTest.button(Proof.chat()), MotionEvent.ACTION_UP, 0))
                    // "Ask before sending": a round video waits for the button
                    .then(3000, () -> { if (SendConfirm.keepsRecording(video)) Proof.chat().getChatActivityEnterView().getSendButton().performClick(); });
        }
        proof.until(LONGEST, () -> has(account, to, 2))
                .then(0, () -> {
                    Proof.that(kinds().toString().equals("[round, voice]"), "a voice message and a round video are recorded and sent", kinds());
                    for (MessageObject m : got) Proof.that(m.getDuration() >= 2 && m.getDuration() <= 6 && m.getSize() > 2000, "the " + kind(m) + " has its length", m.getDuration() + " s, " + m.getSize());
                });
        close(proof);
    }

    /** Asks the inline bot of the owner; its answer goes into our own chat. */
    private static void link(Proof proof, int account, long to) {
        open(proof, account, to);
        proof.then(1500, () -> {
                    Proof.chat().getChatActivityEnterView().setFieldText("https://youtu.be/jNQXAC9IVRw");
                    Proof.chat().getChatActivityEnterView().getSendButton().performClick();
                })
                .until(LONGEST, () -> has(account, to, 1))
                .then(0, () -> Proof.that(kinds().toString().equals("[video]"), "a link to a video arrives as the video itself", kinds() + " " + Proof.note()));
        close(proof);
    }

    private static void export(Proof proof, long closed) {
        final String[] text = {"", ""};
        proof.then(0, () -> {
                    text[1] = page();
                    ExportTest.ask(LaunchActivity.getLastFragment(), closed);
                })
                .then(700, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .until(30_000, () -> !(text[0] = page()).equals(text[1]))
                .then(0, () -> {
                    for (String one : new String[]{"A text with <b>bold</b>", "Tea or coffee?", SaveTest.NAMES[7]}) Proof.that(text[0].contains(one), "the page of the closed channel has: " + one, text[0].length());
                });
    }

    /** The newest page in the downloads. */
    private static String page() throws Exception {
        final ContentResolver files = ApplicationLoader.applicationContext.getContentResolver();
        try (Cursor c = files.query(MediaStore.Files.getContentUri("external"), new String[]{"_id"}, "_display_name LIKE 'Neko test closed%.html' AND _size > 0 AND is_pending = 0", null, "_id DESC")) {
            if (!c.moveToFirst()) return "";
            try (InputStream in = files.openInputStream(ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), c.getLong(0)))) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }

    private static void seen(Proof proof, int account) {
        final int[] before = {Ghost.on.get(), Ghost.what.get()};
        status(proof, account, true, 75_000, "without the ghost mode others see us online");
        proof.then(0, () -> {
            Ghost.what.set(15);
            Ghost.on.set(1);
        });
        status(proof, account, false, 20_000, "with it they see us offline although the app is on the screen");
        proof.then(0, () -> {
            Ghost.on.set(before[0]);
            Ghost.what.set(before[1]);
        });
    }

    /** What the server tells about this account. */
    private static void status(Proof proof, int account, boolean online, int longest, String claim) {
        final boolean[] now = {!online};
        final String[] said = {"no answer"};
        final ConnectionsManager server = ConnectionsManager.getInstance(account);
        proof.then(0, () -> asked = 0)
                .until(longest, () -> {
                    if (System.currentTimeMillis() - asked > BETWEEN) {
                        asked = System.currentTimeMillis();
                        final TLMethod_users_getUsers me = new TLMethod_users_getUsers();
                        me.id.add(new TLGen_InputUser_inputUserSelf());
                        server.sendRequest(me, (answer, error) -> {
                            if (!(answer instanceof Vector)) return;
                            final TLGen_UserStatus status = ((TLGen_User) ((Vector<?>) answer).objects.get(0)).status;
                            now[0] = status instanceof TLGen_UserStatus_userStatusOnline;
                            said[0] = status == null ? "nothing" : status.getClass().getSimpleName() + " " + (status.expires - server.getCurrentTime()) + " s";
                        });
                    }
                    return now[0] == online;
                })
                .then(0, () -> Proof.that(now[0] == online, claim, said[0]));
    }

    /** Ghost mode is on, and the server is asked about us again and again. It stays on for the start in between, then it is turned off. */
    private static void gone(Proof proof, int account, long to, boolean after) {
        final SendMessagesHelper sender = SendMessagesHelper.getInstance(account);
        final ConnectionsManager server = ConnectionsManager.getInstance(account);
        final MessagesController chats = MessagesController.getInstance(account);
        if (after) {
            watch(proof, account, 25, "the app was started again", prefs().getInt("last_seen", 0));
            proof.then(0, () -> Ghost.on.set(0));
            return;
        }
        proof.then(0, () -> {
            Ghost.what.set(15);
            Ghost.on.set(0);
        });
        status(proof, account, true, 75_000, "before it others see us online");
        proof.then(0, () -> Ghost.on.set(1));
        watch(proof, account, 9, "it is turned on", -1);
        watch(proof, account, 125, "for two minutes nothing is done", 0);
        proof.then(0, () -> TestReceiver.open(account, to));
        watch(proof, account, 9, "a chat is opened", 0);
        proof.then(0, () -> {
            final TLMethod_messages_saveDraft draft = new TLMethod_messages_saveDraft();
            draft.peer = chats.getInputPeer(to);
            draft.message = "Draft of the test";
            server.sendRequest(draft, null);
        });
        watch(proof, account, 9, "a draft is saved", 0);
        proof.then(0, () -> {
            final TLMethod_messages_saveDraft none = new TLMethod_messages_saveDraft();
            none.peer = chats.getInputPeer(to);
            none.message = "";
            server.sendRequest(none, null);
            newer = Integer.MAX_VALUE;
            sender.sendMessage(SendMessageParams.of("Words of a ghost", to, null, null, null, true, null, null, null, true, 0, 0, null, false));
        });
        watch(proof, account, 20, "a message is sent", -1);
        proof.then(0, () -> {
            final ArrayList<Integer> ids = new ArrayList<>();
            for (MessageObject m : Proof.chat().messages) if ("Words of a ghost".contentEquals(m.messageOwner.message + "")) ids.add(m.getId());
            Proof.that(ids.size() == 1, "it stands in the chat", ids);
            chats.deleteMessages(ids, null, null, to, 0, true, 0);
        });
        watch(proof, account, 9, "and deleted", 0);
        proof.then(0, () -> {
            // told once more although it knows: only to learn whether that moves the time
            Ghost.what.set(14);
            Ghost.what.set(15);
        });
        watch(proof, account, 9, "told once more", -1);
        proof.then(0, () -> LaunchActivity.getLastFragment().finishFragment());
    }

    /** seen: 0 "last seen" stays at its time, another number: at this one, -1: it may move. */
    private static void watch(Proof proof, int account, int seconds, String what, int seen) {
        final long[] start = {0};
        final int[] first = {seen}, last = {0}, online = {0}, answers = {0};
        final boolean[] now = {true};
        final ConnectionsManager server = ConnectionsManager.getInstance(account);
        proof.then(0, () -> {
                    start[0] = System.currentTimeMillis();
                    asked = 0;
                })
                .until(seconds * 1000 + 9000, () -> {
                    final long time = System.currentTimeMillis();
                    if (time - asked > BETWEEN && time - start[0] < seconds * 1000L) {
                        asked = time;
                        final TLMethod_users_getUsers me = new TLMethod_users_getUsers();
                        me.id.add(new TLGen_InputUser_inputUserSelf());
                        server.sendRequest(me, (answer, error) -> {
                            if (!(answer instanceof Vector)) return;
                            final TLGen_UserStatus status = ((TLGen_User) ((Vector<?>) answer).objects.get(0)).status;
                            answers[0]++;
                            now[0] = status instanceof TLGen_UserStatus_userStatusOnline;
                            if (now[0]) online[0]++;
                            else if (status != null) {
                                last[0] = status.expires;
                                if (first[0] <= 0) first[0] = last[0];
                            }
                        });
                    }
                    return time - start[0] > seconds * 1000L + 1500;
                })
                .then(0, () -> {
                    final String said = answers[0] + " answers, online in " + online[0] + ", last seen moved by " + (last[0] - first[0]) + " s, " + (server.getCurrentTime() - last[0]) + " s ago";
                    Proof.say(what + ": " + said);
                    Proof.that(answers[0] > 0 && !now[0], what + ": others see us offline", said);
                    if (seen >= 0) Proof.that(online[0] == 0 && last[0] == first[0], what + ": and \"last seen\" does not move", said);
                    prefs().edit().putInt("last_seen", last[0]).commit();
                });
    }

    private static void hidden(Proof proof, int account, long chat, boolean after) {
        final String[] now = {""};
        if (!after) proof.then(0, () -> Proof.that(HiddenTest.secret(account, chat, true), "a chat is hidden", "there is a hidden section already"));
        proof.then(2500, () -> Proof.that("in none, false".equals(now[0] = HiddenTest.listed(account, chat)), after ? "after the next start it is in no list" : "it goes from every list", now[0]));
        if (after) proof.then(0, () -> HiddenTest.secret(account, chat, false))
                .then(1500, () -> Proof.that("in one, true".equals(now[0] = HiddenTest.listed(account, chat)), "shown again it is back", now[0]));
    }

    /** One of every kind that the server takes for a later time, out of the closed channel; they are deleted before that time. */
    private static void later(Proof proof, int account, long to) {
        final List<MessageObject> closed = new ArrayList<>();
        final int at = ConnectionsManager.getInstance(account).getCurrentTime() + 5 * 24 * 60 * 60;
        proof.then(0, () -> {
                    empty();
                    for (String kind : new String[]{"text", "photo", "voice", "file"}) for (MessageObject m : got) if (kind(m).equals(kind)) { closed.add(m); break; }
                    got = new ArrayList<>();
                    asked = 0;
                    planned = true;
                    SendMessagesHelper.getInstance(account).sendMessage(new ArrayList<>(closed), to, false, false, true, at, 0);
                })
                .until(LONGEST, () -> has(account, to, closed.size()))
                .then(0, () -> {
                    int right = 0;
                    final ArrayList<Integer> ids = new ArrayList<>();
                    for (MessageObject m : got) {
                        if (Math.abs(m.messageOwner.date - at) < 120 && m.messageOwner.fwd_from == null) right++;
                        ids.add(m.getId());
                    }
                    Proof.that(right == closed.size() && got.size() == right && kinds().size() == right, "copies out of the closed channel wait for their time on the server", right + " of " + got.size() + " " + kinds());
                    MessagesController.getInstance(account).deleteMessages(ids, null, null, to, 0, true, ChatActivity.MODE_SCHEDULED);
                })
                .until(20_000, () -> has(account, to, 0) && got.isEmpty())
                .then(0, () -> Proof.that(got.isEmpty(), "and are deleted again", got.size()));
    }

    /** Every message of the chat is read from the server. */
    private static void count(Proof proof, int account, long chat) {
        open(proof, account, chat);
        final String whole = LocaleController.getString(R.string.NekoStatsWhole), all = LocaleController.getString(R.string.NekoStatsAll);
        proof.then(2500, () -> StatsPage.open(Proof.chat()))
                .until(8000, () -> Proof.page().contains(whole) || Proof.page().contains(all))
                .then(500, () -> { if (!Proof.page().contains(whole)) Proof.row(all); })
                .until(LONGEST, () -> Proof.page().contains(whole))
                .then(0, () -> Proof.that(Proof.page().contains(whole), "a real chat is counted completely", Proof.page().length() + " " + Proof.dialog()));
        close(proof);
        close(proof);
    }

    /** What is written, read and written again is the same, and he is still logged in. */
    private static void backup(Proof proof, int account) {
        final String[] made = {null, null};
        final boolean[] back = {false};
        proof.then(0, () -> new Thread(() -> {
                    try {
                        made[0] = BackupTest.write(account, true);
                        back[0] = BackupTest.restore(account, made[0]);
                        made[1] = BackupTest.write(account, true);
                    } catch (Exception e) {
                        made[1] = String.valueOf(e);
                    }
                }).start())
                .until(LONGEST, () -> made[1] != null)
                .then(1000, () -> {
                    Proof.that(back[0] && made[0].equals(made[1]), "a backup of the account comes back as it was", made[0].length() + " and " + made[1].length());
                    Proof.that(UserConfig.getInstance(account).isClientActivated(), "he is still logged in", "logged out");
                });
    }

    private static void remind(Proof proof, int account, long me) {
        final int at = ConnectionsManager.getInstance(account).getCurrentTime() + 70;
        proof.then(0, () -> SendMessagesHelper.getInstance(account).sendMessage(SendMessageParams.of(REMINDER, me, null, null, null, true, null, null, null, true, at, 0, null, false)))
                .then(6000, () -> Proof.say("ok: the server sends it in about a minute"));
    }
}
