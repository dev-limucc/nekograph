package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.CharacterStyle;

import org.nekograph.design.Choices;
import org.nekograph.design.Clip;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.RichMessageLayout;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.URLSpanReplacement;

import java.util.Collections;

/** A held link or button that says something else than its address: its words can be copied and translated too. */
public final class LinkMenu {

    private LinkMenu() {
    }

    /** The last entries of the menu of a held link. */
    public static void add(ItemOptions options, ChatActivity chat, ChatMessageCell cell, CharacterStyle link) {
        final String words = cell == null ? null : words(cell, link);
        if (words == null || MessageActions.isProtected(chat, Collections.singletonList(cell.getMessageObject()))) return;
        options.add(R.drawable.msg_copy, getString(R.string.NekoCopyLinkText), () -> Clip.text(chat, words));
        if (!DialogObject.isEncryptedDialog(cell.getMessageObject().getDialogId())) options.add(R.drawable.msg_translate, getString(R.string.TranslateMessage), () -> MessageActions.translateText(chat, words));
    }

    /** The sheet of a held button; false: Telegram's own is shown. */
    public static boolean button(ChatActivity chat, MessageObject message, String words, String url, Runnable open) {
        if (TextUtils.isEmpty(words) || MessageActions.isProtected(chat, Collections.singletonList(message))) return false;
        new Choices().add(R.drawable.msg_openin, getString(R.string.Open), open)
                .add(R.drawable.msg_copy, getString(R.string.CopyLink), () -> Clip.links(chat, Collections.singletonList(url)))
                .add(R.drawable.msg_copy, getString(R.string.NekoCopyLinkText), () -> Clip.text(chat, words))
                .add(R.drawable.msg_translate, getString(R.string.TranslateMessage), () -> MessageActions.translateText(chat, words))
                .sheet(chat, Browser.formatUrlForDisplay(url, true));
        return true;
    }

    /** Null when the link is its own address. */
    private static String words(ChatMessageCell cell, CharacterStyle link) {
        final MessageObject m = cell.getMessageObject();
        if (m == null || !(link instanceof URLSpanReplacement)) return null;
        final String url = ((URLSpanReplacement) link).getURL();
        final RichMessageLayout.FoundLink rich = m.richLayout == null ? null : m.richLayout.findLink(link);
        for (CharSequence text : new CharSequence[]{m.caption, m.messageText, m.linkDescription, cell.explanationLayout == null ? null : cell.explanationLayout.text, rich == null ? null : rich.layout.getText()}) {
            final String words = words(text, link);
            if (!TextUtils.isEmpty(words)) return isAddress(words, url) ? null : words;
        }
        return null;
    }

    /** With or without the beginning, "https://" or "mailto:". */
    static boolean isAddress(String words, String url) {
        return words.equals(url) || url != null && words.equals(url.replaceFirst("^\\w+:(//)?", ""));
    }

    static String words(CharSequence text, CharacterStyle link) {
        final int from = text instanceof Spanned ? ((Spanned) text).getSpanStart(link) : -1;
        return from < 0 ? null : text.subSequence(from, ((Spanned) text).getSpanEnd(link)).toString();
    }
}
