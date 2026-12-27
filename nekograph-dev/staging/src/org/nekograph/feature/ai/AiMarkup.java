package org.nekograph.feature.ai;

import org.nekograph.core.RichText;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A text with its styles as tags for the model, and back. What has more than a name (links, mentions, custom emoji) goes as a number and never leaves the phone. */
final class AiMarkup {

    static final String RULES = "The text can have the tags <b> <i> <u> <s> <spoiler> <code> <pre id> <quote id> <a id> <e id>. Keep them, with the same id, around the words they belong to, "
            + "copy each <e id>…</e> unchanged and make up no new id. Write the characters & < > of the text itself as &amp; &lt; &gt;.";

    private static final Pattern TAG = Pattern.compile("<(/?)(b|i|u|s|spoiler|code|pre|quote|a|e)(?: id=\"?(\\d+)\"?)?>|&(amp|lt|gt);");

    final String text;
    private final List<TLRPC.MessageEntity> numbered = new ArrayList<>();
    private final Map<Integer, String> emoji = new HashMap<>();

    AiMarkup(TLRPC.TL_textWithEntities in) {
        text = write(in.text, in.entities);
    }

    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static String unescape(String text) {
        return text.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
    }

    static TLRPC.TL_textWithEntities plain(String text) {
        final TLRPC.TL_textWithEntities t = new TLRPC.TL_textWithEntities();
        t.text = text;
        return t;
    }

    private String write(String in, List<TLRPC.MessageEntity> entities) {
        final List<TLRPC.MessageEntity> waiting = new ArrayList<>();
        for (TLRPC.MessageEntity e : entities) {
            if (name(e) != null && e.length > 0 && e.offset >= 0 && e.offset + e.length <= in.length()) waiting.add(e);
        }
        Collections.sort(waiting, (a, b) -> a.offset != b.offset ? a.offset - b.offset : b.length - a.length);
        final StringBuilder out = new StringBuilder();
        final List<TLRPC.MessageEntity> open = new ArrayList<>();
        int next = 0;
        for (int i = 0; i <= in.length(); i++) {
            int first = open.size();
            for (int j = open.size() - 1; j >= 0; j--) if (open.get(j).offset + open.get(j).length <= i) first = j;
            // styles can cross, tags cannot: the ones above are closed too and opened again
            final List<TLRPC.MessageEntity> above = new ArrayList<>(open.subList(first, open.size()));
            for (int j = above.size() - 1; j >= 0; j--) out.append("</").append(name(above.get(j))).append('>');
            open.subList(first, open.size()).clear();
            for (TLRPC.MessageEntity e : above) if (e.offset + e.length > i) open(out, open, e);
            while (next < waiting.size() && waiting.get(next).offset == i) {
                final TLRPC.MessageEntity e = waiting.get(next++);
                if (e instanceof TLRPC.TL_messageEntityCustomEmoji) emoji.put(numbered.size(), in.substring(i, i + e.length));
                if (hasNumber(e)) numbered.add(e);
                open(out, open, e);
            }
            if (i < in.length()) out.append(escape(String.valueOf(in.charAt(i))));
        }
        return out.toString();
    }

    private void open(StringBuilder out, List<TLRPC.MessageEntity> open, TLRPC.MessageEntity e) {
        out.append('<').append(name(e));
        if (hasNumber(e)) out.append(" id=\"").append(numbered.indexOf(e)).append('"');
        out.append('>');
        open.add(e);
    }

    private static boolean hasNumber(TLRPC.MessageEntity e) {
        final String name = name(e);
        return "a".equals(name) || "e".equals(name) || "pre".equals(name) || "quote".equals(name);
    }

    /** null: Telegram finds it again by itself (links written out, hashtags), or it is of no use. */
    private static String name(TLRPC.MessageEntity e) {
        if (e instanceof TLRPC.TL_messageEntityBold) return "b";
        if (e instanceof TLRPC.TL_messageEntityItalic) return "i";
        if (e instanceof TLRPC.TL_messageEntityUnderline) return "u";
        if (e instanceof TLRPC.TL_messageEntityStrike) return "s";
        if (e instanceof TLRPC.TL_messageEntitySpoiler) return "spoiler";
        if (e instanceof TLRPC.TL_messageEntityCode) return "code";
        if (e instanceof TLRPC.TL_messageEntityPre) return "pre";
        if (e instanceof TLRPC.TL_messageEntityBlockquote) return "quote";
        if (e instanceof TLRPC.TL_messageEntityCustomEmoji) return "e";
        if (e instanceof TLRPC.TL_messageEntityTextUrl || e instanceof TLRPC.TL_messageEntityMentionName || e instanceof TLRPC.TL_inputMessageEntityMentionName) return "a";
        return null;
    }

    private static TLRPC.MessageEntity create(String name) {
        switch (name) {
            case "b":
                return new TLRPC.TL_messageEntityBold();
            case "i":
                return new TLRPC.TL_messageEntityItalic();
            case "u":
                return new TLRPC.TL_messageEntityUnderline();
            case "s":
                return new TLRPC.TL_messageEntityStrike();
            case "spoiler":
                return new TLRPC.TL_messageEntitySpoiler();
            case "code":
                return new TLRPC.TL_messageEntityCode();
            default:
                return null;
        }
    }

    /** The answer with its styles; without any if its tags do not fit together. */
    TLRPC.TL_textWithEntities read(String answer) {
        final String in = answer.replace("<text>", "").replace("</text>", "").trim();
        final StringBuilder out = new StringBuilder();
        final List<TLRPC.MessageEntity> found = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        final List<Integer> ids = new ArrayList<>(), starts = new ArrayList<>();
        boolean right = true;
        final Matcher m = TAG.matcher(in);
        int at = 0;
        while (m.find()) {
            out.append(in, at, m.start());
            at = m.end();
            if (m.group(4) != null) {
                out.append(unescape(m.group()));
                continue;
            }
            final String name = m.group(2);
            if (m.group(1).isEmpty()) {
                names.add(name);
                ids.add(m.group(3) == null || m.group(3).length() > 6 ? -1 : Integer.parseInt(m.group(3)));
                starts.add(out.length());
                continue;
            }
            final int last = names.size() - 1;
            if (last < 0 || !names.get(last).equals(name)) {
                right = false;
                continue;
            }
            names.remove(last);
            final int id = ids.remove(last), start = starts.remove(last);
            TLRPC.MessageEntity e = create(name);
            if (e == null) {
                if (id < 0 || id >= numbered.size() || !name.equals(name(numbered.get(id)))) {
                    right = false;
                    continue;
                }
                if (emoji.containsKey(id) && !out.substring(start).equals(emoji.get(id))) continue;
                e = RichText.copy(numbered.get(id));
            }
            if (e == null || out.length() == start) continue;
            e.offset = start;
            e.length = out.length() - start;
            found.add(e);
        }
        out.append(in, at, in.length());
        final TLRPC.TL_textWithEntities result = plain(out.toString());
        if (right && names.isEmpty()) {
            Collections.sort(found, (a, b) -> a.offset != b.offset ? a.offset - b.offset : b.length - a.length);
            result.entities.addAll(found);
        }
        return result;
    }
}
