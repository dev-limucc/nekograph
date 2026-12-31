package org.nekograph.feature.kept;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.content.DialogInterface;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ReplacementSpan;
import android.util.Log;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.core.NekoDb;
import org.nekograph.core.Setting;
import org.nekograph.core.StoredMessages;
import org.nekograph.core.UserMap;
import org.nekograph.feature.chatmenu.ChatSettingsPage;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.input.Translator;
import org.nekograph.feature.message.DoubleTap;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.select.ChatSelection;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.TranslateController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Deleted messages and earlier texts on their whole way: updates, pushes, both databases, files, the chat on the screen. Each part runs on a thread of its own, waits until
 * all the others are through and judges by what is stored. Needs the made-up list of chats ("home 24") and no login, so nothing leaves the phone.
 */
public final class Kept2Test {

    private static final long PEOPLE = 880_000_000, GROUPS = -990_000;
    private static final int TIMER = 1 << 25;
    /** What the server refuses for a message that it does not have. */
    private static final List<Integer> REFUSED = Arrays.asList(ChatActivity.OPTION_REPLY, ChatActivity.OPTION_EDIT, ChatActivity.OPTION_PIN, ChatActivity.OPTION_UNPIN, ChatActivity.OPTION_COPY_LINK, ChatActivity.OPTION_REPORT_CHAT,
            ChatActivity.OPTION_VIEW_REPLIES_OR_THREAD, ChatActivity.OPTION_STATISTICS, ChatActivity.OPTION_VIEW_STATISTICS, ChatActivity.OPTION_FACT_CHECK, ChatActivity.OPTION_UNVOTE, ChatActivity.OPTION_STOP_POLL_OR_QUIZ);

    private final int account, now = (int) (System.currentTimeMillis() / 1000);
    private final MessagesController mc;
    private final MessagesStorage storage;
    /** The chat of this part. */
    private long chat;

    private Kept2Test(int account) {
        this.account = account;
        mc = MessagesController.getInstance(account);
        storage = MessagesStorage.getInstance(account);
    }

    /** n: the number of a made-up group, for the parts that only open a page or look at one. */
    public static String run(int account, String part, int n) {
        new Thread(() -> {
            try {
                new Kept2Test(account).run(part, n);
            } catch (Throwable e) {
                final Throwable cause = e.getCause() == null ? e : e.getCause();
                say("FAIL " + part + ": " + cause + " at " + Arrays.stream(cause.getStackTrace()).filter(line -> line.getClassName().contains("nekograph")).findFirst().orElse(null));
                Log.e("NekoTest", part, e);
            }
            say(part + " is through");
        }, "kept2").start();
        return "kept2 " + part;
    }

    private void run(String part, int n) throws Exception {
        chat = GROUPS - n;
        switch (part) {
            case "tables":
                tables();
                break;
            case "push":
                push();
                break;
            case "emptied":
                emptied();
                break;
            case "own":
                own();
                break;
            case "limits":
                limits();
                break;
            case "edits":
                edits();
                break;
            case "files":
                files();
                break;
            case "album":
                album();
                break;
            case "menu":
                menu();
                break;
            case "cold":
                cold();
                break;
            case "guarded":
                guarded();
                break;
            case "many":
                many();
                break;
            case "again":
                again();
                break;
            case "detached":
                detached();
                break;
            case "begun":
                begun();
                break;
            case "member":
                member();
                break;
            case "counted":
                counted();
                break;
            case "readtime":
                readTime();
                break;
            case "translated":
                translated();
                break;
            case "room":
                room();
                break;
            case "nothing":
                nothing();
                break;
            case "cleaned":
                cleaned();
                break;
            case "logout":
                logout();
                break;
            case "settings":
                main(() -> LaunchActivity.getSafeLastFragment().presentFragment(new ChatSettingsPage(chat)));
                break;
            case "cleared":
                is("no row, no bin and no message is left of them", " false false", rows() + " " + Kept.hasDeleted(account, chat) + " " + stored().contains(4));
                break;
            default:
                throw new IllegalArgumentException("no such part");
        }
    }

    // region the parts

    private void tables() throws Exception {
        // type, the id it was asked for, then the ids of the page
        table("how far the phone knows a chat after a page of its history", Kept2Test::stretch, new String[][]{{"2 0 11 20", "11 end"}, {"3 0 11 20", "11 end"}, {"0 0 11 20", "11 20"}, {"0 31 11 20", "11 31"}, {"0 15 11 20", "11 20"}, {"1 20 21 30", "20 30"},
                {"1 0 21 30", "1 30"}, {"3 15 11 20", "11 20"}, {"2 15 11 20", "11 20"}, {"4 0 11 20", "11 20"}, {"2 0", "1 end"}, {"0 0", "1 end"}, {"0 15", "1 15"}, {"1 15", "nothing"}, {"3 15", "nothing"}, {"4 0", "nothing"}});
        // sizes in MB, the oldest first
        table("which copies make room", sizes -> {
            final List<Long> all = new ArrayList<>();
            for (int size : sizes) all.add((long) size << 20);
            return "" + KeptFiles.firstThatStays(all);
        }, new String[][]{{"", "0"}, {"100 100 100 100", "0"}, {"250 250", "0"}, {"300 300", "1"}, {"600", "1"}, {"200 200 200", "1"}, {"100 500", "1"}, {"400 400 400", "2"}});
        // MB of the file, MB that are free
        table("which files are copied", mb -> "" + KeptFiles.fits((long) mb[0] << 20, (long) mb[1] << 20), new String[][]{{"150 350", "true"}, {"151 900", "false"}, {"10 210", "true"}, {"10 209", "false"}, {"0 900", "false"}});
        // the timer, how long ago it was sent
        table("whose timer has run out", time -> {
            final TLRPC.Message m = message(1);
            m.ttl_period = time[0];
            m.date = now - time[1];
            return "" + Kept.isOver(account, m);
        }, new String[][]{{"0 99999", "false"}, {"86400 60", "false"}, {"3600 7200", "true"}, {"60 30", "true"}});
    }

    /** A deletion that comes by push, by update and by both; what is only in a notification; what is never kept. */
    private void push() throws Exception {
        begin(GROUPS - 3, 12);
        set(Kept.deleted, 1);
        final ChatActivity page = open();
        pushDelete(9, 10);
        delete(9, 10);
        is("a push and the update tell of the same two: each is kept once", "9d 10d", rows());
        is("they are still in the chat", true, stored().containsAll(Arrays.asList(9, 10)));
        seen("and have a bin before their time", "9 10", () -> bins(page));

        sql("DELETE FROM messages_v2 WHERE uid=" + chat + " AND mid=8");
        delete(8);
        is("one that is only on the screen, like a comment, is kept from there", "8d 9d 10d", rows());

        noticed(13, "Only in the push", "Person 1: Only in the push");
        noticed(14, "Person 1 pinned a message", "Person 1 pinned a message");
        pushDelete(13, 14);
        is("one that was only in its notification comes into the chat", "Only in the push", text(13));
        is("a note that something has happened does not", "8d 9d 10d 13d", rows());
        is("their notes for a restart are taken away", 0, number("SELECT COUNT(*) FROM unread_push_messages WHERE uid=" + chat));
        is("it counts as one new message and is the last of the chat", "1 13", dialog("unread_count") + " " + dialog("last_mid"));
        is("the list of chats says the same", "1 13", main(() -> mc.dialogs_dict.get(chat).unread_count + " " + mc.dialogs_dict.get(chat).top_message));

        final TLGen_MessageAction renamed = new TLGen_MessageAction_messageActionChatEditTitle();
        renamed.title = "New name";
        page(-1, 0, Arrays.asList(over(16), line(15, renamed)));
        is("a service line is there; Telegram may have taken the one with a timer already", true, stored().contains(15));
        delete(15, 16);
        is("they go as in Telegram: nobody would want them back", "8d 9d 10d 13d false false", rows() + " " + stored().contains(15) + " " + stored().contains(16));

        set(Kept.deleted, 0);
        delete(7);
        pushDelete(6);
        is("switched off, everything is as in Telegram", "8d 9d 10d 13d false false", rows() + " " + stored().contains(7) + " " + stored().contains(6));
    }

