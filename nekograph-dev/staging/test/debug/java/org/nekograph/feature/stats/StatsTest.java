package org.nekograph.feature.stats;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.os.SystemClock;
import android.util.Log;

import androidx.collection.LongSparseArray;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.core.StoredMessages;
import org.nekograph.feature.kept.Kept;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DispatchQueue2;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.StatisticActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/** Made-up messages whose numbers are known: the counting, what is missing, the requests, and chats for both pages. */
public final class StatsTest {

    private static final long PERSON = 880_000_000L, ME = PERSON + 40, NOBODY = PERSON + 777, GROUP = -990_003L, CHANNEL = -990_004L, HUGE = -990_007L, FORUM = -990_888L, DIRECT = -990_900L;
    private static final int NOVEMBER = 2025 * 12 + Calendar.NOVEMBER, DAY = 24 * 60 * 60;
    /** The longest time that another job may wait for the thread of the storage. */
    private static final int LIMIT = 400;

    public static String run(int account, String what, int n) {
        switch (what) {
            case "logic":
                final TimeZone here = TimeZone.getDefault();
                // midnight is not where a day of 86400 seconds ends
                TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tashkent"));
                try {
                    numbers(account);
                    months();
                    requests(account);
                } finally {
                    TimeZone.setDefault(here);
                }
                list(account);
                holes(account);
                emptied(account);
                break;
            case "chat":
                chat(account);
                break;
            case "month":
                month(account);
                break;
            case "many":
                many(account, n);
                break;
            case "open":
                StatsPage.open((ChatActivity) LaunchActivity.getLastFragment());
                break;
            case "recap":
                // by its row in the settings
                SettingsRegistry.find("open_recap").setting.open.run(LaunchActivity.getLastFragment());
                break;
            case "refused":
                return refused(account).run();
        }
        return "stats " + what;
    }

    // the counting

    private static void numbers(int account) {
        final Count all = new Count(account, false), mine = new Count(account, true), both = new Count(account, false);
        for (TLRPC.Message m : talk(account)) {
            all.add(m);
            mine.add(m);
        }
        is("messages without the service line", all.all(), 11);
        is("what I wrote", all.messages[Count.MINE], 2);
        is("messages from 9 to 10, three of them an album", all.everyHour()[9], 7);
        is("the busiest hour", Count.best(all.everyHour()), 9);
        is("ten to twelve and ten past twelve at night", all.everyHour()[23] + " " + all.everyHour()[0], "1 1");
        is("the busiest weekday", Count.best(all.weekdays), Calendar.MONDAY);
        is("messages on Mondays by the local clock", all.weekdays[Calendar.MONDAY], 6);
        is("the busiest day begins at the local midnight", Count.top(all.days, 1).toString(), "[" + at(NOVEMBER, 3, 0, 0) + "=6]");
        is("emojis, none of a forwarded text", Count.top(all.emojis, 3).toString(), "[\uD83D\uDE00=3, \u2764=2, \uD83D\uDC4D=1]");
        is("authors, an anonymous admin and a channel too", Count.top(all.authors, 5).toString(), "[" + (PERSON + 1) + "=4, " + (PERSON + 2) + "=3, " + ME + "=2, " + CHANNEL + "=1, " + GROUP + "=1]");
        is("the first date", all.first, at(NOVEMBER, 3, 9, 10));
        is("only my hours, but every message", sum(mine.everyHour()) + " " + mine.all(), "2 11");
        both.add(all);
        both.add(mine);
        is("two chats together", both.all() + " " + both.everyHour()[9] + " " + both.first, "22 8 " + all.first);
        final StatisticActivity.ChartViewData chart = StatRows.hours(all, "Others");
        is("the chart: hours, mine and theirs from 9 to 10", chart.chartData.x.length + " " + chart.chartData.lines.get(Count.MINE).y[9] + " " + chart.chartData.lines.get(Count.THEIRS).y[9], "24 1 6");
        is("the chart of a channel has one colour", StatRows.hours(all, null).chartData.lines.size(), 1);
    }

