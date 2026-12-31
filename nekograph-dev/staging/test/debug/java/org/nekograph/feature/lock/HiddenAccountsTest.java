package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenTest.FRIEND;
import static org.nekograph.feature.lock.HiddenTest.GROUP;
import static org.nekograph.feature.lock.HiddenTest.PERSON;
import static org.nekograph.feature.lock.HiddenTest.UI;
import static org.nekograph.feature.lock.HiddenTest.call;
import static org.nekograph.feature.lock.HiddenTest.hide;
import static org.nekograph.feature.lock.HiddenTest.in;
import static org.nekograph.feature.lock.HiddenTest.is;
import static org.nekograph.feature.lock.HiddenTest.of;
import static org.nekograph.feature.lock.HiddenTest.set;
import static org.nekograph.feature.lock.HiddenTest.show;
import static org.nekograph.feature.lock.HiddenTest.until;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Dialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcel;
import android.provider.ContactsContract;
import android.provider.ContactsContract.RawContacts;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.widget.TextView;

import androidx.core.app.NotificationCompat;

import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.lock.HiddenTest.Step;
import org.nekograph.feature.notify.Notices;
import org.nekograph.feature.people.PersonEvents;
import org.nekograph.feature.people.SpecialNotice;
import org.nekograph.settings.BackupTest;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatsWidgetService;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DispatchQueue2;
import org.telegram.messenger.FilePathDatabase;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.LocationController;
import org.telegram.messenger.LocationSharingService;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.MusicPlayerService;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.SaveToGallerySettingsHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.TelegramMediaSession;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.AudioPlayerAlert;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.SlideView;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.LoginActivity;
import org.telegram.ui.NotificationPermissionDialog;
import org.telegram.ui.NotificationsSettingsActivity;
import org.telegram.ui.OAuthSheet;
import org.telegram.ui.SettingsActivity;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Debug build only. Three made-up accounts, the second one gets hidden: what the app, its settings, Android and the phone still tell of it. */
public final class HiddenAccountsTest {

    /** "Person 21", "Person 22" and "Person 23"; the first one is in use. */
    private static final int USED = 0, SECOND = 1, THIRD = 2;
    private static final int[] ALL = {USED, SECOND, THIRD};
    private static final Pattern ACCOUNT = Pattern.compile("Person 2\\d"), SOMEBODY = Pattern.compile("Person \\d+");
    private static final String THREE = "[Person 21, Person 22, Person 23]", TWO = "[Person 21, Person 23]", NOTHING = "nothing";
    /** No widget has this number. */
    private static final int WIDGET = 990002;
    /** Of the accounts that Android keeps for this app. */
    private static final String TYPE = "app.nekograph";
    /** Settings that would weaken a closed section, with their strict and their weak values. */
    private static final String[] CHOICES = {"lock_finger", "hidden_finger", "accounts_finger", "hidden_access", "hidden_notify", "accounts_notify", "accounts_hide_on_leave"};
    private static final int[] STRICT = {0, 0, 0, 1, 0, 0, 1}, WEAK = {1, 1, 1, 0, 1, 1, 0};

    private HiddenAccountsTest() {
    }

    /** a = the step. Each one puts back what it has changed. */
    public static String run(String a) {
        final Step step = step(a);
        return step == null ? "FAIL no step " + a : HiddenTest.start(a, () -> {
            in(UI, HiddenAccountsTest::known);
            step.run();
        });
    }

    private static Step step(String a) {
        switch (a) {
            case "lists":
                return HiddenAccountsTest::lists;
            case "locations":
                return HiddenAccountsTest::locations;
            case "player":
                return HiddenAccountsTest::player;
            case "notices":
                return HiddenAccountsTest::notices;
            case "android":
                return HiddenAccountsTest::android;
            case "phone":
                return HiddenAccountsTest::phone;
            case "pin":
                return () -> in(UI, HiddenAccountsTest::pin);
            case "home":
                return HiddenAccountsTest::home;
            case "guard":
                return HiddenAccountsTest::guard;
            case "close":
                return HiddenAccountsTest::close;
            case "logout":
                return HiddenAccountsTest::logout;
            case "outside":
                return HiddenAccountsTest::outside;
            case "gallery":
                return HiddenAccountsTest::gallery;
            case "logins":
                return HiddenAccountsTest::logins;
            case "callers":
                return CallerTest::names;
            case "rings":
                return CallerTest::rings;
            case "voice":
                return CallerTest::voice;
            case "left":
                return CallerTest::left;
            case "tries":
                return CodesTest::tries;
            case "fresh":
                return CodesTest::fresh;
            case "bubble":
                return CodesTest::bubble;
        }
        return null;
    }

    /** The two people of the first account are known to the others as well, and each account knows itself. */
    private static void known() {
        final MessagesController first = MessagesController.getInstance(USED);
        for (int a : ALL) {
            final MessagesController mc = MessagesController.getInstance(a);
            for (TLGen_User one : new TLGen_User[]{first.getUser(FRIEND), first.getUser(PERSON), UserConfig.getInstance(a).getCurrentUser()}) mc.putUser(one, false);
        }
    }