    /** Telegram throws its tables away and loads the chat again. */
    private void emptied() throws Exception {
        begin(GROUPS - 7, 9);
        set(Kept.deleted, 1);
        delete(3, 4, 5, 6);
        final byte[] over = NekoDb.pack(over(6));
        neko(db -> {
            db.execSQL("UPDATE kept_message SET data=NULL WHERE dialog_id=" + chat + " AND msg_id=3");
            db.execSQL("UPDATE kept_message SET data=? WHERE dialog_id=" + chat + " AND msg_id=6", new Object[]{over});
        });
        storage.clearLocalDatabase();
        settle();
        is("the tables are emptied, nothing is forgotten", "[9] 3t 4d 5d 6d", stored() + " " + rows());
        page(MessagesController.LOAD_FROM_UNREAD, 0, messages(9, 8, 7));
        is("only the end of the chat is loaded: nothing comes into the gap before it", "[7, 8, 9]", stored());
        page(MessagesController.LOAD_BACKWARD, 7, messages(2, 1));
        is("the rest is loaded: they are back, but not the one whose timer has run out", "[1, 2, 4, 5, 7, 8, 9]", stored());
        is("a bin that has lost its message is forgotten", "4d 5d 6d", rows());
        is("nothing counts as new", 0, dialog("unread_count"));

        delete(9);
        sql("DELETE FROM messages_v2 WHERE uid=" + chat, "DELETE FROM messages_holes WHERE uid=" + chat, "UPDATE dialogs SET last_mid=8 WHERE did=" + chat);
        page(MessagesController.LOAD_FROM_UNREAD, 0, messages(8, 7, 2, 1));
        is("a channel is loaded anew: the newest one is back too", "[1, 2, 4, 5, 7, 8, 9]", stored());
        is("and is the last of the chat again", 9, dialog("last_mid"));
        final ChatActivity page = open();
        seen("all have their bins", "4 5 9", () -> bins(page));
    }

    /** What he deletes himself is forgotten. */
    private void own() throws Exception {
        begin(GROUPS - 11, 12);
        set(Kept.deleted, 1);
        set(Kept.edits, 1);
        final Set<Long> others = new HashSet<>(Kept.chats(account));
        others.remove(chat);
        final int kept = numberOfRows(others);
        delete(3, 4, 5, 6, 7, 8);
        ownEdit(5, "Before 5", "Text 5");
        is("six are kept, one of them with an earlier text", "3d 4d 5d 5e 6d 7d 8d", rows());
        main(() -> {
            mc.deleteMessages(new ArrayList<>(Collections.singletonList(5)), null, null, chat, 0, true, ChatActivity.MODE_DEFAULT);
            return null;
        });
        settle();
        is("he deletes one with the menu: forgotten with its text", "3d 4d 6d 7d 8d false", rows() + " " + stored().contains(5));
        storage.deleteUserChatHistory(chat, author(3));
        settle();
        is("he deletes all of a member", "4d 6d 8d false", rows() + " " + stored().contains(3));
        deleteChat(2);
        is("he takes the chat only from this phone: they stay", "4d 6d 8d", rows());
        deleteChat(1);
        is("he deletes the history: forgotten", " false", rows() + " " + Kept.hasDeleted(account, chat));
        is("other chats keep theirs", kept, numberOfRows(others));
    }

    private void limits() throws Exception {
        begin(GROUPS - 15, 502);
        set(Kept.deleted, 1);
        final int[] ids = new int[501];
        for (int i = 0; i < ids.length; i++) ids[i] = i + 1;
        delete(ids);
        is("501 deletions at once: only the oldest loses its text", "501 rows, bins only: 1", traces());
        delete(502);
        is("one more: the next oldest too", "502 rows, bins only: 1 2", traces());
        is("all have a bin", 502, Kept.deletedIn(account, chat).size());
    }

    private void edits() throws Exception {
        begin(GROUPS - 23, 7);
        set(Kept.deleted, 0);
        set(Kept.edits, 1);
        ownEdit(2, "Text 2", "Changed 2");
        is("an edit of his own: the text before it, with its bold word", "Text 2 (1)", earlier(2));
        ownEdit(2, "Text 2", "Changed 2");
        is("the same text is not kept twice", "Text 2 (1)", earlier(2));
        ownEdit(2, "Changed 2", "Changed 2");
        is("only the picture was changed: nothing to keep", "Text 2 (1)", earlier(2));
        final TLGen_Update_updateEditChannelMessage update = new TLGen_Update_updateEditChannelMessage();
        for (int i = 0; i < 2; i++) {
            update.message = edited(3, "Changed 3");
            update(update);
        }
        is("an edit by others, told twice", "Text 3 (0)", earlier(3));

        for (int i = 0; i < 2; i++) page(MessagesController.LOAD_FROM_UNREAD, 0, Arrays.asList(message(7), message(6), edited(5, "Text 5"), edited(4, "Changed 4")));
        is("an edit that is found in a loaded page, twice", "Text 4 (0)", earlier(4));
        is("the new text takes its place", "Changed 4", text(4));
        is("something was changed, but not the text: nothing to keep", "", earlier(5));

        for (int i = 1; i <= 25; i++) ownEdit(6, "Version " + i, "Version " + (i + 1));
        final String[] all = earlier(6).split(", ");
        is("the last 20 of a message", "20: Version 6 (1) to Version 25 (1)", all.length + ": " + all[0] + " to " + all[all.length - 1]);
        set(Kept.edits, 0);
        ownEdit(7, "Text 7", "Changed 7");
        is("switched off: nothing", "", earlier(7));
    }

    private void files() throws Exception {
        begin(PEOPLE + 6, 0);
        set(Kept.deleted, 1);
        set(KeptFiles.on, 1);
        say("note: " + (folder().getParentFile().getUsableSpace() >> 20) + " MB are free, 200 have to stay so");
        page(-1, 0, Arrays.asList(photo(304), photo(303), photo(302), photo(301)));
        delete(301, 302);
        is("a private chat: both are kept", "301d 302d", rows());
        is("and their files are copied", "301 302", copies());
        is("no gallery shows them", true, new File(folder(), ".nomedia").exists());
        is("the cache is cleaned", "true true", file(301).delete() + " " + file(302).delete());
        open(() -> KeptPage.deleted(chat));
        settle();
        is("the list puts the files back", "90301 90302", file(301).length() + " " + file(302).length());
        main(() -> {
            MessageActions.removeFiles(Collections.singletonList(new MessageObject(account, photo(301, false), false, false)));
            return null;
        });
        settle();
        is("he deletes a file: its copy does not bring it back", "302 false", copies() + " " + file(301).exists());
        main(() -> {
            Kept.remove(account, chat, Collections.singletonList(302));
            return null;
        });
        settle();
        is("he deletes a message of the list: its copy goes too", "301d ", rows() + " " + copies());
        set(KeptFiles.on, 0);
        delete(303);
        is("switched off: kept without a copy", "301d 303d ", rows() + " " + copies());
        set(KeptFiles.on, 1);
        delete(304);
        final String before = copies();
        is("the storage page frees what they take", "304 90304 ", before + " " + on(MediaFile.disk::postRunnable, KeptFiles::clear) + " " + copies());
    }