    private static int sum(int[] of) {
        int sum = 0;
        for (int n : of) sum += n;
        return sum;
    }

    private static void months() {
        is("5 January shows December", first(2026, Calendar.JANUARY, 5), 2025 * 12 + Calendar.DECEMBER);
        is("6 January shows January", first(2026, Calendar.JANUARY, 6), 2026 * 12 + Calendar.JANUARY);
        is("31 December shows December", first(2026, Calendar.DECEMBER, 31), 2026 * 12 + Calendar.DECEMBER);
        is("December begins and ends at the local midnight", Recap.start(2025 * 12 + Calendar.DECEMBER) + " " + Recap.start(2026 * 12), "1764529200 1767207600");
    }

    private static int first(int year, int month, int day) {
        final Calendar now = Calendar.getInstance();
        now.set(year, month, day, 12, 0);
        return Recap.first(now);
    }

    private static void requests(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final TLMethod_messages_getHistory whole = (TLMethod_messages_getHistory) new Source(account, GROUP, 0).before(500);
        is("a chat", whole.peer.channel_id + " " + whole.offset_id + " " + whole.limit, -GROUP + " 500 100");
        final TLMethod_messages_getReplies topic = (TLMethod_messages_getReplies) new Source(account, GROUP, 55).before(500);
        is("a topic", topic.peer.channel_id + " " + topic.msg_id + " " + topic.offset_id, -GROUP + " 55 500");
        final TLGen_Chat_channel direct = new TLGen_Chat_channel();
        direct.id = -DIRECT;
        direct.title = "Direct messages";
        direct.megagroup = direct.monoforum = true;
        direct.photo = new TLRPC.TL_chatPhotoEmpty();
        mc.putChat(direct, false);
        final TLMethod_messages_getSavedHistory talk = (TLMethod_messages_getSavedHistory) new Source(account, DIRECT, PERSON + 1).before(500);
        is("a talk of a channel", talk.parent_peer.channel_id + " " + talk.peer.user_id + " " + talk.offset_id, -DIRECT + " " + (PERSON + 1) + " 500");
        final Recap november = new Recap(account, NOVEMBER);
        final TLMethod_messages_search mine = (TLMethod_messages_search) november.request(GROUP, 0);
        is("my part of a group in one month", mine.min_date + " " + mine.max_date + " " + (mine.from_id != null), at(NOVEMBER, 1, 0, 0) - 1 + " " + at(NOVEMBER + 1, 1, 0, 0) + " " + (UserConfig.getInstance(account).getClientUserId() != 0));
        final TLMethod_messages_getHistory private1 = (TLMethod_messages_getHistory) november.request(PERSON + 1, 0), private2 = (TLMethod_messages_getHistory) november.request(PERSON + 1, 300);
        is("a private chat from the end of the month back", private1.offset_date + " " + private1.offset_id + " " + private2.offset_date + " " + private2.offset_id, at(NOVEMBER + 1, 1, 0, 0) + " 0 0 300");
        final Recap running = new Recap(account, Recap.month(Calendar.getInstance()));
        is("the running month from now back", ((TLMethod_messages_getHistory) running.request(PERSON + 1, 0)).offset_date, 0);
    }

    // what is missing

    /** How far the chat list, or the archive, is loaded: by the last chat of it. */
    private static void list(int account) {
        final int since = at(NOVEMBER, 1, 0, 0);
        for (int folder = 0; folder < 2; folder++) {
            final String where = folder == 0 ? "the chat list" : "the archive";
            loaded(account, folder, Integer.MAX_VALUE, 0);
            is(where + " is loaded to its end", Recap.isCut(account, folder, since), false);
            loaded(account, folder, 5, since + DAY);
            is(where + " ends within the month: chats can be missing", Recap.isCut(account, folder, since), true);
            loaded(account, folder, 5, since - DAY);
            is(where + " goes back further than the month", Recap.isCut(account, folder, since), false);
            loaded(account, folder, 0, 0);
            is(where + " is not loaded at all", Recap.isCut(account, folder, since), true);
        }
    }

