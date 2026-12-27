package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenTest.FRIEND;
import static org.nekograph.feature.lock.HiddenTest.UI;
import static org.nekograph.feature.lock.HiddenTest.call;
import static org.nekograph.feature.lock.HiddenTest.in;
import static org.nekograph.feature.lock.HiddenTest.is;
import static org.nekograph.feature.lock.HiddenTest.of;
import static org.nekograph.feature.lock.HiddenTest.show;
import static org.nekograph.feature.lock.HiddenTest.until;

import android.app.Activity;
import android.content.Intent;
import android.view.View;

import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.BubbleActivity;
import org.telegram.ui.LaunchActivity;

/** Debug build only. The questions for a code: how wrong ones are counted, the page for a new one, and the question in a chat bubble. The steps are called by {@link HiddenAccountsTest}. */
final class CodesTest {

    private static final int SECOND = 1;
    /** The first one is the code of all three vaults, see "codes" in {@link AwayTest}. */
    private static final String RIGHT = "1234", WRONG = "0000";
    private static final int[] KEYS = {R.id.passcode_btn_0, R.id.passcode_btn_1, R.id.passcode_btn_2, R.id.passcode_btn_3, R.id.passcode_btn_4,
            R.id.passcode_btn_5, R.id.passcode_btn_6, R.id.passcode_btn_7, R.id.passcode_btn_8, R.id.passcode_btn_9};

    private CodesTest() {
    }

    /** The question on the screen, or null. */
    private static Cover cover() throws Exception {
        return (Cover) SaveTest.field(Gate.class, "cover");
    }

    static boolean asks() throws Exception {
        return of(UI, CodesTest::cover) != null;
    }

    static void answer() throws Exception {
        type(RIGHT);
    }

    /** Presses these keys of the question. What was typed stands above them with the same digits. */
    private static void type(String code) throws Exception {
        in(UI, () -> {
            final View keys = cover().passcodeView;
            for (char digit : code.toCharArray()) keys.findViewById(KEYS[digit - '0']).performClick();
        });
    }

    private static void back() throws Exception {
        in(UI, () -> cover().onBackPressed());
    }

    // region wrong codes

    /** Wrong codes for locked chats, and between them the right one of the hidden section. The app itself had two wrong ones. */
    static void tries() throws Exception {
        forget();
        SharedConfig.badPasscodeTries = 2;
        ask(Vault.LOCKS, WRONG, WRONG);
        final long two = seconds();
        ask(Vault.HIDDEN, RIGHT);
        ask(Vault.LOCKS, WRONG);
        is("The right code of another section wipes no wrong ones: after the third one there is a time to wait", "0, then 5", two + ", then " + seconds());
        is("and those of the app are counted for themselves", 2, SharedConfig.badPasscodeTries);
        // the question counts it down on the same thread
        in(UI, () -> SharedConfig.passcodeRetryInMs = 0);
        ask(Vault.LOCKS, RIGHT);
        ask(Vault.LOCKS, WRONG, WRONG);
        is("The right code starts the counting anew", 0, seconds());
        in(UI, () -> call(Gate.class, "drop"));
        forget();
    }

    private static void ask(Vault vault, String... codes) throws Exception {
        in(UI, () -> Gate.ask(LaunchActivity.instance, vault, () -> { }));
        for (String code : codes) type(code);
    }

    private static long seconds() {
        return (SharedConfig.passcodeRetryInMs + 999) / 1000;
    }

    private static void forget() {
        for (Vault vault : new Vault[]{Vault.LOCKS, Vault.HIDDEN, Vault.ACCOUNTS}) vault.passed();
        SharedConfig.badPasscodeTries = 0;
        SharedConfig.passcodeRetryInMs = 0;
        SharedConfig.saveConfig();
    }

    // endregion
    // region a new code

    /** The page for a new code of locked chats: opened from their settings, and still there when the app was left. */
    static void fresh() throws Exception {
        final NekoSettingsActivity settings = new NekoSettingsActivity(SettingsRegistry.section(LockSettings.LOCKS), null);
        in(UI, () -> show(settings));
        final boolean first = asks();
        answer();
        in(UI, () -> show(new SetupPage(Vault.LOCKS)));
        is("From the settings, which asked for the code, the page for a new one opens without another question", "true, then false", first + ", then " + asks());
        leave();
        final boolean left = asks();
        answer();
        in(UI, () -> LaunchActivity.getLastFragment().finishFragment(false));
        is("After the app was left it asks for the old code, once for both pages", "true, then false", left + ", then " + asks());
        in(UI, () -> show(new SetupPage(Vault.LOCKS)));
        leave();
        back();
        is("Without the code it closes", false, isSetup());
        while (asks()) back();

        Vault.LOCKS.clear();
        in(UI, () -> show(new SetupPage(Vault.LOCKS)));
        leave();
        is("The first code needs no other one", "true false", isSetup() + " " + asks());
        Vault.LOCKS.set(RIGHT, SharedConfig.PASSCODE_TYPE_PIN);
        in(UI, () -> LaunchActivity.getLastFragment().finishFragment(false));
        while (asks()) back();
    }

    private static boolean isSetup() throws Exception {
        return of(UI, LaunchActivity::getLastFragment) instanceof SetupPage;
    }

    /** The app is left and comes back. */
    private static void leave() throws Exception {
        in(UI, () -> call(Gate.class, "closeAll"));
        in(UI, () -> Gate.resumed(LaunchActivity.getLastFragment()));
    }

    // endregion

    /** A bubble is a window of its own with any account. It closes the main window, so this is the last step. */
    static void bubble() throws Exception {
        HiddenAccountsTest.toggle(SECOND);
        in(UI, () -> LaunchActivity.instance.startActivity(new Intent(LaunchActivity.instance, BubbleActivity.class).setAction("com.tmessages.openchat1").putExtra("userId", FRIEND).putExtra("currentAccount", SECOND)));
        until(CodesTest::asks);
        final Activity window = of(UI, () -> cover() == null ? null : (Activity) cover().passcodeView.getContext());
        is("A chat bubble of a hidden account asks for the code", true, window instanceof BubbleActivity);
        if (window == null) return;
        back();
        is("and closes without it", "true false", window.isFinishing() + " " + asks());
    }
}
