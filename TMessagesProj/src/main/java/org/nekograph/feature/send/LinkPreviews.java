package org.nekograph.feature.send;

import android.text.SpannableStringBuilder;

import org.nekograph.core.Setting;
import org.telegram.messenger.R;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sent links to posts go through sites that show Telegram the text and the video, where the original shows nothing. */
public final class LinkPreviews {
    public static final Setting on = Setting.toggle("send_link_previews", R.string.NekoLinkPreviews, false).info(R.string.NekoLinkPreviewsInfo);

    private static final Map<String, String> SITES = Map.of("x.com", "fixupx.com", "twitter.com", "fxtwitter.com", "tiktok.com", "tnktok.com", "instagram.com", "kkinstagram.com", "reddit.com", "vxreddit.com");

    /** Only links to a post: pages of people and the start page have a preview already. */
    private static final Pattern POST = Pattern.compile("(?<![\\w@./-])https?://(?:www\\.|m\\.|mobile\\.|old\\.)?(x\\.com|twitter\\.com|tiktok\\.com|instagram\\.com|reddit\\.com)(?=/(?:\\w+/status|@[\\w.]+/video|p|reels?|r/\\w+/(?:comments|s))/)", Pattern.CASE_INSENSITIVE);

    private LinkPreviews() {
    }

    public static CharSequence apply(CharSequence text) {
        if (!on.on() || text == null) return text;
        final Matcher link = POST.matcher(text);
        SpannableStringBuilder result = null;
        int moved = 0;
        while (link.find()) {
            if (result == null) result = new SpannableStringBuilder(text);
            final String site = "https://" + SITES.get(link.group(1).toLowerCase(Locale.ROOT));
            result.replace(link.start() + moved, link.end() + moved, site);
            moved += site.length() - (link.end() - link.start());
        }
        return result == null ? text : result;
    }
}
