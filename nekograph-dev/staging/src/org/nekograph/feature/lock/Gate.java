package org.nekograph.feature.lock;

import android.app.Activity;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.feature.ai.AiChatPage;
import org.nekograph.feature.chatmenu.ChatSettingsPage;
import org.nekograph.feature.files.FilesPage;
import org.nekograph.feature.people.PersonEventsPage;
import org.nekograph.feature.stats.StatsPage;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ForegroundDetector;
import org.telegram.ui.Components.JoinCallAlert;
import org.telegram.ui.Components.MediaActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.TopicsFragment;
import org.telegram.ui.ViewPagerActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Stands before the pages of locked and hidden chats and before the hidden section, and closes them when the app is left.
 * A page has a place: the chat it is of, or the place it was opened from. All of it runs on the UI thread, only {@link #isInside} is asked from others too.
 */
public final class Gate {

    /** Milliseconds the app may be away, in an app that it opened for a photo or a file and anywhere else. */
    private static final long PICKING = 300_000, AWAY = 60_000;

    /** The places that are no chat, where its id is meant: the open hidden section and the settings of the vaults. */
    private static final long SECTION = Long.MIN_VALUE, LOCKS = SECTION + 1, HIDDEN = SECTION + 2, ACCOUNTS = SECTION + 3;

    /** Pages that were let in, and their places. A chat stays open for its other pages as long as one of them is here. */
    private static final Map<BaseFragment, Long> inside = Collections.synchronizedMap(new IdentityHashMap<>());
    /** The places of pages that are of no chat themselves; kept from the first time on, because the pages under them may go. */
    private static final Map<BaseFragment, Long> from = new WeakHashMap<>();
    private static Cover cover;
    /** The page under the cover; null when the cover asks for the hidden section. */
    private static BaseFragment covered;
    /** Away: from leaving the app until it is back. A small window of Android may go on with a video or a call then. */
    private static boolean watching, picking, away;
    private static long leftAt;
    /** The chat whose code was given for something that opens right now. */
    private static long given;

    private Gate() {
    }

    /** A code is being asked for, over whatever page there is. */
    public static boolean asks() {
        return cover != null;
    }

    static boolean isUp(Cover one) {
        return cover == one;
    }

    // pages

    public static void resumed(BaseFragment page) {
        watch();
        CodeField.hide();
        guard(page);
        guardOthers();
        RecentsCard.update();
    }

    /** The last pages of the other windows: sheets come back without being resumed, and on a tablet another page may have the cover first. */
    private static void guardOthers() {
        if (!ApplicationLoader.mainInterfacePaused) guardLast();
    }

    private static void guardLast() {
        for (INavigationLayout window : windows()) {
            if (cover != null && !isGone(covered)) return;
            guard(window.getLastFragment());
        }
    }

    private static void guard(BaseFragment page) {
        if (HiddenAccounts.isSealed(page.getCurrentAccount())) {
            // reached by a notification, a link or a shortcut; one cover for all its pages
            if (cover != null && covered == null && cover.asksFor(Vault.ACCOUNTS)) cover.resume();
            else {
                final Activity window = page.getParentActivity();
                ask(window, Vault.ACCOUNTS, HiddenAccounts::open, () -> leaveAccount(window));
            }
            return;
        }
        final long place = place(page);
        final Vault vault = asks(page);
        if (vault == null) {
            if (place != 0) inside.put(page, place);
            // a notification or a link opened it over the page that waits for its code
            if (covered != null && isUnder(covered, page)) drop();
        } else if (cover != null && covered == page) {
            cover.resume();
        } else {
            drop();
            Viewers.closePhoto(); // the answer of a camera or a file picker may have opened it just now
            covered = page;
            cover = Cover.show(page.getParentActivity(), vault, () -> enter(page, vault), () -> leave(page, vault));
        }
    }

    private static void enter(BaseFragment page, Vault vault) {
        final int account = page.getCurrentAccount();
        inside.put(page, place(page));
        forget();
        // this page or one under it was filled while the section was open
        if (vault == Vault.HIDDEN && isOfSection(page) && !Locks.isOpen(account)) Locks.open(account);
        if (page instanceof ChatActivity) ((ChatActivity) page).updateMessagesVisiblePart(false);
        guardOthers();
    }

    /** A chat bubble is a window of its own and shows an account that need not be in use, so it is closed. */
    private static void leaveAccount(Activity window) {
        if (window == LaunchActivity.instance) {
            HiddenAccounts.leave();
            return;
        }
        window.finish();
        drop();
    }

    /** With the page goes what would ask for the same code next. */
    private static void leave(BaseFragment page, Vault vault) {
        close(page, vault);
        for (INavigationLayout window : windows()) if (asks(window.getLastFragment()) == vault) close(window.getLastFragment(), vault);
        guardOthers();
    }

    /** The page and those right under it that wait for the same code. The cover goes when the page is gone, so a page that cannot close now is not shown. */
    private static void close(BaseFragment page, Vault vault) {
        final INavigationLayout window = page.getParentLayout();
        final List<BaseFragment> pages = new ArrayList<>(window.getFragmentStack());
        final int place = pages.indexOf(page);
        int first = place;
        while (first > 0 && asks(pages.get(first - 1)) == vault) first--;
        if (first == 0 && window.isSheet()) {
            covered = page;
            window.getBottomSheet().dismiss();
            return;
        }
        for (int i = Math.max(first, 0); i < place; i++) pages.get(i).removeSelfFromStack(true);
        if (page.isInPreviewMode()) page.finishFragment();
        else page.finishFragment(false);
    }

    /** Another page came over this one. When the app itself pauses, the cover stays. */
    public static void paused(BaseFragment page) {
        if (covered == page && !ApplicationLoader.mainInterfacePaused) drop();
    }

    public static void destroyed(BaseFragment page) {
        inside.keySet().removeIf(one -> one == page || isGone(one));
        if (covered == page || isGone(covered)) drop();
        RecentsCard.update();
    }

    /** Of a sheet that goes only the page is told that it was made for, and another one may have taken its place. */
    private static boolean isGone(BaseFragment page) {
        final INavigationLayout window = page == null ? null : page.getParentLayout();
        return window != null && window.isSheet() && !windows().contains(window);
    }

    /** A page of this chat that opens together with something that {@link #holds} let through. */
    public static BaseFragment let(BaseFragment page, long dialog) {
        inside.put(page, dialog);
        return page;
    }

    /** Something of this chat that is no page is about to open: its call or its mini app. True: it needs the code first, and opens after it. */
    public static boolean holds(int account, long dialog, Runnable open) {
        final Vault vault = dialog == given ? null : needed(account, dialog);
        if (vault == null || !vault.isSet() || isInside(account, dialog) || LaunchActivity.instance == null) return false;
        ask(LaunchActivity.instance, vault, () -> {
            // the page of this chat may be waiting under the question
            for (INavigationLayout window : windows()) {
                final BaseFragment page = window.getLastFragment();
                if (page.getCurrentAccount() == account && place(page) == dialog) inside.put(page, dialog);
            }
            given = dialog;
            open.run();
            given = 0;
        });
        return true;
    }

    public static void open(int account, long dialog, Runnable open) {
        if (!holds(account, dialog, open)) open.run();
    }

    /** Nothing of this page may count as read yet. */
    public static boolean isCovered(BaseFragment page) {
        return covered == page;
    }

    /** The user is in this chat, so its code was given. */
    static boolean isInside(int account, long dialog) {
        final long place = shared(account, dialog);
        synchronized (inside) {
            for (Map.Entry<BaseFragment, Long> one : inside.entrySet()) if (one.getKey().getCurrentAccount() == account && shared(account, one.getValue()) == place) return true;
        }
        return false;
    }

    /** A person and the secret chats with him are hidden together, so the code of one is enough for all of them. */
    private static long shared(int account, long dialog) {
        final long other = LockLists.namesake(account, dialog);
        return Locks.isHidden(account, other) && !Locks.isLocked(account, other) && !Locks.isLocked(account, dialog) ? other : dialog;
    }

    /** A page of a locked or hidden chat, or the settings of one of the vaults, is open or lies under the cover. */
    static boolean isGuarded() {
        if (covered != null) return true;
        synchronized (inside) {
            for (Map.Entry<BaseFragment, Long> one : inside.entrySet()) if (isGuarded(one.getKey().getCurrentAccount(), one.getValue())) return true;
        }
        return false;
    }

    private static boolean isGuarded(int account, long place) {
        final Vault vault = vault(place);
        return vault != null ? vault.isSet() : Locks.isGuarded(account, place);
    }

    /** The vault whose code this page waits for; null: it may be seen. */
    private static Vault asks(BaseFragment page) {
        final int account = page.getCurrentAccount();
        final long place = place(page);
        final Vault vault = needed(account, place);
        return vault == null || !vault.isSet() || inside.containsKey(page) || isInside(account, place) ? null : vault;
    }

    private static Vault needed(int account, long place) {
        if (place == LOCKS || Locks.isLocked(account, place)) return Vault.LOCKS;
        if (place == HIDDEN || place == ACCOUNTS) return vault(place);
        final boolean closed = place == SECTION ? !Locks.isOpen(account) : Locks.sealed(account, place);
        return closed && !LockSettings.noCode.on() ? Vault.HIDDEN : null;
    }

    /** What guards a place that is no chat. */
    private static Vault vault(long place) {
        return place == LOCKS ? Vault.LOCKS : place == HIDDEN || place == SECTION ? Vault.HIDDEN : place == ACCOUNTS ? Vault.ACCOUNTS : null;
    }

    // places

    private static long place(BaseFragment page) {
        final long own = own(page);
        if (own != 0) return own;
        Long place = from.get(page);
        if (place == null) from.put(page, place = origin(page));
        return place;
    }

    /** The place of the page under this one. A notification or a link may open a page over one that waits for its code; the two have nothing to do with each other. */
    private static long origin(BaseFragment page) {
        final BaseFragment below = below(page);
        if (below == null) return 0;
        final long place = place(below);
        // the answer to something that was asked for there may come late
        final boolean late = covered == below && !ApplicationLoader.mainInterfacePaused || away;
        return late || isInside(below.getCurrentAccount(), place) ? place : 0;
    }

    private static boolean isOfSection(BaseFragment page) {
        for (BaseFragment one = page; one != null; one = below(one)) if (place(one) == SECTION) return true;
        return false;
    }

    /** Pages of no chat that are open while the section closes may show hidden ones. They belong to it from now on, and stay until the app is left. */
    private static void keep() {
        for (BaseFragment page : pages()) {
            final int account = page.getCurrentAccount();
            final boolean list = below(page) == null || page instanceof DialogsActivity && ((DialogsActivity) page).isMainDialogList();
            if (list || !Locks.isOpen(account) || own(page) != 0 || isGuarded(account, place(page))) continue;
            from.put(page, SECTION);
            inside.put(page, SECTION);
        }
    }

    /** The user closes the hidden section, or another account is in use now; then a sheet of the old one may stay. */
    public static void closeSection() {
        keep();
        Locks.close();
    }

    private static long own(BaseFragment page) {
        if (page instanceof ChatActivity) return titled(page, ((ChatActivity) page).getDialogId(), ((ChatActivity) page).getSavedDialogId());
        if (page instanceof ProfileActivity) {
            final ProfileActivity profile = (ProfileActivity) page;
            // the user's own profile is a tab and not the chat "Saved Messages"
            return !profile.saved && profile.getDialogId() == profile.getUserConfig().getClientUserId() ? 0 : profile.getDialogId();
        }
        if (page instanceof TopicsFragment) return ((TopicsFragment) page).getDialogId();
        if (page instanceof MediaActivity) return titled(page, ((MediaActivity) page).getDialogId(), page.getArguments().getLong("topic_id"));
        if (page instanceof PersonEventsPage) return ((PersonEventsPage) page).getPerson();
        if (page instanceof StatsPage) return ((StatsPage) page).getDialogId();
        if (page instanceof ChatSettingsPage) return ((ChatSettingsPage) page).getDialogId();
        if (page instanceof AiChatPage) return ((AiChatPage) page).getDialogId();
        if (page instanceof FilesPage) return ((FilesPage) page).getDialogId();
        if (!(page instanceof NekoSettingsActivity)) return 0;
        final NekoSettingsActivity settings = (NekoSettingsActivity) page;
        return settings.shows(LockSettings.LOCKS) ? LOCKS : settings.shows(LockSettings.HIDDEN) ? HIDDEN : settings.shows(LockSettings.ACCOUNTS) ? ACCOUNTS : 0;
    }

    /** A page of "Saved Messages" with what was saved from one chat has the name of that chat. */
    private static long titled(BaseFragment page, long dialog, long topic) {
        return dialog == page.getUserConfig().getClientUserId() && Locks.isHidden(page.getCurrentAccount(), topic) ? topic : dialog;
    }

    /** The page this one was opened from: the one under it, a forum beside the list there, or the last page of the window under its own. Null for the lowest page and for the parts of a page. */
    private static BaseFragment below(BaseFragment page) {
        final INavigationLayout own = page.getParentLayout();
        final int place = own == null ? -1 : own.getFragmentStack().indexOf(page);
        BaseFragment below = place > 0 ? own.getFragmentStack().get(place - 1) : null;
        if (place == 0) for (INavigationLayout window : windows()) {
            if (window == own) break;
            below = window.getLastFragment();
        }
        final BaseFragment list = below instanceof ViewPagerActivity ? ((ViewPagerActivity) below).getCurrentVisibleFragment() : below;
        if (!(list instanceof DialogsActivity) || ((DialogsActivity) list).rightSlidingDialogContainer == null) return below;
        final BaseFragment forum = ((DialogsActivity) list).rightSlidingDialogContainer.getFragment();
        return forum == null ? below : forum;
    }

    private static boolean isUnder(BaseFragment page, BaseFragment top) {
        final List<BaseFragment> pages = top.getParentLayout() == null ? Collections.emptyList() : top.getParentLayout().getFragmentStack();
        return pages.contains(page) && pages.indexOf(page) < pages.indexOf(top);
    }

    /** What holds pages, from the lowest to the highest: the main window, the two others of a tablet, sheets. */
    private static List<INavigationLayout> windows() {
        final List<INavigationLayout> all = new ArrayList<>();
        final LaunchActivity app = LaunchActivity.instance;
        if (app == null) return all;
        all.add(app.actionBarLayout);
        all.add(app.rightActionBarLayout);
        all.add(app.getLayersActionBarLayout());
        all.addAll(app.sheetFragmentsStack);
        all.removeIf(window -> window == null || window.getFragmentStack().isEmpty());
        return all;
    }

    static List<BaseFragment> pages() {
        final List<BaseFragment> all = new ArrayList<>();
        for (INavigationLayout window : windows()) all.addAll(window.getFragmentStack());
        return all;
    }

    // the hidden section

    /** The places that can open the hidden section; only the chosen one does. */
    public static void gestures(BaseFragment list, View button, View search) {
        button.setOnLongClickListener(v -> gesture(list, LockSettings.BUTTON));
        search.setOnLongClickListener(v -> !v.isFocused() && gesture(list, LockSettings.SEARCH));
        list.getActionBar().setOnLongClickListener(v -> gesture(list, LockSettings.BAR));
    }

    /** The chosen one: a hold on it opens the hidden section, or closes it. */
    public static boolean isPlace(int place) {
        return Vault.HIDDEN.isSet() && LockSettings.place() == place;
    }

    /** @return whether this place opens the hidden section */
    public static boolean gesture(BaseFragment list, int place) {
        if (!isPlace(place)) return false;
        final int account = list.getCurrentAccount();
        if (Locks.isOpen(account)) {
            closeSection();
        } else if (LockSettings.noCode.on()) {
            Locks.open(account);
        } else {
            final Runnable open = () -> Locks.open(account), screen = () -> ask(list.getParentActivity(), Vault.HIDDEN, open);
            if (CodeField.fits(list)) CodeField.show(list, Vault.HIDDEN, open, screen);
            else screen.run();
        }
        return true;
    }

    /** Asks for a code; Back only takes the question away. */
    static void ask(Activity activity, Vault vault, Runnable accepted) {
        ask(activity, vault, accepted, () -> { });
    }

    private static void ask(Activity activity, Vault vault, Runnable accepted, Runnable leave) {
        drop();
        cover = Cover.show(activity, vault, () -> {
            forget();
            accepted.run();
            // it may have taken the place of the question for a page
            guardOthers();
        }, () -> {
            leave.run();
            if (cover == null) return;
            if (HiddenAccounts.isSealed(UserConfig.selectedAccount)) {
                // all that are left are hidden
                activity.moveTaskToBack(true);
                return;
            }
            cover.fade();
            forget();
            guardOthers();
        });
    }

    /** Back in the chat list leaves the question for the code or the hidden section first. */
    public static boolean back(BaseFragment list, boolean invoked) {
        if (CodeField.isUp()) {
            if (invoked) CodeField.hide();
            return true;
        }
        if (!Locks.isOpen(list.getCurrentAccount())) return false;
        if (invoked) closeSection();
        return true;
    }

    // the cover

    private static void drop() {
        final Cover old = cover;
        CodeField.hide();
        forget();
        if (old != null) old.drop();
    }

    private static void forget() {
        cover = null;
        covered = null;
    }

    // leaving the app

    private static void watch() {
        if (watching) return;
        watching = true;
        ForegroundDetector.getInstance().addListener(new ForegroundDetector.Listener() {
            @Override
            public void onBecameForeground() {
                // the screen was off, and there is only the small window again
                if (LaunchActivity.instance != null && AndroidUtilities.isInPictureInPictureMode(LaunchActivity.instance)) return;
                returned(SystemClock.elapsedRealtime() - leftAt);
            }

            @Override
            public void onBecameBackground() {
                left();
            }
        });
        NotificationCenter.getGlobalInstance().addObserver((id, account, args) -> {
            if (picking && !ApplicationLoader.isScreenOn) closeAll();
        }, NotificationCenter.screenStateChanged);
    }

    private static void left() {
        if (!away) leftAt = SystemClock.elapsedRealtime();
        away = true;
        if (!picking || !ApplicationLoader.isScreenOn) closeAll();
    }

    /** The app is only a small window with a video or a call now, which for Android is not the background; or it is whole again. A window that was closed has left already. */
    public static void shrunk(boolean small) {
        if (small) {
            left();
        } else if (away && !ForegroundDetector.getInstance().isBackground()) {
            returned(SystemClock.elapsedRealtime() - leftAt);
            // the pages are on screen before they are resumed
            guardLast();
        }
    }

    /** Another app was opened for a photo or a file, so leaving is not leaving. False: this app is in front again. */
    public static void expect(boolean answer) {
        picking = answer;
    }

    static void returned(long after) {
        final boolean picked = picking;
        picking = away = false;
        if (after <= (picked ? PICKING : AWAY)) return;
        if (picked) closeAll();
        HiddenAccounts.returned();
    }

    private static void closeAll() {
        final boolean open = Locks.isOpen();
        picking = false;
        Viewers.left(open || isGuarded());
        keep();
        inside.clear();
        drop();
        Locks.close();
        if (open) for (INavigationLayout window : windows()) still(window.getView());
        else if (Vault.HIDDEN.isSet()) nameSenders();
        HiddenAccounts.inBackground();
    }

    /** The open chats and the calls ask anew as whom the user may write and speak there, which may be a hidden channel. */
    static void nameSenders() {
        JoinCallAlert.resetCache();
        for (BaseFragment page : pages()) {
            if (page instanceof ChatActivity) page.getNotificationCenter().postNotificationName(NotificationCenter.updateDefaultSendAsPeer, ((ChatActivity) page).getDialogId(), null);
        }
    }

    /** Nobody sees the lists change now. After the return an animation would show once more what has gone from them, so they do this change without one. */
    private static void still(View view) {
        final RecyclerView list = view instanceof RecyclerView && ((RecyclerView) view).hasPendingAdapterUpdates() ? (RecyclerView) view : null;
        final RecyclerView.ItemAnimator animator = list == null ? null : list.getItemAnimator();
        if (animator != null) {
            list.setItemAnimator(null);
            AndroidUtilities.doOnLayout(list, () -> {
                if (list.getItemAnimator() == null) list.setItemAnimator(animator);
            });
        }
        final ViewGroup group = view instanceof ViewGroup ? (ViewGroup) view : null;
        for (int i = 0; group != null && i < group.getChildCount(); i++) still(group.getChildAt(i));
    }
}