    // region lists

    /** Whatever exists only with several accounts, and the lists of them. */
    private static void lists() throws Exception {
        three("Which accounts are shown, how many, and whether the used one is named outside", "[0, 1, 2] 3 true", "[0, 2] 2 true", "[0] 1 false",
                () -> shown() + " " + Accounts.count() + " " + Accounts.isNamed(USED));
        three("The question for an account, when a link or another app needs one", THREE, TWO, NOTHING, () -> of(UI, () -> {
            final AlertDialog dialog = AlertsCreator.createAccountSelectDialog(LaunchActivity.instance, account -> { });
            return dialog == null ? NOTHING : names(ACCOUNT, Check.texts((View) SaveTest.field(dialog, "customView")));
        }));
        three("The account button of the page \"Share\"", THREE, TWO, NOTHING, HiddenAccountsTest::sharePage);
        three("\"Log in with Telegram\"", THREE, TWO, NOTHING, HiddenAccountsTest::loginSheet);
        final String here = LocaleController.getString(R.string.AccountAlreadyLoggedIn), wait = LocaleController.getString(R.string.FloodWait);
        three("The login page to the number of the second account", here, wait, wait, HiddenAccountsTest::loginPage);
        toggle(SECOND);
        in(UI, HiddenAccounts::open);
        is("The same while the hidden accounts are shown", here, loginPage());
        in(UI, HiddenAccounts::close);
        toggle(SECOND);
        three("\"All accounts\" on the page of notifications", true, true, false, () -> {
            final NotificationsSettingsActivity page = new NotificationsSettingsActivity();
            in(UI, () -> show(page));
            final boolean there = (int) SaveTest.field(page, "accountsAllRow") >= 0;
            in(UI, () -> page.finishFragment(false));
            return there;
        });
        final NotificationPermissionDialog question = of(UI, () -> new NotificationPermissionDialog(LaunchActivity.instance, false, null));
        final MessagesStorage storage = MessagesStorage.getInstance(SECOND);
        three("The number of unread chats in the question for notifications, five of them are of the second account", 5, 0, 0, () -> {
            // it was counted anew when the account got hidden or was shown
            in(storage.getStorageQueue()::postRunnable, () -> { });
            return of(UI, () -> {
                set(storage, "mainUnreadCount", 5);
                question.updateCounter();
                return (int) SaveTest.field(SaveTest.field(question, "counterView"), "lastCount") - MessagesStorage.getInstance(USED).getMainUnreadCount();
            });
        });
        final SettingsActivity settings = new SettingsActivity();
        in(UI, () -> show(settings));
        three("The place of the row \"Accounts\": below the photo and the other accounts", 4, 3, 2, () -> of(UI, () -> {
            final UniversalAdapter rows = ((UniversalRecyclerView) SaveTest.field(settings, "listView")).adapter;
            rows.update(false);
            for (int i = 0; i < rows.getItemCount(); i++) if (rows.getItem(i).id == Hook.ACCOUNTS_ROW) return i;
            return -1;
        }));
        in(UI, () -> settings.finishFragment(false));
    }

    /** What is seen with all three, with one of them hidden, and with two. */
    static void three(String claim, Object all, Object some, Object one, Callable<?> look) throws Exception {
        final Object first = look.call();
        toggle(SECOND);
        final Object then = look.call();
        toggle(THIRD);
        final Object last = look.call();
        toggle(THIRD);
        toggle(SECOND);
        is(claim, all + ", then " + some + ", then " + one, first + ", then " + then + ", then " + last);
    }

    /** Hides the account or shows it again, as its menu does. */
    static void toggle(int account) throws Exception {
        in(UI, () -> HiddenAccounts.toggle(LaunchActivity.getSafeLastFragment(), account, () -> { }));
    }

    private static String shown() throws Exception {
        return of(UI, () -> {
            final List<Integer> all = new ArrayList<>(Arrays.asList(USED, SECOND, THIRD));
            Accounts.sort(all);
            return all.toString();
        });
    }

    private static String sharePage() throws Exception {
        final Bundle args = new Bundle();
        args.putBoolean("onlySelect", true);
        args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
        args.putBoolean("allowSwitchAccount", true);
        final DialogsActivity page = new DialogsActivity(args);
        in(UI, () -> show(page));
        final View button = (View) SaveTest.field(page, "switchItem");
        String names = NOTHING;
        if (button != null) {
            until(() -> of(UI, () -> button.getWidth() > 0));
            in(UI, () -> call(page, "openAccountSelector", button));
            names = menu();
        }
        in(UI, () -> page.finishFragment(false));
        return names;
    }