    private void album() throws Exception {
        begin(GROUPS - 3, 0);
        set(Kept.deleted, 1);
        set(Kept.edits, 1);
        final List<TLRPC.Message> parts = new ArrayList<>();
        for (int id = 205; id > 200; id--) {
            final TLRPC.Message part = photo(id, false);
            part.grouped_id = 5150;
            part.flags |= 131072;
            if (id == 201) part.message = "Caption";
            parts.add(part);
        }
        page(-1, 0, parts);
        final ChatActivity page = open();
        is("an album can be answered and pinned", "true true", has(menu(page, 203), ChatActivity.OPTION_REPLY, ChatActivity.OPTION_PIN));
        delete(202, 204);
        seen("two of five are deleted", true, () -> isBeforeTime(page, "2/5 "));
        is("what is left can be answered, but the album not pinned", "true false", has(menu(page, 203), ChatActivity.OPTION_REPLY, ChatActivity.OPTION_PIN));
        is("a deleted part cannot be answered", "false false", has(menu(page, 202), ChatActivity.OPTION_REPLY, ChatActivity.OPTION_PIN));

        delete(201, 203, 205);
        seen("all are deleted: only the bin", "201 202 203 204 205 false", () -> bins(page) + " " + isBeforeTime(page, "/5 "));
        ownEdit(201, "Old caption", "Caption");
        final String title = getString(R.string.NekoEditsTitle);
        final List<Integer> offer = new ArrayList<>(), options = new ArrayList<>();
        for (int id = 201; id <= 205; id++) {
            for (Map.Entry<Integer, String> entry : menu(page, id).entrySet()) {
                if (!title.equals(entry.getValue())) continue;
                offer.add(id);
                options.add(entry.getKey());
            }
        }
        is("the caption was edited: every part offers its history", "[201, 202, 203, 204, 205]", offer);
        main(() -> MessageMenu.click(page, options.get(3), find(page, 204), page.getValidGroupedMessage(find(page, 204))));
        seen("and it is the one of the caption", "Old caption", () -> main(() -> {
            final BaseFragment top = LaunchActivity.getSafeLastFragment();
            return top instanceof KeptPage && shown((KeptPage) top).size() == 1 ? shown((KeptPage) top).get(0).messageOwner.message : top.getClass().getSimpleName();
        }));
    }

    /** What can be done with a kept message. */
    private void menu() throws Exception {
        final long to = PEOPLE + 1;
        begin(GROUPS - 3, 12);
        set(Kept.deleted, 1);
        set(Protection.saving, 0);
        page(-1, 0, mine(10, 9));
        sql("DELETE FROM messages_v2 WHERE mid<0 AND uid=" + to);
        final ChatActivity page = open();
        is("before: reactions and editing", "true true", can(page, 11, 9));
        delete(9, 11);
        is("deleted: no reactions, no editing", "false false", can(page, 11, 9));
        is("an ordinary message is answered and pinned", "true true", has(menu(page, 12), ChatActivity.OPTION_REPLY, ChatActivity.OPTION_PIN));
        is("and one of mine edited", "true", has(menu(page, 10), ChatActivity.OPTION_EDIT));
        is("a kept one has nothing that the server refuses", "[]", refused(menu(page, 11)));
        is("nor has a kept one of mine", "[]", refused(menu(page, 9)));
        is("it is still copied, forwarded and deleted", "true true true", has(menu(page, 11), ChatActivity.OPTION_COPY, ChatActivity.OPTION_FORWARD, ChatActivity.OPTION_DELETE));
        set(DoubleTap.in, 2);
        seen("a double tap answers an ordinary message, but not a kept one", "true false", () -> main(() -> DoubleTap.waits(page, cell(page, 12)) + " " + DoubleTap.waits(page, cell(page, 11))));
        set(DoubleTap.in, 0);
        is("\"select between\" leaves them out", "[8, 10]", between(page, 7, 12));
        main(() -> SendMessagesHelper.getInstance(account).sendMessage(new ArrayList<>(Collections.singletonList(find(page, 11))), to, false, false, true, 0, 0));
        seen("it is forwarded as a new message, although saving is switched off", "waiting [text Text 11]", () -> on(storage.getStorageQueue()::postRunnable, () -> ProtectedTest.waiting(account, to)));
    }

    /** The app has just been started. */
    private void cold() throws Exception {
        chat = GROUPS - 7;
        final ChatActivity page = open();
        seen("the first chat after a start shows its bins", "4 5 9", () -> bins(page));
    }

    private void guarded() throws Exception {
        final Class<?> type = Class.forName("org.nekograph.feature.lock.Vault");
        final Object locks = field(type, "LOCKS").get(null);
        final Method set = type.getDeclaredMethod("set", String.class, int.class), mark = type.getDeclaredMethod("mark", int.class, long.class, boolean.class);
        set.setAccessible(true);
        mark.setAccessible(true);
        final Method clear = type.getDeclaredMethod("clear");
        clear.setAccessible(true);
        // of this one are the newest rows
        chat = GROUPS - 15;
        set.invoke(locks, "1234", 0);
        for (boolean lock : new boolean[]{true, false}) {
            mark.invoke(locks, account, chat, lock);
            final ChatActivity page = open(() -> KeptPage.deleted(0));
            final Set<Boolean> own = main(() -> shown(page).stream().map(m -> m.getDialogId() == chat).collect(Collectors.toSet()));
            is(lock ? "the list over all chats leaves a locked one out" : "unlocked, it is there", lock ? "[false]" : "[true]", own);
        }
        clear.invoke(locks);
    }

    /** More than 20 000: what it does to the rows and to the list. */
    private void many() throws Exception {
        final Map<Long, Map<Integer, Integer>> marks = marks();
        final long user = UserConfig.getInstance(account).getClientUserId();
        chat = GROUPS - 3;
        final byte[] data = NekoDb.pack(message(1));
        neko(db -> {
            for (int i = 0; i < 20_000; i++) {
                final long dialog = GROUPS - (i % 2 == 0 ? 3 : 11);
                db.execSQL("INSERT INTO kept_message(user_id, dialog_id, msg_id, kind, date, data) VALUES(?,?,?,1,?,?)", new Object[]{user, dialog, 10_000 + i, now - 90_000 + i, data});
                marks.computeIfAbsent(dialog, k -> new ConcurrentHashMap<>()).put(10_000 + i, Kept.DELETED);
            }
        });
        set(Kept.deleted, 1);
        begin(PEOPLE + 2, 0);
        page(-1, 0, messages(401));
        delete(401);
        is("the newest 20 000 of all stay whole", 20_000, count(" kind=1 AND data IS NOT NULL"));
        is("and this one is among them", "401d", rows());
        final long start = System.currentTimeMillis();
        final ChatActivity page = open(() -> KeptPage.deleted(0));
        final int rows = main(() -> shown(page).size());
        is("the list begins with the newest 100", 100, rows);
        say("note: the list of 20 000 was there after " + (System.currentTimeMillis() - start) + " ms");
    }

    private static String ids(List<?> asked) {
        final List<Object> ids = new ArrayList<>();
        for (Object one : asked) ids.add(one instanceof TLGen_InputMessage_inputMessageID ? ((TLGen_InputMessage_inputMessageID) one).id : one);
        return ids.toString();
    }

