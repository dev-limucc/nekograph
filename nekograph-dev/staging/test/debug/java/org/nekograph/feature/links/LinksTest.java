package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import android.net.Uri;
import android.text.Spanned;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.Setting;
import org.nekograph.design.Clip;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.tlgen.*;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.URLSpanReplacement;

import java.util.Arrays;
import java.util.List;

/** The blocker of invitations, the Link Extractor, and the menus of a held link and a held button. */
public final class LinksTest {

    private static final long CHAT = 880_000_005L;
    /** The newest message of the made-up chat, and the id of Copy in the selection bar. */
    private static final int NEWEST = 12, COPY = 10;
    private static final String SHOP = "https://t.me/example_shop", PAGE = "https://example.com/page", TWO = "https://example.net/two", BUTTON = "https://example.org/open", WORDS = "this shop";

    private static final String[] INVITES = {"https://t.me/joinchat/AAAAAE", "https://t.me/+abcDEF123", "http://telegram.me/+abcDEF", "https://telegram.dog/joinchat/x", "HTTPS://T.ME/+abcDEF", "https://t.me/addlist/xyz", "https://t.me/+99890abc",
            "tg://join?invite=abc", "tg:join?invite=abc", "tg://addlist?slug=xyz", "tg:addlist?slug=xyz", "tg://resolve?domain=durov", "tg:resolve?domain=durov"};
    private static final String[] OTHERS = {"https://t.me/durov", "https://t.me/durov/12", "https://t.me/+998901234567", "https://t.me/c/1/2", "https://t.me/addstickers/x", "https://t.me", "https://t.me/", "https://example.com/joinchat/x", "https://example.com/+abc",
            "tg://settings/neko", "tg://openmessage?user_id=1", "tg://resolvephone?phone=1", "tg://proxy?server=203.0.113.1", "mailto:a@example.com", "content://t.me/+abc", "/+abc"};

    private LinksTest() {
    }

    /** Which links are invitations, and what becomes of one by the app that it comes from. */
    public static String invites() {
        final StringBuilder wrong = new StringBuilder();
        for (String link : INVITES) if (!InviteGuard.isInvite(Uri.parse(link))) wrong.append(" missed ").append(link);
        for (String link : OTHERS) if (InviteGuard.isInvite(Uri.parse(link))) wrong.append(" took ").append(link);
        Proof.that(wrong.length() == 0 && !InviteGuard.isInvite(null), INVITES.length + " invitations are known and " + OTHERS.length + " other links are let through", wrong);
        Check.same("the code of an invitation is found, however it is written", "abcDEF AAA zz zz null null",
                codes("https://t.me/+abcDEF", "https://t.me/joinchat/AAA", "tg://join?invite=zz", "tg:join?invite=zz", "https://t.me/addlist/x", "https://t.me/durov"));
        final Setting[] all = {InviteGuard.on, InviteGuard.notify, InviteGuard.type, InviteGuard.blocked, InviteGuard.trusted};
        for (Setting s : all) s.reset(0);
        Check.same("the blocker is on with its note and asks app by app, as in Telegraph", "true true 0", InviteGuard.on.on() + " " + InviteGuard.notify.on() + " " + InviteGuard.type.get());
        final String own = ApplicationLoader.applicationContext.getPackageName(), shop = "app.example.shop", game = "app.example.game";
        Check.same("an app nobody has decided about is asked about, an unknown sender too, this app is not", "ASK ASK OPEN", answers(shop, null, own));
        InviteApps.add(InviteGuard.blocked, shop);
        InviteApps.add(InviteGuard.trusted, game);
        Check.same("a blocked app is blocked, a reliable one opens", "BLOCK OPEN ASK", answers(shop, game, null));
        InviteApps.add(InviteGuard.trusted, shop);
        Check.same("an app in both lists stays blocked", "BLOCK", answers(shop));
        InviteGuard.type.set(1);
        Check.same("with the block type All every other app is blocked", "BLOCK BLOCK BLOCK OPEN", answers(shop, game, null, own));
        for (Setting s : all) s.reset(0);
        return "invites finished";
    }

