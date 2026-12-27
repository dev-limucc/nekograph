package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import android.text.style.URLSpan;

import org.nekograph.core.Setting;
import org.nekograph.design.Choices;
import org.nekograph.design.Progress;
import org.nekograph.feature.send.SendConfirm;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessageChatArguments;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.URLSpanReplacement;
import org.telegram.ui.LaunchActivity;

import java.util.HashMap;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Videos behind links of other platforms. The owner's bot loads them, Telegram sends and plays them. */
public final class VideoLinks {

    private static final String BOT = "bruhloadbot";
    private static final int TIMEOUT = 15_000;

    public static final Setting send = Setting.toggle("video_links_send", R.string.NekoVideoLinks, true).info(R.string.NekoVideoLinksInfo).keywords("youtube tiktok instagram reels download bruhload");
    public static final Setting open = Setting.toggle("video_links_open", R.string.NekoVideoLinksOpen, true).info(R.string.NekoVideoLinksOpenInfo).keywords("youtube tiktok instagram reels watch");

    /** Only addresses of one video, or of a post that the bot reads before it answers; a channel or a profile stays a link, and so does a post elsewhere that may have no video. */
    private static final Pattern VIDEO = Pattern.compile("(?i)https?://(?:v[mt]\\.tiktok\\.com/\\w+|(?:(?:www|m|mobile|old|new|web|[a-z]{2})\\.)?(?:"
            + "youtu\\.be/[\\w-]+|youtube\\.com/(?:watch\\?|shorts/|live/|clip/)"
            + "|tiktok\\.com/(?:@[^/\\s]+/(?:video|photo)/\\d+|t/\\w+)"
            + "|(?:(?:dd)?instagram\\.com|instagr\\.am)/(?:[^/\\s]+/)?(?:reels?|p|tv)/[\\w-]+"
            + "|(?:x|(?:fx|vx)?twitter|fixupx)\\.com/\\w+/status/\\d+"
            + "|threads\\.(?:net|com)/(?:@[^/\\s]+/post|t)/[\\w-]+"
            + "|reddit\\.com/(?:r|u|user)/[\\w-]+/(?:comments|s)/\\w+|(?:v\\.)?redd\\.it/\\w+"
            + "|facebook\\.com/(?:reel/|watch|share/[rv]/|[^/\\s]+/videos/)|fb\\.watch/\\w+"
            + "|snapchat\\.com/spotlight/[\\w-]+"
            + "|clips\\.twitch\\.tv/[\\w-]+|twitch\\.tv/\\w+/clip/[\\w-]+|(?:l\\.)?likee\\.video/(?:v/\\w+|@[^/\\s]+/video/\\d+)"
            + "|pin\\.it/\\w+|pinterest\\.[a-z.]+/pin/\\w+"
            + "|vimeo\\.com/\\d+|dailymotion\\.com/video/\\w+|dai\\.ly/\\w+|(?:vk\\.(?:com|ru)|vkvideo\\.ru)/(?:video|clip)-?\\d+"
            + "))\\S*");
    /** How apps share a link: under a title, or behind their advert. */
    private static final Pattern TITLED = Pattern.compile("(?:[^\\n]*\\n\\s*|[^\\n]*\\bTikTok\\b[^\\n]*\\s)(https?://\\S+)");

    private static boolean passing;

    private VideoLinks() {
    }

    static boolean isVideo(String link) {
        return VIDEO.matcher(link).matches();
    }

    /** Takes a message that is one link to a video. Whatever goes wrong, plain() sends the link as it is. */
    public static boolean sends(ChatActivity chat, CharSequence typed, boolean notify, Runnable sent, Runnable plain) {
        if (passing || !send.on() || chat == null || typed == null || chat.isInScheduleMode() || chat.getCurrentEncryptedChat() != null || chat.getSendMessageSuggestionParams() != null) return false;
        // what a bot found cannot become a welcome message: it would go to the group itself
        if (chat.getChatMode() == ChatActivity.MODE_WELCOME_MESSAGES) return false;
        final String link = typed.toString().trim();
        final long to = chat.getDialogId();
        if (!isVideo(link) || !isAllowed(chat.getAccountInstance(), to)) return false;
        final MessageObject reply = chat.getReplyMessage(), topic = chat.getThreadMessage();
        final ChatActivity.ReplyQuote quote = chat.getReplyQuote();
        // a quick reply and a person who writes to a channel are only named here
        final SendMessageChatArguments place = chat.getMessageChatSendParams();
        final long person = chat.getSendMonoForumPeerId();
        final Progress progress = new Progress(chat);
        progress.say(getString(R.string.Loading));
        ask(chat.getAccountInstance(), link, to, (bot, result) -> {
            progress.hide();
            if (progress.stopped || chat.getParentActivity() == null) return;
            if (result == null) {
                pass(plain);
                return;
            }
            post(chat, chat.getAccountInstance(), bot, result, to, reply, topic, quote, notify, place, person);
            sent.run();
        });
        return true;
    }

    /** The same for a text from another app. given: as it came; alone: for this chat only. */
    public static boolean shares(AccountInstance account, CharSequence given, CharSequence text, long to, MessageObject topic, boolean alone, boolean notify, int date, Runnable plain) {
        if (passing || !send.on() || text == null || date != 0 || DialogObject.isEncryptedDialog(to)) return false;
        final String link = shared(given, text);
        if (link == null || !isAllowed(account, to) || ChatObject.isMonoForum(account.getMessagesController().getChat(-to))) return false;
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        final Progress progress = alone && page != null ? new Progress(page) : null;
        if (progress != null) progress.say(getString(R.string.Loading));
        ask(account, link, to, (bot, result) -> {
            if (progress != null) progress.hide();
            if (progress != null && progress.stopped) {
                // nothing is sent and nothing is lost: it stands in the field of that chat
                if (page instanceof ChatActivity && ((ChatActivity) page).getDialogId() == to) ((ChatActivity) page).getChatActivityEnterView().setFieldText(text);
                return;
            }
            if (result == null) pass(plain);
            else post(page, account, bot, result, to, topic, topic, null, notify, null, 0);
        });
        return true;
    }

