package org.nekograph.feature.ghost;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.os.SystemClock;

import org.nekograph.core.NoReports;
import org.nekograph.core.Setting;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.notify.KeepAlive;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.TopicsController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.support.LongSparseIntArray;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.RequestDelegateTimestamp;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_ephemeral;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

/** Others do not see what the user does. All of it is held back at the one place every request passes. */
public final class Ghost {

    private static final int ONLINE = 0, TYPING = 1, READ = 2, STORIES = 3;

    public static final Setting on = Setting.toggle("ghost", R.string.NekoGhost, false).info(R.string.NekoGhostInfo).keywords("invisible online typing read receipts").onChange(Ghost::changed);
    public static final Setting what = Setting.flags("ghost_what", R.string.NekoGhostWhat, 15, R.string.NekoGhostOnline, R.string.NekoGhostTyping, R.string.NekoGhostRead, R.string.NekoGhostStories).when(on::on).onChange(Ghost::changed);
    public static final Setting answer = Setting.toggle("ghost_read_on_answer", R.string.NekoGhostAnswer, true).info(R.string.NekoGhostAnswerInfo).when(Ghost::hidesRead);

    /** Exactly these classes: what {@link #markRead} sends is let through. */
    private static final Map<Class<?>, Integer> SIGNS = new HashMap<>();
    /** Whoever does this appears online, as after a message. */
    private static final Set<Class<?>> SHOWS = new HashSet<>(Arrays.<Class<?>>asList(
            TLRPC.TL_messages_sendReaction.class, TLRPC.TL_messages_sendPaidReaction.class, TL_stories.TL_stories_sendReaction.class, TLRPC.TL_messages_sendVote.class,
            TLRPC.TL_messages_editMessage.class, TLRPC.TL_messages_forwardMessages.class, TLRPC.TL_messages_sendScheduledMessages.class, TLRPC.TL_messages_sendQuickReplyMessages.class,
            TL_ephemeral.TL_sendMessage.class, TL_ephemeral.TL_editMessage.class,
            TLRPC.TL_messages_sendEncrypted.class, TLRPC.TL_messages_sendEncryptedFile.class, TLRPC.TL_messages_sendEncryptedService.class,
            TLRPC.TL_messages_readHistory.class, TLRPC.TL_channels_readHistory.class, TLRPC.TL_messages_readDiscussion.class, TLRPC.TL_messages_readSavedHistory.class,
            TLRPC.TL_messages_readMentions.class, TLRPC.TL_messages_readReactions.class, TLRPC.TL_messages_readPollVotes.class,
            Read.class, ReadChannel.class, ReadTopic.class, ReadPerson.class));

    /** Marks a message that the user has not written, and the random ids of those on their way. */
    private static final String BY_ITSELF = "neko_by_itself";
    private static final Set<Long> unasked = Collections.synchronizedSet(new HashSet<>());

    private static final String GONE = "ghost_gone_";
    /** The topic that every group with topics has. A message for it names none, or only what it answers. */
    private static final int GENERAL = 1;
    /** An account goes offline once in this time at most. */
    private static final int PAUSE = 1000;
    /** When an account went offline last, and whether it is going to again. Only for the stage queue. */
    private static final long[] left = new long[UserConfig.MAX_ACCOUNT_COUNT];
    private static final boolean[] leaving = new boolean[UserConfig.MAX_ACCOUNT_COUNT];

    static {
        SIGNS.put(TLRPC.TL_messages_setTyping.class, TYPING);
        SIGNS.put(TLRPC.TL_messages_setEncryptedTyping.class, TYPING);
        SIGNS.put(TLRPC.TL_messages_readHistory.class, READ);
        SIGNS.put(TLRPC.TL_channels_readHistory.class, READ);
        SIGNS.put(TLRPC.TL_messages_readDiscussion.class, READ);
        SIGNS.put(TLRPC.TL_messages_readSavedHistory.class, READ);
        SIGNS.put(TLRPC.TL_messages_readMessageContents.class, READ);
        SIGNS.put(TLRPC.TL_channels_readMessageContents.class, READ);
        SIGNS.put(TLRPC.TL_messages_readEncryptedHistory.class, READ);
        SIGNS.put(TL_stories.TL_stories_readStories.class, STORIES);
        SIGNS.put(TL_stories.TL_stories_incrementStoryViews.class, STORIES);
    }

