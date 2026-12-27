package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenTest.call;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.PasscodeView;
import org.telegram.ui.Components.PasscodeViewDialog;
import org.telegram.ui.LaunchActivity;

/** The keys of the app's own code page when no finger can be asked for, their place above Android's bar, and Back right after the code of a chat. The code is 1234. */
public final class CodePageTest {

    private static final long LOCKED = -990_003L;

    private CodePageTest() {
    }

    public static String run(int account) {
        return new Proof("codepage")
                .then(0, () -> {
                    LockTest.setAppCode("1234");
                    // as when the app starts with this page
                    AndroidUtilities.navigationBarHeight = 0;
                    lock();
                })
                .then(1200, () -> {
                    Proof.that(hasKeys(), "the page of the app has its keys", keys());
                    final Rect last = new Rect();
                    page().findViewById(R.id.passcode_btn_0).getGlobalVisibleRect(last);
                    final int bar = page().getRootWindowInsets().getInsets(WindowInsets.Type.navigationBars()).bottom, end = page().getRootView().getHeight() - bar;
                    AndroidUtilities.navigationBarHeight = bar;
                    // what does not fit is cut off, and a whole key is as high as it is wide
                    Proof.that(bar > 0 && last.bottom <= end + 1 && last.width() - last.height() <= 2, "the last row of keys ends above Android's bar and is seen whole", last + " of " + end + ", the bar has " + bar);
                    ask();
                })
                .then(600, () -> {
                    final int[] key = new int[2];
                    page().findViewById(R.id.passcode_btn_5).getLocationInWindow(key);
                    final long now = SystemClock.uptimeMillis();
                    for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) page().dispatchTouchEvent(MotionEvent.obtain(now, now, action, key[0] + 20, key[1] + 20, 0));
                })
                .then(600, () -> {
                    Proof.that(hasKeys(), "a touch brings the keys back that a question has not given back", keys());
                    final int typed = (int) call(SaveTest.field(page(), "passwordEditText2"), "length");
                    Proof.that(typed == 0, "and does not type the key under it, nobody could see it", typed);
                    ask();
                })
                .then(600, CodePageTest::unlock)
                .then(1000, CodePageTest::lock)
                .then(1200, () -> {
                    Proof.that(hasKeys(), "after an unlock with the finger the page comes back with its keys, also when no finger is asked for", keys());
                    unlock();
                })
                .then(1000, () -> {
                    SharedConfig.passcodeType = SharedConfig.PASSCODE_TYPE_PASSWORD;
                    lock();
                })
                .then(800, () -> {
                    SharedConfig.passcodeRetryInMs = 4000;
                    SharedConfig.lastUptimeMillis = SystemClock.elapsedRealtime();
                    page().onResume();
                    unlock();
                })
                .then(1000, () -> {
                    SharedConfig.passcodeType = SharedConfig.PASSCODE_TYPE_PIN;
                    lock();
                    page().onResume();
                })
                .then(700, () -> Proof.that(!hasKeys(), "while the user has to wait there are none", keys()))
                .until(5000, CodePageTest::hasKeys)
                .then(0, () -> {
                    Proof.that(hasKeys(), "a PIN that took the place of a text password has its keys after the time to wait", keys());
                    unlock();
                    SharedConfig.passcodeHash = "";
                    SharedConfig.saveConfig();
                    ChatLockTest.lock(account, LOCKED, true);
                })
                .then(1000, () -> TestReceiver.open(account, LOCKED))
                .then(2000, () -> {
                    final Cover cover = (Cover) SaveTest.field(Gate.class, "cover");
                    call(cover.passcodeView, "processDone", true);
                    cover.onBackPressed();
                    cover.onBackPressed();
                })
                .then(800, () -> {
                    Proof.that(LaunchActivity.getLastFragment() instanceof ChatActivity, "Back twice while the code page fades: the chat stays open", LaunchActivity.getLastFragment());
                    ChatLockTest.lock(account, LOCKED, false);
                })
                .run();
    }

    private static PasscodeView page() throws Exception {
        return ((PasscodeViewDialog) SaveTest.field(LaunchActivity.instance, "passcodeDialog")).passcodeView;
    }

    private static void lock() {
        LaunchActivity.instance.showPasscodeActivity(true, false, -1, -1, null, null);
    }

    /** As with the right finger. */
    private static void unlock() throws Exception {
        call(page(), "processDone", true);
    }

    /** What a question for the finger does to the page. */
    private static void ask() throws Exception {
        call(page(), "showPin", false);
    }

    private static boolean hasKeys() throws Exception {
        final View keys = (View) SaveTest.field(page(), "numbersFrameLayout");
        return keys.isShown() && keys.getAlpha() == 1 && (boolean) SaveTest.field(page(), "pinShown");
    }

    private static String keys() throws Exception {
        final View keys = (View) SaveTest.field(page(), "numbersFrameLayout");
        return "visible " + keys.isShown() + ", alpha " + keys.getAlpha() + ", at work " + SaveTest.field(page(), "pinShown");
    }
}
