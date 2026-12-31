package org.nekograph.feature.ghost;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.collection.LongSparseArray;

import org.nekograph.core.NekoDb;
import org.nekograph.core.RichText;
import org.nekograph.core.Setting;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.notify.AutoAnswer;
import org.nekograph.feature.notify.KeepAlive;
import org.nekograph.feature.people.Watch;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsService;
import org.telegram.messenger.R;
import org.telegram.messenger.SecretChatHelper;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.RequestDelegateInternal;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_ephemeral;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.Cells.ManageChatUserCell;
import org.telegram.ui.Cells.UserCell;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stories.StoriesController;
import org.telegram.ui.Stories.StoriesStorage;
import org.telegram.ui.Stories.StoryViewer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Ghost mode and Always online without a login: a request that is let through stays on the phone, where it is found and answered here. For the made-up list of 24 chats. */
public final class GhostTest {

    /** Contacts of the list, each with its own part in the tests of the stories; ME is not in it. */
    private static final long PERSON = 880000001L, LIVE = 880000002L, PICTURE = 880000005L, SEEN = 880000010L, PROFILE = 880000013L, OPEN_PROFILE = 880000014L, KNOWN = 880000017L, ME = 880000098L;
    /** More of them, without a story. */
    private static final long PHOTO = 880000006L, ALBUM = 880000018L, INLINE = 880000021L, SWITCHED = 880000022L;
    private static final long GROUP = 990003L, CHANNEL = 990004L, OTHER_GROUP = 990007L;
    /** Not in the list: a group with topics and the direct messages of a channel. */
    private static final long FORUM = 990101L, DIRECT = 990102L;
    /** The bits of what Ghost mode hides. */
    private static final int ALL = 15, ONLINE = 1, NOT_ONLINE = 14, NOT_READ = 11, NOT_STORIES = 7;

    private static final Consumer<Runnable> STAGE = Utilities.stageQueue::postRunnable, UI = AndroidUtilities::runOnUIThread;

    private interface Step {
        void run() throws Exception;
    }

    private GhostTest() {
    }

    public static String run(int account, String what, int n) {
        switch (what) {
            case "tables":
                return start(what, () -> tables(account), true);
            case "leave":
                return start(what, () -> leave(account), true);
            case "read":
                return start(what, () -> read(account), true);
            case "itself":
                return start(what, () -> itself(account), true);
            case "secret":
                return start(what, () -> secret(account), true);
            case "channel":
                return start(what, () -> channel(account), true);
            case "stories":
                return start(what, () -> stories(account), true);
            // at the end it waits for the Back key
            case "live":
                return start(what, () -> live(account), true);
            // the page stays for two seconds
            case "own":
                return start(what, () -> own(account), true);
            case "queue":
                return start(what, () -> queue(account), true);
            // n = 1: Android lets the app run in the background
            case "clock":
                return start(what, () -> in(UI, () -> clock(n == 1)), true);
            // n = 1: the message that it is on, 0: that it was turned off
            case "note":
                return start(what, () -> note(getString(n == 1 ? R.string.NekoAlwaysOnlineIsOn : R.string.NekoAlwaysOnlineLost)), false);
            // n = 1: Telegram's own two switches for the background are on
            case "wait":
                wait(n == 1);
                return what + " " + n;
            // as Android does with an app that nobody uses
            case "stop":
                return "stopped " + ApplicationLoader.applicationContext.stopService(new Intent(ApplicationLoader.applicationContext, NotificationsService.class));
        }
        return "unknown";
    }

    // region tables

    private static void tables(int account) throws Exception {
        in(UI, () -> wait(false));
        requests(account);
        online(account);
        needed(account);
        counters();
    }

    private static void requests(int account) {
        final TLMethod_messages_setTyping speaking = new TLMethod_messages_setTyping();
        speaking.action = new TLGen_SendMessageAction_speakingInGroupCallAction();
        final TLObject[] signs = {new TLMethod_messages_setTyping(), new TLMethod_messages_setEncryptedTyping(), new TLMethod_messages_readHistory(), reading(GROUP), reading(1), reading(0), new TLMethod_messages_readDiscussion(),
                new TLMethod_messages_readSavedHistory(), new TLMethod_messages_readMessageContents(), new TLMethod_channels_readMessageContents(), new TLMethod_messages_readEncryptedHistory(),
                new TLMethod_stories_readStories(), new TLMethod_stories_incrementStoryViews()};
        final TLObject[] others = {speaking, reading(CHANNEL), new TLMethod_messages_sendReaction(), new TLMethod_messages_editMessage(), new TLMethod_messages_sendEncrypted(), new TLMethod_messages_sendEncryptedFile(),
                new TLMethod_messages_sendEncryptedService(), message(account, PERSON), new TLMethod_messages_getHistory()};
        hide(ALL);
        held("whatever tells something is held back, also in groups and unknown channels", account, true, signs);
        held("speaking, reading in a channel and everything that the user sends pass", account, false, others);
        hide(ONLINE);
        held("only the status is hidden: the rest passes", account, false, signs);
        hide(0);
        held("Ghost mode off: everything passes", account, false, signs);
    }

    private static void held(String claim, int account, boolean held, TLObject... requests) {
        final StringBuilder wrong = new StringBuilder();
        for (TLObject r : requests) if (Ghost.block(account, r, null, null) != held) wrong.append(r.getClass().getSimpleName()).append(' ');
        is(claim, "", wrong.toString());
    }

    private static TLObject reading(long channel) {
        final TLMethod_channels_readHistory read = new TLMethod_channels_readHistory();
        if (channel == 0) return read;
        read.channel = new TLGen_InputChannel_inputChannel();
        read.channel.channel_id = channel;
        return read;
    }

    private static TLRPC.TL_messages_sendMessage message(int account, long to) {
        final TLRPC.TL_messages_sendMessage message = new TLRPC.TL_messages_sendMessage();
        message.peer = MessagesController.getInstance(account).getInputPeer(to);
        return message;
    }

