package org.nekograph.feature.kept;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.TextUtils;
import android.widget.FrameLayout;

import org.nekograph.core.NekoDb;
import org.nekograph.design.Ask;
import org.nekograph.design.ChatFace;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.feature.multichat.SavedPage;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityTopPanelLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Deleted messages of one chat or of all, or the earlier texts of one message or of a whole chat. */
public final class KeptPage extends SavedPage {

    private static final int DOTS = 1001, CLEAR = 1002;
    private static final int PORTION = 100;

    private final long dialog;
    private final boolean texts;
    private final int message;
    /** The message that a row of earlier texts belongs to. */
    private final Map<Integer, Integer> origins = new ConcurrentHashMap<>();
    /** The rows that are read next, and what those behind them have in common. */
    private String portion, older = "";
    private boolean more;

    private KeptPage(long dialog, boolean texts, int message) {
        this.dialog = dialog;
        this.texts = texts;
        this.message = message;
    }

    /** dialog 0: of all chats. */
    public static KeptPage deleted(long dialog) {
        return new KeptPage(dialog, false, 0);
    }

    /** message 0: of the whole chat. */
    public static KeptPage texts(long dialog, int message) {
        return new KeptPage(dialog, true, message);
    }

    /** The marks tell which chats have to stay out. */
    @Override
    protected void whenReady(Runnable action) {
        more = false;
        Kept.whenLoaded(currentAccount, () -> {
            portion = where() + " AND data IS NOT NULL" + older + " ORDER BY date DESC, id DESC LIMIT " + PORTION;
            super.whenReady(action);
        });
    }

    @Override
    protected boolean hasMore() {
        return more;
    }

    @Override
    protected String query() {
        // earlier texts of one message would all have its id
        return "SELECT dialog_id, data, date, shown FROM(SELECT dialog_id, data, date, id, " + (texts ? "-id" : "msg_id") + " AS shown" + portion + ") ORDER BY date, id";
    }

    private String where() {
        final String where = " FROM kept_message WHERE user_id=" + getUserConfig().getClientUserId() + " AND kind=" + (texts ? Kept.EDITED : Kept.DELETED) + (message == 0 ? "" : " AND msg_id=" + message);
        if (dialog != 0) return where + " AND dialog_id=" + dialog;
        final List<Long> guarded = new ArrayList<>();
        for (long chat : Kept.chats(currentAccount)) if (Locks.isGuarded(currentAccount, chat)) guarded.add(chat);
        return where + " AND dialog_id NOT IN(" + TextUtils.join(",", guarded) + ")";
    }

    @Override
    protected void afterReading(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("SELECT date, id, msg_id" + portion, null)) {
            while (c.moveToNext()) origins.put(c.getInt(1), c.getInt(2));
            more = c.getCount() == PORTION && c.moveToLast();
            if (more) older = " AND (date<" + c.getInt(0) + " OR date=" + c.getInt(0) + " AND id<" + c.getInt(1) + ")";
        }
    }

    /** The server does not have them any more: they can only be sent again. */
    @Override
    protected List<MessageObject> pageMessages() {
        final List<MessageObject> rows = super.pageMessages();
        for (MessageObject m : rows) m.wasProtected = true;
        return rows;
    }

    @Override
    protected MultiChatPage again() {
        return new KeptPage(dialog, texts, message);
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(texts ? R.string.NekoEditsTitle : R.string.NekoKeptTitle);
    }

    @Override
    public CharSequence pageNote() {
        return dialog == 0 ? getString(R.string.NekoFavAllChats) : ChatFace.name(currentAccount, dialog);
    }

    @Override
    protected void onPageCreated(Context context, ChatActivityTopPanelLayout top) {
        setAvatar(texts ? R.drawable.msg_edit : R.drawable.msg_delete);
        final ActionBarMenuItem dots = actionBar.createMenu().addItem(DOTS, R.drawable.ic_ab_other);
        dots.setContentDescription(getString(R.string.AccDescrMoreOptions));
        dots.addSubItem(CLEAR, R.drawable.neko_delete_all, getString(R.string.ClearButton));
        if (!texts) KeptFiles.putBack(currentAccount, dialog);
    }

    @Override
    protected void onEmptyViewCreated(FrameLayout container) {
        addEmptyText(container, texts ? R.string.NekoEditsEmpty : R.string.NekoKeptEmpty);
    }

    @Override
    protected boolean onIconClick(int id) {
        if (id == CLEAR) clear();
        return id == DOTS || id == CLEAR || super.onIconClick(id);
    }

    @Override
    protected void goTo(MessageObject shown) {
        MessageActions.goTo(this, shown.getDialogId(), numberInChat(shown));
    }

    @Override
    public int numberInChat(MessageObject shown) {
        return texts ? origins.getOrDefault(-shown.getRealId(), 0) : shown.getRealId();
    }

    /** What he deletes in the chat leaves this list too. */
    @Override
    protected boolean isLive() {
        return !texts;
    }

    @Override
    protected void delete(List<MessageObject> shown) {
        final Map<Long, List<Integer>> chats = new HashMap<>();
        for (MessageObject m : shown) chats.computeIfAbsent(m.getDialogId(), k -> new ArrayList<>()).add(texts ? -m.getRealId() : m.getRealId());
        ask(chats, () -> shown);
    }

    /** Also what is not on the page yet, and the bins that have lost their messages. */
    private void clear() {
        final String all = "SELECT dialog_id, " + (texts ? "id" : "msg_id") + where();
        NekoDb.queue.postRunnable(() -> {
            final Map<Long, List<Integer>> chats = new HashMap<>();
            try (Cursor c = NekoDb.db().rawQuery(all, null)) {
                while (c.moveToNext()) chats.computeIfAbsent(c.getLong(0), k -> new ArrayList<>()).add(c.getInt(1));
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> {
                if (chats.isEmpty()) BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(texts ? R.string.NekoEditsEmpty : R.string.NekoKeptEmpty)).show();
                else ask(chats, this::shown);
            });
        });
    }

    private void ask(Map<Long, List<Integer>> chats, Supplier<List<MessageObject>> shown) {
        Ask.confirm(this, getString(R.string.NekoKeptDelete), getString(R.string.NekoKeptDeleteText), getString(R.string.Delete), true, () -> {
            clearSelectionMode();
            for (Map.Entry<Long, List<Integer>> chat : chats.entrySet()) {
                if (texts) Kept.removeTexts(currentAccount, chat.getKey(), chat.getValue());
                else Kept.remove(currentAccount, chat.getKey(), chat.getValue());
            }
            removeShown(shown.get());
        });
    }
}
