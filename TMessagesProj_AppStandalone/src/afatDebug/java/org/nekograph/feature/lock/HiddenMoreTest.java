package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenPagesTest.FRIENDS;
import static org.nekograph.feature.lock.HiddenPagesTest.NAME;
import static org.nekograph.feature.lock.HiddenPagesTest.PEOPLE;
import static org.nekograph.feature.lock.HiddenPagesTest.names;
import static org.nekograph.feature.lock.HiddenPagesTest.page;
import static org.nekograph.feature.lock.HiddenPagesTest.texts;
import static org.nekograph.feature.lock.HiddenRestTest.lock;
import static org.nekograph.feature.lock.HiddenRestTest.soon;
import static org.nekograph.feature.lock.HiddenTest.CHANNEL;
import static org.nekograph.feature.lock.HiddenTest.FRIEND;
import static org.nekograph.feature.lock.HiddenTest.OTHER;
import static org.nekograph.feature.lock.HiddenTest.OWN;
import static org.nekograph.feature.lock.HiddenTest.PERSON;
import static org.nekograph.feature.lock.HiddenTest.SIXTH;
import static org.nekograph.feature.lock.HiddenTest.STAGE;
import static org.nekograph.feature.lock.HiddenTest.UI;
import static org.nekograph.feature.lock.HiddenTest.answer;
import static org.nekograph.feature.lock.HiddenTest.asked;
import static org.nekograph.feature.lock.HiddenTest.attempt;
import static org.nekograph.feature.lock.HiddenTest.both;
import static org.nekograph.feature.lock.HiddenTest.call;
import static org.nekograph.feature.lock.HiddenTest.hide;
import static org.nekograph.feature.lock.HiddenTest.ids;
import static org.nekograph.feature.lock.HiddenTest.in;
import static org.nekograph.feature.lock.HiddenTest.is;
import static org.nekograph.feature.lock.HiddenTest.next;
import static org.nekograph.feature.lock.HiddenTest.of;
import static org.nekograph.feature.lock.HiddenTest.set;
import static org.nekograph.feature.lock.HiddenTest.show;

import android.app.Dialog;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.Person;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.service.notification.StatusBarNotification;

import org.json.JSONObject;
import org.nekograph.TestReceiver;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.links.QuickLink;
import org.nekograph.feature.links.QuickLinks;
import org.nekograph.feature.links.QuickLinksActivity;
import org.nekograph.settings.BackupTest;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MusicPlayerService;
import org.telegram.messenger.R;
import org.telegram.messenger.SavedMessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.voip.VoIPPreNotificationService;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.BottomSheetTabs;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.JoinCallAlert;
import org.telegram.ui.Components.SenderSelectPopup;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stars.StarsController;
import org.telegram.ui.Stars.StarsIntroActivity;
import org.telegram.ui.TooManyCommunitiesActivity;
import org.telegram.ui.bots.WebViewRequestProps;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;

/**
 * Debug build only. More places that may not name a hidden chat: the choice as whom the user writes, payments, saved messages, viewers of a story, his own links, calls, the notification of the player,
 * and what stays over the pages or above the field of a chat when the section closes. The three hidden chats are those of {@link HiddenTest}.
 */
final class HiddenMoreTest {

    /** "Robot 9" of the made-up home screen. */
    private static final long ROBOT = 880_000_009L;
    private static final int PLAYER = 5;

    private HiddenMoreTest() {
    }

    // as whom he writes and speaks

