package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.URLSpan;

import org.nekograph.design.Choices;
import org.nekograph.design.Clip;
import org.nekograph.design.Notes;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.messenger.utils.tlutils.TLKeyboardHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.URLSpanReplacement;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Takes the links out of messages: all of them or one kind is copied, one in each line. */
public final class LinkExtractor {

    /** In the order of the sheet. */
    enum Kind {
        ALL(R.string.NekoPxCopyAll, R.string.LinkCopied),
        WORDS(R.string.NekoExtractWords, R.string.LinkCopied),
        BUTTONS(R.string.NekoExtractButtons, R.string.LinkCopied),
        TELEGRAM(R.string.NekoExtractTelegram, R.string.LinkCopied),
        NAMES(R.string.NekoExtractNames, R.string.UsernameCopied),
        TAGS(R.string.NekoExtractTags, R.string.HashtagCopied),
        MAILS(R.string.NekoExtractMails, R.string.EmailCopied),
        PHONES(R.string.NekoExtractPhones, R.string.PhoneCopied);

        final int title, copied;

        Kind(int title, int copied) {
            this.title = title;
            this.copied = copied;
        }
    }

    private static final String MAIL = "mailto:", PHONE = "tel:";

    private LinkExtractor() {
    }

    /** A sheet with the kinds that these messages have. */
    public static void show(BaseFragment page, List<MessageObject> messages) {
        final Choices sheet = new Choices();
        find(messages).forEach((kind, links) -> {
            if (!links.isEmpty()) sheet.add(R.drawable.msg_copy, getString(kind.title), () -> Clip.lines(page, links, kind.copied));
        });
        if (sheet.size() == 0) Notes.HERE.bad(getString(R.string.NekoExtractNone));
        else sheet.sheet(page, getString(R.string.NekoExtract));
    }

    /** Every link once, in the order of the messages. */
    static Map<Kind, Set<String>> find(List<MessageObject> messages) {
        final Map<Kind, Set<String>> found = new EnumMap<>(Kind.class);
        for (Kind kind : Kind.values()) found.put(kind, new LinkedHashSet<>());
        for (MessageObject m : messages) {
            if (m.messageOwner == null) continue;
            for (String url : buttons(m.messageOwner.reply_markup)) add(found, Kind.BUTTONS, url);
            for (SpannableString text : texts(m)) {
                for (URLSpan link : text.getSpans(0, text.length(), URLSpan.class)) {
                    if (!TextUtils.isEmpty(link.getURL())) add(found, link instanceof URLSpanReplacement ? Kind.WORDS : null, link.getURL());
                }
            }
        }
        return found;
    }

    /** @param from where a web address was, null for one that is written out */
    private static void add(Map<Kind, Set<String>> found, Kind from, String url) {
        if (url.startsWith("@")) found.get(Kind.NAMES).add(url);
        else if (url.startsWith("#")) found.get(Kind.TAGS).add(url);
        else if (url.startsWith(MAIL)) found.get(Kind.MAILS).add(url.substring(MAIL.length()));
        else if (url.startsWith(PHONE)) found.get(Kind.PHONES).add(url.substring(PHONE.length()));
        if (!url.contains("://") && !url.startsWith("tg:")) return;
        found.get(Kind.ALL).add(url);
        if (from != null) found.get(from).add(url);
        if (Browser.isInternalUrl(url, null)) found.get(Kind.TELEGRAM).add(url);
    }

    private static List<String> buttons(TLRPC.ReplyMarkup keyboard) {
        final List<String> urls = new ArrayList<>();
        if (!(keyboard instanceof TLRPC.TL_replyInlineMarkup)) return urls;
        for (TL_keyboard.KeyboardInlineButtonRow row : ((TLRPC.TL_replyInlineMarkup) keyboard).rows) {
            for (TL_keyboard.KeyboardInlineButton button : row.buttons) {
                final TL_keyboard.TL_inlineButtonTypeUrl link = TLKeyboardHelper.getType(button, TL_keyboard.TL_inlineButtonTypeUrl.class);
                if (link != null && !TextUtils.isEmpty(link.url)) urls.add(link.url);
            }
        }
        return urls;
    }

    /** Everything that is written in a message. It is read from the message itself: what a page shows can be a translation. */
    private static List<SpannableString> texts(MessageObject m) {
        final List<SpannableString> texts = new ArrayList<>();
        final TLRPC.MessageMedia media = MessageObject.getMedia(m);
        final SpannableString own = linked(m.messageOwner.message, m.messageOwner.entities);
        // the server marks the links; a secret chat and what is not sent yet have no marks
        if (DialogObject.isEncryptedDialog(m.getDialogId()) || m.getId() < 0) MessageObject.addLinks(false, own);
        texts.add(own);
        if (m.messageOwner.rich_message != null) texts.add(new SpannableString(MessageObject.formatRichMessage(m.messageOwner.rich_message, false, false, Integer.MAX_VALUE)));
        if (media instanceof TLRPC.TL_messageMediaPoll) {
            final TLGen_Poll poll = ((TLRPC.TL_messageMediaPoll) media).poll;
            texts.add(linked(poll.question));
            for (TLRPC.PollAnswer answer : poll.answers) texts.add(linked(answer.text));
        } else if (media instanceof TLRPC.TL_messageMediaToDo) {
            final TLGen_TodoList list = ((TLRPC.TL_messageMediaToDo) media).todo;
            texts.add(linked(list.title));
            for (TLGen_TodoItem item : list.list) texts.add(linked(item.title));
        }
        return texts;
    }

    private static SpannableString linked(TLRPC.TL_textWithEntities text) {
        return text == null ? new SpannableString("") : linked(text.text, text.entities);
    }

    private static SpannableString linked(String text, ArrayList<TLRPC.MessageEntity> marks) {
        final SpannableString shown = new SpannableString(text == null ? "" : text);
        MessageObject.addEntitiesToText(shown, marks, false, true, false, false);
        return shown;
    }
}