    private static void loaded(int account, int folder, int id, int date) {
        UserConfig.getInstance(account).setDialogsLoadOffset(folder, id, date, 0, 0, 0, 0);
    }

    /** Ten messages, number 10 to 100, one a day; then the rows of the holes. */
    private static void holes(int account) {
        final Source source = new Source(account, NOBODY, 0);
        sql(account, "DELETE FROM messages_v2 WHERE uid = " + NOBODY);
        for (int i = 1; i <= 10; i++) sql(account, "INSERT INTO messages_v2(mid, uid, date, out) VALUES(" + i * 10 + ", " + NOBODY + ", " + i * DAY + ", 0)");
        final int always = Integer.MAX_VALUE;
        hole(source, "nothing is noted down", 0, always, "start");
        hole(source, "the beginning is here", 0, always, "", 1, 1);
        hole(source, "older ones are missing", 0, always, "start", 0, 10);
        hole(source, "a gap", 0, always, "middle", 1, 1, 40, 50);
        hole(source, "a gap after the first message", 0, always, "middle", 1, 10);
        hole(source, "both", 0, always, "start middle", 0, 10, 40, 50);
        hole(source, "a gap before the month", 6 * DAY, 8 * DAY, "", 1, 1, 40, 50);
        hole(source, "a gap after the month", DAY, 4 * DAY, "", 1, 1, 40, 50);
        hole(source, "a gap in the month", 4 * DAY, 6 * DAY, "middle", 1, 1, 40, 50);
        hole(source, "older ones than the month are missing", 5 * DAY, 8 * DAY, "", 0, 10);
        hole(source, "the month begins before what is here", DAY / 2, 8 * DAY, "start", 0, 10);
        sql(account, "DELETE FROM messages_v2 WHERE uid = " + NOBODY);
        hole(source, "an empty chat", 0, always, "start");
    }

    private static void hole(Source source, String what, int from, int to, String expected, int... rows) {
        for (int i = 0; i < rows.length; i += 2) sql(source.account, "INSERT INTO messages_holes VALUES(" + NOBODY + ", " + rows[i] + ", " + rows[i + 1] + ")");
        missing(source, what, from, to, expected);
        sql(source.account, "DELETE FROM messages_holes WHERE uid = " + NOBODY);
    }

    private static void missing(Source source, String what, int from, int to, String expected) {
        MessagesStorage.getInstance(source.account).getStorageQueue().postRunnable(() -> {
            final Missing missing = Missing.of(source, from, to);
            is(what, ((missing.start ? "start " : "") + (missing.middle ? "middle" : "")).trim(), expected);
        });
    }

    /** A topic that was read to its beginning, in a forum that is emptied on this phone: 2 leaves its last message there, 1 nothing. */
    private static void emptied(int account) {
        final Source topic = new Source(account, FORUM, 55);
        for (int how = 2; how > 0; how--) {
            sql(account, "REPLACE INTO dialogs(did, last_mid, last_mid_i) VALUES(" + FORUM + ", 30, 0)");
            for (int i = 1; i <= 3; i++) sql(account, "REPLACE INTO messages_topics(mid, uid, topic_id, date, out) VALUES(" + i * 10 + ", " + FORUM + ", 55, " + i * DAY + ", 0)");
            sql(account, "REPLACE INTO messages_holes_topics VALUES(" + FORUM + ", 55, 1, 1)");
            missing(topic, "a topic that was read to its beginning is complete", 0, Integer.MAX_VALUE, "");
            MessagesStorage.getInstance(account).deleteDialog(FORUM, how);
            missing(topic, how == 2 ? "no more after its forum was deleted from the cache" : "no more after its forum was cleared", 0, Integer.MAX_VALUE, "start");
        }
        sql(account, "DELETE FROM dialogs WHERE did = " + FORUM);
    }

