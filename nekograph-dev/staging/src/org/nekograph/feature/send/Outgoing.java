package org.nekograph.feature.send;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;

import org.nekograph.core.RichText;
import org.nekograph.feature.input.UzbekText;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.ArrayList;

/** The door for every text that was not typed into the field of a chat: captions, comments, answers from a notification. The field itself goes through {@link org.nekograph.Hook#look}. */
public final class Outgoing {

    private Outgoing() {
    }

    /** Once for each message: in the new alphabet a second time would change it again. */
    public static void message(int account, SendMessagesHelper.SendMessageParams p) {
        if (p.asIs) return;
        p.asIs = true;
        if (p.retryMessageObject != null || isForeign(p)) return;
        final MessagesController limits = MessagesController.getInstance(account);
        final boolean caption = p.message == null;
        final RichText sent = change(caption ? p.caption : p.message, p.entities, caption ? limits.getCaptionMaxLengthLimit() : limits.getMaxMessageLength());
        if (sent == null) return;
        if (caption) p.caption = sent.text;
        else p.message = sent.text;
        if (p.entities != null) p.entities = sent.entities;
    }

    /** The caption that comes with another photo or file for a sent message. */
    public static void caption(int account, MessageObject edited) {
        if (edited == null || TextUtils.isEmpty(edited.editingMessage)) return;
        final int most = MessagesController.getInstance(account).getCaptionMaxLengthLimit();
        if (edited.editingMessageEntities == null) {
            final CharSequence clean = CleanLinks.apply(edited.editingMessage);
            edited.editingMessage = fit(clean, UzbekText.outgoing(clean), most);
            return;
        }
        final RichText sent = change(edited.editingMessage.toString(), edited.editingMessageEntities, most);
        if (sent == null) return;
        edited.editingMessage = sent.text;
        edited.editingMessageEntities = sent.entities;
    }

    /** The preview of a typed link would bring back what the link has lost. */
    public static TLGen_WebPage preview(TLGen_WebPage page) {
        if (page != null) page.url = CleanLinks.link(page.url);
        return page;
    }

    /** What a bot wrote, or Telegram's own copy of a message with a photo or a file. */
    private static boolean isForeign(SendMessagesHelper.SendMessageParams p) {
        if (p.params != null && p.params.containsKey("query_id")) return true;
        final TLRPC.Message copied = p.parentObject instanceof MessageObject ? ((MessageObject) p.parentObject).messageOwner : null;
        return copied != null && p.caption != null && p.caption.equals(copied.message);
    }

    /** The styles are copies: albums and several chats share the list. null: the text stays as it is. */
    private static RichText change(String text, ArrayList<TLRPC.MessageEntity> entities, int most) {
        if (TextUtils.isEmpty(text) || !CleanLinks.on.on() && UzbekText.typed.get() == 0) return null;
        try {
            final RichText sent = new RichText();
            final SpannableStringBuilder typed = new SpannableStringBuilder(text);
            if (entities != null) {
                for (TLRPC.MessageEntity one : entities) {
                    final TLRPC.MessageEntity style = RichText.copy(one);
                    if (style instanceof TLRPC.TL_messageEntityTextUrl) style.url = CleanLinks.link(style.url);
                    typed.setSpan(style, style.offset, style.offset + style.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sent.entities.add(style);
                }
            }
            final Spanned clean = (Spanned) CleanLinks.apply(typed), now = (Spanned) fit(clean, UzbekText.outgoing(clean), most);
            sent.text = now.toString();
            sent.entities.removeIf(style -> !moved(style, clean, now));
            return sent;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    /** Two letters for one can make a text too long: then it stays as it was. Telegram counts an emoji as one letter. */
    public static CharSequence fit(CharSequence text, CharSequence changed, int most) {
        return changed != text && changed.length() > text.length() && Character.codePointCount(changed, 0, changed.length()) > most ? text : changed;
    }

    private static boolean moved(TLRPC.MessageEntity style, Spanned clean, Spanned now) {
        final int start = now.getSpanStart(style), end = now.getSpanEnd(style);
        if (start < 0 || start == end) return false;
        style.offset = start;
        style.length = end - start;
        // a word in other letters was no link after all
        return !(style instanceof TLRPC.TL_messageEntityUrl) || TextUtils.equals(now.subSequence(start, end), clean.subSequence(clean.getSpanStart(style), clean.getSpanEnd(style)));
    }
}