    /** The only status that is told in Ghost mode. */
    private static final class Leave extends TL_account.updateStatus {
        Leave() {
            offline = true;
        }
    }

    private static final class Read extends TLRPC.TL_messages_readHistory {
    }

    private static final class ReadChannel extends TLRPC.TL_channels_readHistory {
    }

    private static final class ReadTopic extends TLRPC.TL_messages_readDiscussion {
    }

    private static final class ReadPerson extends TLRPC.TL_messages_readSavedHistory {
    }

    /** A message for a chat: later is the time it was planned for, or 0. */
    private static final class Sent {
        final TLRPC.InputPeer to;
        final TLRPC.InputReplyTo reply;
        final int later;

        Sent(TLRPC.InputPeer to, TLRPC.InputReplyTo reply, int later) {
            this.to = to;
            this.reply = reply;
            this.later = later;
        }
    }

    private Ghost() {
    }

    private static boolean hides(int sign) {
        return on.on() && (what.get() >> sign & 1) != 0;
    }

    public static boolean hidesOnline() {
        return hides(ONLINE);
    }

    public static boolean hidesRead() {
        return hides(READ);
    }

    public static boolean hidesStories() {
        return hides(STORIES);
    }

    /** The own row in a list of people: Telegram always calls it online. */
    public static boolean hidesMe(int account, TLRPC.User user) {
        return hidesOnline() && user != null && user.id == UserConfig.getInstance(account).getClientUserId();
    }

    /** For the own profile and the own row in a list. */
    public static String ownStatus() {
        return getString(hidesOnline() ? R.string.NekoGhostStatus : R.string.Online);
    }

