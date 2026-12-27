package org.nekograph.core;

import org.telegram.messenger.Emoji;

/** Cuts text only between two signs: an emoji, a flag or a family is made of several characters. */
public final class Texts {

    private Texts() {
    }

    /** @return the start of the text, max characters at most; only a first sign that is longer than that stays whole */
    public static CharSequence head(CharSequence text, int max) {
        if (text == null || text.length() <= max) return text;
        for (Emoji.EmojiSpanRange sign : Emoji.parseEmojis(text)) {
            if (sign.start < max && sign.end > max) return text.subSequence(0, sign.start > 0 ? sign.start : Math.min(sign.end, text.length()));
        }
        final boolean half = Character.isHighSurrogate(text.charAt(max - 1));
        return text.subSequence(0, !half ? max : max > 1 ? max - 1 : 2);
    }

    /** {@link #head}, with dots when something is missing. */
    public static String shortened(CharSequence text, int max) {
        return text.length() > max ? head(text, max) + "…" : text.toString();
    }
}
