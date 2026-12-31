package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.net.Uri;
import android.view.View;

import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.design.Progress;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.lock.ChatLockTest;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.SettingsActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the owner of a bot can do with its chats, without a network: the first of two made-up accounts is a person, the second the bot. */
public final class BotChatsTest {

    private static final int PERSON = 0, BOT = 1, DATE = 1766600000, YEAR = 365 * 86400;
    /** Only a command; stopped after an answer; a talk; a command with a word and stopped; an old talk; only a command, but locked; two that have no chat yet. */
    private static final long START = 880_000_041L, LEFT = START + 1, TALK = START + 2, LINK = START + 3, OLD = START + 4, LOCKED = START + 5, NEW = START + 6, NOBODY = START + 7;

    private static BotPage page;
    private static File file;
    private static Map<Long, Integer> found;
    private static String said;

    private BotChatsTest() {
    }

    public static String run() {
        final MessagesController.DialogFilter work = new MessagesController.DialogFilter();
        final String[] folders = new String[1];
        return new Proof("bots")
                .then(0, () -> {
                    UserConfig.getInstance(BOT).getCurrentUser().bot = true;
                    fill();
                })
                .until(5000, () -> isThere(START) && isThere(LOCKED))
                .then(0, () -> {
                    Proof.that(isThere(START) && isThere(OLD), "chats put into the database come into the chat list", isThere(START));
                    settings(BOT);
                })
                .then(1500, () -> {
                    Proof.that(row(Hook.BOT_ROW) != null && row(1) == null, "the settings of a bot have a row for its chats instead of the account page", row(1));
                    Proof.that(Hook.settingsPage(Hook.BOT_ROW) instanceof BotPage, "it opens the page of the bot", Hook.settingsPage(Hook.BOT_ROW));
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(300, () -> settings(PERSON))
                .then(1500, () -> {
                    Proof.that(row(Hook.BOT_ROW) == null && row(1) != null, "the settings of a person are as before", row(1));
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(300, () -> {
                    page = new BotPage();
                    page.setCurrentAccount(BOT);
                    LaunchActivity.getLastFragment().presentFragment(page);
                })
                .then(1200, () -> find(BotChats.Filter.COMMANDS, Integer.MAX_VALUE))
                .until(3000, () -> found != null)
                .then(0, () -> {
                    Proof.that(are(START, LINK), "only /start and /stop: also a command with a word, no chat with an answer, no locked one", found);
                    find(BotChats.Filter.STOPPED, Integer.MAX_VALUE);
                })
                .until(3000, () -> found != null)
                .then(0, () -> {
                    Proof.that(are(LEFT, LINK), "the last message is /stop", found);
                    find(BotChats.Filter.BEFORE, DATE - 1000);
                })
                .until(3000, () -> found != null)
                .then(0, () -> {
                    Proof.that(are(OLD), "before a day", found);
                    find(BotChats.Filter.BEFORE, Integer.MAX_VALUE);
                })
                .until(3000, () -> found != null)
                .then(0, () -> {
                    Proof.that(are(START, LEFT, TALK, LINK, OLD), "a locked chat is in no list", found);
                    file = new File(FileLoader.getInternalCacheDir(), "bots_test.db");
                    file.delete();
                    write(new Progress(page));
                })
                .until(8000, () -> said != null)
                .then(0, () -> {
                    Proof.that(formatString(R.string.NekoBotSavedMessages, 5, 11).equals(said), "the backup has every chat and message but one that is on its way", said);
                    Proof.that(count("messages_v2 WHERE uid = " + LOCKED) == 0 && count("dialogs WHERE did = " + LOCKED) == 0 && count("users WHERE uid = " + LOCKED) == 0, "nothing of a locked chat is in the file", "something");
                    tap(R.string.NekoBotDelete, 5);
                })
                .then(700, () -> {
                    final String all = Proof.dialog();
                    Proof.that(all.contains(getString(R.string.NekoBotCommands)) && all.contains(getString(R.string.NekoBotStopped)) && all.contains(getString(R.string.NekoBotBefore)), "deleting starts with three filters", all);
                    Proof.tap(getString(R.string.NekoBotCommands));
                })
                .until(4000, () -> LaunchActivity.getLastFragment() instanceof BotDeletePage)
                .then(700, () -> {
                    final BotDeletePage list = (BotDeletePage) LaunchActivity.getLastFragment();
                    final Set<?> ticked = (Set<?>) SaveTest.field(list, "ticked");
                    Proof.that(ticked.size() == 2 && Proof.screen().contains("Guest 41"), "what is found is listed, all of it ticked", ticked);
                    ((View) SaveTest.field(list, "delete")).performClick();
                })
                .then(700, () -> {
                    Proof.that(Proof.dialog().contains(formatPluralString("ChatsSelected", 2)) && Proof.dialog().contains(getString(R.string.NekoBotDeleteAsk)), "the question names the number", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(8000, () -> LaunchActivity.getLastFragment() == page)
                .then(700, () -> {
                    Proof.that(Proof.note().contains(formatString(R.string.NekoBotDeleted, 2)), "then it says how many are gone", Proof.note());
                    Proof.that(stored("dialogs WHERE did", START, LINK) == 0 && stored("messages_v2 WHERE uid", START, LINK) == 0 && stored("dialogs WHERE did", LEFT, TALK, OLD, LOCKED) == 4, "these two are gone from the phone and no others", stored("dialogs WHERE did", START, LINK));
                    Proof.that(Proof.asked(BOT, TLMethod_messages_deleteHistory.class) == null, "Telegram is not asked to delete them", "asked");
                    BotBackup.restore(page, Uri.fromFile(file));
                })
                .until(8000, () -> Proof.note().contains(formatString(R.string.NekoBotRestored, 2, 3)))
                .then(0, () -> Proof.that(Proof.note().contains(formatString(R.string.NekoBotRestored, 2, 3)), "the backup brings both back with their messages", Proof.note()))
                .until(4000, () -> isThere(START) && isThere(LINK))
                .then(0, () -> {
                    Proof.that(stored("messages_v2 WHERE uid", START, LINK) == 3 && isThere(START) && isThere(LINK), "they stand in the chat list again", stored("messages_v2 WHERE uid", START, LINK));
                    BotBackup.restore(page, Uri.fromFile(file));
                })
                .until(8000, () -> Proof.note().contains(getString(R.string.NekoBotNothing)))
                .then(0, () -> {
                    Proof.that(Proof.note().contains(getString(R.string.NekoBotNothing)), "a second time there is nothing new", Proof.note());
                    final SQLiteDatabase copy = new SQLiteDatabase(file.getPath());
                    copy.executeFast("UPDATE about SET bot = 5").stepThis().dispose();
                    copy.close();
                    BotBackup.restore(page, Uri.fromFile(file));
                })
                .until(8000, () -> Proof.note().contains(getString(R.string.NekoBotOther)))
                .then(0, () -> {
                    Proof.that(Proof.note().contains(getString(R.string.NekoBotOther)), "the file of another bot is refused", Proof.note());
                    file.delete();
                    work.id = 7;
                    work.name = "Work, or not";
                    work.color = -1;
                    work.alwaysShow.addAll(Arrays.asList(START, LOCKED));
                    work.neverShow.add(OLD);
                    MessagesController.getInstance(BOT).addFilter(work, false);
                    folders[0] = String.join("\n", BotLists.folders(BOT));
                    Proof.that(folders[0].endsWith(",Work, or not,," + START + "," + OLD), "a folder is one line, without its locked chat", folders[0]);
                    Proof.that(BotLists.addFolders(BOT, folders[0]) == 0, "it is not added a second time", "added");
                    MessagesController.getInstance(BOT).removeFilter(work);
                    Proof.that(BotLists.addFolders(BOT, folders[0]) == 1 && String.join("\n", BotLists.folders(BOT)).endsWith(",Work, or not,," + START + "," + OLD), "deleted, it comes back from its line", BotLists.folders(BOT));
                    Proof.forget(BOT, TLMethod_users_getUsers.class);
                    BotLists.addPeople(page, START + ", " + NEW + "\n" + NOBODY + ";");
                })
                .until(4000, () -> Proof.asked(BOT, TLMethod_users_getUsers.class) != null)
                .then(0, () -> {
                    final List<Long> asked = new ArrayList<>();
                    for (TLGen_InputUser one : Proof.asked(BOT, TLMethod_users_getUsers.class).getValue().id) asked.add(one.user_id);
                    Proof.that(asked.equals(Arrays.asList(NEW, NOBODY)), "of a list of IDs only people without a chat are asked for", asked);
                    answer(user(NEW), new TLGen_User_userEmpty());
                })
                .until(4000, () -> isThere(NEW))
                .then(300, () -> Proof.that(isThere(NEW) && !isThere(NOBODY) && Proof.note().contains(formatString(R.string.NekoBotChatsAdded, 1)), "who exists gets a chat", Proof.note()))
                .run();
    }

    // the made-up chats

    private static void fill() {
        chat(START, DATE, "/start");
        chat(LEFT, DATE + 10, "/start", ">Hello", "/stop");
        chat(TALK, DATE + 20, "/start", ">Hello", "What can you do?", "Anybody?");
        chat(LINK, DATE + 30, "/start friend", "/stop");
        chat(OLD, DATE - YEAR, "Good day", ">Hello");
        chat(LOCKED, DATE + 40, "/start");
        ChatLockTest.lock(BOT, LOCKED, true);
        final MessagesStorage storage = MessagesStorage.getInstance(BOT);
        storage.getStorageQueue().postRunnable(() -> {
            // as while a change of it is on its way
            run(storage, "UPDATE messages_v2 SET send_state = 3 WHERE uid = " + TALK + " AND mid = 1");
            BotChats.show(BOT);
        });
    }

    /** From the oldest message on; those of the bot begin with ">". */
    private static void chat(long person, int date, String... texts) {
        final TLGen_User user = user(person);
        MessagesController.getInstance(BOT).putUser(user, false);
        final TLGen_messages_Messages_messages all = new TLGen_messages_Messages_messages();
        for (int i = 0; i < texts.length; i++) all.messages.add(message(person, i + 1, date - (texts.length - 1 - i) * 60, texts[i]));
        final MessagesStorage storage = MessagesStorage.getInstance(BOT);
        storage.putUsersAndChats(new ArrayList<>(Collections.singletonList(user)), new ArrayList<>(), true, true);
        storage.putMessages(all, person, -1, 0, false, 0, 0);
        storage.getStorageQueue().postRunnable(() -> run(storage, "REPLACE INTO dialogs(did, date, unread_count, last_mid, inbox_max, outbox_max, last_mid_i, unread_count_i, pts, date_i, pinned, flags, folder_id, data, unread_reactions, last_mid_group, ttl_period, unread_poll_votes) VALUES("
                + person + "," + date + ",0," + texts.length + ",0,0,0,0,0,0,0,0,0,NULL,0,NULL,0,0)"));
    }

    private static TLGen_User user(long id) {
        final TLGen_User_user user = new TLGen_User_user();
        user.id = id;
        user.first_name = "Guest " + id % 100;
        user.access_hash = id;
        user.flags = 1 | 2;
        return user;
    }

    private static TLRPC.Message message(long person, int id, int date, String text) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = id;
        m.date = date;
        m.dialog_id = person;
        m.peer_id = MessagesController.getInstance(BOT).getPeer(person);
        m.out = text.startsWith(">");
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = m.out ? UserConfig.getInstance(BOT).getClientUserId() : person;
        m.flags = m.out ? 256 | 2 : 256;
        m.message = m.out ? text.substring(1) : text;
        m.media = new TLRPC.TL_messageMediaEmpty();
        return m;
    }

    private static void run(MessagesStorage storage, String sql) {
        try {
            storage.getDatabase().executeFast(sql).stepThis().dispose();
        } catch (Exception e) {
            Proof.say("FAIL " + sql + ": " + e);
        }
    }

    // looking at the app

    private static boolean isThere(long chat) {
        return MessagesController.getInstance(BOT).dialogs_dict.get(chat) != null;
    }

    private static void settings(int account) {
        final SettingsActivity settings = new SettingsActivity();
        settings.setCurrentAccount(account);
        LaunchActivity.getLastFragment().presentFragment(settings);
    }

    /** One of the settings page in front, or null. The accounts above have numbers too. */
    private static UItem row(int id) throws Exception {
        final UniversalAdapter rows = ((UniversalRecyclerView) SaveTest.field(LaunchActivity.getLastFragment(), "listView")).adapter;
        for (int i = 0; i < rows.getItemCount(); i++) {
            final UItem one = rows.getItem(i);
            if (one.id == id && one.instanceOf(SettingsActivity.SettingCell.Factory.class)) return one;
        }
        return null;
    }

    private static void tap(int name, int id) {
        page.onClick(UItem.asButton(id, R.drawable.msg_delete, getString(name)), null, 0, 0, 0);
    }

    private static void find(BotChats.Filter filter, int until) {
        found = null;
        BotChats.find(BOT, filter, until, new Progress(page), chats -> found = new LinkedHashMap<>(chats));
    }

    private static boolean are(Long... chats) {
        return found != null && found.keySet().equals(new HashSet<>(Arrays.asList(chats)));
    }

    private static void write(Progress progress) {
        said = null;
        new Thread(() -> {
            String text;
            try {
                text = String.valueOf(BotBackup.write(BOT, file, progress));
            } catch (Exception e) {
                text = e.toString();
            }
            final String result = text;
            AndroidUtilities.runOnUIThread(() -> said = result);
        }).start();
    }

    /** Rows of the backup. */
    private static int count(String what) throws Exception {
        final SQLiteDatabase copy = new SQLiteDatabase(file.getPath());
        try {
            return copy.executeInt("SELECT COUNT(*) FROM " + what);
        } finally {
            copy.close();
        }
    }

    /** Rows of these chats on the phone; seen through a second connection. */
    private static int stored(String where, Long... chats) throws Exception {
        final SQLiteDatabase database = BotChats.open(BOT);
        try {
            int all = 0;
            for (long chat : chats) all += database.executeInt("SELECT COUNT(*) FROM " + where + " = " + chat);
            return all;
        } finally {
            database.close();
        }
    }

    /** What the server knows about the people of the list. */
    private static void answer(TLGen_User... people) throws Exception {
        final Vector<TLGen_User> all = new Vector<>(TLGen_User::TLdeserialize);
        all.objects.addAll(Arrays.asList(people));
        final NativeByteBuffer answer = new NativeByteBuffer(all.getObjectSize());
        all.serializeToStream(answer);
        ConnectionsManager.onRequestComplete(BOT, Proof.asked(BOT, TLMethod_users_getUsers.class).getKey(), (long) SaveTest.field(answer, "address"), 0, null, 0, 0, 0, 0);
    }
}
