package org.nekograph.feature.send;

import static org.telegram.messenger.LocaleController.getString;

import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.TextStyleSpan;

/** One look for every text that is sent: a style, or a decoration of Persian letters. */
public final class Beautifier {

    private static final int[] STYLES = {0, TextStyleSpan.FLAG_STYLE_BOLD, TextStyleSpan.FLAG_STYLE_ITALIC, TextStyleSpan.FLAG_STYLE_STRIKE, TextStyleSpan.FLAG_STYLE_UNDERLINE};

    /** Letters that join the next one, so the line between them can be stretched. */
    private static final String JOINING = "یلضثقفغعخجچبسکگپمتشنطحظص";

    /** Pattern around a joining letter (@), letters and what they become, letters at the end of a word and what they become. */
    private static final String[][] DECORATIONS = {
            {"@", "کیه", "ڪےہ", "ک", "ڪ"},
            {"@ــ", "", "", "", ""},
            {"@ــ", "", "", "یک", "ےڪ"},
            {"\u0344@\u0344ـ\u0344ـ\u0344", "ک", "ڪ", "یک", "ےڪ"},
            {"\u0336\u0336@\u0336\u0336ـ\u0336\u0336ـ\u0336\u0336", "ک", "ڪ", "یک", "ےڪ"},
            {"\u0305\u0305@\u0305\u0305ـ\u0305\u0305ـ\u0305\u0305", "ک", "ڪ", "یک", "ےڪ"},
            {"\u0311@\u0311\u0311ـ\u0311\u0311ـ\u0311", "ک", "ڪ", "ک", "ڪ"},
            {"@", "کضلمشن", "ڪۻݪݦۺݧ", "ک", "ڪ"},
            {"@", "کر", "ڪࢪ", "یکر", "ےڪࢪ"},
    };

    public static final Setting look = Setting.pick("beautifier", R.string.NekoLook, 0, R.string.Default, R.string.Bold, R.string.Italic, R.string.Strike, R.string.Underline,
            R.string.NekoLook1, R.string.NekoLook2, R.string.NekoLook3, R.string.NekoLook4, R.string.NekoLook5, R.string.NekoLook6, R.string.NekoLook7, R.string.NekoLook8, R.string.NekoLook9).aside()
            .info(R.string.NekoLookInfo);

    private Beautifier() {
    }

    public static CharSequence apply(CharSequence text) {
        return apply(look.get(), text);
    }

    private static CharSequence apply(int look, CharSequence text) {
        if (look == 0 || TextUtils.isEmpty(text)) return text;
        final SpannableStringBuilder result = new SpannableStringBuilder(text);
        if (look >= STYLES.length) {
            decorate(result, DECORATIONS[look - STYLES.length]);
        } else if (!Emoji.fullyConsistsOfEmojis(text.toString().replaceAll("\\s+", ""))) {
            final TextStyleSpan.TextStyleRun run = new TextStyleSpan.TextStyleRun();
            run.flags |= STYLES[look];
            MediaDataController.addStyleToText(new TextStyleSpan(run), 0, result.length(), result, true);
        }
        return result;
    }

    /** Backwards, so what is still to do keeps its place. */
    private static void decorate(SpannableStringBuilder text, String[] rule) {
        boolean end = true;
        for (int i = text.length() - 1; i >= 0; i--) {
            final char c = text.charAt(i);
            if (!Character.isLetter(c)) {
                end |= Character.isWhitespace(c);
                continue;
            }
            final int at = rule[end ? 3 : 1].indexOf(c);
            String now = String.valueOf(at < 0 ? c : rule[end ? 4 : 2].charAt(at));
            if (!end && JOINING.indexOf(c) >= 0) now = rule[0].replace("@", now);
            if (now.length() > 1 || now.charAt(0) != c) text.replace(i, i + 1, now);
            end = false;
        }
    }

    public static void choose(BaseFragment page) {
        final CharSequence[] names = new CharSequence[look.options.length];
        for (int i = 0; i < names.length; i++) names[i] = apply(i, getString(look.options[i]));
        Ask.pick(page, getString(look.title), Ask.about(look), names, look.get(), look::set);
    }
}