    static void senders(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        attempt("Joining a call", () -> {
            joins(account, "A call can be joined as every own channel that is not hidden", "[Test channel 16, Test group 3]", CHANNEL, OWN, OTHER);
            in(UI, () -> Locks.open(account));
            joins(account, "and in the section as the hidden one too", "[Test channel 16, Test channel 8, Test group 3]", CHANNEL, OWN, OTHER);
            in(UI, Locks::close);
            joins(account, "With nobody else to choose there is no question", "at once", FRIEND, OWN);
        });

        writes(account, "Messages of a group can be sent as every own channel that is not hidden", CHANNEL, "[Person 1, Test channel 16]");
        writes(account, "The hidden channel that he has chosen there stays, without its name", OWN, new TreeSet<>(Arrays.asList(nobody(), "Person 1", "Test channel 16")).toString());
        both(account, "and somebody else stands for it on his avatar", nobody() + " true", "Test channel 8 false", () -> {
            final TLGen_Chat one = LockLists.sender(account, mc.getChat(-OWN));
            return one.title + " " + (one.photo instanceof TLRPC.TL_chatPhotoEmpty && one != mc.getChat(-OWN));
        });

        page(account, "With too many groups a hidden one is not offered to be left", "[Test channel 16]", "[Test channel 16, Test channel 8]",
                () -> new TooManyCommunitiesActivity(TooManyCommunitiesActivity.TYPE_JOIN), page -> answer(next(TLMethod_channels_getInactiveChannels.class), inactive(account)), HiddenPagesTest::names);
    }

    /** Whom the question before a call of a group offers. */
    private static void joins(int account, String claim, String expected, long... offered) throws Exception {
        final BaseFragment page = of(UI, LaunchActivity::getLastFragment);
        final boolean[] joined = {false};
        asked(TLMethod_phone_getGroupCallJoinAs.class);
        in(UI, () -> JoinCallAlert.open(page.getParentActivity(), OTHER, AccountInstance.getInstance(account), page, JoinCallAlert.TYPE_JOIN, null, (peer, few, schedule, stream) -> joined[0] = true));
        final TLGen_phone_JoinAsPeers all = new TLGen_phone_JoinAsPeers();
        for (long id : offered) all.peers.add(MessagesController.getInstance(account).getPeer(id));
        answer(next(TLMethod_phone_getGroupCallJoinAs.class), all);
        soon(claim, expected, () -> joined[0] ? "at once" : page.getVisibleDialog() == null ? "nothing" : names(page.getVisibleDialog()));
        in(UI, page::dismissCurrentDialog);
    }

    /** The list as whom he may write in a group. chosen: the one that he writes as now. */
    private static void writes(int account, String claim, long chosen, String closed) {
        final MessagesController mc = MessagesController.getInstance(account);
        final TLGen_channels_SendAsPeers all = new TLGen_channels_SendAsPeers();
        for (long id : new long[]{FRIEND, CHANNEL, OWN}) {
            final TLGen_SendAsPeer one = new TLGen_SendAsPeer();
            one.peer = mc.getPeer(id);
            all.peers.add(one);
        }
        final TLGen_Peer as = mc.getPeer(chosen);
        final Pattern who = Pattern.compile(NAME.pattern() + "|" + Pattern.quote(nobody()));
        page(account, claim, closed, "[Person 1, Test channel 16, Test channel 8]",
                () -> new SenderSelectPopup(LaunchActivity.instance, null, mc, true, as, LockLists.senders(account, all, as), (list, row, peer) -> { }, null).getContentView(), HiddenPagesTest::nothing, view -> texts(view, who));
    }

    /** What stands for a hidden chat where one has to be shown. */
    private static String nobody() {
        return LocaleController.getString(R.string.NekoHiddenName);
    }

    /** The page changes the answer, so each gets its own. */
    private static TLGen_messages_InactiveChats inactive(int account) {
        final TLGen_messages_InactiveChats all = new TLGen_messages_InactiveChats();
        all.chats.addAll(HiddenTest.chats(account, OWN, CHANNEL).chats);
        Collections.addAll(all.dates, 1766000000, 1766000000);
        return all;
    }

    // payments

