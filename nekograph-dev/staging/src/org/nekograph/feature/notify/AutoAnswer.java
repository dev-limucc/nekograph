package org.nekograph.feature.notify;

import static org.telegram.messenger.LocaleController.getString;

import android.database.sqlite.SQLiteStatement;

import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.core.NekoDb;
import org.nekograph.core.RichText;
import org.nekograph.core.Setting;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.chatmenu.ChatSettings;
import org.nekograph.feature.ghost.Ghost;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.List;

/** Answers people while the user is away: each of them once, until it is switched off. */
public final class AutoAnswer {

    /** Seconds. What waited on the server for longer gets no answer. */
    private static final int FRESH = 5 * 60;
    private static final int PAUSE = 1000;

    public static final Setting enable = Setting.toggle("auto_answer", R.string.NekoAaOn, false).info(R.string.NekoAaOnInfo).perAccount().onChange(AutoAnswer::forget);
    public static final Setting text = Setting.custom("auto_answer_text", R.string.NekoAaText, f -> f.presentFragment(new AutoAnswerPage())).info(R.string.NekoAaTextInfo).perAccount();

    private static long next;

    private AutoAnswer() {
    }

    /** The ready one until the user saves another. An emptied one is saved too: then nobody gets an answer. */
    static RichText text(int account) {
        final String saved = text.getText(account);
        if (saved.isEmpty()) {
            final RichText ready = new RichText();
            ready.text = getString(R.string.NekoAaReady);
            return ready;
        }
        try {
            return RichText.load(new JSONObject(saved));
        } catch (JSONException | IllegalArgumentException e) {
            FileLog.e(e);
            return new RichText();
        }
    }

    static void save(int account, RichText answer) {
        try {
            text.setText(account, answer.save().toString());
        } catch (JSONException e) {
            FileLog.e(e);
        }
    }

    /** New messages on their way to the notifications. open: the chat on the screen. */
    public static void received(int account, List<MessageObject> messages, long open) {
        if (!enable.on(account) || Accounts.isOff(account) || text(account).text.isEmpty()) return;
        final List<MessageObject> all = new ArrayList<>(messages);
        AndroidUtilities.runOnUIThread(() -> {
            for (MessageObject m : all) if (m.getDialogId() != open && wants(account, m)) answer(account, m);
        });
    }

    /** A push brings only a sketch of the message; the message itself follows. */
    private static boolean wants(int account, MessageObject m) {
        final long person = m.getDialogId();
        if (m.messageOwner == null || m.getId() <= 0 || m.isOut() || m.isFcmMessage() || m.isReplyToStory() || m.messageOwner instanceof TLRPC.TL_messageService || m.messageOwner.offline) return false;
        if (ConnectionsManager.getInstance(account).getCurrentTime() - m.messageOwner.date > FRESH) return false;
        if (!DialogObject.isUserDialog(person) || UserObject.isService(person) || UserObject.isReplyUser(person) || person == UserObject.VERIFY || person == UserObject.OAUTH) return false;
        final MessagesController mc = MessagesController.getInstance(account);
        final TLGen_User user = mc.getUser(person);
        if (user == null || user.bot || user.self || user.support || UserObject.isDeleted(user) || MessagesController.isSupportUser(user)) return false;
        final TLGen_Dialog dialog = mc.dialogs_dict.get(person);
        return (dialog == null || dialog.folder_id == 0) && !mc.isDialogMuted(person, 0) && mc.blockePeers.indexOfKey(person) < 0 && mc.getSendPaidMessagesStars(person) <= 0 && !ChatSettings.isReadOnly(account, person);
    }

    /** The table decides, so nobody is answered twice, not even after a restart. */
    private static void answer(int account, MessageObject m) {
        final long me = UserConfig.getInstance(account).getClientUserId();
        NekoDb.queue.postRunnable(() -> {
            try (SQLiteStatement add = NekoDb.db().compileStatement("INSERT OR IGNORE INTO auto_answer(user_id, person_id) VALUES(?,?)")) {
                add.bindLong(1, me);
                add.bindLong(2, m.getDialogId());
                if (add.executeUpdateDelete() == 1) AndroidUtilities.runOnUIThread(() -> send(account, me, m));
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    private static void send(int account, long me, MessageObject m) {
        final long now = System.currentTimeMillis();
        next = Math.max(now, next) + PAUSE;
        AndroidUtilities.runOnUIThread(() -> {
            final RichText answer = text(account);
            if (!enable.on(account) || answer.text.isEmpty() || UserConfig.getInstance(account).getClientUserId() != me) return;
            SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of(answer.text, m.getDialogId(), m, null, null, true, answer.entities, null, Ghost.byItself(), true, 0, 0, null, false));
        }, next - now);
    }

    /** Switched off: the next time everybody can get an answer again. */
    private static void forget() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            final long me = UserConfig.getInstance(a).getClientUserId();
            if (me != 0 && !enable.on(a)) NekoDb.write(db -> db.execSQL("DELETE FROM auto_answer WHERE user_id=?", new Object[]{me}));
        }
    }

    /** Logged out: the next user of this place starts without an answer. */
    public static void clear(int account) {
        enable.reset(account);
        text.reset(account);
    }
}