    /** Links to videos of other platforms, how other apps share them, and which answer of the bot is taken. */
    public static String videos() {
        final String[] videos = {"https://youtu.be/jNQXAC9IVRw", "https://www.youtube.com/shorts/abc-1", "https://vt.tiktok.com/ZSabc/", "https://www.tiktok.com/@me/video/123?x=1", "https://www.instagram.com/reel/abc/", "https://x.com/me/status/12",
                "https://www.reddit.com/r/a/comments/abc/title/", "https://fb.watch/abc/", "https://vk.com/video-1_2", "https://vimeo.com/123", "https://www.threads.net/@me/post/abc",
                "https://www.facebook.com/share/v/abc/", "https://www.snapchat.com/spotlight/abc", "https://clips.twitch.tv/Abc-1", "https://dai.ly/abc", "https://redd.it/abc", "https://fxtwitter.com/me/status/12"};
        final String[] others = {"https://youtube.com/@channel", "https://www.instagram.com/me/", "https://x.com/me", "https://t.me/durov/12", "https://example.com/video/1", "look: https://youtu.be/jNQXAC9IVRw", "https://www.tiktok.com/@me",
                "https://bsky.app/profile/me/post/abc", "https://www.facebook.com/share/abc123/", "https://www.snapchat.com/p/abc/1", "https://www.reddit.com/r/a/"};
        final StringBuilder wrong = new StringBuilder();
        for (String link : videos) if (!VideoLinks.isVideo(link)) wrong.append(" missed ").append(link);
        for (String link : others) if (VideoLinks.isVideo(link)) wrong.append(" took ").append(link);
        Proof.that(wrong.length() == 0, videos.length + " links to videos are known and " + others.length + " others stay as they are", wrong);
        final String link = videos[0], titled = "A title\n" + link, advert = "Look at this on TikTok! " + videos[2];
        Check.same("a link shared under a title or behind an advert is taken, own words around it are not", link + " " + link + " " + videos[2] + " null null",
                VideoLinks.shared(link, link) + " " + VideoLinks.shared(titled, titled) + " " + VideoLinks.shared(advert, advert) + " " + VideoLinks.shared(titled, "my words " + titled) + " " + VideoLinks.shared(null, titled));
        Check.same("a ready video goes before one that has to be loaded, a whole post of pictures counts too, a note never", "g.1 xir.1 vbest.1 null", got("n.1", "vbest.1", "g.1") + " " + got("xir.1", "ximg.1") + " " + got("n.1", "vbest.1") + " " + got("n.1"));
        return "videos finished";
    }

    private static String got(String... ids) {
        final TLGen_messages_BotResults_botResults all = new TLGen_messages_BotResults_botResults();
        for (String id : ids) {
            final TLGen_BotInlineResult_botInlineResult one = new TLGen_BotInlineResult_botInlineResult();
            one.id = id;
            one.send_message = new TLGen_BotInlineMessage_botInlineMessageText();
            all.results.add(one);
        }
        final TLGen_BotInlineResult taken = VideoLinks.video(all);
        return taken == null ? null : taken.id;
    }

    private static String codes(String... links) {
        final StringBuilder all = new StringBuilder();
        for (String link : links) all.append(' ').append(InviteGuard.hash(Uri.parse(link)));
        return all.substring(1);
    }

    private static String answers(String... apps) {
        final StringBuilder all = new StringBuilder();
        for (String app : apps) all.append(' ').append(InviteGuard.answer(app));
        return all.substring(1);
    }

    /** Two messages with links of every kind: held Copy, a held link and a held button. The clipboard says what was copied. */
    public static String links(int account) {
        Check.same("every kind of link is found once, in the order of the messages",
                "{ALL=[" + String.join(", ", SHOP, TWO, BUTTON, PAGE) + "], WORDS=[" + SHOP + "], BUTTONS=[" + BUTTON + "], TELEGRAM=[" + SHOP + "], NAMES=[@example_shop], TAGS=[#sale], MAILS=[info@example.com], PHONES=[+998900000000]}",
                LinkExtractor.find(fill(account)));
        Proof.that(LinkMenu.isAddress("example.com/page", PAGE) && LinkMenu.isAddress(PAGE, PAGE) && LinkMenu.isAddress("a@example.com", "mailto:a@example.com") && !LinkMenu.isAddress("page", PAGE) && !LinkMenu.isAddress("shop", SHOP),
                "words that are the address itself are not offered a second time", LinkMenu.isAddress("page", PAGE));
        final StringBuilder kinds = new StringBuilder(getString(R.string.NekoExtract)).append('|');
        for (LinkExtractor.Kind kind : LinkExtractor.Kind.values()) kinds.append(getString(kind.title)).append('|');
        TestReceiver.open(account, CHAT);
        return new Proof("links")
                .until(5000, () -> cell() != null)
                .then(700, () -> cell().getDelegate().didPressOther(cell(), 200, 60))
                .then(800, () -> Proof.hold(getString(R.string.Copy)))
                .then(700, () -> {
                    Proof.that(Proof.dialog().contains(kinds), "Copy held in the message menu opens the Link Extractor with every kind", Proof.dialog());
                    Proof.tap(getString(R.string.NekoExtractTags));
                })
                .then(600, () -> {
                    Check.same("a kind copies its own links", "#sale", Clip.read());
                    cell().getDelegate().didPressUrl(cell(), link(), true);
                })
                .then(800, () -> Proof.that(Proof.tap(getString(R.string.NekoCopyLinkText)), "a held link has Copy link text", Proof.screen()))
                .then(600, () -> {
                    Check.same("it copies the words of the link", WORDS, Clip.read());
                    cell().getDelegate().didLongPressBotButton(cell(), button());
                })
                .then(700, () -> {
                    final String sheet = String.join("|", getString(R.string.Open), getString(R.string.CopyLink), getString(R.string.NekoCopyLinkText), getString(R.string.TranslateMessage));
                    Proof.that(Proof.dialog().contains(sheet), "a held button has the same four entries", Proof.dialog());
                    Proof.tap(getString(R.string.NekoCopyLinkText));
                })
                .then(600, () -> {
                    Check.same("it copies the words of the button", "Open it", Clip.read());
                    cell().getDelegate().didLongPress(cell(), 200, 60);
                })
                .then(900, () -> Proof.chat().getActionBar().getActionMode().getItem(COPY).performLongClick())
                .then(700, () -> {
                    Proof.that(Proof.dialog().contains(kinds), "Copy held in the selection bar opens it too", Proof.dialog());
                    Proof.tap(getString(R.string.NekoPxCopyAll));
                })
                .then(600, () -> {
                    Check.same("all links are copied, one in each line", String.join("\n", BUTTON, SHOP, PAGE), Clip.read());
                    Proof.chat().clearSelectionMode();
                })
                .run();
    }

