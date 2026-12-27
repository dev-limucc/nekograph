package org.nekograph.feature.forward;

import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.URLSpan;

import org.nekograph.core.RichText;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.URLSpanReplacement;
import org.telegram.ui.Components.URLSpanUserMention;

import java.util.HashMap;

/** Changes the text or the caption of a message that is not sent yet, and keeps its formatting. */
final class MessageText {

    static final int TELEGRAM = 1, NAMES = 2, TAGS = 4, OTHER = 8, TAG_SIGNS = 16;

    private MessageText() {
    }

    static boolean canHave(MessageObject m) {
        return m.messageOwner.rich_message == null && (m.isMediaEmpty() || m.isPhoto() || m.isVideo() || m.isGif() || m.isMusic() || m.isVoice() || m.type == MessageObject.TYPE_FILE);
    }

    static boolean isEmptyText(MessageObject m) {
        return m.isMediaEmpty() && m.messageOwner.rich_message == null && TextUtils.isEmpty(m.messageOwner.message);
    }

    static SpannableStringBuilder get(MessageObject m) {
        return RichText.show(m.messageOwner);
    }

    static void set(int account, MessageObject m, CharSequence text) {
        final RichText rich = RichText.of(account, text), before = RichText.of(account, get(m));
        if (rich.isSame(before)) return;
        final TLRPC.Message message = m.messageOwner;
        // the preview belongs to a link that may be gone; the server makes a new one
        if (message.media instanceof TLRPC.TL_messageMediaWebPage && !(rich.text.equals(before.text) && rich.addresses().equals(before.addresses()))) message.media = new TLRPC.TL_messageMediaEmpty();
        message.message = rich.text;
        message.entities = rich.entities;
        if (message.params == null) message.params = new HashMap<>();
        message.params.put(MessageCopies.CHANGED, "1");
    }

    /** Puts another text in the place of the links of these kinds, or takes them out. */
    static void replaceLinks(SpannableStringBuilder text, int kinds, CharSequence with) {
        MessageObject.addLinks(false, text);
        for (URLSpan link : text.getSpans(0, text.length(), URLSpan.class)) {
            final int from = text.getSpanStart(link), to = text.getSpanEnd(link), kind = kind(link);
            final boolean chosen = (kinds & kind) != 0;
            if (chosen || !(link instanceof URLSpanReplacement || link instanceof URLSpanUserMention)) text.removeSpan(link);
            if (from < 0 || from >= to) continue;
            if (chosen) text.replace(from, to, with);
            else if (kind == TAGS && with.length() == 0 && (kinds & TAG_SIGNS) != 0) text.delete(from, from + 1);
        }
    }

    private static int kind(URLSpan link) {
        final String url = link.getURL();
        if (link instanceof URLSpanUserMention || url.startsWith("@")) return NAMES;
        if (url.startsWith("#")) return TAGS;
        if (url.startsWith("/") || url.startsWith("$")) return 0;
        return Browser.isInternalUrl(url, null) ? TELEGRAM : OTHER;
    }

    /** An empty search stands for the whole text. */
    static void replace(SpannableStringBuilder text, String search, CharSequence with) {
        if (search.isEmpty()) {
            text.replace(0, text.length(), with);
            return;
        }
        final String all = text.toString();
        for (int at = all.lastIndexOf(search); at >= 0; at = all.lastIndexOf(search, at - search.length())) text.replace(at, at + search.length(), with);
    }

    static void add(SpannableStringBuilder text, CharSequence more, boolean start) {
        final String line = text.length() == 0 ? "" : "\n";
        if (start) text.insert(0, line).insert(0, more);
        else text.append(line).append(more);
    }
}