    /** The app asks the server again for messages that it does not have any more. */
    private void again() throws Exception {
        begin(GROUPS - 3, 12);
        set(Kept.deleted, 0);
        answer(reload(ChatActivity.MODE_DEFAULT, 8), empty(8));
        is("switched off: an empty message takes its place, as in Telegram", null, text(8));
        page(-1, 0, messages(8));
        set(Kept.deleted, 1);
        final ChatActivity page = open();
        delete(10, 11);
        final Map.Entry<TLMethod_channels_getMessages, RequestDelegate> three = reload(ChatActivity.MODE_DEFAULT, 9, 10, 11), scheduled = reload(ChatActivity.MODE_SCHEDULED, 10);
        is("the server is not asked for kept ones, but for a scheduled one with the same number", "[9] [10]", ids(three.getKey().id) + " " + ids(scheduled.getKey().id));
        answer(scheduled);
        answer(three, empty(9));
        is("it does not have the last one either: it is kept", "9d 10d 11d Text 9", rows() + " " + text(9));
        seen("and stays on the screen", "9 10 11 Text 9", () -> bins(page) + " " + main(() -> find(page, 9).messageText));
        final Map.Entry<TLMethod_channels_getMessages, RequestDelegate> late = reload(ChatActivity.MODE_DEFAULT, 7);
        delete(7);
        answer(late, empty(7));
        is("one that is deleted before the answer comes is kept once and stays", "7d 9d 10d 11d Text 7", rows() + " " + text(7));
        page(-1, 0, Collections.singletonList(empty(10)));
        is("an older version has lost one that way", null, text(10));
        page(MessagesController.LOAD_FROM_UNREAD, 0, messages(12, 8, 6));
        is("it is back with the next page of the history", "Text 10", text(10));
    }

    /** What a message has given to its chat goes with it. */
    private void detached() throws Exception {
        begin(GROUPS - 7, 10);
        set(Kept.deleted, 1);
        final ChatActivity group = open();
        storage.updatePinnedMessages(chat, list(9, 5), true, -1, 0, false, null);
        seen("two messages are pinned", "[9, 5] 2", () -> pinned(group));
        delete(9);
        seen("one of them is deleted: it is not pinned any more", "[5] 1", () -> pinned(group));
        delete(5);
        seen("the other one too: nothing is pinned", "[] 0", () -> pinned(group));
        giveKeyboard(8);
        seen("a bot has given its keyboard to the group", "8 1", () -> keyboard(group));
        delete(8);
        seen("its message is deleted: the keyboard goes", "null 0", () -> keyboard(group));

        begin(PEOPLE + 9, 0);
        page(-1, 0, messages(510));
        final ChatActivity bot = open();
        giveKeyboard(511);
        seen("a keyboard in the chat with a bot", "511 1", () -> keyboard(bot));
        delete(511);
        seen("goes the same way", "null 0", () -> keyboard(bot));
    }

    /** What he has begun with a message ends when it is deleted. */
    private void begun() throws Exception {
        begin(GROUPS - 3, 12);
        set(Kept.deleted, 1);
        final List<TLRPC.Message> mine = mine(10, 9);
        // a member can edit only a new one
        mine.get(1).date = now - 60;
        page(-1, 0, mine);
        final ChatActivity page = open();
        draft(page, 6);
        main(() -> {
            page.applyDraftMaybe(true);
            return null;
        });
        is("a draft brings its answer back", "6", of(page, "replyingMessageObject"));
        main(() -> {
            page.hideFieldPanel(false);
            page.showFieldPanelForReply(find(page, 8));
            return null;
        });
        draft(page, 8);
        delete(7);
        is("another message is deleted: he goes on answering", "8", of(page, "replyingMessageObject"));
        delete(8);
        seen("the one that he answers: the answer ends", "null 0", () -> of(page, "replyingMessageObject") + " " + of(page, "fieldPanelShown"));
        main(() -> {
            page.applyDraftMaybe(true);
            return null;
        });
        is("its draft does not bring it back", "null", of(page, "replyingMessageObject"));
        draft(page, 0);

        main(() -> {
            page.startEditingMessageObject(find(page, 10));
            return null;
        });
        is("he edits one of his own", "10", of(page, "editingMessageObject"));
        delete(10);
        seen("it is deleted: that ends too", "null 0", () -> of(page, "editingMessageObject") + " " + of(page, "fieldPanelShown"));
        main(() -> {
            AndroidUtilities.hideKeyboard(page.getFragmentView());
            return null;
        });

        touch(page, 11, true);
        seen("a menu is open", true, () -> isMenuOpen(page));
        delete(11);
        seen("its message is deleted: it closes", false, () -> isMenuOpen(page));

        main(() -> mc.getChat(-chat).creator = false);
        touch(page, 12, false);
        call(page, "addToSelectedMessages", new Class<?>[]{MessageObject.class, boolean.class}, main(() -> find(page, 9)), false);
        is("a member has selected his own message and another: one can be edited, one not deleted", "1 1", of(page, "canEditMessagesCount") + " " + of(page, "cantDeleteMessagesCount"));
        delete(9, 12);
        seen("both are deleted: none can be edited, both can go from this phone", "0 0", () -> of(page, "canEditMessagesCount") + " " + of(page, "cantDeleteMessagesCount"));
        main(() -> {
            page.clearSelectionMode();
            return null;
        });
    }

    /** How a kept message is deleted: by a member without rights, and in a private chat. */
    private void member() throws Exception {
        begin(GROUPS - 11, 12);
        set(Kept.deleted, 1);
        main(() -> mc.getChat(-chat).creator = false);
        final ChatActivity group = open();
        delete(11);
        is("a member cannot delete what others have written, but he can when it is only on this phone", "false true", has(menu(group, 10), ChatActivity.OPTION_DELETE) + " " + has(menu(group, 11), ChatActivity.OPTION_DELETE));
        final AlertDialog question = question(group, 11);
        final String texts = texts(question);
        is("he is asked without \"for everyone\"", "true false", texts.contains("|" + getString(R.string.AreYouSureDeleteSingleMessage) + "|") + " " + texts.contains("|" + getString(R.string.AreYouSureDeleteSingleMessageMega) + "|"));
        asked(TLMethod_channels_deleteMessages.class);
        main(() -> question.getButton(DialogInterface.BUTTON_POSITIVE).performClick());
        settle();
        final List<Integer> sent = new ArrayList<>();
        for (TLMethod_channels_deleteMessages request : asked(TLMethod_channels_deleteMessages.class).keySet()) sent.addAll(request.id);
        is("it is gone, and the server is not told its number", " false []", rows() + " " + stored().contains(11) + " " + sent);

        begin(PEOPLE + 5, 0);
        page(-1, 0, messages(532, 531));
        final ChatActivity person = open();
        delete(532);
        final boolean before = mc.canRevokePmInbox;
        mc.canRevokePmInbox = true;
        final List<Boolean> both = new ArrayList<>();
        for (int id : new int[]{531, 532}) both.add(texts(question(person, id)).contains("|" + formatString(R.string.DeleteMessagesOptionAlso, "Person 5") + "|"));
        mc.canRevokePmInbox = before;
        is("\"also delete for\" is offered for an ordinary message only", "[true, false]", both);
    }

    /** A line like "... took a screenshot" is not kept: it must not count as unread for ever. */
    private void counted() throws Exception {
        begin(PEOPLE + 13, 0);
        set(Kept.deleted, 1);
        final TLRPC.Message line = line(521, new TLGen_MessageAction_messageActionScreenshotTaken()), text = message(522);
        line.unread = text.unread = true;
        storage.putMessages(new ArrayList<>(Arrays.asList(line, text)), true, true, false, 0, 0, 0);
        settle();
        main(() -> {
            final TLGen_Dialog d = mc.dialogs_dict.get(chat);
            d.unread_count = 2;
            d.top_message = 522;
            return null;
        });
        is("a line and a message have come", "2 2", unread());
        delete(521);
        is("the line is deleted: one is unread, in the tables and in the list", "1 1", unread());
    }