    private static void changed() {
        KeepAlive.changed();
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            final int account = i;
            if (UserConfig.getInstance(i).isClientActivated() && !Accounts.isOff(i)) Utilities.stageQueue.postRunnable(() -> leave(account));
        }
    }

    /** @return whether the request is held back; its sender is told that it failed */
    public static boolean block(int account, TLObject request, RequestDelegate done, RequestDelegateTimestamp doneAt) {
        if (request instanceof TL_account.updateStatus) return blockStatus(account, (TL_account.updateStatus) request, done, doneAt);
        if (!on.on()) return false;
        final Integer sign = SIGNS.get(request.getClass());
        if (sign == null || !hides(sign) || passes(account, request)) return false;
        NoReports.refuse(done, doneAt);
        return true;
    }

    /**
     * Telegram says every minute that the user is here, and that they have left when the app closes. In Ghost mode it is told once that they are gone:
     * each time more could make "last seen just now" of it. Then Telegram hears that all is well.
     */
    private static boolean blockStatus(int account, TL_account.updateStatus status, RequestDelegate done, RequestDelegateTimestamp doneAt) {
        if (!hidesOnline()) {
            status.offline &= !AlwaysOnline.on.on() || Accounts.isOff(account);
            if (!status.offline) setGone(account, false);
            return false;
        }
        status.offline = true;
        if (status instanceof Leave || !isGone(account)) return false;
        Utilities.stageQueue.postRunnable(() -> {
            if (done != null) done.run(new TLRPC.TL_boolTrue(), null);
            else if (doneAt != null) doneAt.run(new TLRPC.TL_boolTrue(), null, 0);
        });
        return true;
    }

    /** Has the server been told that the user of this account is gone, and nothing else since? It outlives the app. */
    private static boolean isGone(int account) {
        return Setting.prefs().getBoolean(GONE + UserConfig.getInstance(account).getClientUserId(), false);
    }

    private static void setGone(int account, boolean value) {
        if (isGone(account) != value) Setting.prefs().edit().putBoolean(GONE + UserConfig.getInstance(account).getClientUserId(), value).apply();
    }

    /** In a voice chat the others have to see who speaks; in a channel nobody sees who has read a post. */
    private static boolean passes(int account, TLObject request) {
        if (request instanceof TLRPC.TL_messages_setTyping) return ((TLRPC.TL_messages_setTyping) request).action instanceof TLRPC.TL_speakingInGroupCallAction;
        if (!(request instanceof TLRPC.TL_channels_readHistory)) return false;
        final TLRPC.InputChannel channel = ((TLRPC.TL_channels_readHistory) request).channel;
        final TLRPC.Chat chat = channel == null ? null : MessagesController.getInstance(account).getChat(channel.channel_id);
        return chat != null && chat.broadcast && !chat.megagroup;
    }

    /** The parameters of a message that the app sends by itself: it does not count as an answer. Telegram saves them with it until it has gone. */
    public static HashMap<String, String> byItself() {
        final HashMap<String, String> mark = new HashMap<>();
        mark.put(BY_ITSELF, "1");
        return mark;
    }

    /** Before a message is sent, for the first time or again. */
    public static void sending(TLRPC.Message message) {
        if (message.params != null && message.params.containsKey(BY_ITSELF)) unasked.add(message.random_id);
    }

    /** The server has answered, on the stage queue. It shows whoever sends something as online. */
    public static void answered(int account, TLObject request, TLRPC.TL_error error) {
        final boolean byItself = request instanceof TLRPC.TL_messages_sendMessage && unasked.remove(((TLRPC.TL_messages_sendMessage) request).random_id);
        if (request instanceof TL_account.updateStatus) {
            if (error == null && ((TL_account.updateStatus) request).offline) setGone(account, true);
            return;
        }
        if (!on.on()) return;
        final Sent sent = sent(request);
        if (sent == null && !SHOWS.contains(request.getClass())) return;
        if (hidesOnline()) setGone(account, false);
        leave(account);
        if (sent == null || error != null || byItself || sent.later != 0 || !hidesRead() || !answer.on()) return;
        AndroidUtilities.runOnUIThread(() -> markRead(account, sent), 1500);
    }

    /** What the user writes in a chat; a forward says nothing about what was read there. */
    private static Sent sent(TLObject request) {
        if (request instanceof TLRPC.TL_messages_sendMessage) {
            final TLRPC.TL_messages_sendMessage text = (TLRPC.TL_messages_sendMessage) request;
            return new Sent(text.peer, text.reply_to, text.schedule_date);
        }
        if (request instanceof TLRPC.TL_messages_sendMedia) {
            final TLRPC.TL_messages_sendMedia media = (TLRPC.TL_messages_sendMedia) request;
            return new Sent(media.peer, media.reply_to, media.schedule_date);
        }
        if (request instanceof TLRPC.TL_messages_sendMultiMedia) {
            final TLRPC.TL_messages_sendMultiMedia album = (TLRPC.TL_messages_sendMultiMedia) request;
            return new Sent(album.peer, album.reply_to, album.schedule_date);
        }
        if (request instanceof TLRPC.TL_messages_sendInlineBotResult) {
            final TLRPC.TL_messages_sendInlineBotResult result = (TLRPC.TL_messages_sendInlineBotResult) request;
            return new Sent(result.peer, result.reply_to, result.schedule_date);
        }
        return null;
    }

    /** Offline again. What comes within a second is answered by one more request after it. */
    private static void leave(int account) {
        if (!hidesOnline() || leaving[account]) return;
        final long now = SystemClock.elapsedRealtime(), wait = left[account] + PAUSE - now;
        if (wait > 0) {
            leaving[account] = true;
            Utilities.stageQueue.postRunnable(() -> {
                leaving[account] = false;
                leave(account);
            }, wait);
            return;
        }
        left[account] = now;
        ConnectionsManager.getInstance(account).sendRequest(new Leave(), null);
    }

    /** Only what was shown on this phone: Telegram counts it in Ghost mode too, for the chat and for each of its topics. */
    private static void markRead(int account, Sent sent) {
        final MessagesController messages = MessagesController.getInstance(account);
        final ConnectionsManager server = ConnectionsManager.getInstance(account);
        final long dialog = DialogObject.getPeerDialogId(sent.to);
        final TLRPC.InputPeer peer = messages.getInputPeer(dialog);
        final TLRPC.TL_forumTopic topic = topic(messages, dialog, sent.reply);
        if (topic != null && isShown(topic.read_inbox_max_id)) {
            if (messages.isForum(dialog)) {
                final ReadTopic read = new ReadTopic();
                read.peer = peer;
                read.msg_id = topic.id;
                read.read_max_id = topic.read_inbox_max_id;
                server.sendRequest(read, null);
            } else {
                final ReadPerson read = new ReadPerson();
                read.parent_peer = peer;
                read.peer = sent.reply.monoforum_peer_id;
                read.max_id = topic.read_inbox_max_id;
                server.sendRequest(read, null);
            }
        }
        final Integer shown = messages.dialogs_read_inbox_max.get(dialog);
        if (shown == null || !isShown(shown)) return;
        if (peer instanceof TLRPC.TL_inputPeerChannel) {
            final ReadChannel read = new ReadChannel();
            read.channel = messages.getInputChannel(-dialog);
            read.max_id = shown;
            server.sendRequest(read, null);
        } else {
            final Read read = new Read();
            read.peer = peer;
            read.max_id = shown;
            server.sendRequest(read, (answer, error) -> {
                if (!(answer instanceof TLRPC.TL_messages_affectedMessages)) return;
                final TLRPC.TL_messages_affectedMessages changed = (TLRPC.TL_messages_affectedMessages) answer;
                messages.processNewDifferenceParams(-1, changed.pts, -1, changed.pts_count);
            });
        }
    }

    /** What a bot writes for this user alone has a number of its own, higher than all others: it says nothing about the rest. */
    static boolean isShown(int number) {
        return number > 0 && !MessageObject.isEphemeralMessageId(number);
    }

    /** Where in the chat it was sent to: a topic, or a person in the direct messages of a channel. Null when the chat has neither or it is not known here. */
    private static TLRPC.TL_forumTopic topic(MessagesController messages, long dialog, TLRPC.InputReplyTo reply) {
        final TopicsController topics = messages.getTopicsController();
        if (!messages.isForum(dialog)) return reply == null || reply.monoforum_peer_id == null ? null : topics.findTopic(-dialog, DialogObject.getPeerDialogId(reply.monoforum_peer_id));
        if (reply != null && reply.top_msg_id != 0) return topics.findTopic(-dialog, reply.top_msg_id);
        final TLRPC.TL_forumTopic topic = reply == null || reply.reply_to_peer_id != null ? null : topics.findTopic(-dialog, reply.reply_to_msg_id);
        return topic != null ? topic : topics.findTopic(-dialog, GENERAL);
    }

    /** The server sends a chat anew and does not know what was read in it: read is our number. */
    public static void keepRead(TLRPC.Chat chat, TLRPC.Dialog dialog, Integer read) {
        if (!hidesRead() || dialog == null || read == null || ChatObject.isForum(chat)) return;
        final int last = Math.min(read, dialog.top_message);
        if (last <= dialog.read_inbox_max_id) return;
        dialog.read_inbox_max_id = last;
        dialog.unread_count = Math.min(dialog.unread_count, dialog.top_message - last);
    }

    /** Nor does it know which stories were seen. */
    public static void keepSeen(TL_stories.PeerStories stories, LongSparseIntArray seen) {
        if (stories != null) stories.max_read_id = Math.max(stories.max_read_id, seen.get(DialogObject.getPeerDialogId(stories.peer), 0));
    }

    public static void toggle(BaseFragment page) {
        on.set(!on.on());
        final BulletinFactory notes = BulletinFactory.of(page);
        final String title = getString(on.on() ? R.string.NekoGhostIsOn : R.string.NekoGhostIsOff), hidden = hidden();
        (hidden.isEmpty() ? notes.createSimpleBulletin(R.raw.contact_check, title) : notes.createSimpleBulletin(R.raw.contact_check, title, hidden)).show();
    }

    /** What others do not see now, in words. */
    private static String hidden() {
        final StringJoiner names = new StringJoiner(", ");
        for (int sign = 0; sign < what.options.length; sign++) {
            if (hides(sign)) names.add(getString(what.options[sign]).toLowerCase());
        }
        return names.length() == 0 ? "" : formatString(R.string.NekoGhostHides, names);
    }
}
