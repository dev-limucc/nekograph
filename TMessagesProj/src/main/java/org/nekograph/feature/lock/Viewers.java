package org.nekograph.feature.lock;

import android.app.Dialog;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.BottomSheetTabs;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ArticleViewer;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EmbedBottomSheet;
import org.telegram.ui.Components.voip.RtmpStreamPipContent;
import org.telegram.ui.GroupCallActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.SecretMediaViewer;
import org.telegram.ui.Stories.LivePlayer;
import org.telegram.ui.Stories.LiveStoryPipContent;
import org.telegram.ui.Stories.StoryViewer;
import org.telegram.ui.Stories.recorder.StoryRecorder;
import org.telegram.ui.bots.BotWebViewSheet;
import org.telegram.ui.bots.WebViewRequestProps;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;

/**
 * Photos, videos, articles, stories, mini apps and group calls are shown in windows over the pages and over the question for a code, so they have to be closed by themselves.
 * Which ones is a test for an account and a chat.
 */
public final class Viewers {

    /** Sheets, questions and menus that were shown. What a page shows as its dialog goes with it, the others would stay over what comes next. */
    private static final Set<Dialog> opened = Collections.newSetFromMap(new WeakHashMap<>());

    private Viewers() {
    }

    public static void opened(Dialog window) {
        opened.add(window);
    }

    /** Nothing of it may stand in a window over other apps or over the lock screen. */
    public static boolean staysInside(MessageObject m) {
        return m != null && staysInside(m.currentAccount, m.getDialogId());
    }

    /** The chat is guarded or belongs to a hidden account: nothing of it goes out of the app by itself. */
    public static boolean staysInside(int account, long dialog) {
        return Locks.isGuarded(account, dialog) || HiddenAccounts.isHidden(account);
    }

    public static boolean staysInside(VoIPService call) {
        return is(call, Viewers::staysInside);
    }

    /** The app was left; guarded: with something guarded open under the viewers. */
    static void left(boolean guarded) {
        if (guarded || showsGuarded()) close();
        else closeSmall(Viewers::staysInside);
        closeWindows(Locks::isGuarded);
        closePanels(Locks::isGuarded);
    }

    /** The hidden section was closed, or a chat was hidden. */
    static void closeUnseen() {
        closeSmall(LockLists::isUnseen);
        closeWindows(LockLists::isUnseen);
        closePanels(LockLists::isUnseen);
    }

    private static boolean showsGuarded() {
        return PhotoViewer.hasInstance() && PhotoViewer.getInstance().isVisible() && isGuarded(PhotoViewer.getInstance().getCurrentMessageObject())
                || SecretMediaViewer.hasInstance() && SecretMediaViewer.getInstance().isVisible() && isGuarded(SecretMediaViewer.getInstance().getCurrentMessageObject());
    }

    private static boolean isGuarded(MessageObject m) {
        return m != null && Locks.isGuarded(m.currentAccount, m.getDialogId());
    }

    /** What Telegram closes for its passcode, and the stories. Closing fades and is refused while a viewer still opens, so then the window is taken away. */
    static void close() {
        if (SecretMediaViewer.hasInstance() && SecretMediaViewer.getInstance().isVisible()) {
            final SecretMediaViewer viewer = SecretMediaViewer.getInstance();
            viewer.closePhoto(false, false);
            if (viewer.isVisible()) viewer.destroyPhotoViewer();
        }
        closePhoto();
        for (ArticleViewer one : new ArrayList<>(ArticleViewer.activeSheets)) one.sheet.dismissInstant();
        // a video of a website does not know its chat
        if (EmbedBottomSheet.getInstance() != null) EmbedBottomSheet.getInstance().destroy();
        final List<StoryViewer> stories = new ArrayList<>(StoryViewer.globalInstances);
        stories.removeIf(LiveStoryPipContent::nekoHolds);
        StoryViewer.globalInstances.removeAll(stories);
        for (StoryViewer one : stories) one.close(false);
        StoryRecorder.destroyInstance();
        closeSmall(Viewers::staysInside);
        closeOpened();
    }

