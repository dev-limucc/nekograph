package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.forward.ForwardSheet;
import org.nekograph.feature.notify.WaitTest;
import org.nekograph.feature.people.WatchPage;
import org.nekograph.feature.timeline.TimelinePage;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.HintsController;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;

/** Every hint comes at its place, alone, once, and not right after a login. The made-up chat list is there and a group of it is open; nothing may reach the network. */
public final class HintTest {

    private static final long GROUP = -990_007L, PERSON = 880_000_001L;
    private static final int LONG_AGO = 1_700_000_000, PAUSE = 300, WAIT = 2400;

    /** The page before the step. */
    private static BaseFragment under;

    private HintTest() {
    }

    /** All other tests go without hints, also without those of Telegram. */
    public static void quiet() {
        for (Hint h : Hint.values()) h.done();
        for (HintsController.Hint h : HintsController.Hint.values()) h.doNotShowAgain();
    }

    public static String run(int account) {
        if (ApplicationLoader.isNetworkOnline()) return "FAIL hints: the network is on";
        final UserConfig user = UserConfig.getInstance(account);
        final Proof proof = new Proof("hints").then(0, HintTest::forget);

        expect(proof, "nothing is explained without a login", null, () -> Hint.TIMELINE.tell(top(), null));
        expect(proof, "nor in the first minute after one", null, () -> {
            WaitTest.signed(true);
            user.loginTime = (int) (System.currentTimeMillis() / 1000);
            Hint.TIMELINE.tell(top(), null);
        });
        expect(proof, "never two at a time", Hint.SHORT, () -> {
            user.loginTime = LONG_AGO;
            Hint.SHORT.tell(top(), null);
            Hint.TIMELINE.tell(top(), null);
        });
        expect(proof, "after a restart: no hint a second time, but the one that had to wait", Hint.TIMELINE, () -> {
            for (Hint h : Hint.values()) Proof.put(h, "known", null);
            Hint.SHORT.tell(top(), null);
            Hint.TIMELINE.tell(top(), null);
        });

        proof.then(PAUSE, HintTest::forget);
        expect(proof, "the chat list points at its three dots", Hint.MORE, () -> open(new DialogsActivity(null)));
        // the two bars of a chat are on the pages below as well
        expect(proof, "a group: the recent chats", Hint.RECENT, HintTest::openChat);
        expect(proof, "the next time its members", Hint.MEMBERS, HintTest::openChat);
        expect(proof, "the hint of Telegram over the tabs goes first", null, () -> {
            HintsController.Hint.AccountSwitchHint.reset();
            open(new MainTabsActivity());
        });
        expect(proof, "the next time the tab Chats is explained", Hint.LINKS, () -> {
            HintsController.Hint.AccountSwitchHint.doNotShowAgain();
            open(new MainTabsActivity());
        });
        expect(proof, "Timeline", Hint.TIMELINE, () -> open(new TimelinePage()));
        expect(proof, "Special contacts", Hint.SPECIAL, () -> open(new WatchPage(false)));
        expect(proof, "Contacts: what the mutual ones are", Hint.MUTUAL, () -> openContacts(account));
        expect(proof, "the next time what a hold does", Hint.CONTACT, () -> openContacts(account));

        // Telegram keeps a chat that is opened twice only once
        proof.then(PAUSE, HintTest::openChat).then(WAIT, () -> {
            free();
            cutLong((ChatActivity) top());
        }).then(WAIT, HintTest::seesSettings).then(PAUSE, HintTest::cameToSettings);
        expect(proof, "a picture in a group", Hint.PICTURE, () -> tapPicture((ChatActivity) top(), account));
        expect(proof, "the forward sheet", Hint.FORWARD, () -> forward((ChatActivity) top()));
        return proof.then(0, () -> {
            quiet();
            WaitTest.signed(false);
        }).run();
    }

    /** Leaves a hint on the screen, for a picture: 1 at the three dots of the chat list, 2 at the tab Chats, 3 at the bottom of a page. */
    public static String show(int account, int n) throws Exception {
        if (ApplicationLoader.isNetworkOnline()) return "FAIL hints: the network is on";
        forget();
        WaitTest.signed(true);
        UserConfig.getInstance(account).loginTime = LONG_AGO;
        HintsController.Hint.AccountSwitchHint.doNotShowAgain();
        open(n == 1 ? new DialogsActivity(null) : n == 2 ? new MainTabsActivity() : new WatchPage(false));
        return "hint " + n;
    }

    private static BaseFragment top() {
        return LaunchActivity.getLastFragment();
    }

