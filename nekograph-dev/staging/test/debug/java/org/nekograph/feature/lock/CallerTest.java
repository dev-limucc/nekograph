package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenTest.FRIEND;
import static org.nekograph.feature.lock.HiddenTest.GROUP;
import static org.nekograph.feature.lock.HiddenTest.OWN;
import static org.nekograph.feature.lock.HiddenTest.PERSON;
import static org.nekograph.feature.lock.HiddenTest.STAGE;
import static org.nekograph.feature.lock.HiddenTest.UI;
import static org.nekograph.feature.lock.HiddenTest.call;
import static org.nekograph.feature.lock.HiddenTest.hide;
import static org.nekograph.feature.lock.HiddenTest.in;
import static org.nekograph.feature.lock.HiddenTest.is;
import static org.nekograph.feature.lock.HiddenTest.of;
import static org.nekograph.feature.lock.HiddenTest.set;
import static org.nekograph.feature.lock.HiddenTest.show;
import static org.nekograph.feature.lock.HiddenTest.until;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Notification;
import android.app.Person;
import android.os.Build;

import org.nekograph.Check;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.voip.VoIPPreNotificationService;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.GroupCallActivity;
import org.telegram.ui.LaunchActivity;

import java.util.List;
import java.util.concurrent.Callable;

/** Debug build only. Whom the page of a call, its bar and Android's notification name, and which calls ring. Nobody is called: the call is an object without a connection. The steps are called by {@link HiddenAccountsTest}. */
final class CallerTest {

    private static final int USED = 0, SECOND = 1;
    /** One of the numbers that are kept for films. */
    private static final String NUMBER = "12025550123";
    private static final String SERVICE = "before Android 13 a call that rings starts a service";

    private CallerTest() {
    }

    // region names

    static void names() throws Exception {
        final VoIPService call = of(UI, VoIPService::new);
        final TLGen_User person = user(USED, PERSON);
        final TLGen_Chat group = MessagesController.getInstance(USED).getChat(-GROUP);
        final String hidden = getString(R.string.NekoHiddenName);
        both("The page of a call and its notification name neither a hidden person nor a hidden group", "Person 2, Person 2, " + group.title + ", " + group.title, String.join(", ", hidden, hidden, hidden, hidden),
                () -> named(call, USED, person) + ", " + named(call, USED, group));
        both("nor does the text about a group call in a chat", "Person", hidden, () -> Caller.name(USED, PERSON));
        both("An invitation into a group call, which comes with all names as one text, is shown without them", false, true, () -> Caller.hidesNames(USED));
        both("The bar has no faces of a hidden group, and none of a call in which a hidden person takes part", "true true true", "false false true",
                () -> hasFaces(call, group) + " " + hasFaces(call, null, FRIEND, PERSON) + " " + hasFaces(call, null, FRIEND));
        if (Build.VERSION.SDK_INT < 33) Check.say("skip: " + SERVICE);
        else both("The notification of a call that rings has neither his name nor his number", "Person 2 tel:" + NUMBER, hidden + " no number", () -> rung(PERSON));
        in(UI, () -> hideBoth(true));
        in(UI, () -> details(person, group));
        in(UI, () -> hideBoth(false));
        final long me = UserConfig.getInstance(USED).getClientUserId();
        in(UI, () -> hide(USED, me, true));
        is("With Saved Messages hidden the user himself keeps his name in calls, and a call with him is no hidden one", "true true",
                of(UI, () -> Caller.name(USED, me).equals(DialogObject.getShortName(USED, me)) + " " + hasFaces(call, null, me, FRIEND)));
        in(UI, () -> hide(USED, me, false));
        accounts(call, user(SECOND, FRIEND));
    }

    /** What is seen of the person and the group before, and while they are hidden. */
    private static void both(String claim, Object before, Object then, Callable<?> look) throws Exception {
        final Object first = of(UI, look);
        in(UI, () -> hideBoth(true));
        final Object last = of(UI, look);
        in(UI, () -> hideBoth(false));
        is(claim, before + ", then " + then, first + ", then " + last);
    }

    private static void hideBoth(boolean on) {
        hide(USED, PERSON, on);
        hide(USED, GROUP, on);
    }

