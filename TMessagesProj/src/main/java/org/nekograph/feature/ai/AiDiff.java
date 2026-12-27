package org.nekograph.feature.ai;

import org.nekograph.core.RichText;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Marks what is new in a corrected text, the way Telegram's editor shows it. */
final class AiDiff {

    private static final Pattern WORD = Pattern.compile("\\s+|[\\p{L}\\p{M}\\p{N}]+|.", Pattern.DOTALL);
    /** Above it the comparison would take too much memory. */
    private static final int MAX = 4_000_000;

    private final StringBuilder out = new StringBuilder(), gone = new StringBuilder(), come = new StringBuilder();
    private final TLRPC.TL_textWithEntities result = new TLRPC.TL_textWithEntities();
    /** Where each character of the new text stands in the result. */
    private final int[] places;
    private int place;

    private AiDiff(int length) {
        places = new int[length];
    }

    /** null if nothing changed. */
    static TLRPC.TL_textWithEntities of(TLRPC.TL_textWithEntities before, TLRPC.TL_textWithEntities after) {
        if (before.text.equals(after.text)) return null;
        final List<String> a = words(before.text), b = words(after.text);
        if ((long) a.size() * b.size() > MAX) return null;
        final AiDiff d = new AiDiff(after.text.length());
        d.compare(a, b);
        d.result.text = d.out.toString();
        d.styles(after.entities);
        return d.result;
    }

    private static List<String> words(String text) {
        final List<String> words = new ArrayList<>();
        for (Matcher m = WORD.matcher(text); m.find(); ) words.add(m.group());
        return words;
    }

    private void compare(List<String> a, List<String> b) {
        final int[][] same = new int[a.size() + 1][b.size() + 1];
        for (int i = a.size() - 1; i >= 0; i--) {
            for (int j = b.size() - 1; j >= 0; j--) {
                same[i][j] = a.get(i).equals(b.get(j)) ? same[i + 1][j + 1] + 1 : Math.max(same[i + 1][j], same[i][j + 1]);
            }
        }
        int i = 0, j = 0;
        while (i < a.size() || j < b.size()) {
            if (i < a.size() && j < b.size() && a.get(i).equals(b.get(j))) {
                flush();
                put(b.get(j));
                i++;
                j++;
            } else if (j == b.size() || i < a.size() && same[i + 1][j] >= same[i][j + 1]) {
                gone.append(a.get(i++));
            } else {
                come.append(b.get(j++));
            }
        }
        flush();
    }

    private void put(String text) {
        for (int i = 0; i < text.length(); i++) places[place++] = out.length() + i;
        out.append(text);
    }

    private void flush() {
        final int start = out.length();
        if (come.length() > 0 && gone.length() > 0) {
            final TLRPC.TL_messageEntityDiffReplace e = new TLRPC.TL_messageEntityDiffReplace();
            e.old_text = gone.toString();
            put(come.toString());
            add(e, start);
        } else if (come.length() > 0) {
            put(come.toString());
            add(new TLRPC.TL_messageEntityDiffInsert(), start);
        } else if (gone.length() > 0) {
            out.append(gone);
            add(new TLRPC.TL_messageEntityDiffDelete(), start);
        }
        come.setLength(0);
        gone.setLength(0);
    }

    private void add(TLRPC.MessageEntity e, int start) {
        e.offset = start;
        e.length = out.length() - start;
        result.entities.add(e);
    }

    private void styles(List<TLRPC.MessageEntity> styles) {
        for (TLRPC.MessageEntity style : styles) {
            final TLRPC.MessageEntity e = RichText.copy(style);
            if (e == null) continue;
            e.offset = places[style.offset];
            e.length = places[style.offset + style.length - 1] + 1 - e.offset;
            result.entities.add(e);
        }
    }
}