    /** The server cannot say when a message was read that it does not have. */
    private void readTime() throws Exception {
        begin(PEOPLE + 10, 0);
        set(Kept.deleted, 1);
        page(-1, 0, mine(534, 533));
        mc.dialogs_read_outbox_max.put(chat, 600);
        final ChatActivity page = open();
        delete(534);
        for (int id : new int[]{533, 534}) {
            asked(TLMethod_messages_getOutboxReadDate.class);
            touch(page, id, true);
            seen(id == 533 ? "his own message: the menu is open" : "a kept one: the menu is open", true, () -> isMenuOpen(page));
            is(id == 533 ? "and asks when it was read" : "and asks nothing", id == 533 ? 1 : 0, asked(TLMethod_messages_getOutboxReadDate.class).size());
            main(() -> {
                page.closeMenu();
                return null;
            });
            Thread.sleep(300);
        }
    }

    /** One number that the server does not know would leave the whole list untranslated. */
    private void translated() throws Exception {
        begin(PEOPLE + 21, 0);
        set(Kept.deleted, 1);
        set(Translator.google, 0);
        page(-1, 0, messages(546, 545, 544, 543, 542));
        delete(544, 546);
        asked(TLMethod_messages_translateText.class);
        final Method push = TranslateController.class.getDeclaredMethod("pushToTranslate", MessageObject.class, String.class, Utilities.Callback4.class);
        push.setAccessible(true);
        final Utilities.Callback4<Boolean, Integer, TLRPC.TL_textWithEntities, String> done = (transcription, id, text, language) -> {
        };
        main(() -> {
            for (int id : new int[]{543, 542, 544, 546, 545}) push.invoke(mc.getTranslateController(), new MessageObject(account, message(id), false, false), "uz", done);
            return null;
        });
        // it collects for a moment
        Thread.sleep(400);
        final List<Object> sent = new ArrayList<>();
        for (TLMethod_messages_translateText request : asked(TLMethod_messages_translateText.class).keySet()) sent.add(request.peer != null ? request.id : request.text.stream().map(text -> text.text).collect(Collectors.toList()));
        is("kept messages are translated by their texts, the others by their numbers", "[[543, 542], [Text 544, Text 546], [545]]", sent);
    }

    /** Older copies go only for a new one that has come. */
    private void room() throws Exception {
        chat = PEOPLE + 17;
        final long user = UserConfig.getInstance(account).getClientUserId();
        for (int id = 1; id <= 5; id++) copy(user, id, 100L << 20).setLastModified(System.currentTimeMillis() - 60_000 + id * 1000);
        say("note: " + (folder().getUsableSpace() >> 20) + " MB are free, 200 have to stay so");
        final File good = new File(folder().getParentFile(), "good.jpg");
        try (FileOutputStream out = new FileOutputStream(good)) {
            out.write(new byte[1000]);
        }
        // a folder cannot be copied
        for (File file : new File[]{folder().getParentFile(), good}) {
            final int id = file == good ? 7 : 6;
            on(MediaFile.disk::postRunnable, () -> {
                KeptFiles.save(Collections.singletonList(file), Collections.singletonList(user + "_" + chat + "_" + id + "_new.jpg"));
                return null;
            });
            is(file == good ? "a new one has come: the oldest makes room" : "500 MB are full, a new one cannot be copied: the old ones stay", file == good ? "2 3 4 5 7" : "1 2 3 4 5", copies());
        }
        on(MediaFile.disk::postRunnable, KeptFiles::clear);
        good.delete();
    }

    private void nothing() throws Exception {
        begin(GROUPS - 23, 3);
        final KeptPage page = open(() -> KeptPage.deleted(chat));
        final int clear = field(KeptPage.class, "CLEAR").getInt(null);
        main(() -> page.onIconClick(clear));
        seen("\"Clear\" in an empty list says that nothing is there", true, () -> main(() -> Check.note().contains(getString(R.string.NekoKeptEmpty))));
    }

    /** The storage page asks before the only copies go. The cache of the app is cleaned with them. */
    private void cleaned() throws Exception {
        chat = PEOPLE + 22;
        copy(UserConfig.getInstance(account).getClientUserId(), 551, 1000);
        final BaseFragment page = main(LaunchActivity::getSafeLastFragment);
        for (int button : new int[]{DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_POSITIVE}) {
            final View sheet = decor(popup(page, () -> Storage.cleaner.open.run(page)));
            final Dialog question = popup(page, () -> say("note: " + Check.press(sheet, getString(R.string.NekoStorageKept)) + " " + Check.press(sheet, getString(R.string.ClearMediaCache))));
            is("the files of deleted messages are ticked: it asks", true, question instanceof AlertDialog && texts(question).contains(getString(R.string.NekoStorageKeptText)));
            main(() -> ((AlertDialog) question).getButton(button).performClick());
            final boolean no = button == DialogInterface.BUTTON_NEGATIVE;
            if (no) Thread.sleep(800);
            seen(no ? "\"Cancel\": they stay" : "\"Delete\": they go", no ? "551" : "", this::copies);
        }
    }

    /** He leaves the account. The last part: there are no chats afterwards. */
    private void logout() throws Exception {
        begin(GROUPS - 15, 5);
        set(Kept.deleted, 1);
        set(Kept.edits, 1);
        delete(3, 4);
        ownEdit(2, "Before 2", "Text 2");
        final long user = UserConfig.getInstance(account).getClientUserId(), other = user + 77;
        neko(db -> db.execSQL("INSERT INTO kept_message(user_id, dialog_id, msg_id, kind, date) VALUES(?,?,5,1,?)", new Object[]{other, chat, now}));
        copy(user, 3, 1000);
        copy(other, 5, 1000);
        for (int type : new int[]{0, 1}) {
            main(() -> {
                mc.performLogout(type);
                return null;
            });
            // the first page of the app comes in
            Thread.sleep(1500);
            settle();
            is(type == 0 ? "the server has ended the session: all that was kept stays" : "he has logged out himself: it goes, but not what another account has kept", type == 0 ? "2e 3d 4d 5t true 3 5" : "5t false 5", rows() + " " + Kept.hasDeleted(account, chat) + " " + copies());
        }
    }

    // endregion
    // region what the server and he do

    /** The chat has only these texts, 1 to n, and all are read. */
    private void begin(long dialog, int n) throws Exception {
        chat = dialog;
        Kept.forgetChat(account, dialog);
        sql("DELETE FROM messages_v2 WHERE uid=" + dialog, "DELETE FROM messages_holes WHERE uid=" + dialog, "DELETE FROM unread_push_messages WHERE uid=" + dialog,
                "UPDATE dialogs SET unread_count=0, last_mid=" + n + ", inbox_max=" + n + ", outbox_max=" + n + " WHERE did=" + dialog);
        main(() -> {
            final TLGen_Dialog d = mc.dialogs_dict.get(dialog);
            d.unread_count = 0;
            d.top_message = d.read_inbox_max_id = d.read_outbox_max_id = n;
            mc.dialogs_read_inbox_max.put(dialog, n);
            if (dialog < 0) mc.getChat(-dialog).creator = true;
            return null;
        });
        final int[] ids = new int[n];
        for (int i = 0; i < n; i++) ids[i] = n - i;
        if (n > 0) page(-1, 0, messages(ids));
        settle();
    }

    private static long author(int id) {
        return PEOPLE + 1 + id % 2;
    }