    private static void details(TLGen_User person, TLGen_Chat group) {
        final TLGen_User shown = Caller.inside(USED, person), friend = user(USED, FRIEND);
        is("A hidden person has no number and no photo there, and is the same object each time", "null null true", shown.phone + " " + (shown.photo instanceof TLRPC.TL_userProfilePhotoEmpty ? "null" : "a photo") + " " + (shown == Caller.inside(USED, person)));
        final TLGen_Chat same = Caller.inside(USED, group);
        is("A hidden group keeps its kind and the rights of the user", "true true", (ChatObject.isMegagroup(same) == ChatObject.isMegagroup(group)) + " " + (ChatObject.canManageCalls(same) == ChatObject.canManageCalls(group)));
        is("Who is not hidden stays himself", true, Caller.inside(USED, friend) == friend && Caller.outside(USED, friend) == friend);
        LockSettings.fakeName.setText(USED, "Mom");
        is("The name that was chosen for hidden chats counts here too", "Mom", Caller.outside(USED, person).first_name);
        LockSettings.fakeName.reset(USED);
    }

    /** The same person in the second account, which gets hidden. */
    private static void accounts(VoIPService call, TLGen_User friend) throws Exception {
        final String app = getString(R.string.AppName), named = "Person 1, Person 1, in use Person 1, Person 1", neutral = app + ", " + app + ", in use Person 1, " + app;
        final Callable<String> look = () -> of(UI, () -> {
            final String unseen = named(call, SECOND, friend);
            UserConfig.selectedAccount = SECOND;
            final String used = named(call, SECOND, friend);
            UserConfig.selectedAccount = USED;
            return unseen + ", in use " + used;
        });
        HiddenAccountsTest.three("In a hidden account everybody has the name of the app, only the page names him while that account is in use", named, neutral, neutral, look);
        in(UI, () -> HiddenAccounts.notify.set(1));
        HiddenAccountsTest.toggle(SECOND);
        is("With its notifications on he is named as in those", named, look.call());
        HiddenAccountsTest.toggle(SECOND);
        in(UI, () -> HiddenAccounts.notify.set(0));
    }

    private static TLGen_User user(int account, long id) {
        return MessagesController.getInstance(account).getUser(id);
    }

    /** The name on the page of a call with this person or in this group, and the one in its notification. */
    private static String named(VoIPService call, int account, TLObject who) throws Exception {
        final boolean person = who instanceof TLGen_User;
        set(call, "currentAccount", account);
        set(call, "user", person ? who : null);
        set(call, "chat", person ? null : who);
        return (person ? call.getUser().first_name : call.getChat().title) + ", " + call.getTitle();
    }

    /** A voice chat of this group, or a call of these people. */
    private static boolean hasFaces(VoIPService call, TLGen_Chat group, long... people) throws Exception {
        set(call, "currentAccount", USED);
        set(call, "user", null);
        set(call, "chat", group);
        call.groupCall = new ChatObject.Call();
        for (long id : people) {
            final TLGen_GroupCallParticipant_groupCallParticipant one = new TLGen_GroupCallParticipant_groupCallParticipant();
            one.peer = MessagesController.getInstance(USED).getPeer(id);
            call.groupCall.sortedParticipants.add(one);
        }
        return Caller.people(call) != null;
    }

    /** The name and the number in the notification of a call that rings; it is not shown. */
    private static String rung(long person) throws Exception {
        final TLGen_User user = user(USED, person);
        user.phone = NUMBER;
        final Notification ringing = (Notification) call(VoIPPreNotificationService.class, "makeNotification", ApplicationLoader.applicationContext, USED, person, 1L, false);
        user.phone = null;
        final List<Person> numbers = ringing.extras.getParcelableArrayList(Notification.EXTRA_PEOPLE_LIST);
        return ((Person) ringing.extras.getParcelable(Notification.EXTRA_CALL_PERSON)).getName() + " " + (numbers == null ? "no number" : numbers.get(0).getUri());
    }

    // endregion
    // region which calls ring