    // chats for the pages

    /** From Monday to Wednesday, by the clock of this phone; number 6 is a service line. */
    private static List<TLRPC.Message> talk(int account) {
        final List<TLRPC.Message> all = new ArrayList<>();
        all.add(text(account, GROUP, 101, at(NOVEMBER, 3, 9, 10), PERSON + 1, "Hello \uD83D\uDE00"));
        all.add(text(account, GROUP, 102, at(NOVEMBER, 3, 9, 20), ME, "Hi \uD83D\uDE00\uD83D\uDE00"));
        for (int i = 3; i <= 5; i++) {
            final TLRPC.Message file = sent(account, TestReceiver.message(account, i).messageOwner, GROUP, 100 + i, at(NOVEMBER, 3, 9, 30), PERSON + 1);
            file.grouped_id = 77;
            file.flags |= 131072;
            all.add(file);
        }
        final TLRPC.Message line = sent(account, new TLRPC.TL_messageService(), GROUP, 106, at(NOVEMBER, 3, 10, 0), PERSON + 1);
        line.action = new TLGen_MessageAction_messageActionChatEditTitle();
        line.action.title = "Test group 3";
        all.add(line);
        all.add(text(account, GROUP, 107, at(NOVEMBER, 3, 23, 50), PERSON + 2, "late \u2764\uFE0F"));
        all.add(text(account, GROUP, 108, at(NOVEMBER, 4, 0, 10), PERSON + 2, "early \u2764"));
        all.add(text(account, GROUP, 109, at(NOVEMBER, 4, 9, 15), GROUP, "from the admins \uD83D\uDC4D"));
        all.add(text(account, GROUP, 110, at(NOVEMBER, 5, 9, 45), CHANNEL, "from a channel"));
        final TLRPC.Message forwarded = text(account, GROUP, 111, at(NOVEMBER, 5, 14, 0), ME, "\uD83D\uDE21\uD83D\uDE21\uD83D\uDE21\uD83D\uDE21");
        forwarded.fwd_from = new TLGen_MessageFwdHeader_messageFwdHeader();
        forwarded.fwd_from.from_name = "Somebody";
        forwarded.fwd_from.flags |= 32;
        forwarded.fwd_from.date = forwarded.date;
        forwarded.flags |= 4;
        all.add(forwarded);
        all.add(text(account, GROUP, 112, at(NOVEMBER, 5, 15, 0), PERSON + 2, "will be deleted"));
        return all;
    }

    /** The talk, of which older messages and two in between are missing; its last message was deleted by its author and kept. */
    private static void chat(int account) {
        put(account, GROUP, talk(account), 0, 101, 109, 110);
        for (int type = 0; type < 9; type++) sql(account, "REPLACE INTO media_counts_v2 VALUES(" + GROUP + ", " + type + ", " + (type + 1) * 11 + ", 0)");
        final LongSparseArray<ArrayList<Integer>> gone = new LongSparseArray<>();
        gone.put(GROUP, new ArrayList<>(List.of(112)));
        after(account, () -> Kept.onDelete(account, gone));
        after(account, () -> say("chat ready"));
    }

