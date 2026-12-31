package org.nekograph.feature.ghost;

import android.database.Cursor;

import org.nekograph.core.NekoDb;
import org.nekograph.core.OpenChats;
import org.nekograph.core.Setting;
import org.nekograph.core.UserMap;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A small ghost before the time of every message that was read in Ghost mode. A chat is read from top to bottom, so a few spans are enough for all of its messages. */
public final class GhostMarks {

    public static final Setting on = Setting.toggle("ghost_marks", R.string.NekoGhostMarks, true).info(R.string.NekoGhostMarksInfo).keywords("icon seen secretly read message time");

    /** From the first to the last message, both with them. topic: 0 in a chat that has none. */
    private static final class Span {
        final long topic;
        final int first, last;

        Span(long topic, int first, int last) {
            this.topic = topic;
            this.first = first;
            this.last = last;
        }

        boolean touches(Span other) {
            return topic == other.topic && first <= other.last + 1 && other.first <= last + 1;
        }

        Span with(Span other) {
            return new Span(topic, Math.min(first, other.first), Math.max(last, other.last));
        }
    }

    /** By chat. The lists are never changed, only replaced. */
    private static final UserMap<Long, List<Span>> SPANS = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT dialog_id, topic_id, first, last FROM ghost_read WHERE user_id=?", new String[]{"" + user})) {
            while (c.moveToNext()) {
                final Span span = new Span(c.getLong(1), c.getInt(2), c.getInt(3));
                into.compute(c.getLong(0), (dialog, spans) -> join(spans, span));
            }
        }
    });

    private GhostMarks() {
    }

    /** All accounts are there: the first chat that is opened shows its ghosts at once. */
    public static void start() {
        SPANS.listen(account -> OpenChats.redraw(account, GhostMarks::has));
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (UserConfig.getInstance(account).isClientActivated()) SPANS.of(account);
        }
    }

    private static List<Span> join(List<Span> spans, Span next) {
        final List<Span> all = new ArrayList<>();
        if (spans != null) {
            for (Span span : spans) {
                if (span.touches(next)) next = next.with(span);
                else all.add(span);
            }
        }
        all.add(next);
        return Collections.unmodifiableList(all);
    }

    /** Would anybody be told? Nobody sees who has read a post of a channel, or the own notes. In a secret chat the numbers of the messages say nothing about their order here. */
    private static boolean isTold(int account, long dialog) {
        if (DialogObject.isEncryptedDialog(dialog) || dialog == UserConfig.getInstance(account).getClientUserId()) return false;
        if (dialog > 0) return true;
        final TLGen_Chat chat = MessagesController.getInstance(account).getChat(-dialog);
        return chat != null && !ChatObject.isNotInChat(chat) && !ChatObject.isChannelAndNotMegaGroup(chat);
    }

    /** The user has read a chat up to this message, and Telegram is about to note it. */
    public static void read(int account, long dialog, long topic, int last) {
        if (!Ghost.hidesRead() || !Ghost.isShown(last) || last == Integer.MAX_VALUE || !isTold(account, dialog)) return;
        final MessagesController messages = MessagesController.getInstance(account);
        final Integer before;
        if (topic == 0) {
            before = messages.dialogs_read_inbox_max.get(dialog);
        } else {
            final TLRPC.TL_forumTopic known = messages.getTopicsController().findTopic(-dialog, topic);
            before = known == null ? null : known.read_inbox_max_id;
        }
        // in a group 0 stands for "not known": then everything would count as read just now
        if (before == null || before == 0 && dialog < 0 || last <= before) return;
        final long user = UserConfig.getInstance(account).getClientUserId();
        final List<Span> spans = SPANS.of(account).compute(dialog, (id, old) -> join(old, new Span(topic, before + 1, last)));
        final Span now = spans.get(spans.size() - 1);
        NekoDb.write(db -> {
            db.execSQL("DELETE FROM ghost_read WHERE user_id=" + user + " AND dialog_id=" + dialog + " AND topic_id=" + topic + " AND first>=" + now.first + " AND last<=" + now.last);
            db.execSQL("INSERT INTO ghost_read VALUES(" + user + "," + dialog + "," + topic + "," + now.first + "," + now.last + ")");
        });
    }

    /** One that is seen for the first time in Ghost mode has its ghost from the start: later the time would move. */
    public static boolean has(MessageObject m) {
        if (!on.on() || m.messageOwner == null || m.isOut() || m.isStory() || MessageActions.isApart(m) || !Ghost.isShown(m.getRealId())) return false;
        final int account = m.currentAccount, id = m.getRealId();
        final long dialog = m.getDialogId();
        if (m.isUnread() && Ghost.hidesRead() && isTold(account, dialog)) return true;
        final List<Span> spans = SPANS.of(account).get(dialog);
        if (spans == null) return false;
        for (Span span : spans) {
            if (id >= span.first && id <= span.last && (span.topic == 0 || span.topic == MessageObject.getTopicId(account, m.messageOwner, true))) return true;
        }
        return false;
    }
}