    private static List<MessageObject> fill(int account) {
        final TLRPC.TL_message older = message(account, NEWEST - 1, "Again " + WORDS + " and " + TWO), newest = message(account, NEWEST, "Look at " + WORDS + " or " + PAGE + " by @example_shop #sale info@example.com +998900000000");
        mark(older, new TLRPC.TL_messageEntityTextUrl(), WORDS).url = SHOP;
        mark(older, new TLRPC.TL_messageEntityUrl(), TWO);
        mark(newest, new TLRPC.TL_messageEntityTextUrl(), WORDS).url = SHOP;
        mark(newest, new TLRPC.TL_messageEntityUrl(), PAGE);
        mark(newest, new TLRPC.TL_messageEntityMention(), "@example_shop");
        mark(newest, new TLRPC.TL_messageEntityHashtag(), "#sale");
        mark(newest, new TLRPC.TL_messageEntityEmail(), "info@example.com");
        mark(newest, new TLRPC.TL_messageEntityPhone(), "+998900000000");
        final TL_keyboard.TL_inlineButtonTypeUrl type = new TL_keyboard.TL_inlineButtonTypeUrl();
        type.url = BUTTON;
        final TL_keyboard.TL_keyboardInlineButton button = new TL_keyboard.TL_keyboardInlineButton();
        button.text = "Open it";
        button.type = type;
        final TL_keyboard.TL_keyboardInlineButtonRow row = new TL_keyboard.TL_keyboardInlineButtonRow();
        row.buttons.add(button);
        final TLRPC.TL_replyInlineMarkup keys = new TLRPC.TL_replyInlineMarkup();
        keys.rows.add(row);
        newest.reply_markup = keys;
        newest.flags |= 64;
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        list.messages.addAll(Arrays.asList(newest, older));
        MessagesStorage.getInstance(account).putMessages(list, CHAT, -1, 0, false, 0, 0);
        return Arrays.asList(new MessageObject(account, older, false, false), new MessageObject(account, newest, false, false));
    }

    private static TLRPC.TL_message message(int account, int id, String text) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = id;
        m.date = 1766600000 - (NEWEST - id) * 60;
        m.dialog_id = CHAT;
        m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(CHAT);
        m.message = text;
        m.media = new TLRPC.TL_messageMediaEmpty();
        m.flags |= 128 | 256;
        return m;
    }

    private static TLRPC.MessageEntity mark(TLRPC.TL_message m, TLRPC.MessageEntity as, String words) {
        as.offset = m.message.indexOf(words);
        as.length = words.length();
        m.entities.add(as);
        return as;
    }

    /** The message with everything in it, as soon as the chat shows it. */
    private static ChatMessageCell cell() {
        final ChatMessageCell cell = Proof.cell(NEWEST);
        return cell == null || cell.getMessageObject().messageOwner.reply_markup == null ? null : cell;
    }

    private static URLSpanReplacement link() {
        final Spanned text = (Spanned) cell().getMessageObject().messageText;
        for (URLSpanReplacement span : text.getSpans(0, text.length(), URLSpanReplacement.class)) if (SHOP.equals(span.getURL())) return span;
        throw new IllegalStateException("no link");
    }

    private static TL_keyboard.KeyboardInlineButton button() {
        return ((TLRPC.TL_replyInlineMarkup) cell().getMessageObject().messageOwner.reply_markup).rows.get(0).buttons.get(0);
    }
}
