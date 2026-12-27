package org.nekograph.feature.notify;

import static org.telegram.messenger.LocaleController.getString;

import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.RichText;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.general.General;
import org.nekograph.feature.lock.AwayTest;
import org.nekograph.feature.lock.ManyLocksTest;
import org.nekograph.feature.send.SendConfirm;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_update;
import org.telegram.ui.Cells.EditEmojiTextCell;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;

import java.util.Collections;
import java.util.Map;

/** On the made-up home screen, with a group open and "Always send without sound" on: sending, the auto answer, the lines over the app, no calls. */
public final class NoticesTest {

    private static final long PERSON = 880_000_001L, HIDDEN = 880_000_002L, GROUP = -990_007L;
    private static final int READ = 8, CONTACTS = 2;
    private static final Class<TLRPC.TL_messages_sendMessage> SEND = TLRPC.TL_messages_sendMessage.class;

    private NoticesTest() {
    }

    public static String run(int account) {
        final ChatActivityEnterView field = Proof.chat().getChatActivityEnterView();
        return new Proof("notices")
                .then(0, () -> {
                    Proof.forget(account, SEND);
                    field.setFieldText("made up quiet");
                    field.getEditField().onEditorAction(EditorInfo.IME_ACTION_SEND);
                })
                .until(3000, () -> Proof.asked(account, SEND) != null)
                .then(300, () -> {
                    Proof.that(Proof.asked(account, SEND).getValue().silent, "a message goes without sound", "with sound");
                    Proof.forget(account, SEND);
                    field.setFieldText("made up loud");
                })
                .then(600, () -> field.getSendButton().performLongClick())
                .then(800, () -> {
                    Proof.that(Proof.screen().contains(getString(R.string.NekoSendLoud) + "|") && !Proof.screen().contains(getString(R.string.SendWithoutSound) + "|"), "a hold on the send button offers to send with sound", Proof.screen());
                    Proof.tap(getString(R.string.NekoSendLoud));
                })
                .until(3000, () -> Proof.asked(account, SEND) != null)
                .then(300, () -> {
                    Proof.that(!Proof.asked(account, SEND).getValue().silent, "this one message goes with sound", "without");
                    Proof.that(!MessagesController.getNotificationsSettings(account).contains("silent_" + GROUP), "and the chat remembers nothing of it", "it does");
                    Proof.forget(account, SEND);
                    written(account);
                })
                .then(2500, () -> {
                    Proof.that(Proof.asked(account, SEND) == null, "nobody is answered before the owner switches it on", "answered");
                    AutoAnswer.enable.set(account, 1);
                    written(account);
                })
                .until(4000, () -> Proof.asked(account, SEND) != null)
                .then(0, () -> {
                    final Map.Entry<Integer, TLRPC.TL_messages_sendMessage> answer = Proof.asked(account, SEND);
                    Proof.that(answer != null && getString(R.string.NekoAaReady).equals(answer.getValue().message), "switched on, the ready text goes until there is another", answer == null ? "nothing" : answer.getValue().message);
                    Proof.forget(account, SEND);
                    // everybody can get one again
                    AutoAnswer.enable.set(account, 0);
                    AutoAnswer.enable.set(account, 1);
                    AutoAnswer.save(account, new RichText());
                    written(account);
                })
                .then(2500, () -> {
                    Proof.that(Proof.asked(account, SEND) == null, "an emptied text answers nobody", "answered");
                    AutoAnswer.clear(account);
                    Proof.chat().presentFragment(new AutoAnswerPage());
                })
                .then(1000, () -> {
                    final EditText text = ((EditEmojiTextCell) SaveTest.field(LaunchActivity.getLastFragment(), "text")).editTextEmoji.getEditText();
                    Proof.that(getString(R.string.NekoAaReady).contentEquals(text.getText()), "the page of the answer starts with the ready text", text.getText());
                    text.setText("One\nTwo");
                    Proof.that("One\nTwo".contentEquals(text.getText()), "and keeps the ends of lines", text.getText());
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(500, () -> {
                    ManyLocksTest.guard(account, HIDDEN, true, true);
                    ToastNotice.types.set(READ);
                    read(account, HIDDEN);
                })
                .then(600, () -> {
                    Proof.that(line().isEmpty(), "no line over the app names a hidden chat", line());
                    read(account, PERSON);
                })
                .then(600, () -> {
                    Proof.that(line().contains("Person 1"), "the others have one", line());
                    AwayTest.run("section:1");
                    Proof.that(line().isEmpty(), "it goes when the hidden section opens", line());
                    read(account, PERSON);
                })
                .then(600, () -> {
                    Proof.that(line().isEmpty(), "in the hidden section nobody else is named", line());
                    read(account, HIDDEN);
                })
                .then(600, () -> {
                    Proof.that(line().contains("Person 2"), "but the hidden chats are", line());
                    AwayTest.run("section:0");
                    ManyLocksTest.guard(account, HIDDEN, true, false);
                    ToastNotice.types.set(0);
                    SendConfirm.silent.set(0);
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(900, NoticesTest::people)
                .then(700, () -> {
                    Proof.that(Proof.screen().contains(getString(R.string.VoipChatRecentCalls)), "the menu of Contacts has the calls", Proof.screen());
                    Proof.closePopup();
                    General.noCalls.set(1);
                })
                .then(700, NoticesTest::people)
                .then(700, () -> {
                    Proof.that(Proof.screen().contains(getString(R.string.NewContact)) && !Proof.screen().contains(getString(R.string.VoipChatRecentCalls)), "without calls it has not", Proof.screen());
                    Proof.that(!MessagesController.getInstance(account).callsTabShown(), "and they have no tab", "a tab");
                    Proof.closePopup();
                    General.noCalls.set(0);
                })
                .run();
    }

    /** This person writes now. */
    private static void written(int account) {
        final TLRPC.Message m = TestReceiver.message(account, 77).messageOwner;
        m.date = ConnectionsManager.getInstance(account).getCurrentTime();
        m.dialog_id = PERSON;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(PERSON);
        AutoAnswer.received(account, Collections.singletonList(new MessageObject(account, m, false, false)), 0);
    }

    /** This person has read what was written to them. */
    private static void read(int account, long person) {
        final TL_update.TL_updateReadHistoryOutbox update = new TL_update.TL_updateReadHistoryOutbox();
        update.peer = MessagesController.getInstance(account).getPeer(person);
        update.max_id = 1;
        ToastNotice.update(account, update);
    }

    private static String line() throws Exception {
        final TextView line = (TextView) SaveTest.field(ToastNotice.class, "view");
        return line == null ? "" : line.getText().toString();
    }

    private static void people() {
        final MainTabsActivity tabs = (MainTabsActivity) LaunchActivity.getLastFragment();
        tabs.openContactsSelector(tabs.tabs[CONTACTS]);
    }
}
