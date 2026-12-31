package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.view.inspector.WindowInspector;
import android.widget.EditText;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.core.NekoDb;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.ghost.Ghost;
import org.nekograph.feature.lock.ChatLockTest;
import org.nekograph.feature.send.SendConfirm;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PopupNotificationActivity;
import org.telegram.ui.PrivacyUsersActivity;
import org.telegram.ui.ProfileActivity;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

/** Made-up accounts without a network, the first one is open: what comes for one that is not, and answers of the server that are easily taken for something else. */
public final class People4Test {

    private static final long FIRST = 880_000_310L, GROUP = 990_311L, CHANNEL = 990_312L;
    private static final int ANN = 0, ROBOT = 1, BEN = 2, CAT = 3, OTHER = 1;
    private static final String[] NAMES = {"Ann", "Robot", "Ben", "Cat"};
    /** What a page needs to open, and a menu to be there. */
    private static final int OPENS = 700, MOVES = 450, LONGEST = 5000;

    private final int account;
    private final MessagesController mc;
    private final Proof proof = new Proof("people4");
    private BaseFragment page;

    private People4Test(int account) {
        this.account = account;
        mc = MessagesController.getInstance(account);
    }

    public static String run(int account) {
        final People4Test test = new People4Test(account);
        test.notOpen();
        test.twice();
        test.chats();
        test.members();
        test.blocked();
        test.finder();
        test.ghost();
        test.calling();
        test.reply();
        test.disk();
        return test.proof.run();
    }

    private static TLGen_User person(int who) {
        final TLGen_User_user u = new TLGen_User_user();
        u.id = FIRST + who;
        u.access_hash = 1 + who;
        u.first_name = NAMES[who];
        u.bot = who == ROBOT;
        u.flags = 1 | 2;
        return u;
    }

    private TLGen_Chat_channel channel(long id, String title, boolean group) {
        final TLGen_Chat_channel c = new TLGen_Chat_channel();
        c.id = c.access_hash = id;
        c.title = title;
        c.photo = new TLRPC.TL_chatPhotoEmpty();
        c.megagroup = group;
        c.broadcast = !group;
        mc.putChat(c, false);
        return c;
    }

    private void open(BaseFragment next) {
        LaunchActivity.getLastFragment().presentFragment(next, false, true);
        page = next;
    }

    private String texts() {
        return Check.texts(page.getFragmentView());
    }

    private void close() {
        proof.then(0, () -> page.finishFragment(false));
    }

    // region an account that is not open

    /** Nobody has read the chats of that account yet: whoever is no contact stands only in Telegram's database. */
    private void notOpen() {
        final TLGen_User ann = person(ANN);
        final MessagesController other = MessagesController.getInstance(OTHER);
        proof.then(0, () -> {
            MessagesStorage.getInstance(OTHER).putUsersAndChats(Collections.singletonList(ann), null, true, true);
            Watch.setSpecial(OTHER, ann.id, PersonEvents.PRESENCE);
            OnlineTimes.start();
        }).until(LONGEST, () -> other.getUser(ann.id) != null).then(0, () -> online(ANN)).until(LONGEST, () -> shown(OTHER) != null)
                .then(0, () -> Proof.that(shown(OTHER) != null, "a special contact of an account that was not opened since the start comes online: it is told", "nothing is shown"));
    }

    /** The server says it to that account. */
    private static void online(int who) {
        final TLGen_Update_updateUserStatus online = new TLGen_Update_updateUserStatus();
        online.user_id = FIRST + who;
        online.status = new TLGen_UserStatus_userStatusOnline();
        online.status.expires = ConnectionsManager.getInstance(OTHER).getCurrentTime() + 300;
        Utilities.stageQueue.postRunnable(() -> MessagesController.getInstance(OTHER).processUpdateArray(new ArrayList<>(Collections.singletonList(online)), null, null, false, 0));
    }

