package org.nekograph.feature.send;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;

import org.nekograph.core.RichText;
import org.nekograph.core.Setting;
import org.telegram.messenger.R;
import org.telegram.ui.Components.URLSpanReplacement;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Takes the parts that only follow people out of sent links. What is not on the list stays: signed links would stop working. */
public final class CleanLinks {

    public static final Setting on = Setting.toggle("clean_links", R.string.NekoCleanLinks, true).info(R.string.NekoCleanLinksInfo).keywords("tracking utm fbclid igsh privacy url");

    private static final Set<String> EVERYWHERE = Set.of("fbclid", "gclid", "yclid");
    private static final Map<String, Set<String>> SITES = Map.of(
            "instagram.com", Set.of("igsh", "igshid"),
            "youtube.com", Set.of("si", "feature", "pp"),
            "youtu.be", Set.of("si", "feature", "pp"),
            "spotify.com", Set.of("si"),
            "tiktok.com", Set.of("_t", "_r", "is_from_webapp", "sender_device"));

    /** Code, or a link. The groups are its site and what stands between ? and #, without the punctuation of the sentence; when it ends with __ or ~~ nobody knows whether that is a mark. */
    private static final Pattern LINK = Pattern.compile(RichText.TYPED_CODE + "|(?<![\\p{L}\\p{N}_@.`/\\-])(?:https?://)?((?:[\\p{L}\\p{N}_\\-]+\\.)+\\p{L}{2,})(?::\\d+)?(?:/[^\\s?#]*)?"
            + "\\?((?>[\\p{L}\\p{N}_.~%+=:|/?,;!*'()\\[\\]\\{\\}@\\$\\&\\-]*(?:[\\p{L}\\p{N}%+=/\\&\\-]|(?<!_)_(?!_)|(?<!~)~(?!~))))(?![_~])", Pattern.CASE_INSENSITIVE);
    /** With anything else in it a part may have swallowed a word that stands right behind the link. */
    private static final Pattern PLAIN = Pattern.compile("[A-Za-z0-9_.~%+=:|\\-]*");

    private CleanLinks() {
    }

    /** The links in a text and those behind its words. */
    public static CharSequence apply(CharSequence text) {
        if (!on.on() || TextUtils.isEmpty(text)) return text;
        final CharSequence shown = clean(text);
        return shown instanceof Spanned ? hidden((Spanned) shown) : shown;
    }

    public static String link(String url) {
        return on.on() && url != null ? clean(url).toString() : url;
    }

    private static CharSequence clean(CharSequence text) {
        if (TextUtils.indexOf(text, '?') < 0) return text;
        SpannableStringBuilder result = null;
        for (Matcher link = LINK.matcher(text); link.find(); ) {
            if (link.group(1) == null) continue;
            final String left = left(link.group(1).toLowerCase(Locale.ROOT), link.group(2));
            if (left.equals(link.group(2)) || text instanceof Spanned && RichText.isFixed((Spanned) text, link.start(), link.end())) continue;
            if (result == null) result = new SpannableStringBuilder(text);
            final int moved = result.length() - text.length();
            result.replace(link.start(2) + moved - (left.isEmpty() ? 1 : 0), link.end() + moved, left);
        }
        return result == null ? text : result;
    }

    private static CharSequence hidden(Spanned text) {
        SpannableStringBuilder result = null;
        for (URLSpanReplacement link : text.getSpans(0, text.length(), URLSpanReplacement.class)) {
            final String url = link(link.getURL());
            if (TextUtils.equals(url, link.getURL())) continue;
            if (result == null) result = new SpannableStringBuilder(text);
            result.setSpan(new URLSpanReplacement(url, link.getTextStyleRun()), text.getSpanStart(link), text.getSpanEnd(link), text.getSpanFlags(link));
            result.removeSpan(link);
        }
        return result == null ? text : result;
    }

    private static String left(String site, String parts) {
        final List<String> left = new ArrayList<>();
        for (String part : parts.split("&", -1)) if (!follows(site, part)) left.add(part);
        return TextUtils.join("&", left);
    }

    private static boolean follows(String site, String part) {
        if (!PLAIN.matcher(part).matches()) return false;
        final String name = part.split("=", 2)[0];
        if (name.startsWith("utm_") || EVERYWHERE.contains(name)) return true;
        for (Map.Entry<String, Set<String>> one : SITES.entrySet()) {
            if (one.getValue().contains(name) && (site.equals(one.getKey()) || site.endsWith("." + one.getKey()))) return true;
        }
        return false;
    }
}