    /** The month that the recap shows first: 10 of mine and 6 of others, 50 in a chat that will be locked, others in chats that do not belong there. One more in the month before. */
    private static void month(int account) {
        final int month = Recap.first(Calendar.getInstance());
        final List<TLRPC.Message> one = new ArrayList<>(), two = new ArrayList<>(), group = new ArrayList<>(), six = new ArrayList<>(), locked = new ArrayList<>(), bot = new ArrayList<>(), posts = new ArrayList<>();
        one.add(text(account, PERSON + 1, 100, at(month - 1, 20, 12, 0), ME, "the month before"));
        for (int i = 1; i <= 5; i++) one.add(text(account, PERSON + 1, 100 + i, at(month, 2, 21, i), ME, "mine \uD83D\uDE00"));
        for (int i = 6; i <= 8; i++) one.add(text(account, PERSON + 1, 100 + i, at(month, 2, 22, i), PERSON + 1, "theirs \uD83D\uDE21"));
        two.add(text(account, PERSON + 2, 101, at(month, 3, 10, 0), ME, "mine"));
        two.add(text(account, PERSON + 2, 102, at(month, 3, 10, 1), PERSON + 2, "theirs"));
        for (int i = 1; i <= 40; i++) group.add(text(account, GROUP, 200 + i, at(month, 1, 8, i), PERSON + 1, "others"));
        for (int i = 41; i <= 42; i++) group.add(text(account, GROUP, 200 + i, at(month, 2, 21, i), ME, "mine"));
        for (int i = 1; i <= 4; i++) six.add(text(account, PERSON + 6, 100 + i, at(month, 4, 8, i), i > 2 ? PERSON + 6 : ME, "both"));
        for (int i = 1; i <= 50; i++) locked.add(text(account, PERSON + 5, 100 + i, at(month, 5, 7, i), ME, "locked"));
        for (int i = 1; i <= 7; i++) bot.add(text(account, PERSON + 9, 100 + i, at(month, 5, 7, i), ME, "to a bot"));
        for (int i = 1; i <= 7; i++) posts.add(text(account, CHANNEL, 100 + i, at(month, 5, 7, i), ME, "a post"));
        put(account, PERSON + 1, one, 1, 1);
        put(account, PERSON + 2, two, 1, 1);
        put(account, GROUP, group, 1, 1);
        put(account, PERSON + 6, six, 0, 101);
        put(account, PERSON + 5, locked, 1, 1);
        put(account, PERSON + 9, bot, 1, 1);
        put(account, CHANNEL, posts, 1, 1);
        after(account, () -> say("month ready"));
    }

    /**
     * Two chats of the month are not complete. Telegram refuses the one with a person. In the group I wrote three times under my name and eight times as an admin without it;
     * Telegram finds only what has my name, five messages. Then the same page while the chat list is not loaded to its end.
     */
    private static Proof refused(int account) {
        final int month = Recap.first(Calendar.getInstance());
        final List<TLRPC.Message> talk = new ArrayList<>(), group = new ArrayList<>();
        for (int i = 1; i <= 4; i++) talk.add(text(account, PERSON + 6, 100 + i, at(month, 1, 8, i), i > 2 ? PERSON + 6 : ME, "both"));
        for (int i = 1; i <= 11; i++) group.add(mine(account, 200 + i, at(month, 1, 9, i), i > 3));
        final RecapPage page = new RecapPage();
        return new Proof("refused")
                .then(0, () -> {
                    put(account, PERSON + 6, talk, 0, 101);
                    put(account, GROUP, group, 0, 201);
                    loaded(account, 0, Integer.MAX_VALUE, 0);
                    Proof.forget(account, TLMethod_messages_getHistory.class);
                    Proof.forget(account, TLMethod_messages_search.class);
                    after(account, () -> LaunchActivity.getLastFragment().presentFragment(page, false, true));
                })
                .until(4000, () -> button(page) != null)
                .then(300, () -> {
                    final String seen = Check.texts(page.getFragmentView());
                    Check.shows("two chats are not complete", seen, incomplete(2), true);
                    Check.shows("what I wrote without my name counts", seen, number(13), true);
                    Check.shows("the chat list is loaded to its end: nothing is said about it", seen, getString(R.string.NekoRecapCut), false);
                    page.onClick(button(page), null, 0, 0, 0);
                })
                .until(3000, () -> Proof.asked(account, TLMethod_messages_getHistory.class) != null)
                .then(0, () -> Proof.refuse(account, TLMethod_messages_getHistory.class, 400, "CHANNEL_PRIVATE"))
                .until(3000, () -> Proof.asked(account, TLMethod_messages_search.class) != null)
                .then(0, () -> {
                    Proof.that(Proof.asked(account, TLMethod_messages_search.class) != null, "Telegram refuses one chat: the next one is asked for", "not asked");
                    final TLGen_messages_Messages_messages found = new TLGen_messages_Messages_messages();
                    for (int i = 5; i > 0; i--) found.messages.add(mine(account, 190 + i, at(month, 1, 7, i), false));
                    Proof.answer(account, TLMethod_messages_search.class, found);
                })
                .until(3000, () -> Proof.asked(account, TLMethod_messages_search.class) != null)
                .then(0, () -> Proof.answer(account, TLMethod_messages_search.class, new TLGen_messages_Messages_messages()))
                .then(900, () -> {
                    final String seen = Check.texts(page.getFragmentView());
                    Check.shows("the refused chat stays not complete", seen, incomplete(1), true);
                    Check.shows("Telegram's five and the eight without my name", seen, number(15), true);
                    Check.shows("the page says that Telegram does not find those", seen, getString(R.string.NekoRecapMasked), true);
                    Check.same("it can be tried again", true, button(page) != null);
                    Check.shows("a note says that something was refused", Check.note(), getString(R.string.NekoStatsFailed), true);
                    page.finishFragment(false);
                    loaded(account, 0, 5, at(month, 2, 0, 0));
                })
                .then(400, () -> Check.visit(new RecapPage(), seen -> Check.shows("the chat list ends within the month: the page says so", seen, getString(R.string.NekoRecapCut), true)))
                .then(1200, () -> loaded(account, 0, 0, 0));
    }