    private TLRPC.Message message(int id) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = id;
        m.date = now - 40_000 + id * 60;
        m.dialog_id = chat;
        m.peer_id = mc.getPeer(chat);
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = chat > 0 ? chat : author(id);
        m.flags = 256;
        m.message = "Text " + id;
        m.media = new TLRPC.TL_messageMediaEmpty();
        return m;
    }

    private List<TLRPC.Message> messages(int... ids) {
        final List<TLRPC.Message> all = new ArrayList<>();
        for (int id : ids) all.add(message(id));
        return all;
    }

    private List<TLRPC.Message> mine(int... ids) {
        final List<TLRPC.Message> all = messages(ids);
        for (TLRPC.Message m : all) {
            m.out = true;
            m.from_id.user_id = UserConfig.getInstance(account).getClientUserId();
            m.flags |= 2;
        }
        return all;
    }

    /** A line about something that has happened. */
    private TLRPC.Message line(int id, TLGen_MessageAction action) {
        final TLRPC.Message m = new TLRPC.TL_messageService();
        m.id = id;
        m.date = now;
        m.dialog_id = chat;
        m.peer_id = m.from_id = mc.getPeer(chat);
        m.flags = 256;
        m.action = action;
        return m;
    }

    /** What the server answers for a message that it does not have. */
    private TLRPC.Message empty(int id) {
        final TLRPC.Message m = new TLRPC.TL_messageEmpty();
        m.id = id;
        m.flags = 1;
        m.peer_id = mc.getPeer(chat);
        return m;
    }

    private TLRPC.Message edited(int id, String text) {
        final TLRPC.Message m = message(id);
        m.message = text;
        m.edit_date = now;
        m.flags |= TLRPC.MESSAGE_FLAG_EDITED;
        return m;
    }

    /** Its timer has run out long ago. */
    private TLRPC.Message over(int id) {
        final TLRPC.Message m = message(id);
        m.ttl_period = 60;
        m.flags |= TIMER;
        return m;
    }

    private TLRPC.Message photo(int id) throws Exception {
        return photo(id, true);
    }

    /** here: its file is on the phone, 90 000 + id bytes long. */
    private TLRPC.Message photo(int id, boolean here) throws Exception {
        final TLRPC.Message m = message(id);
        m.message = "";
        m.media = ProtectedTest.photo(800_000 + id);
        m.flags |= TLRPC.MESSAGE_FLAG_HAS_MEDIA;
        if (!here) return m;
        final File file = MediaFile.of(new MessageObject(account, m, false, false)).place();
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(new byte[90_000 + id]);
        }
        return m;
    }

    /** As after an answer of the server; -1: it is only stored. */
    private void page(int type, int max, List<TLRPC.Message> messages) throws Exception {
        final TLGen_messages_Messages_messages page = new TLGen_messages_Messages_messages();
        page.messages.addAll(messages);
        storage.putMessages(page, chat, type, max, false, 0, 0);
        settle();
    }

    private void update(TLGen_Update update) throws Exception {
        Utilities.stageQueue.postRunnable(() -> mc.processUpdateArray(new ArrayList<>(Collections.singletonList(update)), null, null, false, 0));
        settle();
    }

    private void delete(int... ids) throws Exception {
        if (chat > 0) {
            final TLGen_Update_updateDeleteMessages update = new TLGen_Update_updateDeleteMessages();
            for (int id : ids) update.messages.add(id);
            update(update);
        } else {
            final TLGen_Update_updateDeleteChannelMessages update = new TLGen_Update_updateDeleteChannelMessages();
            update.channel_id = -chat;
            for (int id : ids) update.messages.add(id);
            update(update);
        }
    }

    private void pushDelete(int... ids) throws Exception {
        final ArrayList<Integer> list = new ArrayList<>();
        for (int id : ids) list.add(id);
        final Method byPush = MessagesController.class.getDeclaredMethod("deleteMessagesByPush", long.class, ArrayList.class, long.class);
        byPush.setAccessible(true);
        byPush.invoke(mc, chat, list, chat < 0 ? -chat : 0);
        settle();
    }

    /** A push has told about it, the message itself has not come. */
    private void noticed(int id, String text, String notification) throws Exception {
        final TLRPC.Message m = message(id);
        m.message = text;
        m.flags |= 0x80000000;
        final MessageObject shown = new MessageObject(account, m, false, false);
        shown.messageText = notification;
        storage.putPushMessage(shown);
        settle();
    }

    /** The server has taken an edit from this phone. Without a login nobody answers, so the hook is called as the answer does it. */
    private void ownEdit(int id, String old, String text) throws Exception {
        final MessageObject m = new MessageObject(account, message(id), false, false);
        final TLRPC.TL_messageEntityBold bold = new TLRPC.TL_messageEntityBold();
        bold.length = 4;
        m.previousMessage = old;
        m.previousMessageEntities = new ArrayList<>(Collections.singletonList(bold));
        m.messageOwner.message = text;
        main(() -> {
            Kept.onOwnEdit(m);
            return null;
        });
        settle();
    }

    /** The app asks for these messages again. */
    private Map.Entry<TLMethod_channels_getMessages, RequestDelegate> reload(int mode, int... ids) throws Exception {
        asked(TLMethod_channels_getMessages.class);
        call(mc, "reloadMessages", new Class<?>[]{ArrayList.class, long.class, int.class}, list(ids), chat, mode);
        return asked(TLMethod_channels_getMessages.class).entrySet().iterator().next();
    }

    private void answer(Map.Entry<?, RequestDelegate> request, TLRPC.Message... messages) throws Exception {
        final TLGen_messages_Messages_channelMessages answer = new TLGen_messages_Messages_channelMessages();
        answer.messages.addAll(Arrays.asList(messages));
        Utilities.stageQueue.postRunnable(() -> request.getValue().run(answer, null));
        settle();
    }

    /** A bot has sent this message with a keyboard. */
    private void giveKeyboard(int id) throws Exception {
        final TL_keyboard.TL_keyboardButton button = new TL_keyboard.TL_keyboardButton();
        button.text = "Button";
        button.type = new TL_keyboard.TL_buttonTypeDefault();
        final TLGen_KeyboardButtonRow row = new TLGen_KeyboardButtonRow();
        row.buttons.add(button);
        final TLRPC.TL_replyKeyboardMarkup keyboard = new TLRPC.TL_replyKeyboardMarkup();
        keyboard.rows.add(row);
        final TLRPC.Message m = message(id);
        m.reply_markup = keyboard;
        m.flags |= TLRPC.MESSAGE_FLAG_HAS_MARKUP;
        page(-1, 0, Collections.singletonList(m));
        storage.getStorageQueue().postRunnable(() -> MediaDataController.getInstance(account).putBotKeyboard(MessagesStorage.TopicKey.of(chat, 0), m));
        settle();
    }

    /** A draft without text that answers this message; 0: none. */
    private void draft(ChatActivity page, int id) throws Exception {
        main(() -> {
            MediaDataController.getInstance(account).saveDraft(chat, 0, "", null, id == 0 ? null : find(page, id).messageOwner, false, 0);
            return null;
        });
        settle();
    }

    /** A file as if it had been kept with this message; a large one takes no room. */
    private File copy(long user, int id, long size) throws Exception {
        folder().mkdirs();
        final File file = new File(folder(), user + "_" + chat + "_" + id + "_file.jpg");
        try (RandomAccessFile out = new RandomAccessFile(file, "rw")) {
            out.setLength(size);
        }
        return file;
    }

    /** 1: its history, 2: only from this phone */
    private void deleteChat(int how) throws Exception {
        main(() -> {
            mc.deleteDialog(chat, how, false);
            return null;
        });
        settle();
    }

    private void set(Setting setting, int value) throws Exception {
        main(() -> {
            setting.set(value);
            return null;
        });
    }

    // endregion
    // region what is there

    private String dialog(String column) throws Exception {
        return number("SELECT " + column + " FROM dialogs WHERE did=" + chat);
    }

    private String number(String query) throws Exception {
        final Set<Integer> found = on(storage.getStorageQueue()::postRunnable, () -> StoredMessages.numbers(account, query));
        return found.isEmpty() ? "none" : "" + found.iterator().next();
    }

    /** In the tables and in the list of chats. */
    private String unread() throws Exception {
        return dialog("unread_count") + " " + main(() -> mc.dialogs_dict.get(chat).unread_count);
    }

    private String pinned(ChatActivity page) throws Exception {
        return of(page, "pinnedMessageIds") + " " + number("SELECT COUNT(*) FROM chat_pinned_v2 WHERE uid=" + chat);
    }

    private String keyboard(ChatActivity page) throws Exception {
        return of(page, "botButtons") + " " + number("SELECT COUNT(*) FROM bot_keyboard WHERE uid=" + chat);
    }

    /** The waiting requests of this kind, the oldest first; they are taken away. */
    @SuppressWarnings("unchecked")
    private <T extends TLObject> Map<T, RequestDelegate> asked(Class<T> kind) throws Exception {
        settle();
        final Map<Integer, Object> waiting = (Map<Integer, Object>) field(ConnectionsManager.class, "requestCallbacks").get(ConnectionsManager.getInstance(account));
        final Map<T, RequestDelegate> asked = new LinkedHashMap<>();
        for (int token : new TreeSet<>(waiting.keySet())) {
            final Object one = waiting.get(token);
            final T request = one == null ? null : SaveTest.caught(one, kind);
            if (request == null) continue;
            asked.put(request, SaveTest.caught(one, RequestDelegate.class));
            waiting.remove(token);
        }
        return asked;
    }

    private Set<Integer> stored() throws Exception {
        return new TreeSet<>(on(storage.getStorageQueue()::postRunnable, () -> StoredMessages.numbers(account, "SELECT mid FROM messages_v2 WHERE uid=" + chat)));
    }

    private String text(int id) throws Exception {
        final TLRPC.Message m = on(storage.getStorageQueue()::postRunnable, () -> StoredMessages.find(account, chat, id));
        return m == null ? "not there" : m.message;
    }

    /** 5d: a deleted message, 5t: only its bin is left, 5e: an earlier text */
    private String rows() throws Exception {
        final List<String> rows = new ArrayList<>();
        neko(db -> {
            try (Cursor c = db.rawQuery("SELECT msg_id, kind, data IS NULL FROM kept_message WHERE dialog_id=" + chat + " ORDER BY msg_id, id", null)) {
                while (c.moveToNext()) rows.add(c.getInt(0) + (c.getInt(1) == Kept.EDITED ? "e" : c.getInt(2) == 1 ? "t" : "d"));
            }
        });
        return TextUtils.join(" ", rows);
    }

    private String traces() throws Exception {
        final List<String> bins = new ArrayList<>();
        final String[] rows = rows().split(" ");
        for (String row : rows) if (row.endsWith("t")) bins.add(row.substring(0, row.length() - 1));
        return rows.length + " rows, bins only: " + TextUtils.join(" ", bins);
    }

    private String earlier(int id) throws Exception {
        final List<String> texts = new ArrayList<>();
        neko(db -> {
            try (Cursor c = db.rawQuery("SELECT data FROM kept_message WHERE dialog_id=" + chat + " AND kind=2 AND msg_id=" + id + " ORDER BY id", null)) {
                while (c.moveToNext()) {
                    final TLRPC.Message m = NekoDb.unpack(c.getBlob(0), chat);
                    texts.add(m.message + " (" + m.entities.size() + ")");
                }
            }
        });
        return TextUtils.join(", ", texts);
    }

    private int numberOfRows(Collection<Long> dialogs) throws Exception {
        return count(" dialog_id IN(" + TextUtils.join(",", dialogs) + ")");
    }

    private int count(String where) throws Exception {
        final int[] count = new int[1];
        neko(db -> {
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM kept_message WHERE" + where, null)) {
                if (c.moveToNext()) count[0] = c.getInt(0);
            }
        });
        return count[0];
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Map<Integer, Integer>> marks() throws Exception {
        final Map<Long, Map<Integer, Integer>> marks = ((UserMap<Long, Map<Integer, Integer>>) field(Kept.class, "MARKS").get(null)).of(account);
        settle();
        return marks;
    }

    private static File folder() {
        return new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), "kept");
    }

    private String copies() {
        final Set<String> ids = new TreeSet<>();
        final String[] names = folder().list((dir, name) -> name.contains("_" + chat + "_"));
        if (names != null) for (String name : names) ids.add(name.split("_")[2]);
        return TextUtils.join(" ", ids);
    }

    private File file(int id) throws Exception {
        return MediaFile.of(new MessageObject(account, photo(id, false), false, false)).place();
    }

    private static String stretch(int[] page) {
        final List<TLRPC.Message> messages = new ArrayList<>();
        for (int i = 2; i < page.length; i++) {
            final TLRPC.TL_message m = new TLRPC.TL_message();
            m.id = page[i];
            messages.add(m);
        }
        final int[] known = KeptBack.stretch(messages, page[0], page[1]);
        return known == null ? "nothing" : known[0] + " " + (known[1] == Integer.MAX_VALUE ? "end" : known[1]);
    }

    // endregion
    // region the screen

    private ChatActivity open() throws Exception {
        final Bundle args = new Bundle();
        args.putLong(chat > 0 ? "user_id" : "chat_id", Math.abs(chat));
        return open(() -> new ChatActivity(args));
    }

    /** In the place of the last chat. */
    private <T extends ChatActivity> T open(Callable<T> make) throws Exception {
        final T page = main(make);
        boolean opened = false;
        // not while another page is still coming in
        for (int i = 0; i < 20 && !opened; i++) {
            Thread.sleep(150);
            opened = main(() -> {
                final BaseFragment last = LaunchActivity.getSafeLastFragment();
                return last.presentFragment(page, last instanceof ChatActivity);
            });
        }
        if (!opened) throw new IllegalStateException("the page does not open");
        for (int i = 0; i < 40 && main(() -> shown(page).isEmpty()); i++) Thread.sleep(100);
        settle();
        return page;
    }

    /** Without dates and other lines. */
    private static List<MessageObject> shown(ChatActivity page) {
        final List<MessageObject> all = new ArrayList<>();
        for (MessageObject m : page.messages) if (m.contentType == ChatItemType.MESSAGE) all.add(m);
        return all;
    }

    private static MessageObject find(ChatActivity page, int id) {
        for (MessageObject m : page.messages) if (m.getId() == id) return m;
        throw new IllegalStateException("message " + id + " is not on the page");
    }

    private static List<ChatMessageCell> cells(ChatActivity page) {
        final List<ChatMessageCell> cells = new ArrayList<>();
        final ViewGroup list = page.getChatListView();
        for (int i = 0; list != null && i < list.getChildCount(); i++) {
            final View view = list.getChildAt(i);
            if (view instanceof ChatMessageCell && ((ChatMessageCell) view).getMessageObject() != null) cells.add((ChatMessageCell) view);
        }
        return cells;
    }

    private static ChatMessageCell cell(ChatActivity page, int id) {
        for (ChatMessageCell cell : cells(page)) if (cell.getMessageObject().getId() == id) return cell;
        return null;
    }

    private static CharSequence time(ChatMessageCell cell) throws Exception {
        final CharSequence time = (CharSequence) field(ChatMessageCell.class, "currentTimeString").get(cell);
        return time == null ? "" : time;
    }

    /** The messages on the screen that have a bin before their time. */
    private static String bins(ChatActivity page) throws Exception {
        return main(() -> {
            final Set<Integer> ids = new TreeSet<>();
            for (ChatMessageCell cell : cells(page)) {
                final CharSequence time = time(cell);
                if (!(time instanceof Spanned)) continue;
                for (ReplacementSpan mark : ((Spanned) time).getSpans(0, time.length(), ReplacementSpan.class)) {
                    try {
                        if (field(mark.getClass(), "icon").getInt(mark) == R.drawable.msg_delete) ids.add(cell.getMessageObject().getId());
                    } catch (NoSuchFieldException other) {
                        // the phone build has other names for the classes: this is a mark of another kind
                    }
                }
            }
            return TextUtils.join(" ", ids);
        });
    }

    private static boolean isBeforeTime(ChatActivity page, String text) throws Exception {
        return main(() -> {
            for (ChatMessageCell cell : cells(page)) if (time(cell).toString().contains(text)) return true;
            return false;
        });
    }

    /** The menu of a message as it comes up: every entry and its name. */
    private Map<Integer, String> menu(ChatActivity page, int id) throws Exception {
        return main(() -> {
            final MessageObject m = find(page, id);
            final MessageObject.GroupedMessages group = page.getValidGroupedMessage(m);
            final ArrayList<Integer> icons = new ArrayList<>(), options = new ArrayList<>();
            final ArrayList<CharSequence> names = new ArrayList<>();
            final Field one = field(ChatActivity.class, "selectedObject"), album = field(ChatActivity.class, "selectedObjectGroup");
            one.set(page, m);
            album.set(page, group);
            page.fillMessageMenu(m, icons, names, options);
            Hook.messageMenu(page, m, group, icons, names, options);
            one.set(page, null);
            album.set(page, null);
            if (icons.size() != options.size() || names.size() != options.size()) say("FAIL the lists of the menu of " + id + ": " + icons.size() + " icons, " + names.size() + " names, " + options.size() + " options");
            final Map<Integer, String> menu = new LinkedHashMap<>();
            for (int i = 0; i < options.size(); i++) menu.put(options.get(i), "" + names.get(i));
            return menu;
        });
    }

    /** A finger on this message: opens its menu or begins to select. */
    private void touch(ChatActivity page, int id, boolean menu) throws Exception {
        final View cell = main(() -> cell(page, id));
        if (cell == null) throw new IllegalStateException("message " + id + " is not on the screen");
        call(page, "createMenu", new Class<?>[]{View.class, boolean.class, boolean.class, float.class, float.class, boolean.class, boolean.class}, cell, menu, false, 10f, 10f, true, true);
        settle();
    }

    private static boolean isMenuOpen(ChatActivity page) throws Exception {
        return main(() -> page.scrimPopupWindow != null);
    }

    /** What the page shows after this step; it can show nothing while it is still coming in. */
    private static Dialog popup(BaseFragment page, Runnable step) throws Exception {
        final Dialog before = main(page::getVisibleDialog);
        Dialog now = before;
        for (int i = 0; i < 20 && (now == null || now == before); i++) {
            now = main(() -> {
                step.run();
                return page.getVisibleDialog();
            });
            Thread.sleep(100);
        }
        if (now == null || now == before) throw new IllegalStateException("nothing is shown");
        return now;
    }

    private static View decor(Dialog dialog) {
        return dialog.getWindow().getDecorView();
    }

    private static String texts(Dialog dialog) throws Exception {
        return main(() -> Check.texts(decor(dialog)));
    }

    /** What he is asked before this message is deleted. */
    private static AlertDialog question(ChatActivity page, int id) throws Exception {
        final MessageObject m = main(() -> find(page, id));
        final Method ask = ChatActivity.class.getDeclaredMethod("createDeleteMessagesAlert", MessageObject.class, MessageObject.GroupedMessages.class);
        ask.setAccessible(true);
        return (AlertDialog) popup(page, () -> {
            try {
                ask.invoke(page, m, null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** A field of the page; a message by its number. */
    private static String of(ChatActivity page, String name) throws Exception {
        return main(() -> {
            final Object value = field(ChatActivity.class, name).get(page);
            return "" + (value instanceof MessageObject ? ((MessageObject) value).getId() : value);
        });
    }

    private static String has(Map<Integer, String> menu, int... options) {
        final List<Boolean> has = new ArrayList<>();
        for (int option : options) has.add(menu.containsKey(option));
        return TextUtils.join(" ", has);
    }

    private static Set<Integer> refused(Map<Integer, String> menu) {
        final Set<Integer> refused = new TreeSet<>(menu.keySet());
        refused.retainAll(REFUSED);
        return refused;
    }

    private String can(ChatActivity page, int react, int edit) throws Exception {
        return main(() -> find(page, react).canSetReaction() + " " + find(page, edit).canEditMessage(page.getCurrentChat()));
    }

    /** What "Select between" adds when these two are selected. */
    @SuppressWarnings("unchecked")
    private Set<Integer> between(ChatActivity page, int first, int last) throws Exception {
        final Set<Integer> added = new TreeSet<>();
        final SparseArray<MessageObject>[] selected = new SparseArray[]{new SparseArray<>(), new SparseArray<>()};
        return main(() -> {
            for (int id : new int[]{first, last}) selected[0].put(id, find(page, id));
            ChatSelection.click(page, ChatSelection.BETWEEN, selected, m -> {
                if (m != null) added.add(m.getId());
            });
            return added;
        });
    }

    // endregion
    // region threads and claims

    private static <T> T on(Consumer<Runnable> thread, Callable<T> work) throws Exception {
        final FutureTask<T> task = new FutureTask<>(work);
        thread.accept(task);
        return task.get(20, TimeUnit.SECONDS);
    }

    private static <T> T main(Callable<T> work) throws Exception {
        return on(AndroidUtilities::runOnUIThread, work);
    }

    /** Everything goes from thread to thread; after a few rounds nothing is left on the way. */
    private void settle() throws Exception {
        final List<Consumer<Runnable>> threads = Arrays.asList(Utilities.stageQueue::postRunnable, storage.getStorageQueue()::postRunnable, NekoDb.queue::postRunnable, MediaFile.disk::postRunnable, AndroidUtilities::runOnUIThread);
        for (int i = 0; i < 6; i++) for (Consumer<Runnable> thread : threads) on(thread, () -> null);
    }

    private void sql(String... commands) throws Exception {
        on(storage.getStorageQueue()::postRunnable, () -> {
            for (String command : commands) storage.getDatabase().executeFast(command).stepThis().dispose();
            return null;
        });
    }

    private static void neko(Consumer<SQLiteDatabase> work) throws Exception {
        on(NekoDb.queue::postRunnable, () -> {
            final SQLiteDatabase db = NekoDb.db();
            db.beginTransaction();
            try {
                work.accept(db);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            return null;
        });
    }

    private static ArrayList<Integer> list(int... ids) {
        return Arrays.stream(ids).boxed().collect(Collectors.toCollection(ArrayList::new));
    }

    /** Calls what only the class itself can call, on the main thread. */
    private static void call(Object owner, String name, Class<?>[] types, Object... values) throws Exception {
        final Method method = owner.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        main(() -> method.invoke(owner, values));
    }

    private static Field field(Class<?> of, String name) throws Exception {
        final Field field = of.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void table(String claim, Function<int[], String> ask, String[][] cases) {
        final List<String> wrong = new ArrayList<>();
        for (String[] one : cases) {
            final String[] words = one[0].isEmpty() ? new String[0] : one[0].split(" ");
            final int[] numbers = new int[words.length];
            for (int i = 0; i < words.length; i++) numbers[i] = Integer.parseInt(words[i]);
            final String got = ask.apply(numbers);
            if (!one[1].equals(got)) wrong.add("(" + one[0] + ") gives " + got + " instead of " + one[1]);
        }
        is(claim + ", " + cases.length + " cases", "[]", wrong);
    }

    /** What is on the screen or sent comes a little later. */
    private static void seen(String claim, Object expected, Callable<?> now) throws Exception {
        Object got = null;
        for (int i = 0; i < 25 && !expected.equals(got); i++) {
            Thread.sleep(120);
            got = now.call();
        }
        is(claim, expected, got);
    }

    private static void is(String claim, Object expected, Object got) {
        say(Objects.equals("" + expected, "" + got) ? "ok: " + claim : "FAIL " + claim + ": \"" + got + "\" instead of \"" + expected + "\"");
    }

    private static void say(String text) {
        Log.i("NekoTest", text);
    }

    // endregion
}