    /** A friend has paid him, he has paid the hidden person, and he subscribes to two channels. */
    static void money(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final StarsController stars = StarsController.getInstance(account);
        empty(stars);
        asked(TLMethod_payments_getStarsStatus.class);
        in(UI, () -> stars.getBalance(false, null, true));
        final TLGen_payments_StarsStatus_starsStatus all = new TLGen_payments_StarsStatus_starsStatus();
        all.balance = TL_stars.StarsAmount.ofStars(100);
        all.history.add(payment(account, FRIEND, 50));
        all.history.add(payment(account, PERSON, -20));
        for (long id : new long[]{CHANNEL, OWN}) {
            final TLGen_StarsSubscription_starsSubscription one = new TLGen_StarsSubscription_starsSubscription();
            one.id = "subscription " + id;
            one.peer = mc.getPeer(id);
            all.subscriptions.add(one);
        }
        answer(next(TLMethod_payments_getStarsStatus.class), all);

        page(account, "The payments of his stars", FRIENDS, PEOPLE, () -> new StarsIntroActivity.StarsTransactionsLayout.Page(LaunchActivity.instance, false, 0, StarsController.ALL_TRANSACTIONS, account, ConnectionsManager.generateClassGuid(), null),
                HiddenPagesTest::nothing, view -> texts(view, NAME));
        both(account, "There is no tab for payments that are all hidden", "true false", "true true", () -> stars.hasTransactions(StarsController.INCOMING_TRANSACTIONS) + " " + stars.hasTransactions(StarsController.OUTGOING_TRANSACTIONS));
        both(account, "Subscriptions to hidden channels are not listed", ids(CHANNEL), ids(CHANNEL, OWN), () -> {
            final List<Long> to = new ArrayList<>();
            for (TLGen_StarsSubscription one : LockLists.shown(account, stars.subscriptions, s -> DialogObject.getPeerDialogId(s.peer))) to.add(DialogObject.getPeerDialogId(one.peer));
            return to;
        });

        both(account, "A gift of a hidden person is from nobody", FRIEND + " " + UserObject.ANONYMOUS, FRIEND + " " + PERSON, () -> LockLists.giver(account, mc.getPeer(FRIEND)) + " " + LockLists.giver(account, mc.getPeer(PERSON)));
        final TLGen_StarGiftAttribute_starGiftAttributeOriginalDetails gift = new TLGen_StarGiftAttribute_starGiftAttributeOriginalDetails();
        gift.sender_id = mc.getPeer(FRIEND);
        gift.recipient_id = mc.getPeer(PERSON);
        both(account, "and who gave a unique one to him first is not told", "false", "true", () -> LockLists.details(account, gift) == gift);
        empty(stars);
    }

    private static TL_stars.StarsTransaction payment(int account, long person, long amount) {
        final TL_stars.TL_starsTransaction one = new TL_stars.TL_starsTransaction();
        one.id = "payment " + person;
        one.date = 1766600000;
        one.amount = TL_stars.StarsAmount.ofStars(amount);
        one.peer = new TLGen_StarsTransactionPeer_starsTransactionPeer();
        one.peer.peer = MessagesController.getInstance(account).getPeer(person);
        return one;
    }

    /** Without a login no answer ever comes to what the app has asked at its start. */
    private static void empty(StarsController stars) throws Exception {
        in(UI, () -> {
            Arrays.fill((boolean[]) SaveTest.field(stars, "loading"), false);
            stars.invalidateTransactions(false);
            stars.subscriptionsLoading = false;
            stars.invalidateSubscriptions(false);
        });
    }

    // saved messages and stories