    /** Something that I wrote in the group. Without a login my own number is 0. */
    private static TLRPC.Message mine(int account, int id, int date, boolean masked) {
        final TLRPC.Message m = text(account, GROUP, id, date, masked ? GROUP : 0, "mine");
        m.out = true;
        m.flags |= 2;
        return m;
    }

    /** "Complete from Telegram" on the page, null when it is not there. */
    private static UItem button(RecapPage page) {
        for (int i = 0; page.listView != null && i < page.listView.adapter.getItemCount(); i++) {
            final UItem item = page.listView.adapter.getItem(i);
            if (getString(R.string.NekoRecapComplete).contentEquals(item.text == null ? "" : item.text)) return item;
        }
        return null;
    }

    private static String incomplete(int chats) {
        return formatString(R.string.NekoRecapMissing, formatPluralString("Chats", chats));
    }

    private static String number(int sent) {
        return "|" + getString(R.string.NekoRecapSent) + "|" + sent + "|";
    }

    /** n messages in one group, one a minute. Then they are counted as the page does it, while other jobs keep asking for the same thread. */
    private static void many(int account, int n) {
        put(account, HUGE, List.of(text(account, HUGE, 1, at(NOVEMBER, 1, 0, 0), PERSON + 1, "Message with \uD83D\uDE00 and a few words")), 1, 1);
        sql(account, "WITH RECURSIVE n(i) AS (SELECT 2 UNION ALL SELECT i + 1 FROM n WHERE i < " + n + ") INSERT INTO messages_v2(mid, uid, read_state, send_state, date, data, out, ttl, media, imp, mention, forwards, thread_reply_id, is_channel, reply_to_message_id, group_id) "
                + "SELECT i, uid, 3, 0, date + i * 60, data, 0, 0, -1, 0, 0, 0, 0, is_channel, 0, 0 FROM n, messages_v2 WHERE uid = " + HUGE + " AND mid = 1");
        after(account, () -> Kept.whenLoaded(account, () -> {
            final Probe probe = new Probe(account);
            final long begin = SystemClock.elapsedRealtime();
            final Count count = new Count(account, false);
            StoredMessages.each(account, new Source(account, HUGE, 0).messages(), 0, false, m -> {
                count.add(m);
                return true;
            }, () -> {
                probe.over = true;
                final long took = SystemClock.elapsedRealtime() - begin;
                is("every message is counted once", count.all(), n);
                is("and its emoji", count.emojis.get("\uD83D\uDE00"), n);
                say((probe.longest < LIMIT ? "ok: " : "FAIL ") + "nothing waited longer than " + LIMIT + " ms: " + probe.longest + " of " + took + " ms, " + probe.asked + " times asked");
            });
        }));
    }

