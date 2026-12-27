package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.view.inspector.WindowInspector;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.ChatFlags;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.chatmenu.ChatSettings;
import org.nekograph.feature.chatmenu.ChatSettingsPage;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.NumberPicker;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PasscodeActivity;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.function.LongPredicate;

/** What stands before the locks on the made-up home screen: help on the code screen, the ways in, the app's own lock. The code is 1234. */
public final class GuardsTest {

    private static final long LOCKED = -990_003L;

    private GuardsTest() {
    }

    public static String run(int account) {
        return new Proof("guards")
                .then(0, () -> {
                    AwayTest.run("codes");
                    LaunchActivity.getLastFragment().presentFragment(new NekoSettingsActivity(SettingsRegistry.section(LockSettings.HIDDEN), null));
                })
                .then(1500, () -> {
                    Proof.that(isCovered() && Proof.screen().contains(getString(R.string.ForgotPasscode)), "the code screen before the settings of the hidden section helps who has forgotten the code", Proof.screen());
                    LaunchActivity.getLastFragment().finishFragment(false);
                    ChatLockTest.lock(account, LOCKED, true);
                })
                .then(700, () -> TestReceiver.open(account, LOCKED))
                .then(2000, () -> {
                    Proof.that(isCovered() && !Proof.screen().contains(getString(R.string.ForgotPasscode)), "before a locked chat it does not", Proof.screen());
                    LaunchActivity.getLastFragment().finishFragment(false);
                    ChatLockTest.lock(account, LOCKED, false);
                })
                .then(700, () -> LaunchActivity.getLastFragment().presentFragment(new ChatSettingsPage(LOCKED)))
                .then(1000, () -> {
                    ChatLockTest.lock(account, LOCKED, true);
                    ChatFlags.set(account, Collections.singleton(LOCKED), ChatFlags.READ_ONLY, true);
                    Proof.called(R.string.Reset).performClick();
                })
                .then(500, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoReset)) && Locks.isLocked(account, LOCKED), "the settings of one chat are not reset without a question", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(700, () -> {
                    Proof.that(!Locks.isLocked(account, LOCKED) && !ChatSettings.isReadOnly(account, LOCKED), "then its lock goes, too", Locks.isLocked(account, LOCKED) + " " + ChatSettings.isReadOnly(account, LOCKED));
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(700, () -> {
                    LockSettings.noCode.set(1);
                    Proof.that(LockSettings.noCode.on() && saved(LockSettings.noCode, account) == null, "a backup does not tell that the hidden section opens without a code", saved(LockSettings.noCode, account));
                    LockSettings.noCode.reset(account);
                    Proof.that(!LockSettings.noCode.on(), "a reset asks for the code again", "it does not");
                    LockSettings.access.set(LockSettings.MENU);
                })
                .then(700, GuardsTest::holdDots)
                .then(700, () -> {
                    Proof.that(CodeField.isUp() || isCovered(), "a hold on the three dots asks for the code when it is chosen for that", Proof.screen());
                    CodeField.hide();
                    LockSettings.access.set(LockSettings.BUTTON);
                })
                .then(500, GuardsTest::holdDots)
                .then(700, () -> {
                    Proof.that(hasMenu() && !CodeField.isUp() && !isCovered(), "else it opens the menu as in Telegram", Proof.screen());
                    Proof.closePopup();
                    LaunchActivity.getLastFragment().presentFragment(new PasscodeActivity(PasscodeActivity.TYPE_MANAGE_CODE_SETTINGS));
                })
                .then(1000, () -> {
                    final RecyclerListView rows = (RecyclerListView) SaveTest.field(LaunchActivity.getLastFragment(), "listView");
                    AutoLock.pick(LaunchActivity.getLastFragment(), () -> rows.getAdapter().notifyDataSetChanged());
                })
                .then(700, () -> {
                    ((NumberPicker) Proof.find(LaunchActivity.getLastFragment().getVisibleDialog().getWindow().getDecorView(), v -> v instanceof NumberPicker)).setValue(1);
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                })
                .then(800, () -> {
                    final View row = Proof.find(LaunchActivity.getLastFragment().getFragmentView(), v -> v instanceof TextSettingsCell && getString(R.string.AutoLock).contentEquals(((TextSettingsCell) v).getTextView().getText()));
                    final CharSequence said = row == null ? "no row" : ((TextSettingsCell) row).getValueTextView().getText();
                    Proof.that(SharedConfig.autoLockIn == 1 && getString(R.string.NekoLockInstant).contentEquals(said), "the app's own lock can lock at once, and its row says so", SharedConfig.autoLockIn + " " + said);
                    SharedConfig.autoLockIn = 60 * 60;
                    UserConfig.getInstance(account).saveConfig(false);
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .run();
    }

    /** What a backup file gets of it, with no chat left out. */
    private static Object saved(Setting s, int account) throws Exception {
        for (Method m : Setting.class.getDeclaredMethods()) {
            if (!"export".equals(m.getName())) continue;
            m.setAccessible(true);
            return m.getParameterCount() == 1 ? m.invoke(s, account) : m.invoke(s, account, (LongPredicate) chat -> false);
        }
        throw new NoSuchMethodException("export");
    }

    private static boolean isCovered() throws Exception {
        return SaveTest.field(Gate.class, "cover") != null;
    }

    private static void holdDots() throws Exception {
        ((View) SaveTest.field(LaunchActivity.getLastFragmentIncludeMainTabs(), "optionsItem")).performLongClick();
    }

    private static boolean hasMenu() {
        for (View window : WindowInspector.getGlobalWindowViews()) if (Proof.find(window, v -> v instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout) != null) return true;
        return false;
    }
}