    /** The number is one of those kept for films. The page finds it among the accounts and stops there, so nothing is sent. */
    private static CharSequence loginPage() throws Exception {
        UserConfig.getInstance(SECOND).getCurrentUser().phone = "12025550122";
        final LoginActivity page = new LoginActivity(THIRD + 1);
        in(UI, () -> show(page));
        final CharSequence answer = of(UI, () -> {
            final SlideView number = ((SlideView[]) SaveTest.field(page, "views"))[0];
            ((TextView) SaveTest.field(number, "codeField")).setText("1");
            ((TextView) SaveTest.field(number, "phoneField")).setText("2025550122");
            set(number, "confirmedNumber", true);
            number.onNextPressed(null);
            return page.getVisibleDialog() == null ? NOTHING : (CharSequence) SaveTest.field(page.getVisibleDialog(), "message");
        });
        in(UI, () -> page.finishFragment(false));
        return answer;
    }

    /** The other two ways in: a passkey, and the token of a bot that is the second account. Both stop there, so nothing is sent. */
    private static void logins() throws Exception {
        UserConfig.getInstance(SECOND).getCurrentUser().bot = true;
        final LoginActivity page = new LoginActivity(THIRD + 1);
        in(UI, () -> show(page));
        three("The login page goes on to the second account after its passkey, but not to a hidden one", true, false, false, () -> of(UI, () -> {
            final boolean refused = (boolean) call(page, "nekoRefuses", SECOND);
            if (page.getVisibleDialog() != null) page.getVisibleDialog().dismiss();
            return !refused;
        }));
        final String here = LocaleController.getString(R.string.AccountAlreadyLoggedIn), wait = LocaleController.getString(R.string.FloodWait);
        three("The answer to the token of a bot that is the second account", here, wait, wait, () -> token(here, wait));
        in(UI, () -> page.finishFragment(false));
        UserConfig.getInstance(SECOND).getCurrentUser().bot = false;
    }

    /** Which of these notes comes after the token. */
    private static String token(String... notes) throws Exception {
        final String login = LocaleController.getString(R.string.NekoBotLogin), info = LocaleController.getString(R.string.NekoBotLoginInfo);
        in(UI, Bulletin::hideVisible);
        until(() -> of(UI, () -> Proof.tap(login)));
        until(() -> of(UI, Proof::dialog).contains(info));
        in(UI, () -> {
            Proof.write(user(SECOND) + ":abcdefghijklmnopqrstuvwxyz_ABCDE-123");
            Proof.press(AlertDialog.BUTTON_POSITIVE);
        });
        String said = NOTHING;
        for (int i = 0; i < 30 && said.equals(NOTHING); i++) {
            Thread.sleep(100);
            for (String note : notes) if (of(UI, Proof::note).contains(note)) said = note;
        }
        return said;
    }

    /** Without an address nothing is sent. The first thing to press on the sheet is the choice of the account. */
    private static String loginSheet() throws Exception {
        final TLGen_UrlAuthResult_urlAuthResultRequest asks = new TLGen_UrlAuthResult_urlAuthResultRequest();
        asks.domain = "example.com";
        asks.bot = MessagesController.getInstance(USED).getUser(FRIEND);
        in(UI, () -> OAuthSheet.handle(false, USED, new TLMethod_messages_requestUrlAuth(), asks));
        final BottomSheet sheet = (BottomSheet) SaveTest.field(OAuthSheet.class, "showing");
        final View choice = AwayTest.button(sheet.getContainerView());
        String names = NOTHING;
        if (choice.getVisibility() == View.VISIBLE) {
            Thread.sleep(400);
            in(UI, choice::performClick);
            names = menu();
        }
        in(UI, sheet::dismiss);
        until(() -> SaveTest.field(OAuthSheet.class, "showing") == null);
        return names;
    }

    /** The accounts in the open menu, which is closed again. */
    private static String menu() throws Exception {
        until(() -> of(UI, HiddenAccountsTest::openMenu) != null);
        final String names = of(UI, () -> {
            final View root = openMenu();
            if (root == null) return "no menu";
            final String all = names(ACCOUNT, Check.texts(root));
            Proof.closePopup();
            return all;
        });
        until(() -> of(UI, HiddenAccountsTest::openMenu) == null);
        return names;
    }

    private static View openMenu() {
        for (View one : AndroidUtilities.allGlobalViews()) if (one.getClass().getName().contains("PopupDecorView")) return one;
        return null;
    }

    private static String names(Pattern kind, CharSequence text) {
        final TreeSet<String> all = new TreeSet<>();
        final Matcher m = kind.matcher(text == null ? "" : text);
        while (m.find()) all.add(m.group());
        return all.toString();
    }

    // endregion
    // region what goes on