    /** Without the short pause between the pages a hint would meet the one before it. What could not be shown comes the next time, so a busy phone gets a second try. */
    private static void expect(Proof proof, String claim, Hint wanted, Proof.Step step) {
        final boolean[] again = {false};
        proof.then(PAUSE, () -> {
            under = top();
            step.run();
        }).then(WAIT, () -> { }).until(wanted == null ? 0 : 3000, () -> !said().isEmpty()).then(0, () -> {
            again[0] = wanted != null && said().isEmpty();
            if (again[0]) close();
        }).then(PAUSE, () -> {
            if (again[0]) step.run();
        }).until(9000, () -> !again[0] || !said().isEmpty()).then(0, () -> {
            final String said = said();
            Proof.that(said.equals(wanted == null ? "" : wanted.name()), claim, said.isEmpty() ? "nothing is said" : said);
            close();
        });
    }

    /** Back to the page before the step. */
    private static void close() throws Exception {
        if (top() != under) top().finishFragment(false);
        if (under.getVisibleDialog() != null) under.getVisibleDialog().dismiss();
        free();
    }

    /** The names of the hints that can be read now, in a line at the bottom or in a bubble of the page. */
    private static String said() throws Exception {
        final String seen = Check.note() + Check.texts(top().getFragmentView());
        final StringBuilder all = new StringBuilder();
        for (Hint h : Hint.values()) if (seen.contains(words(h))) all.append(all.length() == 0 ? "" : " ").append(h.name());
        return all.toString();
    }

    /** The longest piece of the text without what is put into it. */
    private static String words(Hint hint) throws Exception {
        String longest = "";
        for (String piece : getString((Integer) SaveTest.field(hint, "text")).split("%1\\$s")) if (piece.length() > longest.length()) longest = piece;
        return longest;
    }

    private static void forget() throws Exception {
        for (Hint h : Hint.values()) {
            MessagesController.getGlobalMainSettings().edit().remove((String) SaveTest.field(h, "key")).commit();
            Proof.put(h, "known", null);
        }
        free();
    }

    private static void free() throws Exception {
        Bulletin.hideVisible();
        Proof.put(Hint.MORE, "busyUntil", 0L);
    }

    private static void open(BaseFragment page) {
        top().presentFragment(page, false, true);
    }

    private static void openChat() {
        final Bundle args = new Bundle();
        args.putLong("chat_id", -GROUP);
        open(new ChatActivity(args));
    }

    /** Two people of the list, both of them mutual. */
    private static void openContacts(int account) {
        final ContactsController people = ContactsController.getInstance(account);
        final ArrayList<TLRPC.TL_contact> two = new ArrayList<>();
        for (long id = PERSON; id < PERSON + 2; id++) {
            final TLRPC.TL_contact c = new TLRPC.TL_contact();
            c.user_id = id;
            c.mutual = true;
            two.add(c);
            people.contactsDict.put(id, c);
        }
        people.contacts = two;
        people.usersSectionsDict.put("P", two);
        people.sortedUsersSectionsArray = new ArrayList<>(Collections.singletonList("P"));
        people.usersMutualSectionsDict.put("P", two);
        people.sortedUsersMutualSectionsArray = new ArrayList<>(Collections.singletonList("P"));
        open(new ContactsActivity(null));
    }

    /** Opens a message that is cut off, as a tap on its last line does. */
    private static void cutLong(ChatActivity chat) throws Exception {
        for (MessageObject m : chat.messages) {
            if (m.contentType != 0 || (m.nekoShort & 3) == 0) continue;
            final Method toggle = Class.forName("org.nekograph.feature.bubble.ShortText").getDeclaredMethod("toggle", ChatActivity.class, MessageObject.class);
            toggle.setAccessible(true);
            toggle.invoke(null, chat, m);
            return;
        }
        Check.say("FAIL hints: no message is cut off");
    }

    private static void seesSettings() throws Exception {
        final String said = said();
        Proof.that(said.equals(Hint.SHORT.name()), "a long message that is opened", said.isEmpty() ? "nothing is said" : said);
        under = top();
        if (Bulletin.getVisibleBulletin() != null) Check.press(Bulletin.getVisibleBulletin().getLayout(), getString(R.string.Settings));
    }

    private static void cameToSettings() throws Exception {
        Proof.that(top() instanceof NekoSettingsActivity, "its button leads to the switch", top().getClass().getSimpleName());
        if (top() != under) top().finishFragment(false);
        free();
    }

    private static void tapPicture(ChatActivity chat, int account) {
        final ChatMessageCell cell = cell(chat.getChatListView());
        cell.getDelegate().didPressUserAvatar(cell, MessagesController.getInstance(account).getUser(PERSON), 0, 0, false);
    }

    private static ChatMessageCell cell(ViewGroup list) {
        for (int i = 0; i < list.getChildCount(); i++) {
            final View row = list.getChildAt(i);
            if (row instanceof ChatMessageCell) return (ChatMessageCell) row;
        }
        return null;
    }

    private static void forward(ChatActivity chat) {
        for (MessageObject m : chat.messages) {
            if (m.contentType != 0) continue;
            ForwardSheet.open(chat, new ArrayList<>(Collections.singletonList(m)), null, () -> { });
            return;
        }
    }
}
