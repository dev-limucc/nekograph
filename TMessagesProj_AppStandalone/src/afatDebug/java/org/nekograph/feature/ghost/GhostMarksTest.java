package org.nekograph.feature.ghost;

import android.text.Spanned;
import android.text.style.ReplacementSpan;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.OpenChats;
import org.nekograph.core.UserMap;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Cells.ChatMessageCell;

import java.util.List;
import java.util.TreeSet;

/** The ghost before the time, in the made-up chats and without a network: what was read in Ghost mode has it, what was read before and after that has not. */
public final class GhostMarksTest {

    private static final long PERSON = 880000001L;
    private static final int ALL = 15;

    private GhostMarksTest() {
    }

    /** n = 1: the same chat after a start. */
    public static String run(int account, int n) {
        final Proof proof = new Proof("ghost");
        final MessagesController chats = MessagesController.getInstance(account);
        proof.then(0, () -> {
            Ghost.what.set(ALL);
            Ghost.on.set(0);
            GhostMarks.on.set(1);
            if (n == 0) TestReceiver.fill(account, PERSON, 30);
            TestReceiver.open(account, PERSON);
        });
        if (n == 1) return proof.then(3000, () -> Proof.that("[21, 22, 23, 24, 25, 29, 30]".equals(marked()), "after a start the same messages have it", marked())).run();
        return proof.then(3000, () -> {
            Proof.that("[]".equals(marked()), "read without Ghost mode: no ghost", marked());
            chats.dialogs_read_inbox_max.put(PERSON, 20);
            Ghost.on.set(1);
            read(chats, PERSON, 23);
            read(chats, PERSON, 25);
            Proof.that("[21, 22, 23, 24, 25]".equals(marked()), "read in Ghost mode up to 23 and then to 25: these have it", marked());
            Proof.that(spans(account, PERSON) == 1, "and are one span", spans(account, PERSON));
            Ghost.on.set(0);
            read(chats, PERSON, 28);
            Ghost.on.set(1);
            read(chats, PERSON, 30);
            Proof.that("[21, 22, 23, 24, 25, 29, 30]".equals(marked()), "what was read without it in between has none", marked());
            OpenChats.redraw(account, GhostMarks::has);
        }).then(800, () -> {
            Proof.that(signs(29) == 1 && signs(27) == 0, "it stands before the time of 29 and not of 27", signs(29) + " and " + signs(27));
            final MessageObject next = Proof.cell(27).getMessageObject();
            next.messageOwner.unread = true;
            final boolean hidden = GhostMarks.has(next);
            Ghost.on.set(0);
            Proof.that(hidden && !GhostMarks.has(next), "one that comes now has it from the start, but only in Ghost mode", hidden + ", " + GhostMarks.has(next));
            next.messageOwner.unread = false;
            GhostMarks.on.set(0);
            Proof.that("[]".equals(marked()), "switched off: none is shown", marked());
            GhostMarks.on.set(1);
            Ghost.on.set(1);
            final long group = chat(account, false), channel = chat(account, true);
            for (long id : new long[]{group, channel}) {
                chats.dialogs_read_inbox_max.put(id, 5);
                read(chats, id, 9);
            }
            Proof.that(group != 0 && spans(account, group) == 1, "a group has them", group + ": " + spans(account, group));
            Proof.that(channel != 0 && spans(account, channel) == 0, "a channel has none: nobody sees who has read a post", channel + ": " + spans(account, channel));
            Ghost.on.set(0);
        }).run();
    }

    private static void read(MessagesController chats, long dialog, int last) {
        chats.markDialogAsRead(dialog, last, last, 1766600000, false, 0, 0, true, 0);
    }

    private static long chat(int account, boolean channel) {
        for (TLRPC.Dialog d : MessagesController.getInstance(account).getAllDialogs()) {
            final TLRPC.Chat chat = d.id < 0 ? MessagesController.getInstance(account).getChat(-d.id) : null;
            if (chat != null && !chat.forum && ChatObject.isChannel(chat) && ChatObject.isChannelAndNotMegaGroup(chat) == channel && !ChatObject.isNotInChat(chat)) return d.id;
        }
        return 0;
    }

    private static String marked() {
        final TreeSet<Integer> ids = new TreeSet<>();
        for (MessageObject m : Proof.chat().messages) if (GhostMarks.has(m)) ids.add(m.getId());
        return ids.toString();
    }

    @SuppressWarnings("unchecked")
    private static int spans(int account, long dialog) throws Exception {
        final List<?> spans = ((UserMap<Long, List<?>>) SaveTest.field(GhostMarks.class, "SPANS")).of(account).get(dialog);
        return spans == null ? 0 : spans.size();
    }

    private static int signs(int id) throws Exception {
        final ChatMessageCell cell = Proof.cell(id);
        final Object time = cell == null ? null : SaveTest.field(cell, "currentTimeString");
        return time instanceof Spanned ? ((Spanned) time).getSpans(0, ((Spanned) time).length(), ReplacementSpan.class).length : time == null ? -1 : 0;
    }
}