    /** The second account shares its live location: Android wants a notification for that, the app shows a bar above the chats. */
    private static void locations() throws Exception {
        final LocationSharingService service = of(UI, LocationSharingService::new);
        in(UI, () -> set(service, "builder", new NotificationCompat.Builder(ApplicationLoader.applicationContext, "test")));
        final Callable<String> look = () -> of(UI, () -> {
            call(service, "updateNotification", false);
            final CharSequence text = ((NotificationCompat.Builder) SaveTest.field(service, "builder")).build().extras.getCharSequence(Notification.EXTRA_TEXT);
            return LocationController.getLocationsCount() + " " + SaveTest.field(SaveTest.field(LaunchActivity.getLastFragment(), "fragmentLocationContextView"), "visible") + " " + names(SOMEBODY, text);
        });
        in(UI, () -> share(SECOND, FRIEND));
        later("A live location of another account is counted, stands in the bar and is named", "1 true [Person 1]", look);
        is("A tap on its notification opens the list", true, tapped());
        toggle(SECOND);
        later("Of a hidden account it is not counted, has no bar and no name", "0 false []", look);
        is("A tap on its notification opens no empty list", false, tapped());
        is("but it goes on", true, of(UI, LockLists::isSharing));
        in(UI, () -> share(USED, PERSON));
        later("Beside it the one of the used account is named as if it were alone", "1 true [Person 2]", look);
        in(UI, () -> {
            for (int a : ALL) LocationController.getInstance(a).sharingLocationsUI.clear();
            NotificationCenter.getGlobalInstance().removeObserver(service, NotificationCenter.liveLocationsChanged);
        });
        toggle(SECOND);
    }

