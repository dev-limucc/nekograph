package org.nekograph;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.TextView;

import org.nekograph.design.glass.CareTest;
import org.nekograph.design.glass.FlowTest;
import org.nekograph.design.glass.MeltTest;
import org.nekograph.feature.account.AccountsTest;
import org.nekograph.feature.ai.SheetTest;
import org.nekograph.feature.bubble.TickTest;
import org.nekograph.feature.chatlist.LastChatTest;
import org.nekograph.feature.chatlist.ListRestTest;
import org.nekograph.feature.chatlist.ListTest;
import org.nekograph.feature.chatmenu.ChatPageTest;
import org.nekograph.feature.chatmenu.ExportTest;
import org.nekograph.feature.chatmenu.MenuTest;
import org.nekograph.feature.download.Files3Test;
import org.nekograph.feature.download.Queue2Test;
import org.nekograph.feature.download.RealTest;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.files.FilesTest;
import org.nekograph.feature.forward.ForwardTest;
import org.nekograph.feature.general.CrashTest;
import org.nekograph.feature.general.GeneralTest;
import org.nekograph.feature.general.LogoTest;
import org.nekograph.feature.general.ProThemeTest;
import org.nekograph.feature.kept.OnceTest;
import org.nekograph.feature.links.LinksTest;
import org.nekograph.feature.lock.CodePageTest;
import org.nekograph.feature.lock.GuardsTest;
import org.nekograph.feature.login.BotChatsTest;
import org.nekograph.feature.login.BotTest;
import org.nekograph.feature.message.MemberTest;
import org.nekograph.feature.notify.NoticesTest;
import org.nekograph.feature.paint.PaintTest;
import org.nekograph.feature.proxy.ProxyTest;
import org.nekograph.feature.select.PickTest;
import org.nekograph.feature.send.RoundTest;
import org.nekograph.feature.send.SendTest;
import org.nekograph.feature.tabs.Tabs15Test;
import org.nekograph.feature.tabs.TabsRestTest;
import org.nekograph.feature.timeline.TimelineTest;
import org.nekograph.settings.BackupTest;
import org.nekograph.settings.Base2Test;
import org.nekograph.settings.BaseTest;
import org.nekograph.settings.StartTest;
import org.nekograph.settings.ThemesTest;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;

import java.lang.reflect.Field;
import java.util.AbstractMap;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/** A test that runs inside the app: steps with pauses, one line in the log for each claim, and a look at what the user sees and what the server is asked. */
public final class Proof {

    public interface Step {
        void run() throws Exception;
    }

    public interface Check {
        boolean holds() throws Exception;
    }

    private static final Class<?>[] SENDS = {TLRPC.TL_messages_sendMessage.class, TLRPC.TL_messages_sendMedia.class, TLMethod_messages_sendMultiMedia.class};
    /** The number of the last request that sends() has named. */
    private static int told;

    private static final class Planned {
        final int pause;
        final Check step;

        Planned(int pause, Check step) {
            this.pause = pause;
            this.step = step;
        }
    }

    /** A step that waits this long counts on a page that stands still. */
    private static final int AGAIN = 200, STILL = 300;

    private final String name;
    private final ArrayDeque<Planned> steps = new ArrayDeque<>();

    public Proof(String name) {
        this.name = name;
    }

    /** pause: milliseconds after the step before */
    public Proof then(int pause, Step step) {
        steps.add(new Planned(pause, () -> {
            step.run();
            return true;
        }));
        return this;
    }

    /** Goes on as soon as it holds, at the latest after so many milliseconds. */
    public Proof until(int longest, Check check) {
        final long[] end = {0};
        steps.add(new Planned(AGAIN, () -> {
            if (end[0] == 0) end[0] = System.currentTimeMillis() + longest;
            return check.holds() || System.currentTimeMillis() > end[0];
        }));
        return this;
    }

    /** A step that fails does not hold up the ones behind it. The last line is for the script. */
    public String run() {
        next();
        return name;
    }

    private void next() {
        final Planned one = steps.peek();
        if (one == null) say(name + " finished");
        else AndroidUtilities.runOnUIThread(() -> {
            if (one.pause < STILL) take(one);
            else still(() -> take(one), 30);
        }, one.pause);
    }

    private void take(Planned one) {
        boolean done = true;
        try {
            done = one.step.holds();
        } catch (Throwable e) {
            say("FAIL " + name + ", " + steps.size() + " steps before its end: " + e + where(e));
        }
        if (done) steps.poll();
        next();
    }

