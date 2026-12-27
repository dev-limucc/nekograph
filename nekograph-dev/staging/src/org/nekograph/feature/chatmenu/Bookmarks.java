package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import android.database.Cursor;

import org.nekograph.core.NekoDb;
import org.nekograph.core.OpenChats;
import org.nekograph.core.UserMap;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

/** One marked place in every chat. */
public final class Bookmarks {

    private static final UserMap<Long, Integer> MARKS = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT dialog_id, msg_id FROM bookmark WHERE user_id=?", new String[]{"" + user})) {
            while (c.moveToNext()) into.putIfAbsent(c.getLong(0), c.getInt(1));
        }
    });

    private Bookmarks() {
    }

    static void load(int account) {
        MARKS.of(account);
    }

    private static int get(int account, long dialog) {
        return MARKS.of(account).getOrDefault(dialog, 0);
    }

    public static boolean has(MessageObject m) {
        return m.getRealId() != 0 && get(m.currentAccount, m.getDialogId()) == m.getRealId() && !MessageActions.isApart(m);
    }

    public static void toggle(ChatActivity chat, MessageObject message) {
        final int account = chat.getCurrentAccount(), old = get(account, message.getDialogId()), now = has(message) ? 0 : message.getRealId();
        // a group that became a supergroup is two chats in one page
        final long dialog = message.getDialogId(), half = dialog == chat.getDialogId() ? chat.getMergeDialogId() : chat.getDialogId();
        final int there = now == 0 ? 0 : get(account, half);
        set(account, dialog, now);
        if (there != 0) set(account, half, 0);
        OpenChats.redraw(chat, m -> m.getRealId() == old || m.getRealId() == now || m.getRealId() == there);
        BulletinFactory.of(chat).createSimpleBulletin(R.raw.contact_check, getString(now == 0 ? R.string.NekoBookmarkRemoved : R.string.NekoBookmarkAdded)).show();
    }

    private static void set(int account, long dialog, int id) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        MARKS.of(account).put(dialog, id);
        NekoDb.write(db -> db.execSQL("REPLACE INTO bookmark VALUES(" + user + "," + dialog + "," + id + ")"));
    }

    static void open(ChatActivity chat) {
        final int account = chat.getCurrentAccount(), id = get(account, chat.getDialogId()), older = id == 0 ? get(account, chat.getMergeDialogId()) : 0;
        if (id == 0 && older == 0) BulletinFactory.of(chat).createSimpleBulletin(R.raw.error, getString(R.string.NekoBookmarkNone)).show();
        else if (id == 0) chat.scrollToMessageId(older, 0, true, 1, false, 0);
        else chat.scrollToMessageId(id, 0, true, 0, false, 0);
    }
}
