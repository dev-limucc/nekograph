package org.nekograph.feature.download;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.NekoDb;
import org.nekograph.feature.links.VideoLinks;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.FileLoadOperation;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessageSuggestionParams;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SendMessageChatArguments;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AudioPlayerAlert;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * What a queue does when something else happens to its files: an edit, the cleaner, a stop, a logout, a start of the process that nobody sees.
 * Then music that is not on this phone, and links of videos in unusual chats. Needs the made-up chat list, from part 2 on a made-up account.
 */
public final class Files3Test {

    private static final long CHAT = -990_003L, LOADS = 777_000L, PERSON = 880_000_001L, OTHER = 880_000_002L, HOUR = 3_600_000L;
    private static final int MAIN = DownloadQueue.MAIN, POST = 41, SONG = 61, FILM = 62;
    /** as in DownloadSchedule, Downloads, QueuePage and AudioPlayerAlert */
    private static final String START = "org.nekograph.downloads.START", STOP = "org.nekograph.downloads.STOP", RUNNING = "downloads_running_";
    private static final int RUN = 1003, SETTING = 1009, SAVE_TO_MUSIC = 5;
    private static final String WHOLE = "[1, 2, 3]";

    private Files3Test() {
    }

    /** part: 0 the queues, 1 the player and the links, 2 prepares 3 and 4, 3 a process without a page, 4 the same with an alarm, 5 a logout, 6 after 4 in another time zone */
    public static String run(int account, int part) throws Exception {
        switch (part) {
            case 0:
                return queues(account, Downloads.get(account)).run();
            case 1:
                return places(account).run();
            case 2:
                return before(account, Downloads.get(account)).run();
            case 3:
                return unseen(false).run();
            case 4:
                return unseen(true).run();
            case 6:
                return moved().run();
        }
        return loggedOut(account, Downloads.get(account)).run();
    }

    // region the queues