    /** A busy phone may still be at the change of a page, and Telegram opens and closes none then. */
    static void still(Runnable then, int times) {
        final INavigationLayout pages = LaunchActivity.instance == null ? null : LaunchActivity.instance.getActionBarLayout();
        if (times > 0 && pages != null && pages.isTransitionAnimationInProgress()) AndroidUtilities.runOnUIThread(() -> still(then, times - 1), AGAIN);
        else then.run();
    }

    /** The first lines of ours and of Telegram. */
    private static String where(Throwable e) {
        final StringBuilder all = new StringBuilder();
        int n = 0;
        for (StackTraceElement at : e.getStackTrace()) if (at.getClassName().startsWith("org.") && n++ < 5) all.append(" < ").append(at.getFileName()).append(':').append(at.getLineNumber());
        return all.toString();
    }

    /** do = proof, a = which one, n = its part */
    static String of(int account, String what, int n) throws Exception {
        say("proof " + what + " " + n);
        switch (what) {
            case "ask":
                return SendTest.ask(account);
            case "call":
                return SendTest.call(account);
            case "bell":
                return SendTest.bell(account);
            case "camera":
                return SendTest.camera();
            case "hold":
                return SendTest.hold(account);
            case "planned":
                return SendTest.planned(account);
            case "greet":
                return SendTest.greet(account);
            case "load":
                return SendTest.load(account);
            case "round":
                return RoundTest.run();
            case "lines":
                return RoundTest.lines();
            case "bot":
                return BotTest.run();
            case "bots":
                return BotChatsTest.run();
            case "accounts":
                return AccountsTest.run(n);
            case "notices":
                return NoticesTest.run(account);
            case "guards":
                return GuardsTest.run(account);
            case "codepage":
                return CodePageTest.run(account);
            case "crash":
                return n == 0 ? CrashTest.run() : n == 1 ? CrashTest.end() : CrashTest.kept();
            case "ticks":
                return n == 0 ? TickTest.before(account, -990_003L) : TickTest.after(account);
            case "fast":
                return TickTest.fast();
            case "last":
                return n == 0 ? LastChatTest.run(account) : n == 1 ? LastChatTest.lock(account) : LastChatTest.front();
            case "real":
                return RealTest.run(account, n);
            case "queue2":
                return Queue2Test.run(account, n);
            case "files2":
                return FilesTest.run(account, n);
            case "files3":
                return Files3Test.run(account, n);
            case "member":
                return MemberTest.run(account);
            case "menu":
                return MenuTest.run(account, n);
            case "export":
                return ExportTest.run(account);
            case "chatpage":
                return ChatPageTest.run(account, n);
            case "paint":
                return PaintTest.run(n);
            case "invites":
                return LinksTest.invites();
            case "videos":
                return LinksTest.videos();
            case "links":
                return LinksTest.links(account);
            case "once":
                return ForwardTest.once(account);
            case "oncesave":
                return OnceTest.run(account, n);
            case "start":
                return StartTest.run(account, n);
            case "changed":
                return ForwardTest.changed(account);
            case "pick":
                return PickTest.run(account);
            case "timeline":
                return TimelineTest.far(account);
            case "polls":
                return ForwardTest.polls(account);
            case "sheet":
                return ForwardTest.sheet(account);
            case "menus":
                return ForwardTest.menus(account);
            case "chooser":
                return ForwardTest.chooser(account);
            case "every":
                return ForwardTest.every(account);
            case "more":
                return ForwardTest.more(account);
            case "weekly":
                return ForwardTest.weekly(account);
            case "held":
                return ForwardTest.held(account);
            case "ways":
                return ForwardTest.ways(account);
            case "given":
                return ForwardTest.given(account);
            case "webfile":
                return ForwardTest.webfile(account);
            case "viewer":
                return ForwardTest.viewer(account);
            case "proxies":
                return ProxyTest.run();
            case "backup":
                return BackupTest.run(account);
            case "base":
                return BaseTest.run(n);
            case "base2":
                return Base2Test.run(account, n);
            case "themes":
                return ThemesTest.run(n);
            case "general":
                return GeneralTest.run(account, n);
            case "logo":
                return LogoTest.run(account, n);
            case "themes3":
                return ProThemeTest.run(account, n);
            case "list":
                return ListTest.run(account, n);
            case "list3":
                return ListRestTest.run(account, n);
            case "tabs3":
                return TabsRestTest.run(account, n);
            case "tabs15":
                return Tabs15Test.run(account, n);
            case "answer":
                return SheetTest.run(account);
            // n = 1: after a start
            case "ghost":
                return org.nekograph.feature.ghost.GhostMarksTest.run(account, n);
            case "flow":
                return FlowTest.run();
            case "melt":
                return MeltTest.run();
            case "care":
                return CareTest.run(account, n);
        }
        return "unknown " + what;
    }