    private static void online(int account) throws Exception {
        final Setting off = (Setting) SaveTest.field(Accounts.class, "off");
        // hidden, Always online, account turned off, what the app says (1 = offline), what the server is told
        final int[][] cases = {{0, 0, 0, 0, 0}, {0, 0, 0, 1, 1}, {0, 1, 0, 1, 0}, {0, 1, 1, 1, 1}, {ALL, 0, 0, 0, 1}, {ALL, 1, 0, 0, 1}, {NOT_ONLINE, 0, 0, 0, 0}, {NOT_ONLINE, 0, 0, 1, 1}, {NOT_ONLINE, 1, 0, 1, 0}};
        final StringBuilder wrong = new StringBuilder();
        for (int[] c : cases) {
            hide(c[0]);
            set(AlwaysOnline.on, c[1]);
            set(off, c[2]);
            gone(account, false);
            final TLMethod_account_updateStatus status = new TLMethod_account_updateStatus();
            status.offline = c[3] == 1;
            final boolean blocked = Ghost.block(account, status, null, null);
            if (blocked || status.offline != (c[4] == 1)) wrong.append(Arrays.toString(c));
        }
        set(off, 0);
        is("online or offline, " + cases.length + " cases", "", wrong.toString());

        hide(ALL);
        final String[] said = {"nothing"};
        final RequestDelegate hears = (answer, error) -> said[0] = TLGen_Bool.boolTrue.is(answer) && error == null ? "well" : answer + ", " + error;
        final TLMethod_account_updateStatus here = new TLMethod_account_updateStatus();
        here.offline = true;
        in(STAGE, () -> Ghost.answered(account, here, null));
        is("the server knows that we are gone: it hears nothing more", true, Ghost.block(account, new TLMethod_account_updateStatus(), hears, null));
        in(STAGE, () -> {
        });
        is("and Telegram hears that all is well", "well", said[0]);
        hide(NOT_ONLINE);
        is("not hidden any more: it is told again", false, Ghost.block(account, new TLMethod_account_updateStatus(), null, null));
        hide(ALL);
        is("hidden again: once that we are gone", false, Ghost.block(account, new TLMethod_account_updateStatus(), null, null));
    }

    /** Has the server been told that the account is gone? */
    private static void gone(int account, boolean value) throws Exception {
        Setting.prefs().edit().putBoolean(SaveTest.field(Ghost.class, "GONE") + "" + UserConfig.getInstance(account).getClientUserId(), value).commit();
    }

    private static void needed(int account) throws Exception {
        final Setting off = (Setting) SaveTest.field(Accounts.class, "off");
        // Always online, hidden, special contacts, tracker, whether the service has to run
        final int[][] cases = {{0, 0, 0, 0, 0}, {1, 0, 0, 0, 1}, {1, ALL, 0, 0, 0}, {1, NOT_ONLINE, 0, 0, 1}, {0, 0, 1, 0, 1}, {0, 0, 0, 1, 1}, {1, ALL, 1, 0, 1}, {0, ALL, 0, 0, 0}};
        final StringBuilder wrong = new StringBuilder();
        for (int[] c : cases) {
            set(AlwaysOnline.on, c[0]);
            hide(c[1]);
            set(Watch.special, c[2]);
            set(Watch.tracker, c[3]);
            final boolean needed = c[4] == 1;
            if (KeepAlive.isNeeded() != needed || ConnectionsManager.getInstance(account).isPushConnectionEnabled() != needed) wrong.append(Arrays.toString(c));
            for (int resting = 0; resting < 2; resting++) {
                set(off, resting);
                if (KeepAlive.holds(account) != (needed && resting == 0)) wrong.append(Arrays.toString(c)).append(resting == 0 ? " " : " with the account off ");
            }
        }
        set(off, 0);
        is("when the service has to run, " + cases.length + " cases", "", wrong.toString());
    }

    private static void counters() {
        // hidden, newest message, read and unread as the server says, our read number, read and unread as they stay
        final int[][] cases = {{ALL, 50, 10, 40, 45, 45, 5}, {ALL, 50, 10, 40, 50, 50, 0}, {ALL, 50, 10, 40, 60, 50, 0}, {ALL, 50, 10, 40, 5, 10, 40}, {ALL, 50, 10, 3, 45, 45, 3}, {NOT_READ, 50, 10, 40, 45, 10, 40}, {0, 50, 10, 40, 45, 10, 40}};
        final StringBuilder wrong = new StringBuilder();
        for (int[] c : cases) {
            hide(c[0]);
            final TLGen_Dialog dialog = dialog(c[1], c[2], c[3]);
            Ghost.keepRead(null, dialog, c[4]);
            if (dialog.read_inbox_max_id != c[5] || dialog.unread_count != c[6]) wrong.append(Arrays.toString(c)).append(" became ").append(dialog.read_inbox_max_id).append('/').append(dialog.unread_count).append(' ');
        }
        is("counters of a chat that comes anew, " + cases.length + " cases", "", wrong.toString());
        hide(ALL);
        final TLGen_Chat_channel forum = new TLGen_Chat_channel();
        forum.forum = true;
        final TLGen_Dialog dialog = dialog(50, 10, 40);
        Ghost.keepRead(forum, dialog, 45);
        Ghost.keepRead(null, dialog, null);
        Ghost.keepRead(null, null, 45);
        is("a group with topics and a chat that was never read stay as they come", 10, dialog.read_inbox_max_id);
    }

    private static TLGen_Dialog dialog(int newest, int read, int unread) {
        final TLGen_Dialog_dialog dialog = new TLGen_Dialog_dialog();
        dialog.top_message = newest;
        dialog.read_inbox_max_id = read;
        dialog.unread_count = unread;
        return dialog;
    }

    // endregion
    // region offline again

