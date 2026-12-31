package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.nekograph.design.ChatFace;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Writes messages, oldest first, as one page for a browser. */
public final class ChatHtml {

    private static final String HEAD = "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width\"><style>"
            + "body{font:16px/1.4 sans-serif;max-width:720px;margin:auto;padding:16px;color-scheme:light dark}"
            + ".m{margin:12px 0;white-space:pre-wrap;overflow-wrap:anywhere}.m b.n{color:#3390ec}.d,.s{text-align:center;opacity:.6;margin:16px 0}"
            + "small{opacity:.6}i.f{opacity:.8}blockquote{border-left:3px solid #3390ec;margin:4px 0;padding-left:8px}.x{filter:blur(5px)}.x:hover{filter:none}</style><title>";

    private final int account;
    private final Appendable out;
    private String day = "";
    public int count;
    /** Stands before the number of a message: each part of a chat counts for itself. */
    public char part = 'm';

    public ChatHtml(int account, Appendable out, CharSequence title) throws IOException {
        this.account = account;
        this.out = out;
        out.append(HEAD).append(safe(title)).append("</title></head><body><h2>").append(safe(title)).append("</h2>\n");
    }

    public void add(TLRPC.Message m) throws IOException {
        if (m instanceof TLRPC.TL_messageEmpty) return;
        final MessageObject message = new MessageObject(account, m, false, false);
        final String date = LocaleController.formatDateChat(m.date);
        if (!date.equals(day)) out.append("<div class=\"d\">").append(safe(day = date)).append("</div>\n");
        count++;
        if (m instanceof TLRPC.TL_messageService) {
            out.append("<div class=\"s\" id=\"").append(part).append(String.valueOf(m.id)).append("\">").append(safe(message.messageText)).append("</div>\n");
            return;
        }
        out.append("<div class=\"m\" id=\"").append(part).append(String.valueOf(m.id)).append("\"><b class=\"n\">").append(safe(ChatFace.name(account, message.getFromChatId())))
                .append("</b> <small>").append(safe(LocaleController.getInstance().getFormatterDay().format(m.date * 1000L))).append("</small>\n");
        if (m.reply_to != null && m.reply_to.reply_to_msg_id != 0) {
            final TLGen_Peer in = m.reply_to.reply_to_peer_id;
            final boolean here = in == null || MessageObject.peersEqual(in, m.peer_id);
            out.append("<small><a");
            // an answer to what was written before the group became a supergroup leads there, one to another chat nowhere
            if (here || in instanceof TLGen_Peer_peerChat) out.append(" href=\"#").append(here ? part : 'o').append(String.valueOf(m.reply_to.reply_to_msg_id)).append('"');
            out.append('>').append(safe(getString(R.string.Reply))).append("</a></small>\n");
        }
        if (m.noforwards) {
            out.append("<i class=\"f\">").append(safe(getString(R.string.NekoExportProtected))).append("</i>");
        } else {
            if (m.media != null && !(m.media instanceof TLRPC.TL_messageMediaEmpty) && !(m.media instanceof TLRPC.TL_messageMediaWebPage)) {
                final String file = message.getDocumentName();
                out.append("<i class=\"f\">[").append(safe(TextUtils.isEmpty(file) ? message.messageText : file)).append("]</i>\n").append(safe(inside(m.media)));
            }
            text(m.message == null ? "" : m.message, m.entities);
        }
        out.append("</div>\n");
    }

    public void end() throws IOException {
        out.append("</body></html>");
    }