    /** That account has a chat with Ben and none with Cat; "Contacts and chats" are tracked. */
    private void chats() {
        final int[] times = new int[NAMES.length];
        proof.then(0, () -> {
            MessagesStorage.getInstance(OTHER).putUsersAndChats(Arrays.asList(person(BEN), person(CAT)), null, true, true);
            sql("REPLACE INTO dialogs(did, last_mid, last_mid_i) VALUES(" + (FIRST + BEN) + ", 1, 0)");
            Watch.tracker.set(true);
            OnlineTimes.whose.set(1);
            for (int who : new int[]{BEN, CAT}) online(who);
        }).until(LONGEST, () -> {
            for (int who : new int[]{BEN, CAT}) OnlineTimes.load(OTHER, FIRST + who, all -> times[who] = all.size());
            return times[BEN] != 0;
        }).then(MOVES, () -> {
            Check.same("somebody whose chat only the database has is tracked with the chats, somebody without one is not", "1 0", times[BEN] + " " + times[CAT]);
            OnlineTimes.whose.set(0);
            Watch.tracker.set(false);
            sql("DELETE FROM dialogs WHERE did=" + (FIRST + BEN));
        });
    }

    private static void sql(String text) {
        final MessagesStorage storage = MessagesStorage.getInstance(OTHER);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                storage.getDatabase().executeFast(text).stepThis().dispose();
            } catch (Exception e) {
                Proof.say("FAIL " + text + ": " + e);
            }
        });
    }

    /** The same person is a special contact in both accounts; the first notice is tapped after the second has come. */
    private void twice() {
        final TLGen_User ann = person(ANN);
        proof.then(0, () -> {
            mc.putUser(ann, false);
            SpecialNotice.show(account, ann, PersonEvents.ONLINE, "");
        }).until(LONGEST, () -> shown(account) != null).then(0, () -> SpecialNotice.show(OTHER, ann, PersonEvents.ONLINE, "")).then(MOVES, () -> shown(account).contentIntent.send())
                .until(LONGEST, () -> LaunchActivity.getLastFragment() instanceof ChatActivity)
                .then(OPENS, () -> {
                    final BaseFragment top = LaunchActivity.getLastFragment();
                    Check.same("each notice opens the chat in its own account", account + " " + ann.id, UserConfig.selectedAccount + " " + (top instanceof ChatActivity ? ((ChatActivity) top).getDialogId() : top));
                    if (top instanceof ChatActivity) top.finishFragment(false);
                    for (int a : new int[]{account, OTHER}) notices().cancel(tag(a), PersonEvents.ONLINE);
                });
    }

    private static NotificationManager notices() {
        return ApplicationLoader.applicationContext.getSystemService(NotificationManager.class);
    }

    private static String tag(int account) {
        return "special_" + account + "_" + (FIRST + ANN);
    }

    private static Notification shown(int account) {
        for (StatusBarNotification notice : notices().getActiveNotifications()) if (tag(account).equals(notice.getTag())) return notice.getNotification();
        return null;
    }

    // endregion
    // region lists

    /** Only the bots are wanted while the first part of all members is still on its way. */
    private void members() {
        proof.then(0, () -> {
            final TLGen_ChatFull_channelFull full = new TLGen_ChatFull_channelFull();
            full.id = GROUP;
            full.participants_count = channel(GROUP, "Group 311", true).participants_count = 150;
            final Bundle args = new Bundle();
            args.putLong("chat_id", GROUP);
            args.putInt("type", ChatUsersActivity.TYPE_USERS);
            final ChatUsersActivity members = new ChatUsersActivity(args);
            members.setInfo(full);
            open(members);
        }).then(OPENS, () -> Proof.that(asked() instanceof TLGen_ChannelParticipantsFilter_channelParticipantsRecent && Check.press(page.getSimpleActionBar().getMenu(), getString(R.string.NekoPfMembers)), "the members are asked for, and there is a filter", asked()))
                .then(MOVES, () -> Proof.tap(getString(R.string.NekoPfBots)))
                .until(LONGEST, () -> asked() instanceof TLGen_ChannelParticipantsFilter_channelParticipantsBots)
                .then(0, () -> {
                    Proof.that(asked() instanceof TLGen_ChannelParticipantsFilter_channelParticipantsBots, "another kind is asked for at once, not picked out of what was asked before", asked());
                    final TLGen_channels_ChannelParticipants_channelParticipants answer = new TLGen_channels_ChannelParticipants_channelParticipants();
                    final TLRPC.TL_channelParticipant robot = new TLRPC.TL_channelParticipant();
                    robot.peer = new TLGen_Peer_peerUser();
                    robot.peer.user_id = FIRST + ROBOT;
                    answer.count = 1;
                    answer.participants.add(robot);
                    answer.users.add(person(ROBOT));
                    Proof.answer(account, TLMethod_channels_getParticipants.class, answer);
                }).until(LONGEST, () -> texts().contains("|Robot|"))
                .then(0, () -> {
                    Check.shows("and that answer is shown", texts(), "|Robot|", true);
                    Proof.forget(account, TLMethod_channels_getParticipants.class);
                });
        close();
    }

    private TLGen_ChannelParticipantsFilter asked() throws Exception {
        final Map.Entry<Integer, TLMethod_channels_getParticipants> newest = Proof.asked(account, TLMethod_channels_getParticipants.class);
        return newest == null ? null : newest.getValue().filter;
    }

    private void blocked() {
        proof.then(MOVES, () -> {
            channel(CHANNEL, "Channel 312", false);
            mc.blockePeers.clear();
            mc.blockePeers.put(-CHANNEL, 1);
            mc.totalBlockedCount = 1;
            mc.blockedEndReached = true;
            open(new PrivacyUsersActivity());
        }).then(OPENS, () -> {
            final RecyclerListView list = (RecyclerListView) SaveTest.field(page, "listView");
            View row = Check.find(list, "Channel 312");
            while (row.getParent() != list) row = (View) row.getParent();
            list.clickItem(row, list.getChildAdapterPosition(row));
        }).then(OPENS, () -> {
            final BaseFragment top = LaunchActivity.getLastFragment();
            Check.same("a tap on a blocked channel opens it", -CHANNEL, top instanceof ProfileActivity ? ((ProfileActivity) top).getDialogId() : top);
            if (top != page) top.finishFragment(false);
            mc.blockePeers.clear();
        });
        close();
    }

    // endregion
    // region answers of the server

    private void finder() {
        proof.then(MOVES, () -> open(new FinderPage()))
                .then(OPENS, () -> ((EditText) Proof.find(page.getFragmentView(), v -> v instanceof EditText)).setText("name_for_sale"))
                .until(LONGEST, () -> Proof.asked(account, TLMethod_account_checkUsername.class) != null)
                .then(0, () -> Proof.refuse(account, TLMethod_account_checkUsername.class, 400, "USERNAME_PURCHASE_AVAILABLE"))
                .then(MOVES, () -> Check.shows("a username that is for sale belongs to nobody", texts(), "|" + getString(R.string.NekoFinderNothing) + "|", true));
        close();
    }

    private void ghost() {
        proof.then(0, () -> Ghost.on.set(true));
        leaves("what tells nobody that I am here", new TLMethod_help_getConfig(), false);
        leaves("all mentions of a chat are read", new TLMethod_messages_readMentions(), true);
        leaves("all reactions", new TLMethod_messages_readReactions(), true);
        leaves("all votes", new TLMethod_messages_readPollVotes(), true);
        proof.then(0, () -> Ghost.on.set(false));
    }

    /** The account says that it is offline once a second at most. */
    private void leaves(String after, TLObject request, boolean offline) {
        proof.then(1100, () -> {
            Proof.forget(account, TLMethod_account_updateStatus.class);
            Utilities.stageQueue.postRunnable(() -> Ghost.answered(account, request, null));
        }).then(MOVES, () -> {
            final Map.Entry<Integer, TLMethod_account_updateStatus> told = Proof.asked(account, TLMethod_account_updateStatus.class);
            Check.same("ghost mode goes offline again after: " + after, offline, told != null && told.getValue().offline);
        });
    }

    // endregion

    /** Telegram goes back to a call that is running, or asks whether it is to end. */
    private void calling() {
        proof.then(MOVES, () -> {
            final Field running = VoIPService.class.getDeclaredField("sharedInstance");
            running.setAccessible(true);
            running.set(null, new VoIPService());
            final boolean during = SendConfirm.call(person(ANN), false, () -> { });
            running.set(null, null);
            final boolean without = SendConfirm.call(person(ANN), false, () -> { });
            LaunchActivity.getLastFragment().dismissCurrentDialog();
            Check.same("one question before a call: ours, or that of Telegram while another call is running", "false true", during + " " + without);
        });
    }

    /** What the "Reply" button of a notification opens, while the database is still being read. The script opens it again when the app has ended. */
    private void reply() {
        final String text = "Are you there?";
        final MessagesStorage storage = MessagesStorage.getInstance(OTHER);
        final NotificationsController notices = NotificationsController.getInstance(OTHER);
        proof.then(MOVES, () -> {
            ChatLockTest.lock(OTHER, FIRST + CAT, true);
            unread(CAT, "Only for you");
            storage.loadUnreadMessages();
        }).until(LONGEST, () -> !notices.getPushMessagesSnapshot().isEmpty()).then(0, () -> {
            Check.same("a message of a locked chat alone offers no window for an answer", "1 false", notices.getPushMessagesSnapshot().size() + " " + notices.hasMessagesToReply());
            unread(BEN, text);
            storage.getStorageQueue().postRunnable(() -> SystemClock.sleep(1500));
            storage.loadUnreadMessages();
            ApplicationLoader.applicationContext.startActivity(new Intent(ApplicationLoader.applicationContext, PopupNotificationActivity.class)
                    .putExtra("force", true).putExtra("currentAccount", OTHER).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }).until(LONGEST, () -> Proof.screen().contains(text)).then(0, () -> {
            Check.shows("the window for an answer waits for a message that is still being read", Proof.screen(), text, true);
            Check.shows("and has no other: that of the locked chat stays out", Proof.screen(), "1/1|", true);
            for (View window : WindowInspector.getGlobalWindowViews()) {
                final View own = Proof.find(window, v -> v.getContext() instanceof PopupNotificationActivity);
                if (own != null) ((Activity) own.getContext()).finish();
            }
        });
    }

    /** The first message of a chat of the other account, as the database has it. */
    private static void unread(int who, String text) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = who;
        m.unread = true;
        m.message = text;
        m.date = ConnectionsManager.getInstance(OTHER).getCurrentTime();
        m.dialog_id = FIRST + who;
        m.peer_id = m.from_id = MessagesController.getInstance(OTHER).getPeer(m.dialog_id);
        m.media = new TLRPC.TL_messageMediaEmpty();
        m.flags = 256;
        final TLGen_messages_Messages_messages all = new TLGen_messages_Messages_messages();
        all.messages.add(m);
        MessagesStorage.getInstance(OTHER).putMessages(all, m.dialog_id, -1, 0, false, 0, 0);
        sql("REPLACE INTO dialogs(did, date, unread_count, last_mid, last_mid_i) VALUES(" + m.dialog_id + ", " + m.date + ", 1, " + m.id + ", 0)");
    }

    /** Not only the work itself can fail on a full disk but the end of the transaction too. */
    private void disk() {
        final boolean[] next = {false};
        proof.then(0, () -> {
            NekoDb.write(db -> db.endTransaction());
            NekoDb.write(db -> next[0] = true);
        }).until(LONGEST, () -> next[0]).then(0, () -> Proof.that(next[0], "a write that fails at its end harms neither the app nor the next one", "the next one did not run"));
    }
}