    static void saved(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final SavedMessagesController saved = mc.getSavedMessagesController();
        final ArrayList<SavedMessagesController.SavedDialog> before = saved.allDialogs;
        in(UI, () -> {
            saved.allDialogs = new ArrayList<>();
            for (long id : new long[]{PERSON, FRIEND, SIXTH}) {
                final SavedMessagesController.SavedDialog one = new SavedMessagesController.SavedDialog();
                one.dialogId = id;
                one.pinned = true;
                saved.allDialogs.add(one);
            }
        });
        both(account, "What was saved from hidden chats is not in the list of saved chats", ids(FRIEND, SIXTH) + " without 1", ids(PERSON, FRIEND, SIXTH) + " without 0",
                () -> chats(LockLists.saved(account, saved.allDialogs)) + " without " + LockLists.unseenSaved(account));
        both(account, "and a search does not find it", ids(FRIEND, SIXTH), ids(PERSON, FRIEND, SIXTH), () -> chats(saved.searchDialogs("person")));
        is("A new order of the pinned ones keeps the hidden one in its place", ids(PERSON, SIXTH, FRIEND), of(UI, () -> LockPins.complete(account, new ArrayList<>(Arrays.asList(SIXTH, FRIEND)))));
        both(account, "A message that was saved from a hidden chat stands in a list as an own note", String.valueOf(UserConfig.getInstance(account).getClientUserId()), String.valueOf(PERSON), () -> LockLists.savedFrom(account, PERSON));
        in(UI, () -> saved.allDialogs = before);

        final ArrayList<TLGen_StoryView> views = new ArrayList<>();
        final ArrayList<TL_stories.StoryReaction> reactions = new ArrayList<>();
        for (long id : new long[]{FRIEND, PERSON}) {
            final TLGen_StoryView_storyView seen = new TLGen_StoryView_storyView();
            seen.user_id = id;
            views.add(seen);
            final TL_stories.TL_storyReaction liked = new TL_stories.TL_storyReaction();
            liked.peer_id = mc.getPeer(id);
            reactions.add(liked);
        }
        for (long id : new long[]{CHANNEL, OWN}) {
            final TLGen_StoryView_storyViewPublicRepost told = new TLGen_StoryView_storyViewPublicRepost();
            told.peer_id = mc.getPeer(id);
            views.add(told);
            final TLGen_StoryView_storyViewPublicForward sent = new TLGen_StoryView_storyViewPublicForward();
            sent.message = said(account, id, 7).messageOwner;
            views.add(sent);
        }
        both(account, "Who has seen a story, told it again and sent it on", "[0, 2, 3]", "[0, 1, 2, 3, 4, 5]", () -> places(views, LockLists.viewers(account, views)));
        both(account, "Who has liked a story of a channel", "[0]", "[0, 1]", () -> places(reactions, LockLists.reactors(account, reactions)));
    }

    private static List<Long> chats(List<SavedMessagesController.SavedDialog> list) {
        final List<Long> ids = new ArrayList<>();
        for (SavedMessagesController.SavedDialog one : list) ids.add(one.dialogId);
        return ids;
    }

    private static List<Integer> places(List<?> all, List<?> shown) {
        final List<Integer> places = new ArrayList<>();
        for (Object one : shown) places.add(all.indexOf(one));
        return places;
    }

    /** A message of this chat. */
    private static MessageObject said(int account, long dialog, int id) {
        final TLRPC.Message m = TestReceiver.message(account, id).messageOwner;
        m.dialog_id = dialog;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(dialog);
        return new MessageObject(account, m, false, false);
    }

    // his own links, and the bots that he uses often