    private void text(String text, ArrayList<TLRPC.MessageEntity> entities) throws IOException {
        final List<TLRPC.MessageEntity> all = new ArrayList<>(), open = new ArrayList<>();
        for (TLRPC.MessageEntity e : entities) if (tag(e) != null && e.length > 0) all.add(e);
        all.sort((a, b) -> a.offset != b.offset ? Integer.compare(a.offset, b.offset) : Integer.compare(b.length, a.length));
        int next = 0, from = 0;
        for (int i = 0; i <= text.length(); i++) {
            final boolean starts = next < all.size() && all.get(next).offset <= i;
            boolean ends = i == text.length();
            for (TLRPC.MessageEntity e : open) ends |= e.offset + e.length <= i;
            if (!starts && !ends) continue;
            out.append(safe(text.substring(from, i)));
            from = i;
            // a style that crosses the end of another one is closed and opened again
            final List<TLRPC.MessageEntity> again = new ArrayList<>();
            for (int k = open.size() - 1; ends && k >= 0; k--) {
                final TLRPC.MessageEntity e = open.get(k);
                out.append("</").append(tag(e)).append('>');
                if (e.offset + e.length > i && i < text.length()) again.add(0, e);
            }
            if (ends) open.clear();
            for (; i < text.length() && next < all.size() && all.get(next).offset <= i; next++) again.add(all.get(next));
            for (TLRPC.MessageEntity e : again) {
                final String link = link(e, text);
                out.append('<').append(tag(e));
                if (link != null) out.append(" href=\"").append(safe(link)).append('"');
                if (e instanceof TLRPC.TL_messageEntitySpoiler) out.append(" class=\"x\"");
                out.append('>');
                open.add(e);
            }
        }
    }

    /** What stands in a poll, a list, a contact or a place. */
    private static String inside(TLRPC.MessageMedia media) {
        final StringBuilder all = new StringBuilder();
        if (media instanceof TLRPC.TL_messageMediaPoll) {
            final TLRPC.TL_messageMediaPoll poll = (TLRPC.TL_messageMediaPoll) media;
            all.append(poll.poll.question.text).append('\n');
            for (TLRPC.PollAnswer answer : poll.poll.answers) {
                final TLGen_PollAnswerVoters votes = MessageObject.getPollResult(poll, answer.option);
                all.append("\u2022 ").append(answer.text.text).append(votes == null || votes.voters == 0 ? "" : " (" + votes.voters + ")").append('\n');
            }
        } else if (media instanceof TLRPC.TL_messageMediaToDo) {
            final TLGen_TodoList list = ((TLRPC.TL_messageMediaToDo) media).todo;
            all.append(list.title.text).append('\n');
            for (TLGen_TodoItem item : list.list) all.append("\u2022 ").append(item.title.text).append('\n');
        } else if (media instanceof TLRPC.TL_messageMediaContact) {
            all.append(ContactsController.formatName(media.first_name, media.last_name)).append(", ").append(media.phone_number).append('\n');
        } else if (media.geo instanceof TLGen_GeoPoint_geoPoint) {
            if (!TextUtils.isEmpty(media.title)) all.append(media.title).append(", ").append(media.address).append('\n');
            all.append(media.geo.lat).append(", ").append(media.geo._long).append('\n');
        }
        return all.toString();
    }

    private static String tag(TLRPC.MessageEntity e) {
        if (e instanceof TLRPC.TL_messageEntityBold) return "b";
        if (e instanceof TLRPC.TL_messageEntityItalic) return "i";
        if (e instanceof TLRPC.TL_messageEntityUnderline) return "u";
        if (e instanceof TLRPC.TL_messageEntityStrike) return "s";
        if (e instanceof TLRPC.TL_messageEntityCode) return "code";
        if (e instanceof TLRPC.TL_messageEntityPre) return "pre";
        if (e instanceof TLRPC.TL_messageEntityBlockquote) return "blockquote";
        if (e instanceof TLRPC.TL_messageEntitySpoiler) return "span";
        return e instanceof TLRPC.TL_messageEntityUrl || e instanceof TLRPC.TL_messageEntityTextUrl ? "a" : null;
    }

    private static String link(TLRPC.MessageEntity e, String text) {
        if (!(e instanceof TLRPC.TL_messageEntityUrl) && !(e instanceof TLRPC.TL_messageEntityTextUrl)) return null;
        final String url = e instanceof TLRPC.TL_messageEntityTextUrl ? e.url : text.substring(e.offset, Math.min(text.length(), e.offset + e.length));
        if (url.matches("(?i)(https?|tg|mailto):.*")) return url;
        // no other kind of address may run in the browser
        return "http://" + url;
    }

    private static String safe(CharSequence text) {
        return text == null ? "" : TextUtils.htmlEncode(text.toString());
    }
}
