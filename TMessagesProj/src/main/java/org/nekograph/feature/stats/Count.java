package org.nekograph.feature.stats;

import org.nekograph.feature.kept.Kept;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The numbers of many messages, by the clock of this phone. Nothing of a message itself is kept. */
final class Count {

    static final int MINE = 0, THEIRS = 1;

    final int[] messages = new int[2];
    final int[][] hours = new int[2][24];
    /** By Calendar.SUNDAY and so on. */
    final int[] weekdays = new int[Calendar.SATURDAY + 1];
    /** By the second in which the day begins. */
    final Map<Integer, Integer> days = new HashMap<>();
    final Map<String, Integer> emojis = new HashMap<>();
    final Map<Long, Integer> authors = new HashMap<>();
    /** When the oldest message was sent. */
    int first;

    private final int account;
    private final boolean own;
    private final Calendar time = Calendar.getInstance();

    /** own: times and emojis only of what I wrote. */
    Count(int account, boolean own) {
        this.account = account;
        this.own = own;
    }

    /** Service lines and what others have deleted do not count; every picture of an album does. @return whether it counts */
    boolean add(TLRPC.Message m) {
        if (m instanceof TLRPC.TL_messageService || m instanceof TLRPC.TL_messageEmpty || Kept.isDeleted(account, m.dialog_id, m.id)) return false;
        final int side = m.out ? MINE : THEIRS;
        final long from = MessageObject.getFromChatId(m);
        messages[side]++;
        plus(authors, from == 0 ? m.dialog_id : from, 1);
        if (first == 0 || m.date < first) first = m.date;
        if (own && side == THEIRS) return true;
        time.setTimeInMillis(m.date * 1000L);
        hours[side][time.get(Calendar.HOUR_OF_DAY)]++;
        weekdays[time.get(Calendar.DAY_OF_WEEK)]++;
        plus(days, startOfDay(), 1);
        if (m.fwd_from != null) return true;
        for (Emoji.EmojiSpanRange emoji : Emoji.parseEmojis(m.message)) plus(emojis, emoji.code.toString(), 1);
        return true;
    }

    void add(Count other) {
        for (int side = 0; side < messages.length; side++) {
            messages[side] += other.messages[side];
            for (int hour = 0; hour < 24; hour++) hours[side][hour] += other.hours[side][hour];
        }
        for (int day = 0; day < weekdays.length; day++) weekdays[day] += other.weekdays[day];
        other.days.forEach((day, n) -> plus(days, day, n));
        other.emojis.forEach((emoji, n) -> plus(emojis, emoji, n));
        other.authors.forEach((author, n) -> plus(authors, author, n));
        if (first == 0 || other.first != 0 && other.first < first) first = other.first;
    }

    int all() {
        return messages[MINE] + messages[THEIRS];
    }

    /** Of both sides together. */
    int[] everyHour() {
        final int[] sum = new int[24];
        for (int hour = 0; hour < 24; hour++) sum[hour] = hours[MINE][hour] + hours[THEIRS][hour];
        return sum;
    }

    /** Where the biggest number is. */
    static int best(int[] of) {
        int best = 0;
        for (int i = 1; i < of.length; i++) if (of[i] > of[best]) best = i;
        return best;
    }

    /** The biggest ones first; of equal ones the smaller key. */
    static <K extends Comparable<K>> List<Map.Entry<K, Integer>> top(Map<K, Integer> of, int most) {
        final List<Map.Entry<K, Integer>> all = new ArrayList<>(of.entrySet());
        Collections.sort(all, (a, b) -> a.getValue().equals(b.getValue()) ? a.getKey().compareTo(b.getKey()) : b.getValue().compareTo(a.getValue()));
        return all.subList(0, Math.min(most, all.size()));
    }

    private static <K> void plus(Map<K, Integer> to, K key, int n) {
        to.merge(key, n, Integer::sum);
    }

    private int startOfDay() {
        time.set(Calendar.HOUR_OF_DAY, 0);
        time.set(Calendar.MINUTE, 0);
        time.set(Calendar.SECOND, 0);
        return (int) (time.getTimeInMillis() / 1000);
    }
}
