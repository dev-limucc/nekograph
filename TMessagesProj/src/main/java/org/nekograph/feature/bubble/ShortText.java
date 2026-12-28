package org.nekograph.feature.bubble;

import static org.telegram.messenger.LocaleController.getString;

import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.style.ClickableSpan;
import android.view.View;

import androidx.annotation.NonNull;

import org.nekograph.core.ChatKind;
import org.nekograph.core.Setting;
import org.nekograph.design.Hint;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;

import java.util.Arrays;

/** A long text shows its first lines and "Whole message". */
public final class ShortText {

    /** Bits of MessageObject.nekoShort. */
    private static final int COLLAPSED = 1, WHOLE = 2, TIMELINE = 4, BESIDE = 8, OPENED = 16;
    private static final int TIMELINE_KIND = 32;
    /** Milliseconds until the list has drawn a changed text. */
    private static final int REDRAWN = 100;
    /** A finger may be a little below the last line. */
    private static final int NEAR = 8;

    public static final Setting in = Setting.toggle("short_messages_in", R.string.NekoShortIn, true);
    public static final Setting out = Setting.toggle("short_messages_out", R.string.NekoShortOut, true);
    public static final Setting lines = Setting.slider("short_messages_lines", R.string.NekoShortLines, 5, 2, 50);
    public static final Setting button = Setting.pick("short_messages_button", R.string.NekoShortButton, 0, R.string.NekoShortButtonText, R.string.NekoShortButtonSide);
    public static final Setting kinds = Setting.flags("short_messages_kinds", R.string.NekoBarKinds, ChatKind.ALL & ~ChatKind.BOT | TIMELINE_KIND, names());

    /** The words at the end of the text. */
    private static final class Toggle extends ClickableSpan {
        final MessageObject message;

        Toggle(MessageObject message) {
            this.message = message;
        }

        @Override
        public void onClick(@NonNull View view) {
        }

        @Override
        public void updateDrawState(@NonNull TextPaint paint) {
            paint.setColor(Theme.chat_msgTextPaint.linkColor);
            paint.setTypeface(AndroidUtilities.bold());
        }
    }

    private ShortText() {
    }

    private static int[] names() {
        final int[] names = Arrays.copyOf(ChatKind.NAMES, 6);
        names[5] = R.string.NekoTimeline;
        return names;
    }

    /** Before the text is laid out. */
    public static MessageObject inTimeline(MessageObject m) {
        m.nekoShort = TIMELINE;
        return m;
    }

    /** A page over several chats shows copies: they are short where their messages are. */
    public static MessageObject like(MessageObject from, MessageObject copy) {
        if ((from.nekoShort & TIMELINE) == 0) return copy;
        copy.resetLayout();
        return inTimeline(copy);
    }

    /** The bubble has the button at its side, so the text needs no link at its end. The cell tells it before it measures the text. */
    static void setBeside(MessageObject m, boolean beside) {
        if (beside == isBeside(m)) return;
        m.nekoShort ^= BESIDE;
        if (!isLong(m)) return;
        m.resetLayout();
        m.checkLayout();
    }

    static boolean isBeside(MessageObject m) {
        return (m.nekoShort & BESIDE) != 0;
    }

    private static boolean applies(MessageObject m) {
        return (m.isOutOwner() ? out : in).on() && !m.preview && !m.isRepostPreview && !m.isSponsored() && !m.hasQuote && !m.hasCode && !m.isVoiceTranscriptionOpen()
                && (kinds.get() & ((m.nekoShort & TIMELINE) != 0 ? TIMELINE_KIND : ChatKind.of(m.currentAccount, m.getDialogId()))) != 0;
    }

    /** What to show instead of the text; the same text if it is not long. */
    public static CharSequence cut(MessageObject m, CharSequence text, Layout layout) {
        final int max = lines.get();
        if (layout.getLineCount() - max <= 2 || !applies(m)) return text;
        if (!isLong(m)) m.nekoShort |= (m.nekoShort & OPENED) != 0 ? WHOLE : COLLAPSED;
        final boolean whole = isWhole(m);
        final SpannableStringBuilder b = new SpannableStringBuilder(whole ? text : text.subSequence(0, end(text, layout.getLineEnd(max - 1))));
        if (!whole) b.append('…');
        if (isBeside(m)) return b;
        final int from = b.append('\n').length();
        b.append(getString(whole ? R.string.NekoShortLess : R.string.NekoShortWhole));
        b.setSpan(new Toggle(m), from, b.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    /** Where a tap looks for a link: the message itself does not have the words at the end. */
    public static CharSequence drawn(CharSequence cut, CharSequence all) {
        return cut == null ? all : cut;
    }

    public static int below(CharSequence cut) {
        return cut == null ? 0 : AndroidUtilities.dp(NEAR);
    }

    private static int end(CharSequence text, int end) {
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) end--;
        return end;
    }

    static boolean isLong(MessageObject m) {
        return (m.nekoShort & (COLLAPSED | WHOLE)) != 0;
    }

    static boolean isWhole(MessageObject m) {
        return (m.nekoShort & WHOLE) != 0;
    }

    /** A caption is measured after the buttons were chosen: for the first time its length has to do. */
    static boolean mayBeLong(MessageObject m) {
        return isLong(m) || m.caption != null && m.caption.length() > 100 && applies(m);
    }

    public static boolean click(ChatActivity chat, Object span, boolean hold) {
        if (!(span instanceof Toggle)) return false;
        if (!hold) toggle(chat, ((Toggle) span).message);
        return true;
    }

    /** In a list of messages that is not a chat. */
    public static boolean click(ChatMessageCell cell, Object span, boolean hold) {
        if (!(span instanceof Toggle)) return false;
        if (hold) return true;
        turn(((Toggle) span).message);
        cell.setMessageObject(cell.getMessageObject(), cell.getCurrentMessagesGroup(), cell.isPinnedBottom(), cell.isPinnedTop(), cell.isFirstInChat(), cell.isLastInChatList());
        cell.requestLayout();
        return true;
    }

    private static void turn(MessageObject m) {
        m.nekoShort ^= COLLAPSED | WHOLE;
        m.forceUpdate = true;
        m.resetLayout();
    }

    /** The list grows upwards: without the jump the reader would be left at the end of a text that was opened. */
    static void toggle(ChatActivity chat, MessageObject m) {
        Hint.SHORT.tell(chat, () -> NekoSettingsActivity.open(chat, in));
        turn(m);
        chat.updateMessageAnimated(m, false);
        AndroidUtilities.runOnUIThread(() -> {
            if (chat.findMessageCell(m.getId(), false) != null) chat.scrollToMessageId(m.getId(), 0, false, m.getDialogId() == chat.getMergeDialogId() ? 1 : 0, true, 0);
        }, REDRAWN);
    }

    /**
     * The chat jumps to a message: what is looked for may be in the part that was cut off.
     * @return true: the message is on the screen and grows now, the jump comes again after that
     */
    public static boolean open(ChatActivity chat, MessageObject m, Runnable jump) {
        if (isWhole(m)) return false;
        if (!isLong(m)) {
            // a caption is not measured before it is drawn
            m.nekoShort |= OPENED;
            return false;
        }
        turn(m);
        if (jump == null || chat.findMessageCell(m.getId(), false) == null) return false;
        chat.updateMessageAnimated(m, false);
        AndroidUtilities.runOnUIThread(jump, REDRAWN);
        return true;
    }
}
