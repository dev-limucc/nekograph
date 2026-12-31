package org.nekograph.feature.send;

import static org.telegram.messenger.LocaleController.getString;

import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.CharacterStyle;
import android.view.Menu;

import org.nekograph.design.Clip;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.select.PeopleActions;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AnimatedEmojiSpan;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.EditTextCaption;
import org.telegram.ui.Components.QuoteSpan;
import org.telegram.ui.Components.URLSpanUserMention;
import org.telegram.ui.LaunchActivity;

import java.util.List;

/** Makes the marked words a mention: of an ID copied in a profile, of a contact or of me. */
public final class Mention {

    /** A mention that knows the key of a person this phone has not met. */
    private static final class Span extends URLSpanUserMention {
        final long key;

        Span(long id, long key) {
            super(String.valueOf(id), 1);
            this.key = key;
        }
    }

    private Mention() {
    }

    public static int add(Menu menu, int order) {
        menu.add(R.id.menu_groupbolditalic, R.id.neko_mention_id, order, getString(R.string.NekoMentionId));
        menu.add(R.id.menu_groupbolditalic, R.id.neko_mention_contact, order + 1, getString(R.string.NekoMentionContact));
        return order + 2;
    }

    public static boolean click(EditTextCaption field, int item, int markedFrom, int markedTo) {
        if (item != R.id.neko_mention_id && item != R.id.neko_mention_contact) return false;
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        final boolean marked = markedFrom >= 0 && markedTo >= 0;
        final int from = marked ? markedFrom : field.getSelectionStart(), to = marked ? markedTo : field.getSelectionEnd();
        if (marked) field.setSelectionOverride(-1, -1);
        if (page == null || from < 0 || to <= from) return true;
        if (item == R.id.neko_mention_contact) {
            PeopleActions.pickContact(page, user -> set(field, from, to, new Span(user.id, user.access_hash)));
            return true;
        }
        final String copied = Clip.read();
        TextPrompt.show(page, getString(R.string.NekoMentionId), parse(copied) == null ? "" : copied, R.string.OK, TextPrompt.ADDRESS, text -> {
            final Span span = parse(text);
            if (span != null) set(field, from, to, span);
            return span != null;
        }, R.string.NekoMentionMe, () -> set(field, from, to, new Span(UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId(), 0)));
        return true;
    }

    /** A hold on a person in the list after @: asks for the name to show and puts it where the @ was typed. */
    public static boolean named(BaseFragment page, ChatActivityEnterView input, TLGen_User user, int from, int length) {
        TextPrompt.show(page, getString(R.string.NekoMentionName), UserObject.getUserName(user), R.string.OK, TextPrompt.NAME, name -> {
            if (name.isEmpty()) return false;
            final SpannableString text = new SpannableString(name + " ");
            text.setSpan(new Span(user.id, user.access_hash), 0, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            input.replaceWithText(from, length, text, false);
            return true;
        });
        return true;
    }

    /** The number and the key in hex with a line between, or the number of a known person. */
    private static Span parse(String text) {
        try {
            final int line = text.indexOf('_');
            if (line > 0) return new Span(Long.parseLong(text.substring(0, line), 16), Long.parseUnsignedLong(text.substring(line + 1), 16));
            final TLGen_User user = MessagesController.getInstance(UserConfig.selectedAccount).getUser(Long.parseLong(text));
            return user == null || UserObject.isDeleted(user) ? null : new Span(user.id, user.access_hash);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void set(EditTextCaption field, int from, int to, Span span) {
        final Editable text = field.getText();
        if (to > text.length()) return;
        for (CharacterStyle old : text.getSpans(from, to, CharacterStyle.class)) {
            if (old instanceof AnimatedEmojiSpan || old instanceof QuoteSpan.QuoteStyleSpan) continue;
            final int start = text.getSpanStart(old), end = text.getSpanEnd(old);
            text.removeSpan(old);
            if (start < from) text.setSpan(old, start, from, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (end > to) text.setSpan(old, to, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        text.setSpan(span, from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        field.notifySpansChanged();
    }

    /** Puts the keys back into a stored text; Telegram shows a mention with the number only. */
    public static void keepKeys(Spannable shown, List<TLRPC.MessageEntity> entities) {
        if (entities == null) return;
        for (TLRPC.MessageEntity e : entities) {
            final TLGen_InputUser user = e instanceof TLRPC.TL_inputMessageEntityMentionName ? ((TLRPC.TL_inputMessageEntityMentionName) e).user_id : null;
            if (user == null || user.access_hash == 0 || e.offset + e.length > shown.length()) continue;
            for (URLSpanUserMention old : shown.getSpans(e.offset, e.offset + e.length, URLSpanUserMention.class)) {
                if (old instanceof Span || shown.getSpanStart(old) != e.offset) continue;
                final int end = shown.getSpanEnd(old);
                shown.removeSpan(old);
                shown.setSpan(new Span(user.user_id, user.access_hash), e.offset, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
    }

    /** Who is sent to the server; Telegram itself knows only people it has met. */
    public static TLGen_InputUser user(TLGen_InputUser official, URLSpanUserMention span) {
        if (!(span instanceof Span) || ((Span) span).key == 0 || !(official instanceof TLGen_InputUser_inputUserEmpty)) return official;
        final TLGen_InputUser_inputUser user = new TLGen_InputUser_inputUser();
        user.user_id = Long.parseLong(span.getURL());
        user.access_hash = ((Span) span).key;
        return user;
    }
}