    private static void share(int account, long person) {
        LocationController.getInstance(account).sharingLocationsUI.add(HiddenPagesTest.location(account, person));
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.liveLocationsChanged);
    }

    /** Whether the notification of the live location opened its list, which is closed again. */
    private static boolean tapped() throws Exception {
        until(() -> of(UI, () -> LaunchActivity.instance.getActionBarLayout().getFragmentStack().get(0).getVisibleDialog()) == null); // the last one fades away
        return of(UI, () -> {
            call(LaunchActivity.instance, "handleIntent", new Intent("org.tmessages.openlocations"), false, false, false);
            final Dialog list = LaunchActivity.instance.getActionBarLayout().getFragmentStack().get(0).getVisibleDialog();
            if (list != null) list.dismiss();
            return list != null;
        });
    }

    /** A voice message of the second account "plays": the bar above the chats and Android's notification name who speaks. */
    private static void player() throws Exception {
        final MessageObject voice = HiddenSignsTest.spoken(SECOND, PERSON, false);
        final String title = String.valueOf(voice.getMusicTitle());
        final Object bar = SaveTest.field(LaunchActivity.getLastFragment(), "fragmentContextView");
        final Callable<String> look = () -> of(UI, () -> ((AudioPlayerAlert.ClippingTextViewSwitcher) SaveTest.field(bar, "titleTextView")).getTextView().getText().toString().replace(" " + title, "") + ", " + HiddenSignsTest.notified());
        final Intent service = new Intent(ApplicationLoader.applicationContext, MusicPlayerService.class);
        HiddenSignsTest.play(SECOND, voice);
        // while the bar slides in it hears nothing
        until(() -> of(UI, () -> SaveTest.field(bar, "animatorSet")) == null);
        in(UI, () -> ApplicationLoader.applicationContext.startService(service));
        later("The bar and the notification of the player name who speaks in another account", "Person 2, Person 2", look);
        toggle(SECOND);
        later("When it gets hidden neither of them does any more", LocaleController.getString(R.string.AttachAudio) + ", " + title, look);
        toggle(SECOND);
        later("and shown again both do", "Person 2, Person 2", look);
        in(UI, () -> ApplicationLoader.applicationContext.stopService(service));

        HiddenSignsTest.play(SECOND, HiddenSignsTest.spoken(SECOND, PERSON, true));
        final boolean before = MediaController.getInstance().getPlayingMessageObject() != null;
        toggle(SECOND);
        is("A round video of an account that gets hidden stops", "true false", before + " " + (MediaController.getInstance().getPlayingMessageObject() != null));
        toggle(SECOND);
    }

    // endregion
    // region notifications

    /** Popups over the lock screen and the "Reply" button: one person gets hidden, a group locked, and the second account hidden. */
    private static void notices() throws Exception {
        final NotificationsController news = NotificationsController.getInstance(USED);
        final MessageObject his = message(USED, 31, FRIEND), hers = message(USED, 32, PERSON), mention = message(USED, 33, GROUP), other = message(SECOND, 34, FRIEND);
        mention.messageOwner.mentioned = true;
        mention.messageOwner.from_id = MessagesController.getInstance(USED).getPeer(FRIEND);
        for (int a : ALL) MessagesController.getNotificationsSettings(a).edit().putInt("popupAll", 3).putInt("popupGroup", 3).commit();
        // a mention comes with the one who wrote it
        final Callable<String> popups = () -> popup(his, FRIEND) + " " + popup(hers, PERSON) + " " + popup(mention, FRIEND) + " " + popup(other, FRIEND);
        final String all = of(UI, popups);
        in(UI, () -> {
            Vault.LOCKS.mark(USED, GROUP, true);
            hide(USED, PERSON, true);
        });
        toggle(SECOND);
        final String some = of(UI, popups);
        in(UI, () -> HiddenAccounts.notify.set(1));
        is("Popups show no hidden chat, no locked one, also not when somebody is mentioned there, and no hidden account, also not with its notifications on",
                "3 3 3 3, then 3 0 0 0, then 3 0 0 0", all + ", then " + some + ", then " + of(UI, popups));

        final Consumer<Runnable> queue = queue(USED);
        @SuppressWarnings("unchecked") final ArrayList<MessageObject> waiting = (ArrayList<MessageObject>) SaveTest.field(news, "pushMessages");
        in(queue, () -> waiting.addAll(Arrays.asList(hers, mention)));
        final boolean alone = of(queue, news::hasMessagesToReply);
        in(queue, () -> waiting.add(his));
        final boolean together = of(queue, news::hasMessagesToReply);
        is("The button \"Reply\" is there for the others only, and its window shows only them", "false true [" + FRIEND + "]", alone + " " + together + " " + of(UI, () -> {
            Notices.fillReplies(USED, new Intent(), () -> { });
            final List<Long> ids = new ArrayList<>();
            for (MessageObject m : news.popupReplyMessages) ids.add(m.getDialogId());
            return ids;
        }));
        in(queue, waiting::clear);
        in(UI, () -> {
            for (int a : ALL) MessagesController.getNotificationsSettings(a).edit().remove("popupAll").remove("popupGroup").commit();
            news.popupReplyMessages.clear();
            HiddenAccounts.notify.set(0);
            Vault.LOCKS.mark(USED, GROUP, false);
            hide(USED, PERSON, false);
        });
        toggle(SECOND);
    }

    private static MessageObject message(int account, int id, long dialog) {
        final TLRPC.Message m = HiddenTest.found(account, id, dialog).messages.get(0);
        m.date = (int) (System.currentTimeMillis() / 1000);
        return new MessageObject(account, m, false, false);
    }

    private static Object popup(MessageObject m, long from) throws Exception {
        return call(NotificationsController.getInstance(m.currentAccount), "addToPopupMessages", new ArrayList<>(), m, from, false, MessagesController.getNotificationsSettings(m.currentAccount));
    }

    private static Consumer<Runnable> queue(int account) throws Exception {
        return ((DispatchQueue2) SaveTest.field(NotificationsController.getInstance(account), "notificationsQueue"))::postRunnable;
    }

    /** Android's own settings list the channels of each account under its name, and with several accounts a notification names its own. */
    private static void android() throws Exception {
        if (Build.VERSION.SDK_INT < 26) {
            Check.say("skip: this Android has no channels");
            return;
        }
        final String all = "[Person 21, Person 22] 6 true [Person 21, Person 22] 0", hidden = "[Person 21] 0 false [Person 21] ";
        push(USED, 41);
        push(SECOND, 42);
        later("Android names both accounts that had a message, in its settings and in the notifications", all, HiddenAccountsTest::told);
        in(UI, () -> call(SpecialNotice.class, "show", SECOND, MessagesController.getInstance(SECOND).getUser(FRIEND), PersonEvents.ONLINE, ""));
        later("and tells that a special contact of the second one is online", "1", HiddenAccountsTest::special);
        later("From Android 11 on it also remembers who wrote to the second one", String.valueOf(Build.VERSION.SDK_INT >= 30), HiddenAccountsTest::remembered);
        is("The row to edit a widget of the second one says whose it is", true, of(UI, HiddenAccountsTest::leadsThere));
        toggle(SECOND);
        later("Of a hidden account it keeps no group, no channel and no notification", hidden + 0, HiddenAccountsTest::told);
        later("also none about its special contacts", "0", HiddenAccountsTest::special);
        later("nor does it remember who wrote to it", "false", HiddenAccountsTest::remembered);
        is("and the row in its empty widget opens the account in use, without a question for the code", false, of(UI, HiddenAccountsTest::leadsThere));
        in(UI, () -> HiddenAccounts.notify.set(1));
        push(SECOND, 43);
        later("With its notifications on they come without its name and over a channel of all hidden ones", hidden + 1, HiddenAccountsTest::told);
        in(UI, () -> HiddenAccounts.notify.set(0));
        toggle(THIRD);
        later("The only one that is left is not named any more in the notification that stands there", "[Person 21] 0 false [] 0", HiddenAccountsTest::told);
        toggle(THIRD);
        toggle(SECOND);
        push(SECOND, 44);
        later("Shown again, with the next message all is as it was", all, HiddenAccountsTest::told);
        in(UI, () -> {
            for (int a : ALL) NotificationsController.getInstance(a).removeNotificationsForDialog(FRIEND);
            Accounts.noticesOfAll();
        });
    }

    /** A message of the friend comes, and the notification of the account is made. */
    private static void push(int account, int id) throws Exception {
        in(UI, () -> {
            final NotificationsController news = NotificationsController.getInstance(account);
            news.processNewMessages(new ArrayList<>(Collections.singletonList(message(account, id, FRIEND))), true, false, null);
            news.showNotifications();
        });
        in(queue(account), () -> { });
    }

    /** The accounts that the groups of channels name; how many groups and whether channels the second one has; the accounts that notifications name; how many of them use the channel of what is hidden. */
    private static String told() {
        final NotificationManager android = (NotificationManager) ApplicationLoader.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE);
        final StringBuilder groups = new StringBuilder(), texts = new StringBuilder();
        int own = 0, neutral = 0;
        boolean channels = false;
        for (NotificationChannelGroup one : android.getNotificationChannelGroups()) {
            groups.append(one.getName()).append('|');
            if (one.getId().endsWith(String.valueOf(SECOND))) own++;
        }
        for (NotificationChannel one : android.getNotificationChannels()) channels |= one.getId().startsWith(SECOND + "channel");
        for (StatusBarNotification one : android.getActiveNotifications()) {
            // Android 16 puts single ones into a group of its own, FLAG_AUTOGROUP_SUMMARY
            if ((one.getNotification().flags & 0x400) != 0) continue;
            final Bundle extras = one.getNotification().extras;
            for (String key : extras.keySet()) if (extras.get(key) instanceof CharSequence) texts.append(extras.getCharSequence(key)).append('|');
            if (String.valueOf(one.getNotification().getChannelId()).startsWith(Locks.CHANNEL)) neutral++;
        }
        return names(ACCOUNT, groups) + " " + own + " " + channels + " " + names(ACCOUNT, texts) + " " + neutral;
    }

    /** Whether the page of conversations in Android's settings has somebody of the second account. */
    private static String remembered() {
        if (Build.VERSION.SDK_INT < 30) return "false";
        for (ShortcutInfo one : ApplicationLoader.applicationContext.getSystemService(ShortcutManager.class).getShortcuts(ShortcutManager.FLAG_MATCH_CACHED)) {
            if (one.getIntent() != null && one.getIntent().getIntExtra(Accounts.OWNER, -1) == SECOND) return "true";
        }
        return "false";
    }

    /** Whether the row to edit a widget of the second account tells the app this account. */
    private static boolean leadsThere() {
        final Context context = ApplicationLoader.applicationContext;
        context.getSharedPreferences("shortcut_widget", Context.MODE_PRIVATE).edit().putInt("account" + WIDGET, SECOND).commit();
        final Intent widget = new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, WIDGET);
        final Parcel row = Parcel.obtain();
        new ChatsWidgetService() {{ attachBaseContext(context); }}.onGetViewFactory(widget).getViewAt(0).writeToParcel(row, 0);
        final String said = new String(row.marshall(), StandardCharsets.UTF_16LE);
        row.recycle();
        return said.contains("currentAccount");
    }

    /** How many notifications tell of special contacts of the second account. */
    private static String special() {
        int count = 0;
        for (StatusBarNotification one : ApplicationLoader.applicationContext.getSystemService(NotificationManager.class).getActiveNotifications()) {
            if (String.valueOf(one.getTag()).startsWith("special_" + SECOND + "_")) count++;
        }
        return String.valueOf(count);
    }

    // endregion
    // region the phone

    /** The accounts that Android lists for this app, and the address book: the second account knows two people, the third one of them. */
    private static void phone() throws Exception {
        in(UI, () -> {
            for (int a : ALL) {
                // the first writing would write everybody, whoever has them already
                MessagesController.getMainSettings(a).edit().putBoolean("contacts_updated_v7", true).commit();
                if (a != USED) contact(a, PERSON);
                ContactsController.getInstance(a).checkAppAccount();
            }
            contact(SECOND, FRIEND);
        });
        in(Utilities.globalQueue::postRunnable, () -> { });
        if (accounts().isEmpty()) {
            Check.say("skip: Android takes no account of this app");
            return;
        }
        for (int a : new int[]{SECOND, THIRD}) {
            in(UI, ContactsController.getInstance(a)::performWriteContactsToPhoneBook);
            in(Utilities.phoneBookQueue::postRunnable, () -> { });
        }
        later("Each account is one of Android's, and the address book has everybody once", ids(ALL) + " [" + FRIEND + ", " + PERSON + "] []", HiddenAccountsTest::written);
        toggle(SECOND);
        later("Of a hidden account both go away, and whom another account knows too is written for that one", ids(USED, THIRD) + " [] [" + PERSON + "]", HiddenAccountsTest::written);
        toggle(SECOND);
        later("Shown again both are back", ids(ALL) + " [" + FRIEND + "] [" + PERSON + "]", HiddenAccountsTest::written);
        in(UI, () -> {
            for (int a : ALL) ContactsController.getInstance(a).contacts.clear();
        });
        ApplicationLoader.applicationContext.getContentResolver().delete(RawContacts.CONTENT_URI.buildUpon().appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true").build(), RawContacts.ACCOUNT_TYPE + "=?", new String[]{TYPE});
    }

    /** The user wants every photo in the gallery. One person gets hidden, one group locked, and the second account hidden. */
    private static void gallery() throws Exception {
        final int person = SharedConfig.SAVE_TO_GALLERY_FLAG_PEER, group = SharedConfig.SAVE_TO_GALLERY_FLAG_GROUP;
        for (int kind : new int[]{person, group}) SaveToGallerySettingsHelper.getSettings(kind).savePhoto = true;
        final Callable<String> look = () -> saves(USED, person, PERSON) + " " + saves(USED, group, GROUP) + " " + saves(SECOND, person, FRIEND) + " " + saves(USED, person, FRIEND);
        final String all = look.call();
        in(UI, () -> {
            hide(USED, PERSON, true);
            Vault.LOCKS.mark(USED, GROUP, true);
        });
        toggle(SECOND);
        is("Telegram puts photos into the gallery by itself, but none of a hidden chat, of a locked one and of a hidden account", "true true true true, then false false false true", all + ", then " + look.call());
        toggle(SECOND);
        in(UI, () -> {
            Vault.LOCKS.mark(USED, GROUP, false);
            hide(USED, PERSON, false);
        });
        for (int kind : new int[]{person, group}) SaveToGallerySettingsHelper.getSettings(kind).savePhoto = false;
    }

    private static boolean saves(int account, int kind, long dialog) {
        final FilePathDatabase.FileMeta photo = new FilePathDatabase.FileMeta();
        photo.dialogId = dialog;
        photo.messageType = MessageObject.TYPE_PHOTO;
        return SaveToGallerySettingsHelper.needSave(kind, photo, null, account);
    }

    private static void contact(int account, long person) {
        final TLGen_Contact one = new TLGen_Contact();
        one.user_id = person;
        ContactsController.getInstance(account).contacts.add(one);
    }

    private static TreeSet<String> accounts() {
        final TreeSet<String> names = new TreeSet<>();
        for (Account one : AccountManager.get(ApplicationLoader.applicationContext).getAccountsByType(TYPE)) names.add(one.name);
        return names;
    }

    private static String written() throws Exception {
        final StringBuilder all = new StringBuilder(accounts().toString());
        for (int a : new int[]{SECOND, THIRD}) all.append(' ').append(HiddenTest.written(new Account(user(a), TYPE), () -> { }));
        return all.toString();
    }

    private static String ids(int... accounts) {
        final TreeSet<String> names = new TreeSet<>();
        for (int a : accounts) names.add(user(a));
        return names.toString();
    }

    private static String user(int account) {
        return String.valueOf(UserConfig.getInstance(account).getClientUserId());
    }

    // endregion
    // region the home screen

    /** The launcher asks before it takes a shortcut. Its name comes back from the database. */
    private static void pin() {
        final TLGen_User friend = MessagesController.getInstance(SECOND).getUser(FRIEND);
        MessagesStorage.getInstance(SECOND).putUsersAndChats(Collections.singletonList(friend), null, false, true);
        MediaDataController.getInstance(SECOND).installShortcut(FRIEND, MediaDataController.SHORTCUT_TYPE_USER_OR_CHAT);
    }

    /** The second account has a shortcut there, and its chat with the friend. */
    private static void home() throws Exception {
        if (Build.VERSION.SDK_INT < 26 || shortcuts().contains("null")) {
            Check.say("skip: this launcher took no shortcuts");
            return;
        }
        final String app = LocaleController.getString(R.string.AppName), shown = "Person 22 on, Person 1 on", grey = app + " off, " + app + " off";
        is("The home screen has a shortcut of an account and one of its chat", shown, shortcuts());
        toggle(SECOND);
        later("While the account is hidden both are grey and without a name", grey, HiddenAccountsTest::shortcuts);
        toggle(SECOND);
        later("Shown again both have their names and work", shown, HiddenAccountsTest::shortcuts);
        in(UI, () -> hide(SECOND, FRIEND, true));
        later("Of a hidden chat only its own is grey", "Person 22 on, " + app + " off", HiddenAccountsTest::shortcuts);
        in(UI, () -> hide(SECOND, FRIEND, false));
        toggle(SECOND);
        in(UI, () -> {
            Locks.open(SECOND);
            Accounts.clear(SECOND);
        });
        in(Utilities.globalQueue::postRunnable, () -> { });
        is("What a logout clears brings no name back", grey, shortcuts());
        in(UI, () -> {
            Accounts.switching(SECOND);
            Accounts.switching(USED);
        });
        later("The next time that the account is opened they are back", shown, HiddenAccountsTest::shortcuts);
    }

    /** The names of both, and whether the launcher may use them. */
    private static String shortcuts() {
        final Map<String, String> all = new HashMap<>();
        for (ShortcutInfo one : ApplicationLoader.applicationContext.getSystemService(ShortcutManager.class).getPinnedShortcuts()) all.put(one.getId(), one.getShortLabel() + (one.isEnabled() ? " on" : " off"));
        return all.get("neko_account_" + user(SECOND)) + ", " + all.get("sdid_" + FRIEND);
    }

    // endregion
    // region the code

    /** What would weaken a closed section is changed only on its own page, which asks for the code. */
    private static void guard() throws Exception {
        in(UI, () -> choose(STRICT, "Mom"));
        final String strict = chosen();
        in(UI, () -> SettingsRegistry.reset(null, USED));
        is("\"Reset all\" weakens no closed section", strict, chosen());
        BackupTest.restore(USED, file(new int[0], null));
        is("nor does a file of a phone where nothing was changed", strict, chosen());
        BackupTest.restore(USED, file(WEAK, "Dad"));
        is("nor one with weaker choices", strict, chosen());
        in(UI, () -> choose(WEAK, "Mom"));
        BackupTest.restore(USED, file(STRICT, "Dad"));
        is("A file makes them stricter", "0 0 0 0 0 0 1 Mom", chosen());
        final StringBuilder resets = new StringBuilder();
        for (String key : CHOICES) resets.append(setting(key).takes(null)).append(' ');
        is("In the search a long press resets only the one that is strict without a choice", "false false false false false true false ", resets);
        Vault.LOCKS.clear();
        BackupTest.restore(USED, file(WEAK, "Dad"));
        is("Without a code there is nothing to guard: the file counts", "1 0 0 0 0 0 1 Mom", chosen());
        Vault.LOCKS.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
        in(UI, () -> {
            for (String key : CHOICES) setting(key).reset(USED);
            LockSettings.fakeName.reset(USED);
        });
    }

    private static Setting setting(String key) {
        return SettingsRegistry.find(key).setting;
    }

    private static void choose(int[] values, String name) {
        for (int i = 0; i < CHOICES.length; i++) setting(CHOICES[i]).set(values[i]);
        LockSettings.fakeName.setText(USED, name);
    }

    private static String chosen() {
        final StringBuilder all = new StringBuilder();
        for (String key : CHOICES) all.append(setting(key).get()).append(' ');
        return all + LockSettings.fakeName.getText(USED);
    }

    private static String file(int[] values, String name) throws JSONException {
        final JSONObject app = new JSONObject();
        for (int i = 0; i < values.length; i++) app.put(CHOICES[i], values[i]);
        return new JSONObject().put("nekograph", 1).put("app", app.putOpt(LockSettings.fakeName.key, name)).put("account", new JSONObject()).toString();
    }

    /** The code opened the hidden accounts, then none is left or the feature goes. */
    private static void close() throws Exception {
        toggle(SECOND);
        in(UI, HiddenAccounts::open);
        final String open = shown();
        toggle(SECOND);
        final String none = shown();
        toggle(SECOND);
        is("The last hidden account is shown again: the next one that is hidden needs the code", "[1], then [0, 1, 2], then [0, 2]", open + ", then " + none + ", then " + shown());
        in(UI, () -> {
            HiddenAccounts.open();
            Vault.ACCOUNTS.clear();
            LockSettings.changed(Vault.ACCOUNTS);
        });
        final String off = shown();
        in(UI, () -> {
            Vault.ACCOUNTS.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
            LockSettings.changed(Vault.ACCOUNTS);
        });
        is("Turned off while they are open, all are shown; with a new code the hidden one is closed", "[0, 1, 2], then [0, 2]", off + ", then " + shown());
        toggle(SECOND);
    }

    /** What a logout clears first; nobody logs out here. */
    private static void logout() throws Exception {
        in(UI, () -> Locks.open(USED));
        in(UI, () -> Accounts.clear(THIRD));
        final boolean other = Locks.isOpen(USED);
        in(UI, () -> Accounts.clear(USED));
        is("The open section of hidden chats closes when its account logs out, not with another one", "true false", other + " " + Locks.isOpen());
    }

    /** The account in use after a link that names the second one. */
    private static int linked() throws Exception {
        final Uri link = Uri.parse("tg://openmessage?account_user_id=" + UserConfig.getInstance(SECOND).getClientUserId());
        in(UI, () -> LaunchActivity.instance.onNewIntent(new Intent(Intent.ACTION_VIEW, link)));
        final int account = UserConfig.selectedAccount;
        in(UI, () -> LaunchActivity.instance.switchToAccount(USED, true));
        return account;
    }

    /** At the end the hidden account is in use. */
    private static void outside() throws Exception {
        three("A link that names the second account opens it, and does nothing when it is hidden", SECOND, USED, USED, HiddenAccountsTest::linked);
        final TelegramMediaSession session = of(UI, () -> TelegramMediaSession.getInstance(ApplicationLoader.applicationContext));
        toggle(SECOND);
        in(UI, () -> LaunchActivity.instance.switchToAccount(SECOND, true));
        in(UI, () -> { });
        is("A car or another app that plays music gets the chats of an account that is not hidden", "1 0", UserConfig.selectedAccount + " " + SaveTest.field(session, "currentAccount"));
        final int account = of(UI, HiddenAccounts::outside);
        is("A window that Android or another app opens starts with such an account, and the section is closed", "0 0 false", account + " " + UserConfig.selectedAccount + " " + of(UI, HiddenAccounts::isUp));
        toggle(SECOND);
    }

    // endregion

    /** Android, the notifications and the bars follow a moment later. */
    private static void later(String claim, String expected, Callable<String> look) throws Exception {
        until(() -> expected.equals(look.call()));
        is(claim, expected, look.call());
    }
}
