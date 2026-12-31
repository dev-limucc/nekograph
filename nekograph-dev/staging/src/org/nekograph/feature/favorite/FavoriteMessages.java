package org.nekograph.feature.favorite;

import static org.telegram.messenger.LocaleController.getString;

import android.content.ContentValues;
import android.database.Cursor;
import android.text.TextUtils;

import org.nekograph.core.NekoDb;
import org.nekograph.core.UserMap;
import org.nekograph.design.Ask;
import org.nekograph.feature.lock.LockLists;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Messages marked with a star. They are kept with their content, only on this phone. */
public final class FavoriteMessages {

    /** The ids of the messages by chat. */
    public static final UserMap<Long, Set<Integer>> MARKED = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT dialog_id, msg_id FROM favorite_message WHERE user_id=?", new String[]{"" + user})) {
            while (c.moveToNext()) into.computeIfAbsent(c.getLong(0), k -> ConcurrentHashMap.newKeySet()).add(c.getInt(1));
        }
    });

    private FavoriteMessages() {
    }

    public static boolean has(MessageObject m) {
        final Set<Integer> ids = MARKED.of(m.currentAccount).get(m.getDialogId());
        return ids != null && ids.contains(m.getRealId());
    }

    public static boolean hasAll(List<MessageObject> messages) {
        for (MessageObject m : messages) if (!has(m)) return false;
        return true;
    }

    public static boolean canMark(MessageObject m) {
        return m.getRealId() > 0 && !MessageActions.isApart(m) && m.contentType == ChatItemType.MESSAGE && !m.isSponsored() && !DialogObject.isEncryptedDialog(m.getDialogId());
    }

    public static boolean canMark(BaseFragment page, List<MessageObject> messages) {
        for (MessageObject m : messages) if (!canMark(m)) return false;
        return !MessageActions.isProtected(page, messages);
    }

    /** Marks them, or takes the mark away when all of them have it. */
    public static void toggle(BaseFragment page, List<MessageObject> messages) {
        toggle(page.getCurrentAccount(), messages, BulletinFactory.of(page));
    }

    public static void toggle(int account, List<MessageObject> messages, BulletinFactory notes) {
        final boolean on = !hasAll(messages);
        set(account, messages, on);
        notes.createSimpleBulletin(on ? R.raw.star_fill : R.raw.ic_delete, getString(on ? R.string.NekoFavMessageAdded : R.string.NekoFavMessageRemoved)).show();
    }

    /** The rows of one chat and of its older half (0: it has none), or of all chats (dialog 0) but those whose messages may not be seen now. */
    static String where(int account, long dialog, long older) {
        return "user_id=" + UserConfig.getInstance(account).getClientUserId() + (dialog != 0 ? " AND dialog_id IN(" + dialog + "," + older + ")" : " AND dialog_id NOT IN(" + TextUtils.join(",", LockLists.covered(account)) + ")");
    }

    /** dialog 0: of all chats. */
    static void askDeleteAll(BaseFragment page, long dialog) {
        askDeleteAll(page, dialog, 0);
    }

    static void askDeleteAll(BaseFragment page, long dialog, long older) {
        Ask.confirm(page, getString(dialog == 0 ? R.string.NekoFavDeleteAll : R.string.NekoFavDeleteChat), getString(R.string.NekoDmSure), getString(R.string.Delete), true, () -> {
            final int account = page.getCurrentAccount();
            final String where = where(account, dialog, older);
            if (dialog == 0) MARKED.of(account).keySet().retainAll(LockLists.covered(account));
            else MARKED.of(account).keySet().removeAll(Arrays.asList(dialog, older));
            NekoDb.write(db -> db.delete("favorite_message", where, null));
            MARKED.tell(account);
        });
    }

    public static void set(int account, List<MessageObject> messages, boolean on) {
        final String user = "" + UserConfig.getInstance(account).getClientUserId();
        final Map<Long, Set<Integer>> marked = MARKED.of(account);
        final List<ContentValues> rows = new ArrayList<>();
        for (MessageObject m : messages) {
            final Set<Integer> ids = marked.computeIfAbsent(m.getDialogId(), k -> ConcurrentHashMap.newKeySet());
            if (on ? !ids.add(m.getRealId()) : !ids.remove(m.getRealId())) continue;
            final ContentValues row = new ContentValues();
            row.put("user_id", user);
            row.put("dialog_id", m.getDialogId());
            row.put("msg_id", m.getRealId());
            if (on) {
                row.put("date", m.messageOwner.date);
                row.put("added", (int) (System.currentTimeMillis() / 1000));
                row.put("data", NekoDb.pack(m.messageOwner));
            }
            rows.add(row);
        }
        if (rows.isEmpty()) return;
        NekoDb.write(db -> {
            for (ContentValues row : rows) {
                if (on) db.replaceOrThrow("favorite_message", null, row);
                else db.delete("favorite_message", "user_id=? AND dialog_id=? AND msg_id=?", new String[]{user, row.getAsString("dialog_id"), row.getAsString("msg_id")});
            }
        });
        MARKED.tell(account);
    }
}