    /** The link, if there is nothing else but what the other app has put before it. */
    static String shared(CharSequence given, CharSequence text) {
        final String all = text.toString().trim();
        if (isVideo(all)) return all;
        if (given == null || !given.toString().trim().equals(all)) return null;
        final Matcher titled = TITLED.matcher(all);
        return titled.matches() && isVideo(titled.group(1)) ? titled.group(1) : null;
    }

    private static void pass(Runnable plain) {
        passing = true;
        try {
            SendConfirm.pass(plain);
        } finally {
            passing = false;
        }
    }

    /** Asks where a video of another platform is opened. A text that hides its address keeps Telegram's own question. */
    public static boolean opens(ChatActivity chat, Object span, boolean hold) {
        if (hold || !open.on() || !(span instanceof URLSpan) || span instanceof URLSpanReplacement) return false;
        final String link = ((URLSpan) span).getURL();
        if (link == null || chat.getParentActivity() == null || chat.getCurrentEncryptedChat() != null || !isVideo(link)) return false;
        new Choices()
                .add(R.drawable.msg_download, getString(R.string.NekoVideoLinkGet), () -> keep(chat, link))
                .add(R.drawable.msg_openin, getString(R.string.NekoVideoLinkSite), () -> Browser.openUrl(chat.getParentActivity(), link))
                .sheet(chat);
        return true;
    }

    /** The video goes to Saved Messages and that chat opens, so nobody else sees it. */
    private static void keep(ChatActivity chat, String link) {
        final long self = UserConfig.getInstance(chat.getCurrentAccount()).getClientUserId();
        final Progress progress = new Progress(chat);
        progress.say(getString(R.string.Loading));
        ask(chat.getAccountInstance(), link, self, (bot, result) -> {
            progress.hide();
            if (progress.stopped || chat.getParentActivity() == null) return;
            if (result == null) {
                BulletinFactory.of(chat).createErrorBulletin(getString(R.string.NekoVideoLinkFailed)).show();
                return;
            }
            post(chat, chat.getAccountInstance(), bot, result, self, null, null, null, false, null, 0);
            if (chat.getDialogId() != self) chat.presentFragment(ChatActivity.of(self));
        });
    }

    /** Whether a bot's video can go there without a price. */
    private static boolean isAllowed(AccountInstance account, long to) {
        final TLRPC.Chat c = account.getMessagesController().getChat(-to);
        return (c == null || ChatObject.canSendStickers(c) && ChatObject.canSendVideo(c)) && account.getMessagesController().getSendPaidMessagesStars(to) <= 0;
    }

    private interface Answer {
        void got(TLRPC.User bot, TLRPC.BotInlineResult result);
    }

    private static void ask(AccountInstance account, String link, long to, Answer answer) {
        final MessagesController controller = account.getMessagesController();
        final boolean[] done = {false};
        final Answer once = (bot, result) -> {
            if (done[0]) return;
            done[0] = true;
            answer.got(bot, result);
        };
        AndroidUtilities.runOnUIThread(() -> once.got(null, null), TIMEOUT);
        controller.getUserNameResolver().resolve(BOT, id -> {
            final TLRPC.User bot = id == null ? null : controller.getUser(id);
            if (bot == null || !bot.bot) {
                once.got(null, null);
                return;
            }
            final TLRPC.TL_messages_getInlineBotResults request = new TLRPC.TL_messages_getInlineBotResults();
            request.bot = controller.getInputUser(bot);
            request.peer = controller.getInputPeer(to);
            request.query = link;
            request.offset = "";
            account.getConnectionsManager().sendRequest(request, (response, error) -> AndroidUtilities.runOnUIThread(() ->
                    once.got(bot, response instanceof TLRPC.messages_BotResults ? video((TLRPC.messages_BotResults) response) : null)), ConnectionsManager.RequestFlagFailOnServerErrors);
        });
    }

    /** A ready video first, then one the bot loads now. Notes, sound and "too large" cards are not videos. */
    static TLRPC.BotInlineResult video(TLRPC.messages_BotResults all) {
        TLRPC.BotInlineResult best = null;
        for (TLRPC.BotInlineResult r : all.results) {
            r.query_id = all.query_id;
            if (r.id == null || r.send_message == null) continue;
            final String id = r.id.toLowerCase(Locale.ROOT);
            if (id.startsWith("g.") || id.startsWith("xir.") || id.startsWith("c.") && MessageObject.isVideoDocument(r.document)) return r;
            if (best == null && id.matches("(?:vbest|v\\d+|ximg)\\..+")) best = r;
        }
        return best;
    }

    private static void post(BaseFragment page, AccountInstance account, TLRPC.User bot, TLRPC.BotInlineResult result, long to, MessageObject reply, MessageObject topic, ChatActivity.ReplyQuote quote, boolean notify, SendMessageChatArguments place, long person) {
        final HashMap<String, String> params = new HashMap<>();
        params.put("id", result.id);
        params.put("query_id", String.valueOf(result.query_id));
        params.put("bot", String.valueOf(bot.id));
        params.put("bot_name", BOT);
        SendMessagesHelper.prepareSendingBotContextResult(page, account, result, params, to, reply, topic, null, quote, notify, 0, 0, place, 0, person);
    }
}