    static void links(int account) throws Exception {
        final List<QuickLink> mine = new ArrayList<>();
        for (int i = 1; i <= 3; i++) mine.add(new QuickLink(i, QuickLink.CHAT, "", "tester_" + i));
        in(UI, () -> call(QuickLinks.class, "save", mine));
        final Pattern address = Pattern.compile("tester_\\d");
        page(account, "The page of his own links", "[tester_1, tester_3]", "[tester_1, tester_2, tester_3]", QuickLinksActivity::new, HiddenPagesTest::nothing, page -> texts(page.getFragmentView(), address));

        is("A link keeps the number of the chat that it opens", String.valueOf(PERSON), of(UI, () -> stored().get(1).dialog));
        final QuickLink lost = new QuickLink(4, QuickLink.CHAT, "", "unknown_by_now");
        lost.dialog = PERSON;
        both(account, "so it is hidden while the app does not know the username yet", "true", "false", () -> call(QuickLinks.class, "isSealed", lost));

        final QuickLinksActivity page = of(UI, QuickLinksActivity::new);
        in(UI, () -> {
            show(page);
            Collections.reverse((List<?>) SaveTest.field(page, "shown"));
            call(page, "saveOrder");
        });
        is("Sorting the others leaves the link to a hidden chat where it was", "[tester_3, tester_2, tester_1]", of(UI, HiddenMoreTest::addresses));
        in(UI, () -> page.finishFragment(false));

        final String file = BackupTest.write(account, false);
        is("A backup file has the others only", "true false", file.contains("tester_1") + " " + file.contains("tester_2"));
        BackupTest.restore(account, file);
        is("and one that is used does not take it away", "[tester_3, tester_1, tester_2]", of(UI, HiddenMoreTest::addresses));
        in(UI, () -> call(QuickLinks.class, "reset"));
        is("nor does a reset of the page", "[tester_2]", of(UI, HiddenMoreTest::addresses));
        is("Without it that list is the one of the beginning, so a file has nothing of it", "false", String.valueOf(new JSONObject(BackupTest.write(account, false)).getJSONObject("parts").has("quick_links")));
        in(UI, () -> QuickLinks.store.setText(account, ""));

        final MediaDataController media = MediaDataController.getInstance(account);
        in(UI, () -> hide(account, ROBOT, true));
        both(account, "A hidden bot does not get into the lists of bots that he uses often", "0 0", "1 1", () -> {
            media.increaseInlineRating(ROBOT);
            media.increaseWebappRating(ROBOT);
            return often(media.inlineBots) + " " + often(media.webapps);
        });
        in(UI, () -> {
            media.removeInline(ROBOT);
            media.removeWebapp(ROBOT);
            hide(account, ROBOT, false);
        });
    }

    @SuppressWarnings("unchecked")
    private static List<QuickLink> stored() throws Exception {
        return (List<QuickLink>) call(QuickLinks.class, "load");
    }

    private static List<String> addresses() throws Exception {
        final List<String> all = new ArrayList<>();
        for (QuickLink one : stored()) if (one.data.startsWith("tester_")) all.add(one.data);
        return all;
    }

    private static long often(List<TLGen_TopPeer> bots) {
        return bots.stream().filter(one -> DialogObject.getPeerDialogId(one.peer) == ROBOT).count();
    }

    // calls and the player