    /** Sending and the chat list do the same: they ask for the thread of the storage and wait until it is free. */
    private static final class Probe {

        private final DispatchQueue2 queue;
        volatile boolean over;
        volatile long longest;
        volatile int asked;

        Probe(int account) {
            queue = MessagesStorage.getInstance(account).getStorageQueue();
            ask();
        }

        private void ask() {
            final long since = SystemClock.elapsedRealtime();
            queue.postRunnable(() -> {
                longest = Math.max(longest, SystemClock.elapsedRealtime() - since);
                asked++;
                if (!over) AndroidUtilities.runOnUIThread(this::ask);
            });
        }
    }

    // helpers

    /** By the clock of this phone; month counts from the year 0. */
    private static int at(int month, int day, int hour, int minute) {
        final Calendar time = Calendar.getInstance();
        time.clear();
        time.set(month / 12, month % 12, day, hour, minute);
        return (int) (time.getTimeInMillis() / 1000);
    }

    private static TLRPC.Message text(int account, long dialog, int id, int date, long from, String text) {
        final TLRPC.Message m = sent(account, new TLRPC.TL_message(), dialog, id, date, from);
        m.message = text;
        m.media = new TLRPC.TL_messageMediaEmpty();
        return m;
    }

    private static TLRPC.Message sent(int account, TLRPC.Message m, long dialog, int id, int date, long from) {
        final MessagesController mc = MessagesController.getInstance(account);
        m.id = id;
        m.date = date;
        m.dialog_id = dialog;
        m.peer_id = mc.getPeer(dialog);
        m.from_id = mc.getPeer(from);
        m.out = from == ME;
        m.flags |= m.out ? 256 | 2 : 256;
        return m;
    }

    /** Only these messages are in the chat, and it is noted down what is missing: a row of two numbers for each hole. */
    private static void put(int account, long dialog, List<TLRPC.Message> messages, int... holes) {
        final MessagesController mc = MessagesController.getInstance(account);
        if (mc.getUser(ME) == null) {
            final TLGen_User_user me = new TLGen_User_user();
            me.id = ME;
            me.first_name = "Myself";
            me.flags |= 2;
            mc.putUser(me, false);
        }
        sql(account, "DELETE FROM messages_v2 WHERE uid = " + dialog);
        sql(account, "DELETE FROM messages_holes WHERE uid = " + dialog);
        for (int i = 0; i < holes.length; i += 2) sql(account, "INSERT INTO messages_holes VALUES(" + dialog + ", " + holes[i] + ", " + holes[i + 1] + ")");
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        list.messages.addAll(messages);
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
        final TLRPC.Message last = messages.get(messages.size() - 1);
        sql(account, "UPDATE dialogs SET unread_count = 0, date = " + last.date + ", last_mid = " + last.id + ", inbox_max = " + last.id + ", outbox_max = " + last.id + " WHERE did = " + dialog);
        final TLGen_Dialog in = mc.dialogs_dict.get(dialog);
        if (in != null) in.top_message = in.read_inbox_max_id = in.read_outbox_max_id = last.id;
        mc.dialogs_read_inbox_max.put(dialog, last.id);
    }

    private static void sql(int account, String sql) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                storage.getDatabase().executeFast(sql).stepThis().dispose();
            } catch (Exception e) {
                say("FAIL " + sql + ": " + e);
            }
        });
    }

    /** On the main thread, when the storage has done everything before. */
    private static void after(int account, Runnable then) {
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> AndroidUtilities.runOnUIThread(then));
    }

    private static void is(String what, Object now, Object expected) {
        say(expected.equals(now) ? "ok: " + what : "FAIL " + what + ": " + now + ", expected " + expected);
    }

    private static void say(String text) {
        Log.i("NekoTest", text);
    }
}
