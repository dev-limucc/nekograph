package org.nekograph.feature.lock;

import static org.nekograph.feature.lock.HiddenPagesTest.FRIENDS;
import static org.nekograph.feature.lock.HiddenPagesTest.PEOPLE;
import static org.nekograph.feature.lock.HiddenPagesTest.page;
import static org.nekograph.feature.lock.HiddenPagesTest.phoned;
import static org.nekograph.feature.lock.HiddenPagesTest.with;
import static org.nekograph.feature.lock.HiddenTest.CHANNEL;
import static org.nekograph.feature.lock.HiddenTest.FRIEND;
import static org.nekograph.feature.lock.HiddenTest.GROUP;
import static org.nekograph.feature.lock.HiddenTest.OTHER;
import static org.nekograph.feature.lock.HiddenTest.OWN;
import static org.nekograph.feature.lock.HiddenTest.PERSON;
import static org.nekograph.feature.lock.HiddenTest.STAGE;
import static org.nekograph.feature.lock.HiddenTest.UI;
import static org.nekograph.feature.lock.HiddenTest.WORK;
import static org.nekograph.feature.lock.HiddenTest.answer;
import static org.nekograph.feature.lock.HiddenTest.asked;
import static org.nekograph.feature.lock.HiddenTest.attempt;
import static org.nekograph.feature.lock.HiddenTest.both;
import static org.nekograph.feature.lock.HiddenTest.call;
import static org.nekograph.feature.lock.HiddenTest.held;
import static org.nekograph.feature.lock.HiddenTest.hide;
import static org.nekograph.feature.lock.HiddenTest.ids;
import static org.nekograph.feature.lock.HiddenTest.in;
import static org.nekograph.feature.lock.HiddenTest.is;
import static org.nekograph.feature.lock.HiddenTest.isHidden;
import static org.nekograph.feature.lock.HiddenTest.next;
import static org.nekograph.feature.lock.HiddenTest.of;
import static org.nekograph.feature.lock.HiddenTest.set;
import static org.nekograph.feature.lock.HiddenTest.until;

import android.app.Dialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;

import androidx.collection.LongSparseArray;

import org.nekograph.TestReceiver;
import org.nekograph.feature.ai.AiChatsTest;
import org.nekograph.feature.chatmenu.ChatSettingsPage;
import org.nekograph.feature.download.SaveTest;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.CacheByChatsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SaveToGallerySettingsHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Adapters.DialogsSearchAdapter;
import org.telegram.ui.Business.BusinessChatbotController;
import org.telegram.ui.CacheChatsExceptionsFragment;
import org.telegram.ui.CallLogActivity;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.Cells.GraySectionCell;
import org.telegram.ui.Cells.SessionCell;
import org.telegram.ui.ChatEditActivity;
import org.telegram.ui.ChatPullingDownDrawable;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SearchViewPager;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.GroupCreateActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.SaveToGallerySettingsActivity;
import org.telegram.ui.SessionsActivity;
import org.telegram.ui.Stories.recorder.StoryPrivacyBottomSheet;
import org.telegram.ui.bots.BotBiometry;
import org.telegram.ui.bots.BotBiometrySettings;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;

/**
 * Debug build only. The three hidden chats of {@link HiddenTest} at the places that are easily forgotten: what a page keeps of those that it does not show, the history of calls,
 * who is named in a row or to a screen reader, what ends together with the open section, what belongs to a hidden person, and the end of a search for music.
 */
final class HiddenRestTest {

    private static final int WIDGET = 990_002;
    private static final Class<TLMethod_messages_search> SEARCH = TLMethod_messages_search.class;

    private HiddenRestTest() {
    }