    static void rings(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        both(account, "In a call nobody has the name and the photo of a hidden person, not in the section either", "Person 1, " + nobody() + " true", "Person 1, " + nobody() + " true", () -> {
            final TLGen_User stranger = Caller.inside(account, mc.getUser(PERSON));
            return UserObject.getUserName(Caller.inside(account, mc.getUser(FRIEND))) + ", " + UserObject.getUserName(stranger) + " " + (stranger.photo instanceof TLRPC.TL_userProfilePhotoEmpty && stranger.username == null && stranger.id == PERSON);
        });
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) attempt("The notification of a call", () -> {
            is("The notification of a call names who may be named", "Person 1", caller(account, FRIEND));
            is("and not a hidden person", nobody(), caller(account, PERSON));
        });
        attempt("Hidden during a call", () -> is("Who gets hidden during a call with him is not named in it any more", "Person 1, then " + nobody(), during(account)));
        attempt("Calls without notifications", () -> {
            // one that rings starts a service before Android 13
            final boolean rings = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
            in(UI, () -> LockSettings.notify.set(0));
            is("Without notifications of hidden chats their people do not ring", "0/0", rings(account, PERSON));
            if (rings) is("and all others do", "1/1", rings(account, FRIEND));
            in(UI, () -> LockSettings.notify.set(1));
            if (rings) is("With them a hidden person rings too", "1/1", rings(account, PERSON));
        });
        attempt("The player", () -> playing(account));
    }

    /** Whom Android names for the call that this person makes. */
    private static CharSequence caller(int account, long person) throws Exception {
        final Notification news = (Notification) of(UI, () -> call(VoIPPreNotificationService.class, "makeNotification", ApplicationLoader.applicationContext, account, person, 1L, false));
        return ((Person) news.extras.getParcelable(Notification.EXTRA_CALL_PERSON)).getName();
    }

    /** The title of a call with a friend, before and after he was hidden. The call is made up, so it has no notification. */
    private static String during(int account) throws Exception {
        return of(UI, () -> {
            final VoIPService call = new VoIPService();
            set(call, "currentAccount", account);
            set(call, "user", MessagesController.getInstance(account).getUser(FRIEND));
            final String before = call.getTitle();
            hide(account, FRIEND, true);
            set(call, "sharedInstance", call);
            LockSettings.forget(account, FRIEND);
            set(call, "sharedInstance", null);
            final String after = call.getTitle();
            hide(account, FRIEND, false);
            return before + ", then " + after;
        });
    }

    private static String rings(int account, long person) throws Exception {
        final long call = AwayTest.called(account, person);
        in(STAGE, () -> { });
        return of(UI, () -> AwayTest.rings(account, person, call));
    }

    /** A voice message of a friend plays; he gets hidden, then he is locked. */
    private static void playing(int account) throws Exception {
        final MediaController player = MediaController.getInstance();
        final Context context = ApplicationLoader.applicationContext;
        final TLRPC.Message m = said(account, FRIEND, 8).messageOwner;
        final TLRPC.TL_documentAttributeAudio sound = new TLRPC.TL_documentAttributeAudio();
        sound.voice = true;
        sound.duration = 60;
        m.media.document.attributes.clear();
        m.media.document.attributes.add(sound);
        final MessageObject voice = new MessageObject(account, m, false, false);
        final String time = voice.getMusicTitle();
        in(UI, () -> {
            set(player, "playingMessageObject", voice);
            context.startService(new Intent(context, MusicPlayerService.class));
        });
        soon("The notification of the player names who speaks", "Person 1", HiddenMoreTest::speaker);
        in(UI, () -> hide(account, FRIEND, true));
        soon("and at once nobody when he gets hidden", time, HiddenMoreTest::speaker);
        in(UI, () -> hide(account, FRIEND, false));
        soon("It names him again when he is shown", "Person 1", HiddenMoreTest::speaker);
        in(UI, () -> lock(account, true));
        soon("and nobody when he gets locked", time, HiddenMoreTest::speaker);
        in(UI, () -> {
            lock(account, false);
            player.cleanupPlayer(true, true);
        });
    }

    private static String speaker() {
        final NotificationManager all = (NotificationManager) ApplicationLoader.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE);
        for (StatusBarNotification one : all.getActiveNotifications()) if (one.getId() == PLAYER) return String.valueOf(one.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE));
        return "no notification";
    }

    // what he has begun in a chat

    /** In the chat with a friend something of the hidden person, and of somebody else, is forwarded or answered when the section closes. */
    static void panel(int account) throws Exception {
        final MediaDataController drafts = MediaDataController.getInstance(account);
        final ChatActivity chat = of(UI, () -> ChatActivity.of(FRIEND));
        final MessageObject secret = said(account, PERSON, 21), other = said(account, SIXTH, 22);
        in(UI, () -> show(chat));
        final Callable<String> panel = () -> String.valueOf(SaveTest.field(chat, "fieldPanelShown"));
        attempt("Forwarding", () -> {
            asked(TLMethod_messages_forwardMessages.class);
            is("What is forwarded from a hidden chat is let go with the section", "3, then 0", closing(account, panel, () -> chat.showFieldPanelForForward(true, new ArrayList<>(Collections.singletonList(secret)))));
            is("From another chat it stays", "3, then 3", closing(account, panel, () -> chat.showFieldPanelForForward(true, new ArrayList<>(Collections.singletonList(other)))));
            in(UI, () -> { // as the cross of the panel
                call(SaveTest.field(chat, "messagePreviewParams"), "updateForward", null, FRIEND);
                chat.fallbackFieldPanel();
            });
            is("and nothing was sent", 0, asked(TLMethod_messages_forwardMessages.class).size());
        });
        attempt("Answering", () -> {
            is("A hidden message is not shown any more as what he answers", "2, then 0", closing(account, panel, () -> {
                chat.showFieldPanelForReply(secret);
                chat.saveDraft();
            }));
            in(UI, chat::saveDraft);
            is("but his draft still answers it", secret.getId() + " " + PERSON, of(UI, () -> {
                final TLGen_DraftMessage draft = drafts.getDraft(FRIEND, 0);
                return draft == null || draft.reply_to == null ? "nothing" : draft.reply_to.reply_to_msg_id + " " + DialogObject.getPeerDialogId(draft.reply_to.reply_to_peer_id);
            }));
            in(UI, () -> {
                Locks.open(account);
                chat.applyDraftMaybe(false);
            });
            soon("and shows it again in the section", "2", panel);
        });
        in(UI, () -> {
            Locks.close();
            drafts.cleanDraft(FRIEND, 0, false);
            chat.finishFragment(false);
        });
    }

    /** What stands above the field in the open section and after it was closed. */
    private static String closing(int account, Callable<String> panel, HiddenTest.Step begin) throws Exception {
        in(UI, () -> Locks.open(account));
        in(UI, begin);
        final String before = of(UI, panel);
        in(UI, Locks::close);
        return before + ", then " + of(UI, panel);
    }

    // what is open over the pages

    static void windows(int account) throws Exception {
        attempt("Sheets and questions", () -> {
            is("A sheet and a question that belong to no page stay when the app is left with nothing guarded open", "true true", left(account, false));
            is("and close when it is left with the section open", "false false", left(account, true));
        });
        attempt("The window of a call or a mini app", () -> {
            final boolean[] opened = {false};
            in(UI, () -> Gate.open(account, PERSON, () -> opened[0] = true));
            final Cover question = of(UI, () -> (Cover) SaveTest.field(Gate.class, "cover"));
            in(UI, question::onBackPressed);
            is("A window of a hidden chat needs the code first, and Back does not open it", false, opened[0]);
            in(UI, () -> Gate.open(account, FRIEND, () -> opened[0] = true));
            is("One of another chat opens at once", true, opened[0]);
            opened[0] = false;
            in(UI, () -> {
                Locks.open(account);
                Gate.open(account, PERSON, () -> opened[0] = true);
                Locks.close();
            });
            is("and in the section that of a hidden one too", true, opened[0]);
        });
        attempt("Mini apps that are small", () -> {
            final BottomSheetTabs row = LaunchActivity.instance.getBottomSheetTabs();
            in(UI, () -> {
                Locks.open(account);
                for (long bot : new long[]{FRIEND, PERSON}) {
                    final BottomSheetTabs.WebTabData app = new BottomSheetTabs.WebTabData();
                    app.props = new WebViewRequestProps();
                    app.props.currentAccount = account;
                    app.props.botId = bot;
                    row.pushTab(app);
                }
            });
            in(UI, Locks::close);
            is("The row of a mini app of a hidden bot goes with the section", ids(FRIEND), of(UI, () -> {
                final List<Long> bots = new ArrayList<>();
                for (BottomSheetTabs.WebTabData one : row.getTabs(account)) bots.add(one.getBotId());
                return bots;
            }));
            in(UI, () -> row.removeTab(account, row.getTabs(account).get(0), true));
        });
    }

    /** Whether a sheet and a question are there after the app was left. open: with the hidden section open. */
    private static String left(int account, boolean open) throws Exception {
        final Dialog[] windows = new Dialog[2];
        in(UI, () -> {
            if (open) Locks.open(account);
            windows[0] = new BottomSheet.Builder(LaunchActivity.instance).setTitle("A sheet").show();
            windows[1] = new AlertDialog.Builder(LaunchActivity.instance).setMessage("A question").show();
        });
        Thread.sleep(600); // they come in
        in(UI, () -> call(Gate.class, "closeAll"));
        Thread.sleep(600);
        final String there = of(UI, () -> windows[0].isShowing() + " " + windows[1].isShowing());
        in(UI, () -> {
            for (Dialog one : windows) if (one.isShowing()) one.dismiss();
        });
        return there;
    }
}
