package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.nekograph.design.Notes;
import org.nekograph.design.Progress;
import org.nekograph.feature.lock.Locks;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.Vector;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Folders and people of a bot as text. A folder is one line, written the way Telegraph does it, so that its files can be read too. */
final class BotLists {

    private static final Pattern PERSON = Pattern.compile("(?<![-\\d])\\d{1,18}(?!\\d)");
    /** The server takes no more people in one question. */
    private static final int PACK = 100;

    private BotLists() {
    }

    /** The folders that this account has made, but no locked or hidden chat in them. On the main thread. */
    static List<String> folders(int account) {
        final List<String> lines = new ArrayList<>();
        for (DialogFilter folder : MessagesController.getInstance(account).dialogFilters) {
            if (folder.isDefault() || folder.locked || folder.name == null) continue;
            lines.add("1," + folder.id + "," + folder.unreadCount + "," + folder.pendingUnreadCount + "," + folder.flags + ","
                    + folder.name.replaceAll("[\\r\\n]", " ") + ",," + chats(account, folder.alwaysShow) + "," + chats(account, folder.neverShow));
        }
        return lines;
    }

    private static String chats(int account, List<Long> chats) {
        final List<Long> open = new ArrayList<>(chats);
        open.removeIf(id -> Locks.isGuarded(account, id));
        return TextUtils.join("|", open);
    }

    /** Folders that are there already are left out. On the main thread. @return how many are new */
    static int addFolders(int account, String text) {
        final MessagesController messages = MessagesController.getInstance(account);
        int added = 0;
        for (String line : text.split("\n")) {
            final DialogFilter folder = folder(line.trim());
            if (folder == null || isThere(account, folder)) continue;
            // 0 is the list of all chats, 1 the archive
            folder.id = 2;
            while (messages.dialogFiltersById.get(folder.id) != null) folder.id++;
            messages.addFilter(folder, false);
            MessagesStorage.getInstance(account).saveDialogFilter(folder, false, true);
            added++;
        }
        if (added > 0) NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogFiltersUpdated);
        return added;
    }

    /** null when the line is something else. */
    private static DialogFilter folder(String line) {
        final String[] parts = line.split(",", -1);
        final int end = parts.length - 3;
        if (end < 6 || !parts[0].equals("1")) return null;
        try {
            final DialogFilter folder = new DialogFilter();
            folder.flags = Integer.parseInt(parts[4]);
            folder.name = TextUtils.join(",", Arrays.copyOfRange(parts, 5, end));
            for (String id : parts[end + 1].split("\\|")) if (!id.isEmpty()) folder.alwaysShow.add(Long.parseLong(id));
            for (String id : parts[end + 2].split("\\|")) if (!id.isEmpty()) folder.neverShow.add(Long.parseLong(id));
            folder.unreadCount = folder.pendingUnreadCount = -1;
            folder.color = -1;
            return folder;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isThere(int account, DialogFilter folder) {
        for (DialogFilter own : MessagesController.getInstance(account).dialogFilters) {
            if (own.flags == folder.flags && folder.name.equals(own.name) && chats(account, own.alwaysShow).equals(chats(account, folder.alwaysShow))
                    && chats(account, own.neverShow).equals(chats(account, folder.neverShow))) return true;
        }
        return false;
    }

    /** Everybody in the text who has no chat with the bot yet gets one, if Telegram knows them. */
    static void addPeople(BaseFragment page, String text) {
        final int account = page.getCurrentAccount();
        final Progress progress = new Progress(page);
        progress.say(getString(R.string.Loading));
        final Set<Long> people = new LinkedHashSet<>();
        for (Matcher number = PERSON.matcher(text); number.find(); ) people.add(Long.parseLong(number.group()));
        people.remove(0L);
        people.remove(UserConfig.getInstance(account).getClientUserId());
        people.removeIf(id -> Locks.isGuarded(account, id));
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            dropKnown(storage, people);
            AndroidUtilities.runOnUIThread(() -> {
                if (!people.isEmpty()) {
                    ask(account, progress, new ArrayList<>(people), 0, new ArrayList<>());
                    return;
                }
                progress.hide();
                Notes.HERE.bad(getString(R.string.NekoBotNothing));
            });
        });
    }

    private static void dropKnown(MessagesStorage storage, Set<Long> people) {
        SQLiteCursor row = null;
        try {
            row = storage.getDatabase().queryFinalized("SELECT did FROM dialogs WHERE did > 0");
            while (row.next()) people.remove(row.longValue(0));
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (row != null) row.dispose();
        }
    }

    private static void ask(int account, Progress progress, List<Long> people, int from, List<TLGen_User> found) {
        if (progress.stopped) return;
        if (from >= people.size()) {
            store(account, progress, found);
            return;
        }
        progress.say(getString(R.string.Loading), from, people.size());
        final TLMethod_users_getUsers request = new TLMethod_users_getUsers();
        for (long id : people.subList(from, Math.min(people.size(), from + PACK))) {
            final TLGen_InputUser_inputUser person = new TLGen_InputUser_inputUser();
            person.user_id = id;
            request.id.add(person);
        }
        ConnectionsManager.getInstance(account).sendRequest(request, (answer, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (answer instanceof Vector) {
                for (Object person : ((Vector<?>) answer).objects) if (person instanceof TLGen_User && !(person instanceof TLGen_User_userEmpty)) found.add((TLGen_User) person);
            }
            ask(account, progress, people, from + PACK, found);
        }));
    }

    private static void store(int account, Progress progress, List<TLGen_User> people) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        final int now = ConnectionsManager.getInstance(account).getCurrentTime();
        storage.getStorageQueue().postRunnable(() -> {
            storage.putUsersAndChats(people, null, true, false);
            final int added = addChats(storage, people, now);
            if (added > 0) BotChats.show(account);
            AndroidUtilities.runOnUIThread(() -> {
                MessagesController.getInstance(account).putUsers(new ArrayList<>(people), false);
                progress.hide();
                if (added > 0) Notes.HERE.good(formatString(R.string.NekoBotChatsAdded, added));
                else Notes.HERE.bad(getString(R.string.NoResult));
            });
        });
    }

    private static int addChats(MessagesStorage storage, List<TLGen_User> people, int now) {
        final SQLiteDatabase database = storage.getDatabase();
        if (database == null) return 0;
        int added = 0;
        try {
            database.beginTransaction();
            for (TLGen_User person : people) {
                database.executeFast("INSERT OR IGNORE INTO dialogs(did, date, unread_count, last_mid, inbox_max, outbox_max, last_mid_i, unread_count_i, pts, date_i, pinned, flags, folder_id, unread_reactions, ttl_period, unread_poll_votes) "
                        + "VALUES(" + person.id + ", " + now + ", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)").stepThis().dispose();
                added += database.executeInt("SELECT changes()");
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            database.commitTransaction();
        }
        return added;
    }
}
