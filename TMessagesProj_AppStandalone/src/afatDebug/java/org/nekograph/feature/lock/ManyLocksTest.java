package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.Check;
import org.nekograph.feature.chatlist.ChatActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Locks of several made-up chats at once. The code is 1234. */
public final class ManyLocksTest {

    private static final long ONE = 880_000_001L, TWO = 880_000_002L, GROUP = -990_003L;
    private static int refreshed = -1;

    private ManyLocksTest() {
    }

    /** The chat list is in front. */
    public static String run(int account, String step) throws Exception {
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        switch (step) {
            // the first lock: the question stays on the screen
            case "ask":
                if (refreshed < 0) Locks.listen(() -> refreshed++);
                Vault.LOCKS.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
                bar(account, page);
                refreshed = 0;
                Check.same("\"Lock chat\" is in the menu of three chats", true, pick(page, R.string.NekoLockChat));
                Check.shows("the first lock is explained", question(page), "|" + getString(R.string.NekoLockAsk) + "|", true);
                Check.same("nothing is locked before the answer", "locked 0 refreshed 0", state(account));
                break;
            // then the removal: the code screen stays
            case "yes":
                Check.same("\"Lock\" is under the question", true, Check.press(page.getVisibleDialog().getWindow().getDecorView(), getString(R.string.NekoLockYes)));
                Check.same("three marks and one refresh", "locked 3 refreshed 1", state(account));
                Check.same("the selection is closed", false, page.getActionBar().isActionModeShowed());
                AndroidUtilities.runOnUIThread(() -> {
                    Check.same("\"Remove lock\" is in the menu of three locked chats", true, pick(page, R.string.NekoLockRemove));
                    Check.same("\"Remove lock\" asks for the code first", "locked 3 refreshed 0", state(account));
                }, 700);
                break;
            case "wrong":
                Check.same("a wrong code leaves the locks", "locked 3 refreshed 0", state(account));
                break;
            case "right":
                Check.same("the code takes all three off with one refresh", "locked 0 refreshed 1", state(account));
                pick(page, R.string.NekoLockChat);
                Check.same("the second lock is not explained again", "", question(page));
                Check.same("three marks again", "locked 3 refreshed 1", state(account));
                for (long id : new long[]{ONE, TWO, GROUP}) guard(account, id, false, false);
                break;
            default:
                return "unknown " + step;
        }
        return step;
    }

    /** Without a question. */
    public static void guard(int account, long dialog, boolean hide, boolean on) {
        final Vault vault = hide ? Vault.HIDDEN : Vault.LOCKS;
        if (!vault.isSet()) vault.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
        vault.mark(account, dialog, on);
        Locks.refresh(account);
    }

    private static String state(int account) {
        int locked = 0;
        for (TLRPC.Dialog d : MessagesController.getInstance(account).getAllDialogs()) if (Locks.isLocked(account, d.id)) locked++;
        final String state = "locked " + locked + " refreshed " + refreshed;
        refreshed = 0;
        return state;
    }

    private static String question(DialogsActivity page) {
        return page.getVisibleDialog() == null ? "" : Check.texts(page.getVisibleDialog().getWindow().getDecorView());
    }

    /** Selects three chats as the list does and clicks this entry of the bar. */
    private static boolean pick(DialogsActivity page, int entry) {
        try {
            final Method select = DialogsActivity.class.getDeclaredMethod("showOrUpdateActionMode", long.class, View.class);
            select.setAccessible(true);
            for (long id : new long[]{ONE, TWO, GROUP}) select.invoke(page, id, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        final ActionBarMenuItem dots = (ActionBarMenuItem) Check.find(page.getActionBar().getActionMode(), getString(R.string.AccDescrMoreOptions));
        return Check.press(dots.getPopupLayout(), getString(entry));
    }

    /** What the bar offers for these chats. */
    private static void bar(int account, DialogsActivity page) {
        Check.same("one chat", "Lock chat", entry(page, ONE));
        Check.same("several chats", "Lock chat", entry(page, ONE, TWO, GROUP));
        Vault.LOCKS.mark(account, ONE, true);
        Check.same("one of them is locked", "Lock chat", entry(page, ONE, TWO));
        Vault.LOCKS.mark(account, TWO, true);
        Check.same("all are locked", "Remove lock", entry(page, ONE, TWO));
        Check.same("a secret chat among them", "nothing", entry(page, ONE, DialogObject.makeEncryptedDialogId(7)));
        Vault.LOCKS.mark(account, ONE, false);
        Vault.LOCKS.mark(account, TWO, false);
    }

    private static String entry(DialogsActivity page, Long... selected) {
        final List<Long> chats = new ArrayList<>(Arrays.asList(selected));
        final ActionBarMenu bar = new ActionBarMenu(page.getParentActivity(), page.getActionBar());
        ChatActions.build(bar, new ArrayList<>(), page.getActionBar(), () -> { });
        ChatActions.update(page, bar, chats, new int[5], null, null, null, null, null, null, null, null, null, null);
        final String seen = Check.texts(((ActionBarMenuItem) Check.find(bar, getString(R.string.AccDescrMoreOptions))).getPopupLayout());
        for (int title : new int[]{R.string.NekoLockChat, R.string.NekoLockRemove}) if (seen.contains("|" + getString(title) + "|")) return getString(title);
        return "nothing";
    }
}