    private static Proof queues(int account, Downloads d) {
        final DownloadController official = DownloadController.getInstance(account);
        official.mobilePreset.enabled = official.wifiPreset.enabled = official.roamingPreset.enabled = false;
        final boolean[] ready = {false}, stopped = {false};
        final DownloadItem[] one = {null};
        final List<DownloadItem> first = new ArrayList<>();
        final CountDownLatch[] gate = {null};
        final BaseFragment[] page = {null};
        return new Proof("files3")
                .then(0, () -> {
                    missed();
                    jumped();
                    d.whenLoaded(() -> ready[0] = true);
                })
                .until(6000, () -> ready[0])
                .then(0, () -> {
                    d.add(MAIN, post(account, 71));
                    one[0] = d.find(CHAT, POST);
                    edit(account, post(account, 71));
                    final List<MessageObject> scheduled = post(account, 74);
                    scheduled.get(0).messageOwner.date += 86_400;
                    edit(account, scheduled);
                })
                .then(500, () -> {
                    Proof.that(d.find(CHAT, POST) == one[0], "another text under a post leaves its file in the queue, and so does a scheduled message with its number", file(d));
                    edit(account, post(account, 72));
                })
                .until(3000, () -> file(d).contains("880072"))
                .then(0, () -> {
                    Proof.that(file(d).contains("880072") && d.count(MAIN, null) == 1, "another file in the post takes the place of the old one", file(d) + " of " + d.count(MAIN, null));
                    final Downloads.AddResult result = d.add(MAIN, post(account, 73));
                    Proof.that(result.added == 1 && result.existing == 0 && file(d).contains("880073"), "a post that was edited unseen is not called there already", result.added + ", " + result.existing + ", " + file(d));
                    d.remove(d.items(MAIN), true, false);
                    d.add(MAIN, video(account));
                    one[0] = d.find(CHAT, POST);
                    Queue2Test.arrives(account, Queue2Test.object(account, Queue2Test.message(account, POST, quality(81, 1920, 1080))));
                    edit(account, video(account));
                    Proof.that(one[0].file.name.contains("880082") && d.find(CHAT, POST) == one[0], "a video stays in the queue when its original comes to the phone by another way", one[0].file.name + ", " + file(d));
                    d.remove(d.items(MAIN), true, true);
                    Downloads.queue(MAIN).parallel = 3;
                    d.add(MAIN, Arrays.asList(TestReceiver.message(account, 3), TestReceiver.message(account, 4), TestReceiver.message(account, 5)));
                    d.start(MAIN);
                })
                .until(5000, () -> loading(d) == 3 && begun(account, d).size() == 2)
                .then(500, () -> {
                    first.addAll(begun(account, d));
                    Proof.that(loading(d) == 3 && first.size() == 2, "of three large files Telegram loads two, the third waits", loading(d) + ", " + first.size());
                    d.stopItems(first);
                })
                .until(3000, () -> begun(account, d).size() == 1)
                .then(0, () -> {
                    final List<DownloadItem> now = begun(account, d);
                    Proof.that(now.size() == 1 && !first.contains(now.get(0)), "it begins when these two are stopped", Queue2Test.states(now) + "of " + Queue2Test.states(d.items(MAIN)));
                    d.start(MAIN);
                })
                .until(5000, () -> loading(d) == 3)
                .then(500, () -> {
                    FileLoader.getInstance(account).cancelLoadAllFiles();
                    stopped[0] = loading(d) == 0;
                })
                .until(9000, () -> loading(d) == 3)
                .then(0, () -> {
                    Proof.that(stopped[0] && d.isRunning(MAIN) && loading(d) == 3, "the cleaner stops every load, then the queue goes on with all of them", stopped[0] + ", " + d.isRunning(MAIN) + ", " + loading(d) + " of " + Queue2Test.states(d.items(MAIN)));
                    one[0] = d.find(LOADS, 3);
                    NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.fileLoaded, one[0].file.name, one[0].file.place());
                })
                .then(700, () -> {
                    Proof.that(one[0].state == DownloadItem.State.LOADING && one[0].attempts == 1, "a file that was deleted while it came is asked for again", Queue2Test.states(d.items(MAIN)) + one[0].attempts);
                    Queue2Test.arrives(account, one[0].message);
                })
                .until(3000, () -> one[0].state == DownloadItem.State.DONE)
                .then(0, () -> {
                    Proof.that(one[0].state == DownloadItem.State.DONE, "it counts as downloaded when it is there", Queue2Test.states(d.items(MAIN)));
                    d.stop(MAIN);
                    d.remove(d.items(MAIN), true, true);
                    Downloads.queue(MAIN).parallel = 1;
                    d.add(MAIN, Collections.singletonList(TestReceiver.message(account, 1)));
                    final DownloadQueue night = Downloads.createQueue();
                    night.name = "Night";
                    Downloads.saveQueue(night);
                    gate[0] = unread(d);
                    page[0] = open(new QueuePage(MAIN));
                })
                .until(5000, () -> isOpen(page[0]))
                .then(900, () -> {
                    Queue2Test.click(page[0], RUN);
                    Queue2Test.click(page[0], SETTING);
                    gate[0].countDown();
                })
                .until(6000, () -> LaunchActivity.getLastFragment() instanceof QueueSettingsActivity)
                .then(900, () -> {
                    final BaseFragment front = LaunchActivity.getLastFragment();
                    final boolean setting = front instanceof QueueSettingsActivity && Downloads.queue(MAIN) != null && SaveTest.field(front, "q") == Downloads.queue(MAIN);
                    Proof.that(setting && d.isRunning(MAIN), "Start and Queue setting wait until a long list is read", front + ", " + d.isRunning(MAIN));
                    d.stop(MAIN);
                    page[0].removeSelfFromStack();
                    front.finishFragment();
                })
                .then(900, () -> {
                    gate[0] = unread(d);
                    page[0] = open(new QueueListActivity());
                })
                .until(5000, () -> isOpen(page[0]))
                .then(900, () -> {
                    ((QueueListActivity) page[0]).onAdd(null);
                    gate[0].countDown();
                })
                .until(6000, () -> Downloads.queues().size() == 3)
                .then(300, () -> {
                    final StringBuilder all = new StringBuilder();
                    for (DownloadQueue q : Downloads.queues()) all.append(q.id).append(' ').append(q.name).append(", ");
                    Proof.that(all.toString().startsWith("1 , 2 Night, 3 "), "a queue added so early does not take the place of another", all);
                    for (int id = 3; id > MAIN; id--) Downloads.deleteQueue(Downloads.queue(id));
                    d.remove(d.items(MAIN), true, true);
                    page[0].finishFragment();
                })
                .until(3000, () -> LaunchActivity.getLastFragment() instanceof DialogsActivity);
    }

    /** Hours from now at which a queue should start and stop, as the process before has written them down. */
    private static void missed() {
        final DownloadQueue q = new DownloadQueue(9, "", 9);
        final StringBuilder answers = new StringBuilder().append(missed(q, -1, 5)).append(missed(q, 1, 6));
        q.scheduled = true;
        for (int[] times : new int[][]{{-1, 5}, {-3, -1}, {20, -1}, {1, 6}, {-50, -44}}) answers.append(missed(q, times[0], times[1]));
        answers.append(DownloadSchedule.missed(q, new HashMap<>()));
        q.days = 0;
        answers.append(missed(q, -1, 5));
        Proof.that("001-1-10100".contentEquals(answers), "a start that the phone has slept through is made up for unless the stop has passed too", answers);
    }

    private static int missed(DownloadQueue q, int start, int stop) {
        return DownloadSchedule.missed(q, times(q, start, stop));
    }

    private static Map<String, Object> times(DownloadQueue q, int start, int stop) {
        final Map<String, Object> before = new HashMap<>();
        before.put(START + q.id, System.currentTimeMillis() + start * HOUR);
        before.put(STOP + q.id, System.currentTimeMillis() + stop * HOUR);
        return before;
    }

    /** The clock or the zone was changed. By the new one the queue is in the middle of its span first, then outside; by the old one its stop or its start came next. */
    private static void jumped() {
        final DownloadQueue q = new DownloadQueue(9, "", 9);
        final Calendar now = Calendar.getInstance();
        final int hour = 60, day = 24 * hour, minute = now.get(Calendar.HOUR_OF_DAY) * hour + now.get(Calendar.MINUTE);
        final StringBuilder answers = new StringBuilder();
        q.scheduled = true;
        q.startMinute = (minute + day - hour) % day;
        q.stopMinute = (minute + hour) % day;
        answers.append(DownloadSchedule.jumped(q, times(q, 2, 4))).append(DownloadSchedule.jumped(q, times(q, 20, 4))).append(DownloadSchedule.jumped(q, new HashMap<>()));
        q.startMinute = (minute + hour) % day;
        q.stopMinute = (minute + day - hour) % day;
        answers.append(DownloadSchedule.jumped(q, times(q, 2, 4))).append(DownloadSchedule.jumped(q, times(q, 20, 4)));
        q.days = 0;
        answers.append(DownloadSchedule.jumped(q, times(q, 20, 4)));
        Proof.that("1000-10".contentEquals(answers), "a start or a stop that another clock has jumped over is made up for, on ticked days only", answers);
    }

    private static Proof moved() {
        return new Proof("files3").then(0, () -> {
            final Calendar next = Calendar.getInstance();
            next.setTimeInMillis(Downloads.prefs().getLong(START + MAIN, 0));
            final int minute = next.get(Calendar.HOUR_OF_DAY) * 60 + next.get(Calendar.MINUTE), plan = Downloads.queue(MAIN).startMinute;
            Proof.that(minute == plan, "in " + next.getTimeZone().getID() + " the next start is at the hour of the plan", minute + " instead of " + plan);
        });
    }

    /** The same post with this file. */
    private static List<MessageObject> post(int account, int file) {
        return new ArrayList<>(Collections.singletonList(Queue2Test.object(account, Queue2Test.message(account, POST, Queue2Test.document(file, "application/pdf", Queue2Test.name("Prices.pdf"))))));
    }

    /** The same post with a video in two qualities. Telegram loads the small one unless the original is on the phone. */
    private static List<MessageObject> video(int account) {
        final TLRPC.TL_message m = Queue2Test.message(account, POST, quality(81, 1920, 1080));
        m.media.alt_documents.add(quality(82, 1280, 720).document);
        return new ArrayList<>(Collections.singletonList(Queue2Test.object(account, m)));
    }

    private static TLRPC.MessageMedia quality(int file, int width, int height) {
        final TLRPC.TL_documentAttributeVideo size = new TLRPC.TL_documentAttributeVideo();
        size.w = width;
        size.h = height;
        size.duration = 60;
        return Queue2Test.document(file, "video/mp4", size);
    }

    private static void edit(int account, List<MessageObject> post) {
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.replaceMessagesObjects, CHAT, post);
    }

    private static String file(Downloads d) {
        return d.find(CHAT, POST) == null ? "none" : d.find(CHAT, POST).file.name;
    }

    /** How many files of the queue Telegram has taken. */
    private static int loading(Downloads d) {
        int n = 0;
        for (DownloadItem item : d.active(MAIN)) if (item.file.isLoading()) n++;
        return n;
    }

    /** Those of them that do not wait for their turn. */
    private static List<DownloadItem> begun(int account, Downloads d) throws Exception {
        final Map<?, ?> loads = (Map<?, ?>) SaveTest.field(FileLoader.getInstance(account), "loadOperationPaths");
        final List<DownloadItem> begun = new ArrayList<>();
        for (DownloadItem item : d.active(MAIN)) {
            final FileLoadOperation load = (FileLoadOperation) loads.get(item.file.name);
            if (load != null && load.wasStarted()) begun.add(item);
        }
        return begun;
    }

    /** As after a cold start: queues and files are read again, but only when the gate opens. */
    private static CountDownLatch unread(Downloads d) throws Exception {
        final CountDownLatch gate = new CountDownLatch(1);
        NekoDb.queue.postRunnable(() -> {
            try {
                gate.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Proof.say("FAIL files3: " + e);
            }
        });
        Downloads.queues().clear();
        Proof.put(d, "userId", -1L);
        return gate;
    }

    private static BaseFragment open(BaseFragment page) {
        LaunchActivity.getLastFragment().presentFragment(page);
        return page;
    }

    private static boolean isOpen(BaseFragment page) {
        return LaunchActivity.getLastFragment() == page && page.getFragmentView() != null;
    }

    // endregion
    // region the player and the links

    private static Proof places(int account) {
        final TLRPC.TL_documentAttributeAudio about = new TLRPC.TL_documentAttributeAudio();
        about.flags |= 1 | 2;
        about.duration = 60;
        about.title = "Song " + System.currentTimeMillis();
        about.performer = "Singer";
        final MessageObject song = Queue2Test.object(account, Queue2Test.message(account, SONG, Queue2Test.document(SONG, "audio/mpeg", about)));
        final String name = FileSave.name(song, FileSave.Place.GALLERY);
        final boolean[] sent = {false};
        return new Proof("files3")
                .then(0, () -> {
                    Proof.put(MediaController.getInstance(), "playingMessageObject", song);
                    LaunchActivity.getLastFragment().showDialog(new AudioPlayerAlert(LaunchActivity.instance, null));
                })
                .then(900, () -> {
                    final Method entry = AudioPlayerAlert.class.getDeclaredMethod("onSubItemClick", int.class);
                    entry.setAccessible(true);
                    entry.invoke(LaunchActivity.getLastFragment().getVisibleDialog(), SAVE_TO_MUSIC);
                    Proof.that(FileWait.keeps(account, MediaFile.of(song).name), "Save to Music of the player loads a song that is not on this phone", "it does nothing");
                })
                // Telegram's loader begins by deleting a file of another size
                .then(700, () -> Queue2Test.arrives(account, song))
                .until(5000, () -> WHOLE.equals(saved(name, false)))
                .then(0, () -> {
                    final String bytes = saved(name, true);
                    Proof.that(WHOLE.equals(bytes), "then it lies whole in the folder of the music", name + " " + bytes);
                    LaunchActivity.getLastFragment().getVisibleDialog().dismiss();
                    Proof.put(MediaController.getInstance(), "playingMessageObject", null);
                    MediaFile.of(song).cancel();
                    plain();
                    film(new Place() {
                        @Override
                        public SendMessageChatArguments getMessageChatSendParams() {
                            final SendMessageChatArguments.Builder args = new SendMessageChatArguments.Builder();
                            args.setQuickReplyShortcut("hello", 0);
                            return args.build();
                        }

                        @Override
                        public long getSendMonoForumPeerId() {
                            return OTHER;
                        }
                    }, () -> sent[0] = true);
                })
                .until(3000, () -> Proof.asked(account, TLMethod_contacts_resolveUsername.class) != null)
                .then(0, () -> Proof.answer(account, TLMethod_contacts_resolveUsername.class, bot()))
                .until(3000, () -> Proof.asked(account, TLMethod_messages_getInlineBotResults.class) != null)
                .then(0, () -> Proof.answer(account, TLMethod_messages_getInlineBotResults.class, found()))
                .until(4000, () -> Proof.asked(account, TLMethod_messages_sendInlineBotResult.class) != null)
                .then(300, () -> {
                    final TLMethod_messages_sendInlineBotResult film = Proof.asked(account, TLMethod_messages_sendInlineBotResult.class).getValue();
                    final TLGen_InputQuickReplyShortcut reply = film.quick_reply_shortcut;
                    Proof.that(sent[0] && reply instanceof TLGen_InputQuickReplyShortcut_inputQuickReplyShortcut && "hello".equals(((TLGen_InputQuickReplyShortcut_inputQuickReplyShortcut) reply).shortcut), "the video of a link among the quick replies becomes one of them", sent[0] + ", " + reply);
                    final TLGen_InputPeer person = film.reply_to instanceof TLGen_InputReplyTo_inputReplyToMonoForum ? film.reply_to.monoforum_peer_id : null;
                    Proof.that(person != null && person.user_id == OTHER, "and in the direct messages of a channel it goes to the person of that topic", film.reply_to);
                });
    }

    /** What lies under this name in the folder of the music. */
    private static String saved(String name, boolean delete) throws Exception {
        final ContentResolver resolver = ApplicationLoader.applicationContext.getContentResolver();
        final Uri files = MediaStore.Files.getContentUri("external");
        try (Cursor c = resolver.query(files, new String[]{"_id"}, "relative_path = 'Music/Telegram/' AND _display_name = ?", new String[]{name}, null)) {
            if (!c.moveToFirst()) return "nothing";
            final Uri file = ContentUris.withAppendedId(files, c.getLong(0));
            final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream in = resolver.openInputStream(file)) {
                FileSave.copy(in, bytes);
            }
            if (delete) resolver.delete(file, null, null);
            return Arrays.toString(bytes.toByteArray());
        }
    }

    /** A chat that is never opened: only what a link asks before it is sent. */
    private static class Place extends ChatActivity {

        Place() {
            super(new Bundle());
        }

        @Override
        public long getDialogId() {
            return PERSON;
        }

        @Override
        public Activity getParentActivity() {
            return LaunchActivity.instance;
        }
    }

    private static boolean film(ChatActivity chat, Runnable sent) {
        return VideoLinks.sends(chat, "https://youtu.be/abc123", true, sent, () -> Proof.say("FAIL the link is sent as a text"));
    }

    /** Where the video of a bot is refused, or would go to the wrong place. */
    private static void plain() {
        final TLGen_Chat_channel closed = new TLGen_Chat_channel();
        closed.id = 990_901;
        closed.title = "Made up";
        closed.megagroup = true;
        closed.default_banned_rights = new TLRPC.TL_chatBannedRights();
        closed.default_banned_rights.send_videos = true;
        MessagesController.getInstance(UserConfig.selectedAccount).putChat(closed, false);
        final Map<String, ChatActivity> places = new HashMap<>();
        places.put("a welcome message", new Place() {
            @Override
            public int getChatMode() {
                return MODE_WELCOME_MESSAGES;
            }
        });
        places.put("a suggested post", new Place() {
            @Override
            public MessageSuggestionParams getSendMessageSuggestionParams() {
                return MessageSuggestionParams.empty();
            }
        });
        places.put("a group without videos", new Place() {
            @Override
            public long getDialogId() {
                return -closed.id;
            }
        });
        final List<String> taken = new ArrayList<>();
        for (Map.Entry<String, ChatActivity> place : places.entrySet()) if (film(place.getValue(), () -> taken.add("sent"))) taken.add(place.getKey());
        Proof.that(taken.isEmpty(), "a link stays a link in a welcome message, in a suggested post and in a group without videos", taken);
    }

    private static TLGen_contacts_ResolvedPeer bot() {
        final TLGen_User_user bot = new TLGen_User_user();
        bot.id = 880_000_099L;
        bot.access_hash = 1;
        bot.first_name = "Videos";
        bot.flags |= 1 | 2;
        bot.bot = true;
        final TLGen_contacts_ResolvedPeer answer = new TLGen_contacts_ResolvedPeer();
        answer.peer = new TLGen_Peer_peerUser();
        answer.peer.user_id = bot.id;
        answer.users.add(bot);
        return answer;
    }

    private static TLGen_messages_BotResults_botResults found() {
        final TLGen_BotInlineResult_botInlineMediaResult video = new TLGen_BotInlineResult_botInlineMediaResult();
        video.id = "g.1";
        video.type = "video";
        video.document = Queue2Test.document(FILM, "video/mp4", Queue2Test.round()).document;
        video.document.attributes.get(0).round_message = false;
        video.send_message = new TLGen_BotInlineMessage_botInlineMessageMediaAuto();
        video.send_message.message = "";
        final TLGen_messages_BotResults_botResults answer = new TLGen_messages_BotResults_botResults();
        answer.query_id = 7;
        answer.results.add(video);
        return answer;
    }

    // endregion
    // region without a page

    /** The second queue runs. While the phone is off the first one should have started, and the third one, which runs too, should have stopped. */
    private static Proof before(int account, Downloads d) {
        final boolean[] ready = {false}, written = {false};
        return new Proof("files3")
                .then(0, () -> d.whenLoaded(() -> ready[0] = true))
                .until(6000, () -> ready[0])
                .then(0, () -> {
                    while (Downloads.queues().size() < 3) Downloads.createQueue();
                    for (DownloadQueue q : Downloads.queues()) {
                        d.add(q.id, Collections.singletonList(TestReceiver.message(account, q.id)));
                        q.scheduled = q.id != 2;
                        Downloads.saveQueue(q);
                    }
                    d.start(2);
                    d.start(3);
                })
                .until(4000, () -> d.count(2, DownloadItem.State.LOADING) == 1 && d.count(3, DownloadItem.State.LOADING) == 1)
                .then(500, () -> {
                    Proof.that("2 3 ".equals(runs(d)) && UserConfig.getInstance(account).isClientActivated(), "a made-up account with two running queues", runs(d));
                    final long now = System.currentTimeMillis();
                    Downloads.prefs().edit().putLong(START + 1, now - HOUR).putLong(STOP + 1, now + 5 * HOUR).putLong(START + 3, now - 7 * HOUR).putLong(STOP + 3, now - HOUR).commit();
                    // else the service that waits for messages reads the accounts
                    ApplicationLoader.applicationContext.getSharedPreferences("Notifications", Context.MODE_PRIVATE).edit().putBoolean("pushService", false).commit();
                    NekoDb.queue.postRunnable(() -> written[0] = true);
                })
                .until(3000, () -> written[0]);
    }

    private static String runs(Downloads d) {
        final StringBuilder all = new StringBuilder();
        for (DownloadQueue q : Downloads.queues()) if (d.isRunning(q.id)) all.append(q.id).append(' ');
        return all.toString();
    }

    /** Only a broadcast has started this process: as after a reboot, or the alarm of the first queue itself, see tools/files3_test.sh. */
    private static Proof unseen(boolean alarm) {
        return new Proof("files3")
                .until(7000, () -> Downloads.queues().size() == 3 && "1 2 ".equals(runs(Downloads.get(0))))
                .then(300, () -> {
                    final Downloads d = Downloads.get(0);
                    Proof.that("1 2 ".equals(runs(d)), alarm ? "an alarm that starts the process starts its queue, the one that ran goes on" : "the queue that ran goes on, one that has missed its start begins, one that has missed its stop does not go on", runs(d));
                    final long next = Downloads.prefs().getLong(START + MAIN, 0) - System.currentTimeMillis();
                    Proof.that(next > 0, "the next start is planned", next);
                    if (!alarm) d.stop(MAIN);
                });
    }

    // endregion

    private static Proof loggedOut(int account, Downloads d) {
        final boolean[] told = {false};
        final String key = RUNNING + UserConfig.getInstance(account).getClientUserId();
        return new Proof("files3")
                .until(6000, () -> "1 2 ".equals(runs(d)))
                .then(300, () -> {
                    Proof.that("1 2 ".equals(runs(d)) && Downloads.prefs().contains(key), "both go on when the app is opened", runs(d));
                    FileWait.start(account, Collections.singletonList(MediaFile.of(TestReceiver.message(account, 9))), FileLoader.PRIORITY_HIGH, () -> told[0] = true);
                    MessagesController.getInstance(account).performLogout(0);
                })
                .until(4000, () -> told[0] && !d.isAnythingActive())
                .then(500, () -> {
                    Proof.that(!d.isAnythingActive() && !Downloads.prefs().contains(key), "after a logout nothing loads any more and nothing goes on later", runs(d) + ", " + Downloads.prefs().contains(key));
                    Proof.that(told[0] && !FileWait.isAnyActive(), "what was loaded to be saved is given up", told[0]);
                });
    }
}