    public static void say(String text) {
        Log.i("NekoTest", text);
    }

    public static void that(boolean right, String claim, Object now) {
        say(right ? "ok: " + claim : "FAIL " + claim + ": " + now);
    }

    public static ChatActivity chat() {
        return (ChatActivity) LaunchActivity.getLastFragment();
    }

    /** The message with this number in the chat on the screen, null without it. */
    public static ChatMessageCell cell(int id) {
        if (!(LaunchActivity.getLastFragment() instanceof ChatActivity) || chat().getChatListView() == null) return null;
        final ViewGroup list = chat().getChatListView();
        for (int i = 0; i < list.getChildCount(); i++) {
            final ChatMessageCell cell = list.getChildAt(i) instanceof ChatMessageCell ? (ChatMessageCell) list.getChildAt(i) : null;
            if (cell != null && cell.getMessageObject() != null && cell.getMessageObject().getId() == id) return cell;
        }
        return null;
    }

    /** Everything that can be read in it. */
    public static String texts(View view) {
        if (view == null || view.getVisibility() != View.VISIBLE) return "";
        final CharSequence own = view instanceof TextView ? ((TextView) view).getText() : view instanceof SimpleTextView ? ((SimpleTextView) view).getText() : null;
        final StringBuilder all = new StringBuilder(own == null ? "" : own + "|");
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) all.append(texts(((ViewGroup) view).getChildAt(i)));
        return all.toString();
    }

    /** The texts of the dialog over the page in front, nothing without one. */
    public static String dialog() {
        final Dialog dialog = LaunchActivity.getLastFragment().getVisibleDialog();
        return dialog == null || !dialog.isShowing() ? "" : texts(dialog.getWindow().getDecorView());
    }

    /** The texts of the note at the bottom, nothing without one. */
    public static String note() {
        final Bulletin note = Bulletin.getVisibleBulletin();
        return note == null ? "" : texts(note.getLayout());
    }

    /** The texts of every window of the app, also of a menu without focus that uiautomator does not see. */
    public static String screen() {
        final StringBuilder all = new StringBuilder();
        for (View window : WindowInspector.getGlobalWindowViews()) all.append(texts(window));
        return all.toString();
    }

    /** Taps what carries exactly this text, in the newest window that has it. */
    public static boolean tap(String text) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        for (int i = windows.size() - 1; i >= 0; i--) {
            View view = find(windows.get(i), v -> v instanceof TextView && text.contentEquals(((TextView) v).getText()));
            while (view != null && !view.isClickable()) view = view.getParent() instanceof View ? (View) view.getParent() : null;
            if (view != null) return view.performClick();
        }
        return false;
    }

    /** Taps this entry of the menu that is open: a page may have a button with the same name. */
    public static boolean choose(String entry) {
        for (View window : WindowInspector.getGlobalWindowViews()) {
            final View row = find(window, v -> v instanceof ActionBarMenuSubItem && v.isShown() && entry.contentEquals(((ActionBarMenuSubItem) v).getTextView().getText()));
            if (row != null) return row.performClick();
        }
        return false;
    }

    /** Closes the menus that are open, as Back does. */
    public static void closePopup() {
        for (View window : WindowInspector.getGlobalWindowViews()) {
            final View popup = find(window, v -> v instanceof ActionBarPopupWindow.ActionBarPopupWindowLayout);
            if (popup != null) popup.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
        }
    }

    /** Holds what carries exactly this text, in the newest window that has it. */
    public static boolean hold(String text) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        for (int i = windows.size() - 1; i >= 0; i--) {
            View view = find(windows.get(i), v -> v instanceof TextView && text.contentEquals(((TextView) v).getText()));
            while (view != null && !view.isLongClickable()) view = view.getParent() instanceof View ? (View) view.getParent() : null;
            if (view != null) return view.performLongClick();
        }
        return false;
    }

    /** Taps the row with exactly this text, in a list of the page in front. */
    public static boolean row(String text) {
        return row(LaunchActivity.getLastFragment().getFragmentView(), text);
    }

    private static boolean row(View in, String text) {
        if (in instanceof RecyclerListView) {
            final RecyclerListView list = (RecyclerListView) in;
            for (int i = 0; i < list.getChildCount(); i++) {
                final View row = list.getChildAt(i);
                if (org.nekograph.Check.find(row, text) == null) continue;
                list.clickItem(row, list.getChildAdapterPosition(row));
                return true;
            }
        }
        for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) if (row(((ViewGroup) in).getChildAt(i), text)) return true;
        return false;
    }

    /** Opens a page at once, without its movement. */
    public static void show(BaseFragment page) {
        LaunchActivity.getLastFragment().presentFragment(page, false, true);
    }

    /** All that the page in front has, also rows of its list that are not on the screen yet. */
    public static String page() {
        return org.nekograph.Check.texts(LaunchActivity.getLastFragment().getFragmentView());
    }

    /** Writes into the text field of the newest window. @return what stood there before */
    public static String write(String text) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        final EditText field = (EditText) find(windows.get(windows.size() - 1), v -> v instanceof EditText);
        final String before = field.getText().toString();
        field.setText(text);
        return before;
    }

    /** What a screen reader would call so, in the newest window that has it. */
    public static View called(int name) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        for (int i = windows.size() - 1; i >= 0; i--) {
            final View view = find(windows.get(i), v -> getString(name).contentEquals(String.valueOf(v.getContentDescription())));
            if (view != null) return view;
        }
        return null;
    }

    /** The first that is wanted, and that is not hidden. */
    public static View find(View in, Predicate<View> wanted) {
        if (in.getVisibility() != View.VISIBLE) return null;
        if (wanted.test(in)) return in;
        for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) {
            final View found = find(((ViewGroup) in).getChildAt(i), wanted);
            if (found != null) return found;
        }
        return null;
    }

    /** Presses a button of that dialog, for example AlertDialog.BUTTON_POSITIVE. */
    public static void press(int button) {
        ((AlertDialog) LaunchActivity.getLastFragment().getVisibleDialog()).getButton(button).performClick();
    }

    public static void put(Object of, String name, Object value) throws Exception {
        for (Class<?> c = of.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (!f.getName().equals(name)) continue;
                f.setAccessible(true);
                f.set(of, value);
                return;
            }
        }
        throw new NoSuchFieldException(name);
    }

    /** The newest request of this kind that waits for its answer, by its number; null without one. Without a login no request leaves the phone. */
    public static <T extends TLObject> Map.Entry<Integer, T> asked(int account, Class<T> kind) throws Exception {
        Map.Entry<Integer, T> newest = null;
        for (Map.Entry<Integer, Object> e : waiting(account).entrySet()) {
            final T request = SaveTest.caught(e.getValue(), kind);
            if (request != null && (newest == null || e.getKey() > newest.getKey())) newest = new AbstractMap.SimpleEntry<>(e.getKey(), request);
        }
        return newest;
    }

    /** What was sent since the last call, in its order; a phone build writes no request into its log. */
    public static String sends(int account) throws Exception {
        final StringBuilder names = new StringBuilder("sends ");
        for (Map.Entry<Integer, Object> e : new TreeMap<>(waiting(account)).entrySet()) {
            if (e.getKey() <= told) continue;
            told = e.getKey();
            for (Class<?> kind : SENDS) if (SaveTest.caught(e.getValue(), kind) != null) names.append(kind.getName().replaceFirst(".*_messages_send", "")).append(' ');
        }
        return names.toString();
    }

    /** The server refuses the newest request of this kind. */
    public static void refuse(int account, Class<? extends TLObject> kind, int code, String error) throws Exception {
        ConnectionsManager.onRequestComplete(account, asked(account, kind).getKey(), 0, code, error, 0, 0, 0, 0);
    }

    /** The server answers the newest request of this kind. */
    public static void answer(int account, Class<? extends TLObject> kind, TLObject answer) throws Exception {
        final RequestDelegate waits = SaveTest.caught(waiting(account).remove(asked(account, kind).getKey()), RequestDelegate.class);
        Utilities.stageQueue.postRunnable(() -> waits.run(answer, null));
    }

    /** Forgets every request of this kind that waits. */
    public static void forget(int account, Class<? extends TLObject> kind) throws Exception {
        for (Map.Entry<Integer, Object> e : waiting(account).entrySet()) if (SaveTest.caught(e.getValue(), kind) != null) waiting(account).remove(e.getKey());
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Object> waiting(int account) throws Exception {
        return (Map<Integer, Object>) SaveTest.field(ConnectionsManager.getInstance(account), "requestCallbacks");
    }
}