    private static void leave(int account) throws Exception {
        hide(ALL);
        set(Ghost.answer, 0);
        final TLObject[] shows = {message(account, PERSON), new TLMethod_messages_sendReaction(), new TLMethod_messages_sendPaidReaction(), new TLMethod_stories_sendReaction(), new TLMethod_messages_sendVote(), new TLMethod_messages_editMessage(),
                new TLMethod_messages_forwardMessages(), new TLMethod_messages_sendScheduledMessages(), new TLMethod_messages_sendQuickReplyMessages(), new TLMethod_ephemeral_sendMessage(), new TL_ephemeral.TL_editMessage(), new TLMethod_messages_sendEncrypted(),
                new TLMethod_messages_sendEncryptedFile(), new TLMethod_messages_sendEncryptedService(), new TLMethod_messages_readHistory(), reading(CHANNEL)};
        is("offline again after a message, a forward, a reaction, a vote, an edit, a secret message, reading", "", without(account, 1, shows));
        is("not after anything else, nor after going offline", "", without(account, 0, new TLMethod_messages_getHistory(), new TLMethod_account_updateStatus(), new TLMethod_messages_setTyping()));

        rest();
        in(STAGE, () -> {
            for (int i = 0; i < 5; i++) Ghost.answered(account, new TLMethod_messages_sendReaction(), null);
        });
        is("five reactions at once: offline now", 1, left(account));
        Thread.sleep(1300);
        is("and once more a second later", 1, left(account));
        Thread.sleep(1300);
        is("then no more", 0, left(account));

        rest();
        final TLMethod_messages_sendReaction like = new TLMethod_messages_sendReaction();
        like.peer = MessagesController.getInstance(account).getInputPeer(PERSON);
        like.msg_id = 1;
        ConnectionsManager.getInstance(account).sendRequest(like, (answer, error) -> {
        });
        in(STAGE, () -> {
        });
        final Object sent = taken(account, TLMethod_messages_sendReaction.class).get(0);
        is("a reaction is on its way: not offline yet", 0, left(account));
        ((RequestDelegateInternal) SaveTest.field(sent, "onComplete")).run(0, 400, "TEST", 0, 0, 0, 0);
        in(STAGE, () -> {
        });
        is("the server has answered: offline", 1, left(account));

        hide(NOT_ONLINE);
        is("the status is not hidden: nothing is sent", "", without(account, 0, shows));
    }

    /** Those of the requests after which the account does not go offline so many times. */
    private static String without(int account, int times, TLObject... requests) throws Exception {
        final StringBuilder wrong = new StringBuilder();
        for (TLObject r : requests) {
            rest();
            in(STAGE, () -> Ghost.answered(account, r, null));
            if (left(account) != times) wrong.append(r.getClass().getSimpleName()).append(' ');
        }
        return wrong.toString();
    }

    /** As if no account had gone offline for a while. */
    private static void rest() throws Exception {
        in(STAGE, () -> {
            Arrays.fill((long[]) SaveTest.field(Ghost.class, "left"), 0);
            Arrays.fill((boolean[]) SaveTest.field(Ghost.class, "leaving"), false);
        });
    }

    /** How many times the server was told that the account is offline since the last look. */
    private static int left(int account) throws Exception {
        in(STAGE, () -> {
        });
        int times = 0;
        for (Object request : taken(account, TLMethod_account_updateStatus.class)) if (SaveTest.caught(request, TLMethod_account_updateStatus.class).offline) times++;
        return times;
    }

    // endregion
    // region an answer marks as read

    /** The user writes in many chats at once. Each was shown on this phone up to 40, or never. */
    private static void read(int account) throws Exception {
        final MessagesController messages = MessagesController.getInstance(account);
        hide(ALL);
        set(Ghost.answer, 1);
        in(UI, () -> {
            for (long chat : new long[]{PERSON, PICTURE, SEEN, PROFILE, OPEN_PROFILE, KNOWN, PHOTO, ALBUM, INLINE, SWITCHED, -GROUP}) shown(account, chat);
            messages.dialogs_read_inbox_max.remove(LIVE);
            messages.dialogs_dict.get(PICTURE).top_message = -210001; // one more of the user's own waits there to be sent
        });
        topics(account, FORUM, false, new int[][]{{1, 20}, {5, 30}, {6, 25}, {7, 0}, {8, MessageObject.ephemeralMessageIdPack(3)}});
        topics(account, DIRECT, true, new int[][]{{(int) PERSON, 35}});

        final TLRPC.TL_messages_sendMessage planned = message(account, SEEN), itself = message(account, OPEN_PROFILE), direct = message(account, -DIRECT);
        planned.schedule_date = 2000000000;
        itself.random_id = 77;
        final TLRPC.TL_message sent = new TLRPC.TL_message();
        sent.random_id = 77;
        sent.params = Ghost.byItself();
        Ghost.sending(sent);
        direct.reply_to = new TLGen_InputReplyTo_inputReplyToMonoForum();
        direct.reply_to.monoforum_peer_id = messages.getInputPeer(PERSON);
        final TLMethod_messages_forwardMessages forward = new TLMethod_messages_forwardMessages();
        forward.to_peer = messages.getInputPeer(PROFILE);
        final TLRPC.TL_messages_sendMedia photo = new TLRPC.TL_messages_sendMedia();
        photo.peer = messages.getInputPeer(PHOTO);
        final TLMethod_messages_sendMultiMedia album = new TLMethod_messages_sendMultiMedia();
        album.peer = messages.getInputPeer(ALBUM);
        final TLMethod_messages_sendInlineBotResult inline = new TLMethod_messages_sendInlineBotResult();
        inline.peer = messages.getInputPeer(INLINE);

        told(account);
        in(STAGE, () -> {
            for (TLObject r : new TLObject[]{message(account, PERSON), message(account, LIVE), message(account, PICTURE), message(account, -GROUP), photo, album, inline, planned, forward, itself, direct,
                    message(account, -FORUM), inTopic(account, 77, 5, false), inTopic(account, 6, 0, false), inTopic(account, 6, 0, true), inTopic(account, 78, 7, false), inTopic(account, 79, 8, false)}) Ghost.answered(account, r, null);
            Ghost.answered(account, message(account, KNOWN), new TLRPC.TL_error());
            set(Ghost.answer, 0);
            Ghost.answered(account, message(account, SWITCHED), null);
            set(Ghost.answer, 1);
        });
        Thread.sleep(2000);
        final Map<String, String> told = told(account);
        is("an answer marks its chat as read up to what was shown here, although reading is hidden", " 40", told.remove("" + PERSON));
        is("also while the next message is still on its way", " 40", told.remove("" + PICTURE));
        is("so do a photo, an album and what an inline bot offers", " 40 40 40", told.remove("" + PHOTO) + told.remove("" + ALBUM) + told.remove("" + INLINE));
        is("and a message in a group", " 40", told.remove("-" + GROUP));
        is("in a group with topics: its topic", " 30", told.remove("-" + FORUM + "/5"));
        is("the topic of the message it answers", " 25", told.remove("-" + FORUM + "/6"));
        is("else General: without a topic, or as an answer to another chat", " 20 20", told.remove("-" + FORUM + "/1"));
        is("in the direct messages of a channel: that person", " 35", told.remove("-" + DIRECT + "/" + PERSON));
        is("nothing for a chat or a topic that was never shown, a planned message, a forward, an answer of the app itself, one that failed, and with the switch off", "{}", told.toString());
    }