    /** But not the dialogs of the pages, the sheets that pages are in, and a call. */
    private static void closeOpened() {
        final List<Dialog> kept = new ArrayList<>();
        for (BaseFragment page : Gate.pages()) {
            kept.add(page.getVisibleDialog());
            if (page.getParentLayout().isSheet()) kept.add(page.getParentLayout().getBottomSheet());
        }
        for (Dialog one : new ArrayList<>(opened)) {
            if (kept.contains(one) || one instanceof GroupCallActivity) continue;
            opened.remove(one);
            // the windows of an activity that is gone went with it
            if (!AndroidUtilities.isSafeToShow(one.getContext())) continue;
            if (one instanceof BottomSheet) ((BottomSheet) one).skipDismissAnimation();
            one.dismiss();
        }
    }

    /** But not what goes on in the small window of Android. */
    static void closePhoto() {
        if (!PhotoViewer.hasInstance() || !PhotoViewer.getInstance().isVisible() || PhotoViewer.getInstance().nekoIsSmall()) return;
        final PhotoViewer viewer = PhotoViewer.getInstance();
        viewer.closePhoto(false, true);
        if (viewer.isVisible()) viewer.destroyPhotoViewer();
    }

    /** Videos, live stories and streams in a small window, of the app or over other apps. */
    private static void closeSmall(BiPredicate<Integer, Long> unwanted) {
        final PhotoViewer small = PhotoViewer.getPipInstance();
        if (small != null && is(small.getCurrentMessageObject(), unwanted)) small.destroyPhotoViewer();
        final MessageObject playing = MediaController.getInstance().getPlayingMessageObject();
        if (playing != null && playing.isRoundVideo() && is(playing, unwanted)) MediaController.getInstance().cleanupPlayer(true, true);
        final LivePlayer live = LiveStoryPipContent.nekoSmall();
        if (live != null && unwanted.test(live.currentAccount, live.dialogId)) LiveStoryPipContent.closeFloating();
        if (is(VoIPService.getSharedInstance(), unwanted)) RtmpStreamPipContent.nekoCloseFloating();
    }

    /** The windows of a group call, which goes on without them, and of mini apps, also of those that were made small: their row would go on naming the bot. */
    private static void closeWindows(BiPredicate<Integer, Long> unwanted) {
        Caller.closePages(unwanted);
        for (BotWebViewSheet one : new ArrayList<>(BotWebViewSheet.activeSheets)) if (is(one.nekoProps(), unwanted)) close(one);
        final BottomSheetTabs row = LaunchActivity.instance == null ? null : LaunchActivity.instance.getBottomSheetTabs();
        for (int a = 0; row != null && a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            for (BottomSheetTabs.WebTabData one : new ArrayList<>(row.getTabs(a))) if (is(one.props, unwanted)) row.removeTab(a, one, true);
        }
    }

    /** What is forwarded from one of these to another chat, or answered there. */
    private static void closePanels(BiPredicate<Integer, Long> unwanted) {
        for (BaseFragment page : Gate.pages()) if (page instanceof ChatActivity) ((ChatActivity) page).nekoClosePanel(id -> unwanted.test(page.getCurrentAccount(), id));
    }

    private static boolean is(MessageObject m, BiPredicate<Integer, Long> unwanted) {
        return m != null && unwanted.test(m.currentAccount, m.getDialogId());
    }

    /** A call of several people has no chat. */
    private static boolean is(VoIPService call, BiPredicate<Integer, Long> unwanted) {
        return call != null && unwanted.test(call.getAccount(), call.getChat() == null ? 0 : -call.getChat().id);
    }

    /** A mini app of this bot, or opened in this chat; of a group it knows only the number. */
    private static boolean is(WebViewRequestProps app, BiPredicate<Integer, Long> unwanted) {
        return app != null && (unwanted.test(app.currentAccount, app.botId) || unwanted.test(app.currentAccount, app.peerId) || unwanted.test(app.currentAccount, -app.peerId));
    }

    /** Pages in sheets stay when Telegram goes to another account; those of a hidden one may not. */
    static void closeSheets() {
        if (LaunchActivity.instance == null) return;
        for (INavigationLayout window : new ArrayList<>(LaunchActivity.instance.sheetFragmentsStack)) {
            final BaseFragment page = window.getLastFragment();
            if (page == null || !HiddenAccounts.isHidden(page.getCurrentAccount())) continue;
            final BottomSheet sheet = window.getBottomSheet();
            sheet.dismiss();
            sheet.dismissInternal(); // without the animation
        }
    }

    /** Mini apps go on when the app is left, but not when their account closes. */
    static void closeApps() {
        for (BotWebViewSheet one : new ArrayList<>(BotWebViewSheet.activeSheets)) close(one);
    }

    private static void close(BotWebViewSheet app) {
        app.dismiss(null);
        app.release();
    }
}
