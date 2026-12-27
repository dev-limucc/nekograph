package org.nekograph.feature.message;

import static org.telegram.messenger.LocaleController.getString;

import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Pages;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.URLSpanReplacement;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small switches for what a chat does by itself. */
public final class ChatHabits {

    public static final Setting shortCount = Setting.toggle("chat_short_count", R.string.NekoShortCount, false).info(R.string.NekoShortCountInfo);
    public static final Setting titleScroll = Setting.toggle("chat_title_scroll", R.string.NekoTitleScroll, true);
    public static final Setting nextChannel = Setting.toggle("chat_next_channel", R.string.NekoNextChannel, true);
    public static final Setting closeShared = Setting.toggle("chat_close_shared", R.string.NekoCloseShared, false).info(R.string.NekoCloseSharedInfo);
    public static final Setting askJoin = Setting.toggle("chat_ask_join", R.string.NekoAskJoin, true).info(R.string.NekoAskJoinInfo);
    public static final Setting noMuteBar = Setting.toggle("chat_no_mute_bar", R.string.NekoNoMuteBar, false).info(R.string.NekoNoMuteBarInfo).onChange(Pages::rebuild);
    public static final Setting hideKeyboard = Setting.toggle("chat_hide_keyboard", R.string.NekoHideKeyboard, false).info(R.string.NekoHideKeyboardInfo);
    public static final Setting linkPreview = Setting.toggle("send_link_preview", R.string.NekoLinkPreview, true).info(R.string.NekoLinkPreviewInfo);
    public static final Setting linkText = Setting.toggle("text_link_markdown", R.string.NekoLinkText, true).info(R.string.NekoLinkTextInfo);

    public static final Setting postBot = Setting.toggle("chat_post_bot", R.string.NekoPostBot, false).info(R.string.NekoPostBotInfo).keywords("inline bot twitter x photo video");
    private static final Pattern POST = Pattern.compile("https?://(?:www\\.|mobile\\.)?(?:x|twitter)\\.com/\\w+/status/\\d+\\S*");
    private static final Pattern LINK = Pattern.compile("\\[([^\\[\\]\\n]+)]\\(((?:https?|tg)://[^\\s()]+)\\)");

    private static boolean joining;

    public static final Setting instantView = Setting.toggle("instant_view_links", R.string.NekoInstantLinks, false).info(R.string.NekoInstantLinksInfo).keywords("reader article web page");

    private ChatHabits() {
    }

    /** "50K" or "50,000". */
    public static String count(int n) {
        return shortCount.on() ? LocaleController.formatShortNumber(n, null) : LocaleController.formatNumber(n, ',');
    }

    /** What stands under the name of a group or channel. */
    public static String members(boolean group, int members, int online) {
        final String all = count(group ? "Members" : "Subscribers", members);
        return group && online > 1 ? all + ", " + count("OnlineCount", Math.min(online, members)) : all;
    }

    private static String count(String text, int n) {
        if (!shortCount.on()) return LocaleController.formatPluralStringComma(text, n);
        final int[] rounded = new int[1];
        final String number = LocaleController.formatShortNumber(n, rounded);
        return LocaleController.formatPluralString(text, rounded[0]).replace(String.format("%d", rounded[0]), number);
    }

    /** Whether Telegram is asked for a readable version of this page before the browser opens. */
    public static boolean instant(Uri uri, boolean internal) {
        return instantView.on() && !internal && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()));
    }

    /** The inline bot that has the photos and videos of this link; null for any other text. */
    public static String botFor(String text) {
        return postBot.on() && POST.matcher(text.trim()).matches() ? "TwPicBot" : null;
    }

    public static boolean asksToJoin(ChatActivity chat, View button) {
        if (joining || !askJoin.on()) return false;
        Ask.confirm(chat, chat.getCurrentChat().title, getString(R.string.NekoAskJoinText), getString(R.string.ChannelJoin), false, () -> {
            joining = true;
            button.performClick();
            joining = false;
        });
        return true;
    }

    /** An admin who may not post has the bar too. */
    public static boolean hidesMuteBar(ChatActivity chat) {
        final TLRPC.Chat c = chat.getCurrentChat();
        return noMuteBar.on() && chat.getChatMode() == ChatActivity.MODE_DEFAULT && !chat.isReport() && ChatObject.isChannelAndNotMegaGroup(c) && !ChatObject.isNotInChat(c) && !ChatObject.canWriteToChat(c);
    }

    /** [text](https://link) becomes a text with a link. */
    public static CharSequence linkTexts(CharSequence text) {
        if (!linkText.on() || text == null) return text;
        final Matcher m = LINK.matcher(text);
        SpannableStringBuilder b = null;
        int moved = 0;
        while (m.find()) {
            if (b == null) b = new SpannableStringBuilder(text);
            final int from = m.start() - moved, length = m.end(1) - m.start(1);
            b.delete(from + 1 + length, m.end() - moved).delete(from, from + 1);
            b.setSpan(new URLSpanReplacement(m.group(2)), from, from + length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            moved += m.end() - m.start() - length;
        }
        return b == null ? text : b;
    }
}