    /** The hidden person calls while the notifications of hidden chats are off. */
    static void rings() throws Exception {
        in(UI, () -> {
            hide(USED, PERSON, true);
            LockSettings.notify.set(0);
        });
        is("Without notifications of hidden chats neither a call from there rings nor an invitation into a group call", "0/0", ring("closed"));
        if (Build.VERSION.SDK_INT < 33) {
            Check.say("skip: " + SERVICE);
        } else {
            in(UI, () -> Locks.open(USED));
            final String open = ring("open");
            in(UI, Locks::close);
            in(UI, () -> LockSettings.notify.set(1));
            is("Both ring while the section is open, and always with those notifications on", "1/1, 1/1", open + ", " + ring("on"));
        }
        in(UI, () -> {
            LockSettings.notify.reset(USED);
            hide(USED, PERSON, false);
        });
    }

    private static String ring(String name) throws Exception {
        AwayTest.ring(name, USED, PERSON);
        in(STAGE, () -> { });
        in(UI, () -> { });
        final String all = AwayTest.run("rang");
        return all.substring(all.lastIndexOf(name + "=") + name.length() + 1);
    }

    /** A voice chat runs in a group that gets hidden. Its chat is open and waits for the code, then it is given. */
    static void voice() throws Exception {
        final VoIPService call = of(UI, VoIPService::new);
        final TLGen_Chat group = MessagesController.getInstance(USED).getChat(-GROUP);
        final String shown = of(UI, () -> opens(call, group));
        in(UI, () -> {
            hide(USED, GROUP, true);
            LockSettings.notify.set(0);
            show(ChatActivity.of(GROUP));
        });
        until(CodesTest::asks);
        final String closed = of(UI, () -> opens(call, group));
        CodesTest.answer();
        is("The page of a voice chat opens after the code of its chat only, and until then nothing rings there without notifications", "true true, then false false, then true true", shown + ", then " + closed + ", then " + of(UI, () -> opens(call, group)));
        in(UI, () -> {
            LaunchActivity.getLastFragment().finishFragment(false);
            LockSettings.notify.reset(USED);
            hide(USED, GROUP, false);
        });
    }

    /** Whether a tap on the bar opens the page of this voice chat, and whether another call from there would ring. The bars must not see the call. */
    private static String opens(VoIPService call, TLGen_Chat group) throws Exception {
        set(call, "currentAccount", USED);
        set(call, "chat", group);
        set(call, "sharedInstance", call);
        try {
            return !Caller.asksFirst(LaunchActivity.instance, () -> { }) + " " + !Caller.isIgnored(USED, GROUP);
        } finally {
            set(call, "sharedInstance", null);
        }
    }

    /** The page on which the user plans a live stream of his channel, which needs no call yet, is open while the app is left. */
    static void left() throws Exception {
        final String shown = leave();
        in(UI, () -> {
            hide(USED, OWN, true);
            Locks.open(USED);
        });
        final String hidden = leave();
        in(UI, () -> {
            Locks.close();
            hide(USED, OWN, false);
        });
        is("The page of a call closes for good when the app is left and its chat is hidden, and stays for any other chat", "true true 1, hidden true false 0", shown + ", hidden " + hidden);
    }

    /** Whether the page opened, whether it is still there after the app was left, and how many listeners it has in the app then. */
    private static String leave() throws Exception {
        final List<?> listeners = (List<?>) SaveTest.field(LaunchActivity.instance, "onUserLeaveHintListeners");
        final int before = listeners.size();
        final MessagesController controller = MessagesController.getInstance(USED);
        in(UI, () -> GroupCallActivity.create(LaunchActivity.instance, AccountInstance.getInstance(USED), controller.getChat(-OWN), controller.getInputPeer(OWN), false, null));
        // it opens and closes one step later
        in(UI, () -> { });
        final boolean open = GroupCallActivity.groupCallInstance != null;
        in(UI, () -> Viewers.left(false));
        in(UI, () -> { });
        final GroupCallActivity page = GroupCallActivity.groupCallInstance;
        final int left = listeners.size() - before;
        if (page != null) in(UI, () -> {
            page.skipDismissAnimation();
            page.dismiss();
        });
        return open + " " + (page != null) + " " + left;
    }

    // endregion
}
