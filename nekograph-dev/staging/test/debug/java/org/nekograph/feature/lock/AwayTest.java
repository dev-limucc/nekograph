package org.nekograph.feature.lock;

import android.app.PictureInPictureParams;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.RemoteViewsService;

import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;

import org.nekograph.TestReceiver;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.ai.AiChatPage;
import org.nekograph.feature.ai.AiChatsTest;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.files.FilesPage;
import org.nekograph.feature.kept.ProtectedTest;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatsWidgetService;
import org.telegram.messenger.ContactsWidgetService;
import org.telegram.messenger.FeedWidgetService;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.voip.VoIPGroupNotification;
import org.telegram.messenger.voip.VoIPPreNotificationService;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_iv;
import org.telegram.tgnet.tl.TL_phone;
import org.telegram.tgnet.tl.TL_update;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ArticleViewer;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.NotificationsCustomSettingsActivity;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.SecretMediaViewer;
import org.telegram.ui.Stories.StoryViewer;
import org.telegram.ui.WearAuthSheet;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** What is still open when the app was left and when it is back, and everything that a hidden account has to stay out of. */
public final class AwayTest {

    private static final long PERSON = 880000001L;
    private static final int WIDGET = 990001;
    /** What the calls did; they take a moment. */
    private static String rang = "";
    /** Something beside the pages was let through. */
    private static boolean held;

    private AwayTest() {
    }

    /** steps = name:number, with commas between them; the answers of all of them. */
    public static String run(String steps) throws Exception {
        final StringBuilder said = new StringBuilder("away:");
        for (String step : steps.split(",")) {
            final String[] parts = step.split(":");
            said.append(' ').append(step(parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 0));
        }
        return said.toString();
    }