    /** Its newest message is 50, and it was shown here up to 40. */
    private static void shown(int account, long chat) {
        final MessagesController messages = MessagesController.getInstance(account);
        messages.dialogs_dict.get(chat).top_message = 50;
        messages.dialogs_read_inbox_max.put(chat, 40);
    }

    /** The topics of a chat as its page has them: number, and up to where each was shown. In direct messages the number is a person. */
    @SuppressWarnings("unchecked")
    private static void topics(int account, long id, boolean direct, int[][] topics) throws Exception {
        final TLGen_Chat_channel chat = new TLGen_Chat_channel();
        chat.id = id;
        chat.title = "Topics";
        chat.megagroup = true;
        chat.forum = !direct;
        chat.monoforum = direct;
        chat.access_hash = 1;
        chat.flags |= 8192;
        chat.photo = new TLRPC.TL_chatPhotoEmpty();
        final LongSparseArray<TLRPC.TL_forumTopic> all = new LongSparseArray<>();
        for (int[] one : topics) {
            final TLRPC.TL_forumTopic topic = new TLRPC.TL_forumTopic();
            topic.id = one[0];
            topic.read_inbox_max_id = one[1];
            all.put(one[0], topic);
        }
        in(UI, () -> {
            final MessagesController messages = MessagesController.getInstance(account);
            messages.putChat(chat, false);
            ((LongSparseArray<LongSparseArray<TLRPC.TL_forumTopic>>) SaveTest.field(messages.getTopicsController(), "topicsMapByChatId")).put(id, all);
        });
    }

    /** elsewhere: the message it answers is in another chat. */
    private static TLObject inTopic(int account, int answered, int topic, boolean elsewhere) {
        final TLRPC.TL_messages_sendMessage message = message(account, -FORUM);
        final TLGen_InputReplyTo_inputReplyToMessage reply = new TLGen_InputReplyTo_inputReplyToMessage();
        message.reply_to = reply;
        reply.reply_to_msg_id = answered;
        reply.top_msg_id = topic;
        if (elsewhere) message.reply_to.reply_to_peer_id = MessagesController.getInstance(account).getInputPeer(PERSON);
        return message;
    }

    /** What the server was told to be read since the last look: the chat, with its topic or person, and the numbers. */
    private static Map<String, String> told(int account) throws Exception {
        final Map<String, String> told = new HashMap<>();
        for (Object r : taken(account, TLMethod_messages_readHistory.class)) {
            final TLMethod_messages_readHistory read = SaveTest.caught(r, TLMethod_messages_readHistory.class);
            told.merge("" + DialogObject.getPeerDialogId(read.peer), " " + read.max_id, String::concat);
        }
        for (Object r : taken(account, TLMethod_channels_readHistory.class)) {
            final TLMethod_channels_readHistory read = SaveTest.caught(r, TLMethod_channels_readHistory.class);
            told.merge("-" + read.channel.channel_id, " " + read.max_id, String::concat);
        }
        for (Object r : taken(account, TLMethod_messages_readDiscussion.class)) {
            final TLMethod_messages_readDiscussion read = SaveTest.caught(r, TLMethod_messages_readDiscussion.class);
            told.merge(DialogObject.getPeerDialogId(read.peer) + "/" + read.msg_id, " " + read.read_max_id, String::concat);
        }
        for (Object r : taken(account, TLMethod_messages_readSavedHistory.class)) {
            final TLMethod_messages_readSavedHistory read = SaveTest.caught(r, TLMethod_messages_readSavedHistory.class);
            told.merge(DialogObject.getPeerDialogId(read.parent_peer) + "/" + DialogObject.getPeerDialogId(read.peer), " " + read.max_id, String::concat);
        }
        return told;
    }

    /** Somebody writes while the user is away, and the app answers. The user himself writes to somebody else. */
    @SuppressWarnings("unchecked")
    private static void itself(int account) throws Exception {
        final MessagesController messages = MessagesController.getInstance(account);
        final Set<Long> unasked = (Set<Long>) SaveTest.field(Ghost.class, "unasked");
        final TLRPC.TL_message question = new TLRPC.TL_message();
        question.id = 50;
        question.date = ConnectionsManager.getInstance(account).getCurrentTime();
        question.dialog_id = PERSON;
        question.peer_id = question.from_id = messages.getPeer(PERSON);
        question.message = "Are you there?";
        question.media = new TLRPC.TL_messageMediaEmpty();
        hide(ALL);
        set(Ghost.answer, 1);
        unasked.clear();
        NekoDb.write(db -> db.execSQL("DELETE FROM auto_answer"));
        taken(account, TLRPC.TL_messages_sendMessage.class);
        in(UI, () -> {
            shown(account, PERSON);
            shown(account, LIVE);
            AutoAnswer.enable.set(account, 1);
            AutoAnswer.text.setText(account, RichText.of(account, "I am away").save().toString());
            AutoAnswer.received(account, Collections.singletonList(new MessageObject(account, question, false, false)), 0);
        });
        until(() -> !waiting(account, TLRPC.TL_messages_sendMessage.class).isEmpty());
        in(UI, () -> SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of("Typed by the user", LIVE)));
        is("the app answers by itself, the user writes: only the first is known as not his own", "I am away: true, Typed by the user: false, ", ofItself(account, unasked));

