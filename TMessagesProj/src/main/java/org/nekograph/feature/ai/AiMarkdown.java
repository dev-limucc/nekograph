package org.nekograph.feature.ai;

import org.telegram.tgnet.TLRPC;

import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The Markdown of an answer in Telegram's styles; also of an answer that is still being written. */
final class AiMarkdown {

    private static final Pattern FENCE = Pattern.compile("^\\s*```\\s*([\\w+#.\\-]*)\\s*$");
    private static final Pattern HEAD = Pattern.compile("^#{1,6}\\s+(.*?)\\s*#*$");
    private static final Pattern POINT = Pattern.compile("^(\\s*)[\\-*+]\\s+(.*)$");
    private static final Pattern RULE = Pattern.compile("^\\s*([\\-*_])(\\s*\\1){2,}\\s*$");
    private static final Pattern SPAN = Pattern.compile("(`+)(.+?)\\1(?!`)|\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*(?!\\*)|__(?=\\S)(.+?)(?<=\\S)__|~~(?=\\S)(.+?)(?<=\\S)~~"
            + "|(?<![*\\w])\\*(?=[^\\s*])(.+?)(?<=[^\\s*])\\*(?![*\\w])|(?<![_\\w])_(?=[^\\s_])(.+?)(?<=[^\\s_])_(?![_\\w])|\\[([^\\]\\n]+)\\]\\((https?://[^\\s)]+)\\)|\\\\([\\\\`*_\\{\\}\\[\\]()#+.!~>|\\-])|(https?://[^\\s<>)\\]]*[\\w/])");

    private final StringBuilder out = new StringBuilder();
    private final TLRPC.TL_textWithEntities result = new TLRPC.TL_textWithEntities();

    private AiMarkdown() {
    }

    static TLRPC.TL_textWithEntities read(String markdown) {
        final AiMarkdown m = new AiMarkdown();
        m.lines(markdown.trim().split("\n", -1));
        m.result.text = m.out.toString();
        m.result.entities.sort(Comparator.comparingInt((TLRPC.MessageEntity e) -> e.offset).thenComparingInt(e -> -e.length));
        return m.result;
    }

    private void lines(String[] lines) {
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) out.append('\n');
            final Matcher fence = FENCE.matcher(lines[i]);
            if (fence.matches()) {
                final int start = out.length();
                for (i++; i < lines.length && !lines[i].trim().equals("```"); i++) out.append(out.length() == start ? "" : "\n").append(lines[i]);
                block(start, fence.group(1));
            } else if (lines[i].startsWith("|") && i + 1 < lines.length && lines[i + 1].matches("[|:\\s\\-]*-[|:\\s\\-]*")) {
                // a table keeps its columns only in letters of one width
                final int start = out.length();
                for (; i < lines.length && lines[i].startsWith("|"); i++) out.append(out.length() == start ? "" : "\n").append(lines[i]);
                i--;
                block(start, "");
            } else if (lines[i].startsWith(">")) {
                final int start = out.length();
                for (; i < lines.length && lines[i].startsWith(">"); i++) {
                    if (out.length() > start) out.append('\n');
                    spans(lines[i].substring(1).trim());
                }
                i--;
                final TLRPC.TL_messageEntityBlockquote quote = new TLRPC.TL_messageEntityBlockquote();
                add(quote, start);
            } else {
                line(lines[i]);
            }
        }
    }

    private void line(String line) {
        final int start = out.length();
        final Matcher head = HEAD.matcher(line), point = POINT.matcher(line);
        if (head.matches()) {
            spans(head.group(1));
            add(new TLRPC.TL_messageEntityBold(), start);
        } else if (RULE.matcher(line).matches()) {
            out.append("———");
        } else if (point.matches()) {
            out.append(point.group(1)).append("• ");
            spans(point.group(2));
        } else {
            spans(line);
        }
    }

    private void block(int start, String language) {
        final TLRPC.TL_messageEntityPre pre = new TLRPC.TL_messageEntityPre();
        pre.language = language;
        add(pre, start);
    }

    private void spans(String in) {
        final Matcher m = SPAN.matcher(in);
        int at = 0;
        while (m.find()) {
            out.append(in, at, m.start());
            at = m.end();
            final int start = out.length();
            if (m.group(2) != null) {
                out.append(m.group(2));
                add(new TLRPC.TL_messageEntityCode(), start);
            } else if (m.group(3) != null || m.group(4) != null) {
                spans(m.group(3) != null ? m.group(3) : m.group(4));
                add(new TLRPC.TL_messageEntityBold(), start);
            } else if (m.group(5) != null) {
                spans(m.group(5));
                add(new TLRPC.TL_messageEntityStrike(), start);
            } else if (m.group(6) != null || m.group(7) != null) {
                spans(m.group(6) != null ? m.group(6) : m.group(7));
                add(new TLRPC.TL_messageEntityItalic(), start);
            } else if (m.group(8) != null) {
                spans(m.group(8));
                final TLRPC.TL_messageEntityTextUrl link = new TLRPC.TL_messageEntityTextUrl();
                link.url = m.group(9);
                add(link, start);
            } else if (m.group(10) != null) {
                out.append(m.group(10));
            } else {
                out.append(m.group(11));
                add(new TLRPC.TL_messageEntityUrl(), start);
            }
        }
        out.append(in, at, in.length());
    }

    private void add(TLRPC.MessageEntity e, int start) {
        e.offset = start;
        e.length = out.length() - start;
        if (e.length > 0) result.entities.add(e);
    }
}