    /** Pages that save what stands on them, and buttons that take everything away: those that are not shown stay. */
    static void kept(int account) throws Exception {
        final TreeSet<Long> two = new TreeSet<>(Arrays.asList(FRIEND, PERSON)), saved = new TreeSet<>();
        final Callable<GroupCreateActivity> never = () -> {
            saved.clear();
            final GroupCreateActivity page = new GroupCreateActivity(with("isNeverShare", true, "chatAddType", 1));
            page.select(new ArrayList<>(two), false, false);
            page.setShowDiscardConfirm(true);
            page.setDelegate((premium, apps, people) -> saved.addAll(people));
            return page;
        };
        page(account, "The people of a rule of privacy", ids(FRIEND), ids(FRIEND, PERSON), never, HiddenPagesTest::nothing, page -> keys((LongSparseArray<?>) SaveTest.field(page, "selectedContacts")));
        page(account, "Their page asks about no change that nobody made", "true", "true", never, HiddenPagesTest::nothing, page -> call(page, "checkDiscard", false));
        page(account, "It saves those that it does not show", two.toString(), two.toString(), never, page -> {
            in(UI, () -> call(page, "onDonePressed", true));
            settled();
        }, page -> saved);

        attempt("Who may not see a story", () -> both(account, "\"Deselect all\" of those who may not see a story: whether it is there, who is left, whether it is still there", "true " + ids(PERSON) + " false", "true [] false", HiddenRestTest::deselected));

        page(account, "\"Delete all exceptions\" of kept files leaves", ids(PERSON), "[]", () -> {
            final CacheChatsExceptionsFragment page = new CacheChatsExceptionsFragment(with("type", CacheByChatsController.KEEP_MEDIA_TYPE_USER));
            final ArrayList<CacheByChatsController.KeepMediaException> some = new ArrayList<>();
            for (long id : two) some.add(new CacheByChatsController.KeepMediaException(id, CacheByChatsController.KEEP_MEDIA_ONE_DAY));
            page.setExceptions(some);
            return page;
        }, page -> {
            press(page, ((List<?>) SaveTest.field(page, "items")).size() - 2);
            settled();
        }, page -> {
            final List<Long> left = new ArrayList<>();
            for (Object one : (List<?>) SaveTest.field(page, "exceptionsDialogs")) left.add(((CacheByChatsController.KeepMediaException) one).dialogId);
            return left;
        });
        final int people = SharedConfig.SAVE_TO_GALLERY_FLAG_PEER;
        page(account, "\"Delete all exceptions\" of saving to the gallery leaves", ids(PERSON), "[]", () -> {
            for (long id : two) {
                final SaveToGallerySettingsHelper.DialogException one = new SaveToGallerySettingsHelper.DialogException();
                one.dialogId = id;
                UserConfig.getInstance(account).getSaveGalleryExceptions(people).put(id, one);
            }
            return new SaveToGallerySettingsActivity(with("type", people));
        }, page -> press(page, page.deleteAllExceptionsRow), page -> {
            final android.util.LongSparseArray<?> all = UserConfig.getInstance(account).getSaveGalleryExceptions(people);
            final List<Long> left = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) left.add(all.keyAt(i));
            return left;
        });