        unasked.clear();
        in(UI, () -> SendMessagesHelper.getInstance(account).checkUnsentMessages());
        final String again = ofItself(account, unasked);
        is("the app was ended before they went out: it still knows when it sends them again", "I am away: true, Typed by the user: false, ", again);

        told(account);
        in(STAGE, () -> {
            for (long to : new long[]{PERSON, LIVE}) {
                final TLRPC.TL_messages_sendMessage message = message(account, to);
                if (to == PERSON) message.random_id = unasked.iterator().next();
                Ghost.answered(account, message, null);
            }
        });
        Thread.sleep(2000);
        is("both have gone out: only the user's own marks its chat as read", "{" + LIVE + "= 40}", told(account).toString());
        is("nothing is remembered any longer", 0, unasked.size());
        AutoAnswer.clear(account);
    }

    /** The two texts that are being sent, and whether each is known as one of the app itself. They are taken away. */
    private static String ofItself(int account, Set<Long> unasked) throws Exception {
        until(() -> waiting(account, TLRPC.TL_messages_sendMessage.class).size() == 2);
        final Set<String> texts = new TreeSet<>();
        for (Object r : taken(account, TLRPC.TL_messages_sendMessage.class)) {
            final TLRPC.TL_messages_sendMessage text = SaveTest.caught(r, TLRPC.TL_messages_sendMessage.class);
            texts.add(text.message + ": " + unasked.contains(text.random_id) + ", ");
        }
        return String.join("", texts);
    }

    // endregion
    // region reading

    private static void secret(int account) throws Exception {
        final TLRPC.TL_encryptedChat chat = new TLRPC.TL_encryptedChat();
        chat.id = 77001;
        chat.access_hash = 1;
        chat.admin_id = PERSON;
        chat.user_id = PERSON;
        chat.layer = SecretChatHelper.CURRENT_SECRET_CHAT_LAYER;
        chat.auth_key = new byte[256];
        Utilities.random.nextBytes(chat.auth_key);
        in(UI, () -> MessagesController.getInstance(account).putEncryptedChat(chat, false));
        hide(ALL);
        is("secret chat, hidden: opening a timed message sends nothing, its timer runs", "sent 0, timer 1", opened(account, chat.id, 60));
        is("hidden: playing one sends nothing", "sent 0, timer 0", opened(account, chat.id, Integer.MIN_VALUE));
        hide(NOT_READ);
        is("not hidden: opening is reported", "sent 1, timer 1", opened(account, chat.id, 60));
        is("not hidden: playing is reported", "sent 1, timer 0", opened(account, chat.id, Integer.MIN_VALUE));
    }

    /** A message comes into the secret chat and is opened, or played when it has no timer. */
    private static String opened(int account, int chat, int timer) throws Exception {
        final TLRPC.TL_message_secret m = new TLRPC.TL_message_secret();
        m.local_id = m.id = UserConfig.getInstance(account).getNewMessageId();
        m.date = 1766600000;
        m.dialog_id = DialogObject.makeEncryptedDialogId(chat);
        m.from_id = MessagesController.getInstance(account).getPeer(PERSON);
        m.peer_id = new TLGen_Peer_peerUser();
        m.message = "Secret";
        m.media = new TLRPC.TL_messageMediaEmpty();
        m.random_id = Utilities.random.nextLong();
        m.ttl = Math.max(0, timer);
        m.unread = true;
        m.flags = TLRPC.MESSAGE_FLAG_HAS_MEDIA | TLRPC.MESSAGE_FLAG_HAS_FROM_ID;
        MessagesStorage.getInstance(account).putMessages(new ArrayList<>(Collections.singletonList(m)), false, true, true, 0, 0, 0);
        taken(account, TLMethod_messages_sendEncryptedService.class);
        in(UI, () -> MessagesController.getInstance(account).markMessageAsRead(m.dialog_id, m.random_id, timer));
        for (int i = 0; i < 2; i++) in(STAGE, () -> {
        });
        return "sent " + taken(account, TLMethod_messages_sendEncryptedService.class).size() + ", timer " + row(account, "SELECT COUNT(*) FROM enc_tasks_v4 WHERE uid = " + m.dialog_id + " AND mid = " + m.id);
    }

    private static void channel(int account) throws Exception {
        is("too much was missed, hidden: the group stays read", "45 5", missed(account, GROUP, ALL));
        is("not hidden: as the server says", "10 40", missed(account, OTHER_GROUP, 0));
    }

    /** Read up to 45 here; then the server sends the group anew: 50 messages, 10 of them read. */
    private static String missed(int account, long group, int hidden) throws Exception {
        final MessagesController messages = MessagesController.getInstance(account);
        hide(hidden);
        messages.dialogs_read_inbox_max.put(-group, 45);
        final TLGen_updates_ChannelDifference_channelDifferenceTooLong anew = new TLGen_updates_ChannelDifference_channelDifferenceTooLong();
        anew.isFinal = true;
        anew.pts = 100;
        anew.chats.add(messages.getChat(group));
        anew.dialog = dialog(50, 10, 40);
        anew.dialog.peer = messages.getPeer(-group);
        final TLRPC.TL_message last = new TLRPC.TL_message();
        last.id = 50;
        last.date = 1766600000;
        last.peer_id = anew.dialog.peer;
        last.from_id = messages.getPeer(PERSON);
        last.message = "Newest";
        last.media = new TLRPC.TL_messageMediaEmpty();
        anew.messages.add(last);

        final Method ask = MessagesController.class.getDeclaredMethod("getChannelDifference", long.class, int.class, long.class, TLGen_InputChannel.class);
        ask.setAccessible(true);
        in(STAGE, () -> ask.invoke(messages, group, 1, 0L, messages.getInputChannel(group)));
        in(STAGE, () -> {
        });
        final Object asked = taken(account, TLMethod_updates_getChannelDifference.class).get(0);
        in(STAGE, () -> SaveTest.caught(asked, RequestDelegate.class).run(anew, null));
        row(account, "SELECT 1");
        in(STAGE, () -> {
        });
        return row(account, "SELECT inbox_max, unread_count FROM dialogs WHERE did = " + -group);
    }

    // endregion
    // region stories

    private static void stories(int account) throws Exception {
        final StoriesController stories = MessagesController.getInstance(account).getStoriesController();
        final StoriesStorage saved = (StoriesStorage) SaveTest.field(stories, "storiesStorage");
        hide(ALL);
        in(UI, () -> saved.updateMaxReadId(SEEN, 50));
        in(storage(account), () -> saved.putStoriesInternal(SEEN, stories(account, SEEN, 40)));
        is("seen up to 50, the server says 40", "50", seen(account, SEEN));
        in(storage(account), () -> saved.putStoriesInternal(SEEN, stories(account, SEEN, 60)));
        is("the server says 60", "60", seen(account, SEEN));

        taken(account, TLMethod_stories_readStories.class);
        in(UI, () -> stories.markStoryAsRead(stories(account, PROFILE, 0), story(account, PROFILE, 7, null), true));
        is("opened from a profile, hidden: noted here", "7", seen(account, PROFILE));
        in(STAGE, () -> {
        });
        is("and not told", 0, taken(account, TLMethod_stories_readStories.class).size());
        hide(NOT_STORIES);
        in(UI, () -> stories.markStoryAsRead(stories(account, OPEN_PROFILE, 0), story(account, OPEN_PROFILE, 7, null), true));
        in(STAGE, () -> {
        });
        is("not hidden: told, as before", 1, taken(account, TLMethod_stories_readStories.class).size());

        hide(ALL);
        in(UI, () -> stories.dialogIdToMaxReadId.put(KNOWN, 50));
        taken(account, TLMethod_stories_getPeerStories.class);
        announce(account, KNOWN, 60, ProtectedTest.photo(780060));
        in(STAGE, () -> {
        });
        final TLGen_stories_PeerStories answer = new TLGen_stories_PeerStories();
        answer.stories = stories(account, KNOWN, 40);
        answer.stories.stories.add(story(account, KNOWN, 60, ProtectedTest.photo(780060)));
        final Object asked = taken(account, TLMethod_stories_getPeerStories.class).get(0);
        in(STAGE, () -> SaveTest.caught(asked, RequestDelegate.class).run(answer, null));
        is("stories that are loaded again with 40 stay seen up to 50", 50, of(UI, () -> stories.getStories(KNOWN)).max_read_id);
    }

    private static TLGen_PeerStories stories(int account, long person, int seen) {
        final TLGen_PeerStories_peerStories stories = new TLGen_PeerStories_peerStories();
        stories.peer = MessagesController.getInstance(account).getPeer(person);
        stories.max_read_id = seen;
        return stories;
    }

    private static TL_stories.StoryItem story(int account, long person, int id, TLRPC.MessageMedia media) {
        final TL_stories.TL_storyItem story = new TL_stories.TL_storyItem();
        story.id = id;
        story.dialogId = person;
        story.date = ConnectionsManager.getInstance(account).getCurrentTime() - 600;
        story.expire_date = story.date + 86400;
        story.media = media;
        return story;
    }

    private static String seen(int account, long person) throws Exception {
        return row(account, "SELECT max_read FROM stories_counter WHERE dialog_id = " + person);
    }

    /** The server says that somebody has a new story. */
    private static void announce(int account, long person, int id, TLRPC.MessageMedia media) throws Exception {
        final TLGen_Update_updateStory update = new TLGen_Update_updateStory();
        update.peer = MessagesController.getInstance(account).getPeer(person);
        update.story = story(account, person, id, media);
        in(STAGE, () -> MessagesController.getInstance(account).getStoriesController().processUpdate(update));
        in(UI, () -> {
        });
    }

    private static TLRPC.TL_messageMediaVideoStream stream(long call) {
        final TLRPC.TL_messageMediaVideoStream stream = new TLRPC.TL_messageMediaVideoStream();
        stream.rtmp_stream = true;
        stream.call = new TLGen_InputGroupCall_inputGroupCall();
        stream.call.id = call;
        stream.call.access_hash = 1;
        return stream;
    }

    private static void live(int account) throws Exception {
        SharedConfig.storiesIntroShown = true;
        announce(account, PERSON, 90, stream(501));
        announce(account, LIVE, 90, stream(502));
        announce(account, PICTURE, 90, ProtectedTest.photo(780090));
        hide(ALL);
        taken(account, TLMethod_phone_joinGroupCall.class);

        StoryViewer viewer = watch(account, PERSON, LIVE);
        is("a live story asks before it joins", true, asks(viewer));
        press(viewer, Dialog.BUTTON_NEGATIVE);
        is("Cancel: on to the next one, which asks too", true, viewer.isShown() && asks(viewer));
        press(viewer, Dialog.BUTTON_NEGATIVE);
        is("Cancel at the last one: the viewer closes", false, viewer.isShown());
        gone(viewer);
        is("nothing was joined", 0, joined(account));

        final StoryViewer pictures = watch(account, PICTURE, PERSON);
        is("a picture with a live story beside it asks nothing", false, asks(pictures));
        in(UI, () -> pictures.switchByTap(true));
        Thread.sleep(900);
        is("it asks when the live story is reached", true, asks(pictures));
        press(pictures, Dialog.BUTTON_POSITIVE);
        is("Join joins it", 1, joined(account));
        close(pictures);

        viewer = watch(account, PERSON);
        is("the second time it asks nothing", false, asks(viewer));
        is("and joins", 1, joined(account));
        close(viewer);

        hide(NOT_STORIES);
        viewer = watch(account, LIVE);
        is("stories are not hidden: no question", false, asks(viewer));
        is("it joins at once", 1, joined(account));
        close(viewer);

        hide(ALL);
        final TL_stories.StoryItem own = story(account, LIVE, 91, stream(503));
        own.out = true;
        is("an own live story asks nothing", false, LiveQuestion.asks(viewer, null, LaunchActivity.instance, LIVE, own, stream(503).call));
        final StoryViewer last = watch(account, LIVE);
        Log.i("NekoTest", "press Back");
        until(() -> !last.isShown());
        is("Back on the question leaves the live story", false, last.isShown());
        is("and it was not joined", 0, joined(account));
    }

    private static StoryViewer watch(int account, Long... people) throws Exception {
        final StoryViewer viewer = of(UI, () -> LaunchActivity.getLastFragment().getOrCreateStoryViewer());
        in(UI, () -> viewer.open(account, LaunchActivity.instance, null, new ArrayList<>(Arrays.asList(people)), 0, null, null, null, false));
        until(() -> (float) SaveTest.field(viewer, "progressToOpen") == 1);
        Thread.sleep(500);
        return viewer;
    }

    private static boolean asks(StoryViewer viewer) throws Exception {
        final Dialog question = (Dialog) SaveTest.field(viewer, "currentDialog");
        return question != null && question.isShowing() && of(UI, () -> texts(question.getWindow().getDecorView())).contains(getString(R.string.NekoGhostLiveInfo));
    }

    private static void press(StoryViewer viewer, int button) throws Exception {
        final AlertDialog question = (AlertDialog) SaveTest.field(viewer, "currentDialog");
        in(UI, () -> question.getButton(button).performClick());
        Thread.sleep(900);
    }

    private static int joined(int account) throws Exception {
        in(STAGE, () -> {
        });
        return taken(account, TLMethod_phone_joinGroupCall.class).size();
    }

    private static void close(StoryViewer viewer) throws Exception {
        in(UI, () -> viewer.close(true));
        gone(viewer);
    }

    private static void gone(StoryViewer viewer) throws Exception {
        until(() -> !(boolean) SaveTest.field(viewer, "isShowing"));
    }

    // endregion
    // region own profile

    private static TLGen_User me() {
        final TLGen_User_user me = new TLGen_User_user();
        me.id = ME;
        me.self = true;
        me.access_hash = 1;
        me.first_name = "Myself";
        me.phone = "99900000098";
        me.photo = new TLRPC.TL_userProfilePhotoEmpty();
        me.status = new TLGen_UserStatus_userStatusEmpty();
        return me;
    }

    /** For a moment the app takes this user for the one who is logged in. Null: nobody is, as before. */
    private static void login(int account, TLGen_User user) throws Exception {
        final Field current = UserConfig.class.getDeclaredField("currentUser");
        current.setAccessible(true);
        current.set(UserConfig.getInstance(account), user);
    }

    private static void own(int account) throws Exception {
        final TLGen_User me = me();
        final Bundle args = new Bundle();
        args.putLong("user_id", ME);
        args.putBoolean("my_profile", true);
        final ProfileActivity page = new ProfileActivity(args);
        final String hidden = getString(R.string.NekoGhostStatus), online = getString(R.string.Online);
        hide(ALL);
        try {
            in(UI, () -> {
                MessagesController.getInstance(account).putUser(me, false);
                login(account, me);
                LaunchActivity.getLastFragment().presentFragment(page);
            });
            until(() -> hidden.equals(status(page)));
            is("own profile while the status is hidden", hidden, status(page));
            is("the own row in two lists of people", hidden + ", " + hidden, rows(me));
            Log.i("NekoTest", "look at the profile");
            Thread.sleep(2000);
            hide(NOT_ONLINE);
            in(UI, () -> NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_STATUS));
            until(() -> online.equals(status(page)));
            is("own profile while it is not", online, status(page));
            is("the own row then", online + ", " + online, rows(me));
        } finally {
            in(UI, () -> page.finishFragment(false));
            Thread.sleep(500);
            in(UI, () -> login(account, null));
        }
    }

    private static String status(ProfileActivity page) throws Exception {
        final SimpleTextView line = (SimpleTextView) SaveTest.field(page, "onlineTextView");
        return line == null || line.getText() == null ? "" : line.getText().toString();
    }

    // endregion
    // region always online

    /** Nothing leaves this phone, as without a network: what the app says about an account that is online waits. */
    private static void queue(int account) throws Exception {
        final int[] last = (int[]) SaveTest.field(AlwaysOnline.class, "sent");
        final Set<Integer> said = new TreeSet<>();
        hide(0);
        set(AlwaysOnline.on, 1);
        try {
            in(UI, () -> login(account, me()));
            for (int i = 0; i < 3; i++) {
                in(UI, AlwaysOnline::stay);
                said.add(last[account]);
            }
            is("it was said three times", 3, said.size());
            is("only the last one waits", Collections.singleton(last[account]), waiting(account, said, 1));
            final int before = last[account];
            in(UI, KeepAlive::look);
            said.add(last[account]);
            is("the look at the connection every 15 minutes says it once more", true, last[account] != before);
            is("and still only one waits", Collections.singleton(last[account]), waiting(account, said, 1));
            hide(ONLINE);
            in(UI, AlwaysOnline::stay);
            is("the status is hidden now: it is taken back", Collections.emptySet(), waiting(account, said, 0));
        } finally {
            in(UI, () -> {
                login(account, null);
                set(AlwaysOnline.on, 0);
                wait(false);
            });
        }
    }

    /** Those of the requests that still wait, as soon as no more than so many are left. */
    private static Set<Integer> waiting(int account, Set<Integer> requests, int most) throws Exception {
        in(STAGE, () -> {
        });
        until(() -> {
            requests.retainAll(waiting(account).keySet());
            return requests.size() <= most;
        });
        return requests;
    }

    /** Android's question was opened in second 1000000, and the user comes back 14 or 16 minutes later. */
    private static void clock(boolean allowed) {
        final SharedPreferences saved = ApplicationLoader.applicationContext.getSharedPreferences("nekograph", Context.MODE_PRIVATE);
        final String said = allowed ? "allowed" : "not allowed";
        for (int minutes : new int[]{14, 16}) {
            set(AlwaysOnline.on, 0);
            saved.edit().putInt("always_wait", 1000000).apply();
            AlwaysOnline.check(1000000 + minutes * 60);
            is(said + ", back after " + minutes + " minutes", (allowed && minutes == 14 ? "on" : "off") + (!allowed && minutes == 14 ? ", waits" : ""), (AlwaysOnline.on.on() ? "on" : "off") + (saved.contains("always_wait") ? ", waits" : ""));
        }
        set(AlwaysOnline.on, 1);
        AlwaysOnline.check(2000000);
        is(said + ", it was on", allowed, AlwaysOnline.on.on());
        saved.edit().remove("always_wait").apply();
    }

    private static void wait(boolean on) {
        MessagesController.getGlobalNotificationsSettings().edit().putBoolean("pushService", on).putBoolean("pushConnection", on).apply();
        ApplicationLoader.startPushService();
    }

    private static void note(String text) throws Exception {
        final String[] seen = {""};
        until(() -> (seen[0] = of(UI, () -> Bulletin.getVisibleBulletin() == null ? "" : texts(Bulletin.getVisibleBulletin().getLayout()))).contains(text));
        is("the screen says: " + text, text + "|", seen[0]);
    }

    // endregion
    // region tools

    /** The steps of a test wait for each other, so it has a thread of its own. clears: it leaves the settings as they are at first. */
    private static String start(String name, Step test, boolean clears) {
        new Thread(() -> {
            try {
                test.run();
            } catch (Throwable e) {
                Log.e("NekoTest", "FAIL " + name + ": " + (e.getCause() == null ? e : e.getCause()), e);
            }
            if (clears) clear();
            Log.i("NekoTest", name + " is through");
        }).start();
        return name;
    }

    private static void is(String claim, Object expected, Object got) {
        Log.i("NekoTest", expected.equals(got) ? "ok: " + claim : "FAIL " + claim + ": " + got + " instead of " + expected);
    }

    /** 0: Ghost mode is off. */
    private static String rows(TLGen_User me) throws Exception {
        final String[] all = {""};
        in(UI, () -> {
            final UserCell member = new UserCell(LaunchActivity.instance, 0, 0, false);
            member.setData(me, null, null, 0);
            final ManageChatUserCell admin = new ManageChatUserCell(LaunchActivity.instance, 0, 0, false);
            admin.setData(me, null, null, false);
            all[0] = ((SimpleTextView) SaveTest.field(member, "statusTextView")).getText() + ", " + ((SimpleTextView) SaveTest.field(admin, "statusTextView")).getText();
        });
        return all[0];
    }

    private static void hide(int what) {
        set(Ghost.on, what == 0 ? 0 : 1);
        set(Ghost.what, what == 0 ? ALL : what);
    }

    /** Only the value: nothing is started or asked. */
    private static void set(Setting s, int value) {
        final Runnable change = s.onChange;
        s.onChange = null;
        s.set(value);
        s.onChange = change;
    }

    private static void clear() {
        hide(0);
        set(Ghost.answer, 1);
        for (Setting s : new Setting[]{AlwaysOnline.on, Watch.special, Watch.tracker}) set(s, 0);
    }

    private static Consumer<Runnable> storage(int account) {
        return MessagesStorage.getInstance(account).getStorageQueue()::postRunnable;
    }

    private static void in(Consumer<Runnable> thread, Step step) throws Exception {
        of(thread, () -> {
            step.run();
            return null;
        });
    }

    /** What it gives on that thread, once it is done. */
    private static <T> T of(Consumer<Runnable> thread, Callable<T> step) throws Exception {
        final FutureTask<T> task = new FutureTask<>(step);
        thread.accept(task);
        return task.get(5, TimeUnit.SECONDS);
    }

    /** For ten seconds at most. */
    private static void until(Callable<Boolean> so) throws Exception {
        for (int i = 0; i < 100 && !so.call(); i++) Thread.sleep(100);
    }

    /** The numbers of the first row. */
    private static String row(int account, String question) throws Exception {
        return of(storage(account), () -> {
            final StringBuilder row = new StringBuilder();
            final SQLiteCursor c = MessagesStorage.getInstance(account).getDatabase().queryFinalized(question);
            if (c.next()) for (int i = 0; i < c.getColumnCount(); i++) row.append(i == 0 ? "" : " ").append(c.longValue(i));
            c.dispose();
            return row.toString();
        });
    }

    /** What was let through and has no answer yet, by the numbers of the requests. */
    @SuppressWarnings("unchecked")
    private static Map<Integer, Object> waiting(int account) throws Exception {
        return (Map<Integer, Object>) SaveTest.field(ConnectionsManager.getInstance(account), "requestCallbacks");
    }

    private static Map<Integer, Object> waiting(int account, Class<?> kind) throws Exception {
        final Map<Integer, Object> found = new HashMap<>();
        for (Map.Entry<Integer, Object> e : waiting(account).entrySet()) if (SaveTest.caught(e.getValue(), kind) != null) found.put(e.getKey(), e.getValue());
        return found;
    }

    /** The requests of a kind that were let through since the last look. */
    private static List<Object> taken(int account, Class<?> kind) throws Exception {
        final Map<Integer, Object> found = waiting(account, kind);
        waiting(account).keySet().removeAll(found.keySet());
        return new ArrayList<>(found.values());
    }

    private static String texts(View of) {
        if (of instanceof TextView) return of.isShown() ? ((TextView) of).getText() + "|" : "";
        final StringBuilder all = new StringBuilder();
        if (of instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) of).getChildCount(); i++) all.append(texts(((ViewGroup) of).getChildAt(i)));
        return all.toString();
    }

    // endregion
}