    private static String step(String what, int n) throws Exception {
        final LaunchActivity activity = LaunchActivity.instance;
        switch (what) {
            case "state":
                return state(activity);
            // one code for all three, and nothing in the settings allows screenshots
            case "codes":
                for (Vault vault : new Vault[]{Vault.LOCKS, Vault.HIDDEN, Vault.ACCOUNTS}) vault.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
                SharedConfig.allowScreenCapture = false;
                break;
            case "section":
                if (n == 1) Locks.open(UserConfig.selectedAccount);
                else Locks.close();
                break;
            case "ask":
                Gate.ask(activity, Vault.HIDDEN, () -> Locks.open(UserConfig.selectedAccount));
                break;
            case "view":
                view(activity, LaunchActivity.getSafeLastFragment(), UserConfig.selectedAccount);
                break;
            case "page":
                LaunchActivity.getLastFragment().presentFragment(page(n), false, true);
                break;
            // a search in the list of chats, with this person selected in it
            case "find":
                ((DialogsActivity) LaunchActivity.getLastFragment()).search("Person", false);
                HiddenTest.call(LaunchActivity.getLastFragment(), "showOrUpdateActionMode", PERSON, null);
                break;
            // the file picker of Android; n = number of the request, below zero nothing is given back, as with a link
            case "pick":
                activity.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), n);
                break;
            // the app was left n seconds earlier than it was
            case "clock": {
                final Field left = field(Gate.class, "leftAt");
                left.setLong(null, left.getLong(null) - n * 1000L);
                break;
            }
            case "hide":
                HiddenAccounts.toggle(LaunchActivity.getSafeLastFragment(), n, () -> { });
                break;
            // the lists show the hidden accounts, or not any more
            case "open":
                if (n == 1) HiddenAccounts.open();
                else HiddenAccounts.close();
                break;
            case "switch":
                activity.switchToAccount(n, true);
                break;
            case "logout":
                MessagesController.getInstance(n).performLogout(0);
                break;
            // the launcher asks first
            case "shortcut":
                call(Accounts.class, "addShortcut", n, false);
                break;
            case "icon":
                return "icon=" + icon(n);
            case "widgets":
                return widgets(n);
            case "hints":
                return hints(n);
            case "watch":
                watch();
                break;
            // the app gets a small window of Android, as for a video or a call; not every phone has one
            case "small":
                return "small=" + bit(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity.enterPictureInPictureMode(new PictureInPictureParams.Builder().build()));
            // the window of a call or a mini app of this person is about to open; n = 0: did it
            case "hold":
                if (n == 1) {
                    held = false;
                    Gate.open(UserConfig.selectedAccount, PERSON, () -> held = true);
                }
                return "held=" + bit(held);
            case "calls":
                calls();
                break;
            case "rang":
                return rang;
            default:
                return "unknown " + what;
        }
        return what;
    }

    private static String state(LaunchActivity activity) throws Exception {
        return "front=" + bit(!ApplicationLoader.mainInterfacePaused)
                + " chat=" + bit(LaunchActivity.getLastFragment() instanceof ChatActivity)
                + " photo=" + bit(PhotoViewer.hasInstance() && PhotoViewer.getInstance().isVisible())
                + " once=" + bit(SecretMediaViewer.hasInstance() && SecretMediaViewer.getInstance().isVisible())
                + " article=" + ArticleViewer.activeSheets.size()
                + " story=" + StoryViewer.globalInstances.size()
                + " windows=" + AndroidUtilities.allGlobalViews().size()
                + " cover=" + bit(field(Gate.class, "cover").get(null) != null)
                + " section=" + bit(Locks.isOpen())
                + " accounts=" + bit(HiddenAccounts.isUp())
                + " card=" + bit(field(RecentsCard.class, "secret").getBoolean(null))
                + " window=" + bit((activity.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0)
                + " selected=" + UserConfig.selectedAccount
                + " rings=" + bit(!Accounts.ignoresCalls(UserConfig.selectedAccount))
                + " top=" + name(LaunchActivity.getLastFragment())
                + (LaunchActivity.getLastFragment() instanceof DialogsActivity ? looks(LaunchActivity.getLastFragment()) : "");
    }

    /** What is looked for and selected in a list of chats. */
    private static String looks(BaseFragment list) throws Exception {
        return " search=" + bit((Boolean) SaveTest.field(list, "searching")) + " picked=" + ((List<?>) SaveTest.field(list, "selectedDialogs")).size();
    }

    /** The first three are of no chat themselves: the exceptions of notifications, files, and the page for a new code of the hidden section. Then an AI chat with a text of this person. */
    private static BaseFragment page(int n) {
        switch (n) {
            case 1:
                return new NotificationsCustomSettingsActivity(NotificationsController.TYPE_PRIVATE, null, null, true);
            case 2:
                return new FilesPage(PERSON, 0);
            case 3:
                return new SetupPage(Vault.HIDDEN);
            default:
                return AiChatsTest.page(UserConfig.selectedAccount, PERSON);
        }
    }

    // viewers

    /** A photo, a photo that is seen once, an article and a story of this person, all over the page. */
    private static void view(LaunchActivity activity, BaseFragment page, int account) throws Exception {
        final MessageObject photo = photo(account, 0);
        PhotoViewer.getInstance().setParentActivity(activity);
        PhotoViewer.getInstance().openPhoto(new ArrayList<>(Collections.singletonList(photo)), 0, PERSON, 0, 0, new PhotoViewer.EmptyPhotoViewerProvider());
        SecretMediaViewer.getInstance().setParentActivity(activity);
        SecretMediaViewer.getInstance().openMedia(photo(account, 30), new PhotoViewer.EmptyPhotoViewerProvider() {
            @Override
            public PhotoViewer.PlaceProviderObject getPlaceForPhoto(MessageObject m, TLRPC.FileLocation file, int index, boolean needPreview, boolean closing) {
                final PhotoViewer.PlaceProviderObject place = new PhotoViewer.PlaceProviderObject();
                place.parentView = page.getFragmentView();
                place.imageReceiver = new ImageReceiver(place.parentView);
                return place;
            }
        }, null, null);
        page.createArticleViewer(false).open(photo, article());
        ProtectedTest.story(account, PERSON, false);
    }

    private static MessageObject photo(int account, int seconds) {
        final TLRPC.Message m = TestReceiver.message(account, 50 + seconds).messageOwner;
        m.dialog_id = PERSON;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(PERSON);
        m.media = ProtectedTest.photo(790000 + seconds);
        m.media.ttl_seconds = seconds;
        return new MessageObject(account, m, false, false);
    }

    /** With a file it is an article of this phone, so the server is not asked for it. */
    private static TLRPC.WebPage article() {
        final TL_iv.textPlain text = new TL_iv.textPlain();
        text.text = "An article of the locked chat";
        final TL_iv.pageBlockParagraph line = new TL_iv.pageBlockParagraph();
        line.text = text;
        final TLRPC.TL_webPage article = new TLRPC.TL_webPage();
        article.url = article.display_url = "https://example.com/article";
        article.title = "Article";
        article.cached_page = new TL_iv.TL_page();
        article.cached_page.url = article.url;
        article.cached_page.local = new File("article");
        article.cached_page.blocks.add(line);
        return article;
    }

    // launcher, widgets, watch

    /** Whether the launcher may use the icon of this account, when it has one. */
    private static String icon(int account) {
        final String id = "neko_account_" + UserConfig.getInstance(account).getClientUserId();
        for (ShortcutInfoCompat one : ShortcutManagerCompat.getShortcuts(ApplicationLoader.applicationContext, ShortcutManagerCompat.FLAG_MATCH_PINNED)) if (one.getId().equals(id)) return one.isEnabled() ? "on" : "off";
        return "none";
    }

    /** The hints of the launcher after this account made its own; it knows one person, its own user. */
    private static String hints(int account) throws Exception {
        final TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
        MessagesController.getInstance(account).putUser(user, false);
        final TLRPC.TL_topPeer person = new TLRPC.TL_topPeer();
        person.peer = MessagesController.getInstance(account).getPeer(user.id);
        final MediaDataController media = MediaDataController.getInstance(account);
        media.hints = new ArrayList<>(Collections.singletonList(person));
        media.buildShortcuts();
        final CountDownLatch made = new CountDownLatch(1);
        Utilities.globalQueue.postRunnable(made::countDown);
        made.await(3, TimeUnit.SECONDS);
        final TreeSet<String> ids = new TreeSet<>();
        for (ShortcutInfoCompat one : ShortcutManagerCompat.getDynamicShortcuts(ApplicationLoader.applicationContext)) ids.add(one.getId());
        return "hints" + account + "=" + String.join(",", ids);
    }

    /** How many rows the widgets of this account have; the last one of chats and people only says "tap to edit". */
    private static String widgets(int account) throws Exception {
        final Context context = ApplicationLoader.applicationContext;
        context.getSharedPreferences("shortcut_widget", Context.MODE_PRIVATE).edit().putInt("account" + WIDGET, account).commit();
        final ArrayList<MessagesStorage.TopicKey> chats = new ArrayList<>();
        for (int i = 0; i < 2; i++) chats.add(MessagesStorage.TopicKey.of(PERSON + i, 0));
        MessagesStorage.getInstance(account).putWidgetDialogs(WIDGET, chats);
        final String said = "chats=" + rows(new ChatsWidgetService() {{ attachBaseContext(context); }}) + " people=" + rows(new ContactsWidgetService() {{ attachBaseContext(context); }});
        // a visible one waits for the server here
        return HiddenAccounts.isHidden(account) ? said + " feed=" + rows(new FeedWidgetService() {{ attachBaseContext(context); }}) : said;
    }

    /** Android reads them on a thread of its own; -1 when that never ends. */
    private static int rows(RemoteViewsService widget) throws Exception {
        final RemoteViewsService.RemoteViewsFactory rows = widget.onGetViewFactory(new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, WIDGET));
        final Thread reading = new Thread(rows::onDataSetChanged);
        reading.start();
        reading.join(2000);
        return reading.isAlive() ? -1 : rows.getCount();
    }

    /** The sheet for the sign-in of a watch, with its list of accounts open. */
    private static void watch() throws Exception {
        WearAuthSheet.show();
        final BottomSheet sheet = (BottomSheet) field(WearAuthSheet.class, "currentSheet").get(null);
        AndroidUtilities.runOnUIThread(() -> button(sheet.getContainerView()).performClick(), 600);
    }

    static View button(View view) {
        if (view.hasOnClickListeners()) return view;
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            final View found = button(((ViewGroup) view).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    // calls

    /** Account 1 is hidden, 2 is paused and then goes on, 0 is in use. Before Android 13 a call that rings starts a service, so there only the silent ones are tried. */
    private static void calls() throws Exception {
        final boolean rings = Build.VERSION.SDK_INT >= 33;
        rang = "";
        call(Accounts.class, "pause", 2, Integer.MAX_VALUE);
        ring("hidden", 1);
        ring("paused", 2);
        later(() -> {
            call(Accounts.class, "pause", 2, 0);
            if (rings) ring("resumed", 2);
            if (rings) ring("used", 0);
            HiddenAccounts.notify.set(1);
            rang += " shown=" + bit(!Accounts.ignoresCalls(1));
            HiddenAccounts.notify.set(0);
        });
    }

    private static void ring(String name, int account) {
        ring(name, account, PERSON);
    }

    /** One call of this person and one into a group call; both answers are kept as 1 when it would ring. */
    static void ring(String name, int account, long person) {
        final long call = called(account, person);
        later(() -> rang += " " + name + "=" + rings(account, person, call));
    }

    /** The update for a call of this person; gives back its number. */
    static long called(int account, long person) {
        final TL_phone.phoneCallRequested call = new TL_phone.phoneCallRequested();
        call.id = SystemClock.elapsedRealtimeNanos();
        call.date = ConnectionsManager.getInstance(account).getCurrentTime();
        call.admin_id = person;
        call.participant_id = UserConfig.getInstance(account).getClientUserId();
        call.g_a_hash = new byte[32];
        call.protocol = new TL_phone.TL_phoneCallProtocol();
        final TL_update.TL_updatePhoneCall update = new TL_update.TL_updatePhoneCall();
        update.phone_call = call;
        Utilities.stageQueue.postRunnable(() -> MessagesController.getInstance(account).processUpdateArray(new ArrayList<>(Collections.singletonList(update)), null, null, false, 0));
        return call.id;
    }

    /** Whether that call rings, and one into a group call by the same person. After the update, on the UI thread; it is quiet afterwards. */
    static String rings(int account, long person, long call) {
        final Context context = ApplicationLoader.applicationContext;
        VoIPGroupNotification.request(context, account, person, "Person", call, account + 1, false);
        final String rings = bit(VoIPService.callIShouldHavePutIntoIntent != null) + "/" + bit(VoIPGroupNotification.currentCallId == call);
        VoIPGroupNotification.currentCallId = 0;
        VoIPService.callIShouldHavePutIntoIntent = null;
        VoIPPreNotificationService.dismiss(context, false);
        return rings;
    }

    private interface Step {
        void run() throws Exception;
    }

    /** After the updates that came in until now. */
    private static void later(Step step) {
        Utilities.stageQueue.postRunnable(() -> AndroidUtilities.runOnUIThread(() -> {
            try {
                step.run();
            } catch (Exception e) {
                rang += " " + e;
            }
        }));
    }

    // helpers

    private static int bit(boolean on) {
        return on ? 1 : 0;
    }

    private static Field field(Class<?> of, String name) throws Exception {
        final Field field = of.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void call(Class<?> of, String name, Object... values) throws Exception {
        for (Method method : of.getDeclaredMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != values.length) continue;
            method.setAccessible(true);
            method.invoke(null, values);
            return;
        }
        throw new NoSuchMethodException(name);
    }

    /** As in the source: a phone build gives the classes other names. */
    private static String name(BaseFragment page) {
        return page instanceof DialogsActivity ? "DialogsActivity" : page instanceof ChatActivity ? "ChatActivity" : page instanceof SetupPage ? "SetupPage" : page instanceof FilesPage ? "FilesPage"
                : page instanceof AiChatPage ? "AiChatPage" : page instanceof NotificationsCustomSettingsActivity ? "NotificationsCustomSettingsActivity" : page.getClass().getSimpleName();
    }
}