        attempt("Chats of a widget", () -> {
            final MessagesStorage storage = MessagesStorage.getInstance(account);
            storage.putWidgetDialogs(WIDGET, chosen(OTHER, PERSON, FRIEND, OWN));
            storage.putWidgetDialogs(WIDGET, chosen(FRIEND, OTHER));
            is("A widget whose chats are chosen anew keeps the hidden ones at their places", ids(FRIEND, PERSON, OTHER, OWN), of(storage.getStorageQueue()::postRunnable, () -> {
                final List<Long> ids = new ArrayList<>();
                final SQLiteCursor c = storage.getDatabase().queryFinalized("SELECT did FROM shortcut_widget WHERE id = " + WIDGET + " ORDER BY ord");
                while (c.next()) ids.add(c.longValue(0));
                c.dispose();
                return ids;
            }));
            storage.clearWidgetDialogs(WIDGET);
        });
    }

    /** Presses the button on the page of those who may not see a story; two people were chosen there. */
    private static String deselected() throws Exception {
        final StoryPrivacyBottomSheet sheet = new StoryPrivacyBottomSheet(LaunchActivity.instance, 86400, null);
        final ArrayList<Long> excluded = new ArrayList<>(Arrays.asList(FRIEND, PERSON));
        set(sheet, "excludedContacts", excluded);
        final Constructor<?> maker = Class.forName("org.telegram.ui.Stories.recorder.StoryPrivacyBottomSheet$Page").getDeclaredConstructor(StoryPrivacyBottomSheet.class, Context.class, int.class);
        maker.setAccessible(true);
        final GraySectionCell header = (GraySectionCell) SaveTest.field(maker.newInstance(sheet, LaunchActivity.instance, 2), "sectionCell");
        final AnimatedTextView button = (AnimatedTextView) SaveTest.field(header, "rightTextView");
        final boolean before = !TextUtils.isEmpty(button.getText());
        button.performClick();
        return before + " " + excluded + " " + !TextUtils.isEmpty(button.getText());
    }

    private static ArrayList<MessagesStorage.TopicKey> chosen(long... dialogs) {
        final ArrayList<MessagesStorage.TopicKey> all = new ArrayList<>();
        for (long id : dialogs) all.add(MessagesStorage.TopicKey.of(id, 0));
        return all;
    }

    /** Presses a row of this page, and then the button of the question that comes. */
    private static void press(Object page, int row) throws Exception {
        in(UI, () -> ((RecyclerListView) SaveTest.field(page, "recyclerListView")).clickItem(null, row));
        in(UI, () -> {
            final List<View> windows = AndroidUtilities.allGlobalViews();
            windows.get(windows.size() - 1).findViewWithTag(Dialog.BUTTON_POSITIVE).performClick();
        });
    }

    /** Waits until a page that closes itself is gone. */
    private static void settled() throws Exception {
        until(() -> !of(UI, () -> LaunchActivity.instance.getActionBarLayout().checkTransitionAnimation()));
    }

    private static List<Long> keys(LongSparseArray<?> of) {
        final List<Long> keys = new ArrayList<>();
        for (int i = 0; i < of.size(); i++) keys.add(of.keyAt(i));
        return keys;
    }

    // calls

    /** The newest two calls, and one of the others, are with a hidden person. */
    static void calls(int account) throws Exception {
        asked(SEARCH);
        final CallLogActivity page = of(UI, () -> {
            final CallLogActivity one = new CallLogActivity();
            HiddenTest.show(one);
            return one;
        });
        final Callable<String> there = () -> HiddenPagesTest.names(page) + " " + (((View) SaveTest.field(page, "otherItem")).getVisibility() == View.VISIBLE);
        try {
            answer(history(0), called(account, 20, PERSON, PERSON));
            soon("The page of calls has nothing to delete while it shows nobody", "[] false", there); // the button fades away
            answer(history(19), called(account, 18, FRIEND, PERSON));
            soon("and goes on by itself until it can show somebody", "[Person 1] true", there);
            Thread.sleep(300); // the end of a short list asks for more
            for (Object more : asked(SEARCH)) answer(more, new TLGen_messages_Messages_messages());

            in(UI, () -> {
                Locks.open(account);
                @SuppressWarnings("unchecked") final List<Integer> selected = (List<Integer>) SaveTest.field(page, "selectedIds");
                selected.add(20);
                call(page, "showOrUpdateActionMode");
            });
            final Object before = of(UI, () -> page.getSimpleActionBar().isActionModeShowed());
            in(UI, Locks::close);
            soon("A selected call with a hidden person is let go when the section closes", "true, then false", () -> before + ", then " + page.getSimpleActionBar().isActionModeShowed());

            asked(SEARCH);
            in(UI, () -> deleteAll(page));
            answer(history(0), called(account, 20, PERSON, PERSON, FRIEND, PERSON));
            final Class<TLMethod_messages_deleteMessages> some = TLMethod_messages_deleteMessages.class;
            is("\"Delete all calls\" deletes only those without a hidden person", "[18]", held(next(some), some).id);
            answer(history(17), new TLGen_messages_Messages_messages());
            soon("and the page shows nobody any more", "[] false", there);

            in(UI, () -> {
                Locks.open(account);
                deleteAll(page);
            });
            is("In the section it is the request of Telegram for all calls", true, next(TLMethod_messages_deletePhoneCallHistory.class) != null);
        } finally {
            in(UI, () -> {
                Locks.close();
                page.finishFragment(false);
            });
        }
    }

    private static void deleteAll(CallLogActivity page) throws Exception {
        call(page, "showDeleteAlert", true);
        ((AlertDialog) page.getVisibleDialog()).getButton(Dialog.BUTTON_POSITIVE).performClick();
    }

    /** The next question for the calls before this one; 0: for the newest. */
    private static Object history(int before) throws Exception {
        for (int i = 0; i < 50; i++) {
            for (Object one : asked(SEARCH)) if (held(one, SEARCH).offset_id == before) return one;
            Thread.sleep(100);
        }
        throw new IllegalStateException("not asked for the calls before " + before);
    }

    /** A call with each of these people, the first one with this id, the others below it. */
    private static TLGen_messages_Messages_messages called(int account, int id, long... people) {
        final TLGen_messages_Messages_messages calls = new TLGen_messages_Messages_messages();
        for (long person : people) {
            final TLRPC.Message call = phoned(account, person).messageOwner;
            call.id = id--;
            calls.messages.add(call);
        }
        return calls;
    }

    // names

    static void named(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        attempt("The next channel", () -> both(account, "The next channel with new posts, below the end of a channel", "null", String.valueOf(OWN), () -> {
            final TLGen_Dialog own = mc.dialogs_dict.get(OWN);
            final ArrayList<TLGen_Dialog> work = mc.dialogFiltersById.get(WORK).dialogs;
            final int flags = own.flags, unread = own.unread_count;
            own.flags |= 1;
            own.unread_count = 5;
            work.add(own);
            final TLGen_Dialog next = ChatPullingDownDrawable.getNextUnreadDialog(CHANNEL, 0, WORK, false, null);
            work.remove(own);
            own.flags = flags;
            own.unread_count = unread;
            return next == null ? null : next.id;
        }));

        final long known = 880_000_041L, secret = 880_000_042L, news = -990_041L, own = -990_042L;
        attempt("What a bot may be given", () -> {
            in(UI, () -> {
                for (long id : new long[]{known, secret}) {
                    final TLGen_User_user user = new TLGen_User_user();
                    user.id = id;
                    user.first_name = "Stranger";
                    mc.putUser(user, false);
                }
                for (long id : new long[]{news, own}) mc.putChat(channel(id), false);
                hide(account, secret, true);
                hide(account, own, true);
            });
            both(account, "People and channels without a chat that a bot may be given", ids(known) + " " + ids(news), ids(known, secret) + " " + ids(news, own),
                    () -> offered(account, new TLRPC.TL_requestPeerTypeUser(), known, secret) + " " + offered(account, new TLRPC.TL_requestPeerTypeBroadcast(), news, own));
            in(UI, () -> {
                hide(account, secret, false);
                hide(account, own, false);
            });
        });

        attempt("A row for a screen reader", () -> {
            final Callable<DialogCell> his = () -> row(LaunchActivity.getLastFragment().getFragmentView(), FRIEND);
            until(() -> of(UI, his) != null); // the list comes back when the section closes
            final Callable<String> said = () -> {
                final DialogCell row = his.call();
                row.onPopulateAccessibilityEvent(AccessibilityEvent.obtain());
                final String all = row.getContentDescription().toString();
                return all.contains("Person 1") + " " + all.contains("Message number 1") + " " + all.contains(LocaleController.getString(R.string.NekoLockedChat));
            };
            final String before = of(UI, said);
            in(UI, () -> lock(account, true));
            is("A screen reader hears the name of a locked chat and that it is locked, not its last message", "true true false, then true false true", before + ", then " + of(UI, said));
            in(UI, () -> lock(account, false));
        });

        final SharedPreferences fingers = ApplicationLoader.applicationContext.getSharedPreferences(BotBiometry.PREF + account, Context.MODE_PRIVATE);
        fingers.edit().putBoolean(FRIEND + "_requested", true).putBoolean(PERSON + "_requested", true).commit();
        page(account, "Bots that asked for the fingerprint", FRIENDS, PEOPLE, BotBiometrySettings::new, HiddenPagesTest::nothing, HiddenPagesTest::names);
        fingers.edit().clear().commit();
        attempt("A website", () -> both(account, "The bot of a website where he is logged in", "Chrome, Android", "Person 2, Chrome, Android", () -> {
            final TLGen_WebAuthorization site = new TLGen_WebAuthorization();
            site.bot_id = PERSON;
            site.domain = "example.org";
            site.browser = "Chrome";
            site.platform = "Android";
            site.ip = site.region = "";
            final SessionCell row = new SessionCell(LaunchActivity.instance, 1);
            row.setSession(site, false);
            return ((TextView) SaveTest.field(row, "detailTextView")).getText();
        }));
        final TLGen_account_ConnectedBots helpers = new TLGen_account_ConnectedBots();
        for (long id : new long[]{FRIEND, PERSON}) {
            final TLGen_ConnectedBot bot = new TLGen_ConnectedBot();
            bot.bot_id = id;
            helpers.connected_bots.add(bot);
        }
        page(account, "Bots that answer for him, on the page of his devices", ids(FRIEND), ids(FRIEND, PERSON), () -> new SessionsActivity(0), page -> {
            for (Object one : asked(TLMethod_account_getConnectedBots.class)) answer(one, helpers);
        }, page -> {
            final List<Long> bots = new ArrayList<>();
            for (Object bot : (List<?>) SaveTest.field(page, "bots")) bots.add(((TLGen_ConnectedBot) bot).bot_id);
            return bots;
        });
        in(UI, () -> BusinessChatbotController.getInstance(account).invalidate(false));

        page(account, "The row with the group of a channel, on the page where it is edited", "false", "true", () -> {
            final TLGen_ChatFull_channelFull about = new TLGen_ChatFull_channelFull();
            about.id = -CHANNEL;
            about.linked_chat_id = -GROUP;
            final ChatEditActivity page = new ChatEditActivity(with("chat_id", -CHANNEL));
            page.setInfo(about);
            return page;
        }, HiddenPagesTest::nothing, page -> ((View) SaveTest.field(page, "linkedCell")).getVisibility() == View.VISIBLE);
    }

    /** Those of these people or channels that a page lists which a bot has opened. */
    private static String offered(int account, TLRPC.RequestPeerType kind, long... some) throws Exception {
        final DialogsActivity page = new DialogsActivity(null);
        set(page, "requestPeerType", kind);
        final Set<Long> all = new HashSet<>();
        for (TLGen_Dialog one : page.getDialogsArray(account, DialogsActivity.DIALOGS_TYPE_BOT_REQUEST_PEER, 0, false)) all.add(one.id);
        final List<Long> found = new ArrayList<>();
        for (long id : some) if (all.contains(id)) found.add(id);
        return found.toString();
    }

    private static TLGen_Chat_channel channel(long dialog) {
        final TLGen_Chat_channel channel = new TLGen_Chat_channel();
        channel.id = -dialog;
        channel.title = "Channel";
        channel.photo = new TLRPC.TL_chatPhotoEmpty();
        channel.broadcast = true;
        return channel;
    }

    private static DialogCell row(View in, long dialog) {
        if (in instanceof DialogCell && ((DialogCell) in).getDialogId() == dialog) return (DialogCell) in;
        if (!(in instanceof ViewGroup)) return null;
        for (int i = 0; i < ((ViewGroup) in).getChildCount(); i++) {
            final DialogCell row = row(((ViewGroup) in).getChildAt(i), dialog);
            if (row != null) return row;
        }
        return null;
    }

    static void lock(int account, boolean on) {
        if (on) Vault.LOCKS.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
        Vault.LOCKS.mark(account, FRIEND, on);
        if (!on) Vault.LOCKS.clear();
        Locks.refresh(account);
    }

    // the end of the open section

    /** Searches and selections that would go on naming somebody after the section was closed, and a chat in a sheet that is gone. */
    static void ends(int account) throws Exception {
        final DialogsActivity list = (DialogsActivity) LaunchActivity.getLastFragment();
        final Callable<String> state = () -> SaveTest.field(list, "searching") + " " + list.getActionBar().isActionModeShowed() + " " + SaveTest.field(list, "selectedDialogs");
        attempt("A search in the list of chats", () -> {
            in(UI, () -> {
                Locks.open(account);
                list.search("Person", false);
                call(list, "showOrUpdateActionMode", PERSON, null);
            });
            final String before = of(UI, state);
            in(UI, Locks::close);
            soon("A search and what is selected in it end when the section closes", "true true " + ids(PERSON) + ", then false false []", () -> before + ", then " + state.call());
            in(UI, () -> {
                list.search("Person", false);
                Locks.refresh(account);
            });
            is("News about locked chats leave a search alone", "true false []", of(UI, state));
            in(UI, () -> LockSettings.toggleHidden(list, Collections.singletonList(FRIEND), () -> { }));
            soon("Who gets hidden is not found any more by a search that is still open", "false false []", state);
            in(UI, () -> hide(account, FRIEND, false));
        });

        attempt("Selected contacts", () -> {
            final ContactsActivity page = of(UI, () -> {
                final ContactsActivity one = new ContactsActivity(null);
                HiddenTest.show(one);
                return one;
            });
            final Callable<String> selected = () -> page.getSimpleActionBar().isActionModeShowed() + " " + keys((LongSparseArray<?>) SaveTest.field(page, "selectedContacts"));
            try {
                in(UI, () -> {
                    Locks.open(account);
                    select(page, FRIEND);
                    select(page, PERSON);
                });
                final String before = of(UI, selected);
                in(UI, Locks::close);
                soon("Selected contacts are let go when one of them gets hidden", "true " + ids(FRIEND, PERSON) + ", then false []", () -> before + ", then " + selected.call());
                in(UI, () -> {
                    select(page, FRIEND);
                    Locks.refresh(account);
                });
                is("and stay selected when none does", "true " + ids(FRIEND), of(UI, selected));
            } finally {
                in(UI, () -> page.finishFragment(false));
            }
        });

        attempt("Recent searches", () -> {
            for (long id : new long[]{FRIEND, PERSON}) DialogsSearchAdapter.putRecentSearch(account, id);
            in(MessagesStorage.getInstance(account).getStorageQueue()::postRunnable, () -> { });
            in(UI, list::createSearchViewPager);
            final DialogsSearchAdapter found = ((SearchViewPager) SaveTest.field(list, "searchViewPager")).dialogsSearchAdapter;
            final Callable<String> recent = () -> {
                final TreeSet<Long> ids = new TreeSet<>();
                for (Object one : (List<?>) SaveTest.field(found, "filteredRecentSearchObjects")) ids.add(((DialogsSearchAdapter.RecentSearchObject) one).did);
                return ids.toString();
            };
            in(UI, found::loadRecentSearch);
            soon("Recent searches name no hidden chat", ids(FRIEND), recent);
            in(UI, () -> Locks.open(account));
            soon("in the section they do", ids(FRIEND, PERSON), recent);
            in(UI, Locks::close);
            soon("and after it no more", ids(FRIEND), recent);
        });

        attempt("A sheet", () -> {
            final Callable<String> open = () -> LaunchActivity.instance.sheetFragmentsStack.size() + " " + Gate.isInside(account, FRIEND);
            in(UI, () -> sheet(list));
            final String before = of(UI, open);
            in(UI, () -> LaunchActivity.getLastFragment().getParentLayout().getBottomSheet().dismiss());
            soon("A chat is left together with the sheet where it took the place of another page", "1 true, then 0 false", () -> before + ", then " + open.call());

            final Callable<String> asks = () -> LaunchActivity.instance.sheetFragmentsStack.size() + " " + Gate.isCovered(LaunchActivity.getLastFragment());
            in(UI, () -> {
                lock(account, true);
                sheet(list);
            });
            final String waits = of(UI, asks);
            in(UI, () -> ((Cover) SaveTest.field(Gate.class, "cover")).onBackPressed());
            soon("Back at the question for its code closes the sheet", "1 true, then 0 false", () -> waits + ", then " + asks.call());
            in(UI, () -> lock(account, false));

            in(UI, () -> {
                sheet(list);
                Vault.ACCOUNTS.set("1234", SharedConfig.PASSCODE_TYPE_PIN);
                Vault.ACCOUNTS.mark(account, 0, true);
                HiddenAccounts.leave();
                Vault.ACCOUNTS.mark(account, 0, false);
                Vault.ACCOUNTS.clear();
            });
            soon("A sheet closes together with its hidden account", "0 false", open);
        });
    }

    /** Over this page, with a page of one chat first and one of another chat in its place, as after "Message" in a profile. */
    private static void sheet(BaseFragment page) {
        page.showAsSheet(new ChatSettingsPage(OTHER));
        LaunchActivity.getLastFragment().getParentLayout().presentFragment(new ChatSettingsPage(FRIEND), true, true, false, false);
    }

    private static void select(ContactsActivity page, long person) throws Exception {
        @SuppressWarnings("unchecked") final LongSparseArray<TLGen_User> selected = (LongSparseArray<TLGen_User>) SaveTest.field(page, "selectedContacts");
        selected.put(person, page.getMessagesController().getUser(person));
        call(page, "updateSelectedCount", false);
        page.getSimpleActionBar().showActionMode(false);
    }

    /** Judges as soon as it is right, or after five seconds. */
    static void soon(String claim, String expected, Callable<String> look) throws Exception {
        until(() -> expected.equals(of(UI, look)));
        is(claim, expected, of(UI, look));
    }

    // what belongs to a hidden chat

    static void kin(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final long hers = DialogObject.makeEncryptedDialogId(51), other = DialogObject.makeEncryptedDialogId(52);
        attempt("Secret chats", () -> {
            in(UI, () -> {
                secret(mc, 51, PERSON);
                secret(mc, 52, FRIEND);
            });
            is("A new secret chat with a hidden person is hidden at once", "true false", isHidden(account, hers, other));
            toggle(PERSON);
            is("They are shown together", "false false false", isHidden(account, PERSON, hers, other));
            toggle(PERSON);
            is("and hidden together", "true true false", isHidden(account, PERSON, hers, other));
            toggle(hers);
            is("also when the secret chat is the one that is shown again", "false false false", isHidden(account, PERSON, hers, other));
            in(UI, () -> {
                hide(account, PERSON, true);
                mc.dialogs_dict.remove(hers);
                mc.dialogs_dict.remove(other);
            });
        });
        attempt("Direct messages", () -> {
            final TLGen_Chat_channel direct = channel(-990_105L);
            direct.monoforum = true;
            direct.linked_monoforum_id = -OWN;
            in(STAGE, () -> mc.putChat(direct, false));
            is("The direct messages of a hidden channel are hidden at once", "true", isHidden(account, -direct.id));
            in(UI, () -> hide(account, -direct.id, false));
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) attempt("Android's settings", () -> {
            final NotificationManager settings = (NotificationManager) ApplicationLoader.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE);
            for (long id : new long[]{FRIEND, PERSON}) settings.createNotificationChannel(new NotificationChannel(account + "channel_" + id + "_1", DialogObject.getName(account, id), NotificationManager.IMPORTANCE_LOW));
            in(UI, () -> Locks.refresh(account));
            in(Utilities.globalQueue::postRunnable, () -> { });
            final List<String> names = new ArrayList<>();
            for (NotificationChannel one : settings.getNotificationChannels()) if (HiddenPagesTest.NAME.matcher(one.getName()).matches()) names.add(one.getName().toString());
            is("Android's settings of the app name no hidden person", FRIENDS, names);
            settings.deleteNotificationChannel(account + "channel_" + FRIEND + "_1");
        });

        attempt("AI chats", () -> {
            AiChatsTest.create(account, "Alone", 0);
            AiChatsTest.create(account, "A friend", FRIEND);
            AiChatsTest.create(account, "A secret", PERSON);
            final List<String> closed = AiChatsTest.titles(account);
            in(UI, () -> Locks.open(account));
            final List<String> open = AiChatsTest.titles(account);
            in(UI, Locks::close);
            is("AI chats with a text of a hidden chat are listed only in the section", "[A friend, Alone], in the section [A secret, A friend, Alone]", closed + ", in the section " + open);
            in(UI, () -> lock(account, true));
            is("and never with a text of a locked chat", "[Alone]", AiChatsTest.titles(account));
            in(UI, () -> lock(account, false));
            AiChatsTest.clear();
        });
    }

    /** A secret chat with its row in the lists. */
    private static void secret(MessagesController mc, int id, long person) {
        final TLRPC.TL_encryptedChat chat = new TLRPC.TL_encryptedChat();
        chat.id = id;
        chat.user_id = person;
        mc.putEncryptedChat(chat, false);
        final TLGen_Dialog_dialog row = new TLGen_Dialog_dialog();
        row.id = DialogObject.makeEncryptedDialogId(id);
        mc.dialogs_dict.put(row.id, row);
    }

    /** As the entry "Hide" or "Unhide" of a chat. */
    private static void toggle(long dialog) throws Exception {
        in(UI, () -> LockSettings.toggleHidden(LaunchActivity.getLastFragment(), Collections.singletonList(dialog), () -> { }));
    }

    // music

    /** Three songs were found, two of them in hidden chats. */
    static void music(int account) throws Exception {
        final MediaController player = MediaController.getInstance();
        final MessageObject song = TestReceiver.message(account, 9);
        final MediaController.PlaylistGlobalSearchParams search = new MediaController.PlaylistGlobalSearchParams("song", FRIEND, 0, 0, null);
        search.totalCount = 3;
        asked(SEARCH);
        in(UI, () -> {
            @SuppressWarnings("unchecked") final List<MessageObject> songs = (List<MessageObject>) SaveTest.field(player, "playlist");
            songs.add(song);
            set(player, "playingMessageObject", song);
            set(player, "playlistClassGuid", ConnectionsManager.generateClassGuid());
            set(player, "playlistGlobalSearchParams", search);
            player.loadMoreMusic();
        });
        answer(next(SEARCH), new TLGen_messages_Messages_messages());
        is("The player asks no more for songs when an empty answer came", true, search.endReached);
        in(UI, () -> player.cleanupPlayer(true, true));
    }
}
