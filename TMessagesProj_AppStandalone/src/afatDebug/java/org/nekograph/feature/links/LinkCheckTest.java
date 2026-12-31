package org.nekograph.feature.links;

import org.nekograph.QuestionsTest;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_iv;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ArticleViewer;
import org.telegram.ui.ChannelAdminLogActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.LaunchActivity;

import java.lang.reflect.Field;
import java.util.Set;

/** Addresses, and what the link check has to say about them; then the ways to open one. */
public final class LinkCheckTest {

    /** Ordinary links; a question before one of them is as bad as a missed trap. */
    private static final String[] HONEST = {
            "https://www.google.com/search?q=photo.apk", "https://youtube.com/watch?v=1", "https://youtu.be/abc", "https://github.com/telegramdesktop/tdesktop/releases", "https://docs.google.com/document/d/1",
            "https://play.google.com/store/apps/details?id=org.telegram.messenger", "https://ru.wikipedia.org/wiki/Telegram", "https://ru.wikipedia.org/wiki/.apk", "https://example.com/page1", "example.com", "kun.uz/news",
            "https://kun.uz/uz/news", "https://www.gazeta.uz/ru/", "https://daryo.uz", "https://olx.uz/d/obyavlenie/1", "https://lex.uz/docs/1", "https://aifu.uz", "https://hh.uz", "https://asaxiy.uz", "https://mytaxi.uz", "https://sovga.uz",
            // the real ones
            "https://click.uz", "https://my.click.uz/services/pay", "https://payme.uz/fallback/merchant", "https://checkout.paycom.uz/1", "https://uzum.uz/uz/product/1", "https://seller.uzum.uz", "https://paynet.uz", "https://humocard.uz",
            "https://uzcard.uz", "https://my.soliq.uz/main", "https://ofd.soliq.uz/check?t=1", "https://my.gov.uz/uz", "https://gov.uz", "https://id.egov.uz", "https://hamkorbank.uz", "https://www.kapitalbank.uz", "https://ipakyulibank.uz",
            "https://t.me/durov", "https://t.me/s/durov", "http://telegram.me/durov", "https://durov.t.me", "https://telegram.org/faq", "https://web.telegram.org/k/", "https://core.telegram.org/bots/api", "https://cdn4.telegram-cdn.org/file/1.jpg",
            "https://telegra.ph/Post-01-01", "https://fragment.com/username/x", "https://api.whatsapp.com/send?phone=1", "https://wa.me/998", "https://www.instagram.com/p/1/", "https://l.instagram.com/?u=1", "https://kkinstagram.com/reel/1",
            "https://instagram.ftas1-1.fna.fbcdn.net/v/t51.jpg", "tg://resolve?domain=durov", "https://python-telegram-bot.org", "https://docs.python-telegram-bot.org/en/stable", "https://telegrambots.github.io/book/", "https://www.star-telegram.com/news/1", "https://www.humo.be/a", "https://www.mygov.in", "https://payme.hsbc.com.hk", "https://whatsappbusiness.com/products",
            // words that only look like a known name
            "https://payment.com", "https://pay.me", "https://paymentgateway.com", "https://humor.uz", "https://humo.tj", "https://uzumaki.com", "https://soliqservis.uz", "https://paynetwork.com", "https://clickhouse.com/docs", "https://clickup.com",
            "https://click.ru", "https://click.com", "https://clickserve.dartsearch.net/link/click", "https://click.mail.ru/redir", "https://ad.doubleclick.net/ddm/1", "https://click.email.example.com/?qs=1", "https://click.convertkit-mail.com/1",
            "https://graph.org.uk", "https://fragment.com.br", "https://autoclicker.net", "https://oneclick.io",
            // cheap domains with nothing else
            "https://login.company.online", "https://login.company.xyz", "https://vote.company.xyz", "https://abc.xyz", "https://school.site", "https://freelance.site", "https://news.top", "https://registrar.icu", "https://gfycat.click", "https://starship.space",
            "https://login.microsoftonline.com", "https://login.live.com", "https://free.fr", "https://giftcards.com", "https://bonus.uz", "https://bit.ly/3abc", "https://clck.ru/abc",
            // home networks, and one number that is a site
            "http://192.168.1.1", "http://192.168.1.1/cgi-bin/luci", "http://127.0.0.1:8080", "http://10.0.0.1", "http://172.16.0.1", "http://172.31.255.1:81/", "http://100.64.0.7", "http://169.254.1.1", "https://1.1.1.1", "http://[::1]:3000", "http://[fd00::1]", "http://localhost:3000",
            // honest letters of other alphabets
            "https://президент.рф", "https://xn--d1abbgf6aiiy.xn--p1ai", "https://it-компания.рф", "https://münchen.de", "https://xn--mnchen-3ya.de", "https://www.straße.de", "https://кинопоиск.рф", "https://хаос.рф", "https://почта.com", "https://ελλάδα.gr",
            // a login with a dot, words of a trap under honest domains
            "https://ivan.petrov@gitlab.company.com/x.git", "https://a.karimov:token@git.example.org/repo.git", "https://ivan.petrov%40company.com@dev.azure.com/x", "https://a_b.karimov@git.example.org",
            "https://tuhfa.uz", "https://tabriklar.uz", "https://posilka.uz", "https://taklifnoma.online", "https://podarki.site", "https://qarorgoh.top", "https://clickbank.com",
            "https://medium.com/@name.surname/story", "https://user@example.com/", "mailto:info@click-bonus.xyz", "tel:+998901234567", "tonsite://foundation.ton", "https://example.com/telegram/click-bonus.xyz", ""};

    /** Sites that people here use, with those among them that have a word or a domain like a trap. */
    private static final String[] SITES = ("google.com youtube.com facebook.com instagram.com chatgpt.com x.com whatsapp.com reddit.com wikipedia.org amazon.com tiktok.com pinterest.com cloudflare.com github.com netflix.com bing.com live.com office.com microsoft.com "
            + "microsoftonline.com canva.com linkedin.com twitch.tv discord.com openai.com claude.ai anthropic.com yandex.ru yandex.uz ya.ru mail.ru vk.com ok.ru dzen.ru avito.ru ozon.ru ozon.uz wildberries.ru wildberries.uz uzum.uz olx.uz "
            + "asaxiy.uz texnomart.uz mediapark.uz elmakon.uz glotr.uz prom.uz birbir.uz e-auksion.uz xarid.uzex.uz uzex.uz birja.uz stat.uz lex.uz norma.uz gov.uz my.gov.uz president.uz mf.uz cbu.uz uza.uz kun.uz daryo.uz qalampir.uz "
            + "gazeta.uz podrobno.uz uz24.uz sputniknews.uz bugun.uz xabar.uz zamin.uz anhor.uz repost.uz spot.uz beeline.uz ucell.uz uzmobile.uz uztelecom.uz mobi.uz humans.uz perfectum.uz turon.uz sarkor.uz tps.uz comnet.uz netco.uz "
            + "evo.uz uzdigital.tv allplay.uz itv.uz cinerama.uz kinopro.uz asilmedia.org uzmovi.com tas-ix.tv mover.uz uzhits.net rizanova.uz click.uz my.click.uz payme.uz paycom.uz apelsin.uz uzumbank.uz paynet.uz oson.com humocard.uz "
            + "uzcard.uz visa.com mastercard.com unionpayintl.com nbu.uz sqb.uz asakabank.uz agrobank.uz xb.uz ipotekabank.uz aloqabank.uz turonbank.uz infinbank.com davrbank.uz trustbank.uz kapitalbank.uz hamkorbank.uz orientfinans.uz "
            + "ofb.uz tengebank.uz tbcbank.uz anorbank.uz ziraatbank.uz mkb.uz garantbank.uz octobank.uz apexbank.uz avobank.uz my.soliq.uz soliq.uz ofd.soliq.uz e-imzo.uz id.egov.uz egov.uz data.egov.uz davxizmat.uz pm.gov.uz mfa.uz "
            + "e-visa.gov.uz customs.uz ssv.uz edu.uz my.edu.uz kundalik.com emaktab.uz dtm.uz my.uzbmb.uz uzbmb.uz abt.uz hemis.uz tatu.uz tuit.uz nuu.uz tdtu.uz tiiame.uz wiut.uz inha.uz turin.uz webster.uz amity.uz ajou.uz mdis.uz "
            + "aifu.uz newuu.uz akfauniversity.org railway.uz eticket.railway.uz uzairways.com booking.com aviasales.ru aviasales.uz trip.com airbnb.com skyscanner.net flydubai.com mytaxi.uz 2gis.uz 2gis.ru maps.google.com goo.gl g.co "
            + "youtu.be t.co bit.ly tinyurl.com clck.ru is.gd cutt.ly rb.gy shorturl.at ow.ly buff.ly lnkd.in fb.me m.me amzn.to a.co s.id u.to vk.cc surl.li tiny.cc linktr.ee taplink.cc taplink.ru taplink.at mssg.me beacons.ai lnk.bio "
            + "bio.link apkpure.com apkcombo.com uptodown.com 4pda.to apkmirror.com f-droid.org play.google.com apps.apple.com galaxy.store rustore.ru appgallery.huawei.com xiaomi.com mi.com samsung.com apple.com telegram.org t.me "
            + "telegra.ph core.telegram.org desktop.telegram.org macos.telegram.org promote.telegram.org translations.telegram.org bugs.telegram.org fragment.com graph.org tgstat.com tgstat.ru tgstat.uz combot.org telemetr.io telega.in "
            + "telega.io teletype.in nicegram.app plusmessenger.org ayugram.one exteragram.app nekogram.app cherrygram.app telemetr.me tlgrm.ru tlgrm.eu tginfo.me login.gov login.yahoo.com accounts.google.com signin.aws.amazon.com auth0.com "
            + "okta.com id.me gosuslugi.ru abc.xyz gen.xyz ethereum.xyz mirror.xyz starship.xyz nothing.tech rarible.com zora.co lens.xyz layer3.xyz cursor.sh warp.dev linear.app raycast.com arc.net nic.top hostinger.online tilda.cc "
            + "tilda.ws wixsite.com wordpress.com blogspot.com medium.com substack.com ghost.org webflow.io framer.website carrd.co notion.site super.site sites.google.com twitch.live pump.fun fun.space nasa.space news.live sports.live "
            + "football.live hdrezka.ag hdrezka.website rutube.ru ivi.ru kinopoisk.ru okko.tv premier.one start.ru wink.ru kion.ru playmarket.uz freekick.live freeform.space freedom.live giftbox.uz bonusclub.uz premium.uz gifts.uz uzgift.uz "
            + "bonus-market.ru promokod.ru promo.uz clicktime.com clickfunnels.com clicksend.com clickbank.com clicky.com clickguard.com oneclick.uz clickup.com clickhouse.com getclicky.com doubleclick.net click-to-call.com clickandgo.com "
            + "click.pl click.org click.co.uk click2houston.com humo.uz humogen.com humoreska.ru humor.fm humorous.com humorfm.by paymentus.com paymentwall.com payment.yandex.ru paymentvision.com paymeter.com uzumshop.ru "
            + "uzumakinaruto.fandom.com soliqplus.com paynetone.com paynetics.digital telegraph.co.uk telegraaf.nl telegraphindia.com thetelegraph.com telegrafi.com telegraf.rs telegraf.bg").split(" ");

    /** A leads to an app, D is disguised, N is a number, K borrows a known name, B is bait. */
    private static final String[][] TRAPS = {
            {"https://example.com/photo.apk", "A"}, {"https://github.com/a/b/releases/download/1/app.apk", "A"}, {"https://example.com/x.XAPK?from=tg#1", "A"}, {"https://example.com/photo%2Eapk", "A"}, {"example.com/rasm.apks", "A"}, {"https://example.com/a.apkm/", "A"},
            {"http://185.10.20.30/photo.apk", "AN"}, {"http://185.10.20.30", "N"}, {"https://185.10.20.30:8443/login", "N"}, {"http://172.32.0.1", "N"}, {"http://3103396894", "N"}, {"http://0xb90a141e", "N"}, {"http://0xb9.10.20.30", "N"}, {"http://[2a00:1450:4010::71]/", "N"}, {"http://192.169.1.1", "N"},
            // payme, click and telegram with letters of other alphabets, written out and as xn--
            {"https://\u0440\u0430\u0443\u043c\u0435.com", "D"}, {"https://xn--80akuoq.com", "D"}, {"https://\u0441lick.uz", "D"}, {"https://xn--lick-k6d.uz", "D"}, {"https://t\u0435l\u0435gram.org", "D"}, {"https://t\u00e9l\u00e9gram.org", "D"}, {"https://xn--tlgram-bvab.org", "D"},
            {"https://te1egram.org", "D"}, {"https://te\u0301legram.org", "D"}, {"https://\u0130nstagram.com", "DK"}, {"https://web.telegrarn.org/k", "D"}, {"https://\u0456nstagram.com", "D"}, {"https://g\u043e\u043egle.com", "D"}, {"https://\u0430\u0440\u0440\u04cf\u0435.com", "D"}, {"https://id.xn--80ak6aa92e.com/login", "D"}, {"https://xn--telegrm-7fg.xn--p1ai", "D"}, {"https://telegram.org@example.com/login", "D"}, {"https://my.click.uz:443@example.com", "D"},
            {"https://t.me@example.com/x", "D"}, {"https://telegram.org.confirm@example.com", "D"}, {"https://telegram.org_login@example.com", "D"}, {"https://google.com%40x@example.com", "D"},
            {"https://web-telegram.org", "K"}, {"https://telegram-web.app", "K"}, {"https://mytelegram.online", "K"}, {"https://telegram.com.ru", "K"}, {"https://web.telegram.org.example.com", "K"}, {"https://telegram.example.com", "K"}, {"HTTPS://Web-Telegram.ORG/", "K"}, {"https:/\\web-telegram.org\\k", "K"}, {"web-telegram.org", "K"},
            {"https://t.me.example.com/durov", "K"}, {"https://t.me-gift.com/1", "K"}, {"https://t-me.online/durov", "K"}, {"https://telegra-ph.com/x", "K"}, {"https://teleqram.org", "K"}, {"https://click.uz-bonus.com", "K"}, {"https://click.uz.example.com", "K"}, {"https://click-uz.com", "K"}, {"https://clickuz.com", "K"}, {"https://click24.uz", "K"}, {"https://click.com.uz", "K"}, {"https://my-click.uz", "K"}, {"https://payme-uz.com", "K"}, {"https://pay.payme.example.com", "K"},
            {"https://click-tolov.uz", "K"}, {"https://click-login.com", "K"}, {"https://click-kabinet.uz", "K"}, {"https://clicktolov.uz", "K"}, {"https://paymelogin.uz", "K"}, {"https://uzumsovgalar.uz", "K"}, {"https://paynettolov.uz", "K"}, {"https://soliqqarz.uz", "K"},
            {"https://uzum-bonus.uz", "K"}, {"https://humo-karta.uz", "K"}, {"https://soliq-uz.com", "K"}, {"https://my-gov.uz", "K"}, {"https://mygov.uz.com", "K"}, {"https://my.gov.uz.example.com", "K"}, {"https://hamkor-bank.com", "K"}, {"https://ipak-yuli.uz", "K"}, {"https://ipakyulibank-bonus.com", "K"}, {"https://gov-uz.online", "K"}, {"https://whatsapp-web.com", "K"}, {"https://instagram-login.com", "K"},
            {"https://click-bonus.xyz", "KB"}, {"https://telegram-premium.xyz", "KB"}, {"https://payme-bonus.online", "KB"}, {"https://paymebonus.top/uz", "KB"}, {"https://uzum-sovga.site", "KB"},
            {"https://tg-login.xyz", "B"}, {"https://free-stars.top", "B"}, {"https://sovga-olish.online", "B"}, {"https://yutuqlar.site", "B"}, {"https://jarima-tolov.xyz", "B"}, {"https://claim.airdrop.click", "B"}, {"https://gift.example.icu", "B"}, {"https://premium-uz.cfd", "B"}, {"https://ovoz-bering.xyz/12", "B"}, {"https://golosovanie-2025.top", "B"}, {"https://konkurs-risunkov.icu", "B"},
            // the bait of app files
            {"https://tuhfa.top", "B"}, {"https://yutug.top", "B"}, {"https://tuxfalar.online", "B"}, {"https://qarzdorlik.top", "B"}, {"https://povestka.click", "B"}, {"https://posilka.top", "B"}, {"https://taklifnoma.icu", "B"}, {"https://tabrigi.top", "B"}};

    /** The last one stands at the bottom of the chat. None of them reaches anybody: the names and numbers are reserved for examples. */
    private static final String[] SENT = {"https://example.com/page", "https://web.telegram.org.example.com/k", "http://203.0.113.5/win"};

    private LinkCheckTest() {
    }

    public static String table() {
        final StringBuilder wrong = new StringBuilder();
        int n = 0;
        for (String url : HONEST) if (!said(url).isEmpty() && ++n > 0) wrong.append(" | ").append(url).append(' ').append(said(url));
        for (String site : SITES) for (String url : new String[]{"https://" + site, "https://www." + site + "/a?b=c"}) if (!said(url).isEmpty() && ++n > 0) wrong.append(" | ").append(url).append(' ').append(said(url));
        for (String[] trap : TRAPS) if (!said(trap[0]).equals(trap[1]) && ++n > 0) wrong.append(" | ").append(trap[0]).append(' ').append(said(trap[0])).append(" not ").append(trap[1]);
        return "links " + (HONEST.length + SITES.length) + " and " + TRAPS.length + " wrong " + n + wrong;
    }

    private static String said(String url) {
        final Set<LinkCheck.Reason> reasons = LinkCheck.reasons(url);
        final StringBuilder said = new StringBuilder();
        for (LinkCheck.Reason reason : reasons) said.append("ADNKB".charAt(reason.ordinal()));
        return said.toString();
    }

    /** The newest messages of a chat become links, and links open in the browser of Telegram. */
    public static void fill(int account, long dialog) throws Exception {
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int i = 0; i < SENT.length; i++) {
            final int above = SENT.length - 1 - i;
            final TLRPC.TL_message m = new TLRPC.TL_message();
            m.id = QuestionsTest.LAST - above;
            m.date = 1766600000 - above * 60;
            m.dialog_id = dialog;
            m.peer_id = m.from_id = MessagesController.getInstance(account).getPeer(dialog);
            m.message = SENT[i];
            m.media = new TLRPC.TL_messageMediaEmpty();
            final TLRPC.TL_messageEntityUrl link = new TLRPC.TL_messageEntityUrl();
            link.length = m.message.length();
            m.entities.add(link);
            m.flags |= 128 | 256;
            list.messages.add(0, m);
        }
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
        final Field settings = MessagesController.class.getDeclaredField("webBrowserSettings");
        settings.setAccessible(true);
        settings.set(MessagesController.getInstance(account), new TLGen_account_WebBrowserSettings_webBrowserSettings());
    }

    /** Every way to open an address, the questions of Telegram among them. An honest one gets the question of Telegram as before. */
    public static String doors() {
        final LaunchActivity here = LaunchActivity.instance;
        final BaseFragment page = LaunchActivity.getLastFragment();
        final String outside = "https://uzum-bonus.example.com";
        final ChannelAdminLogActivity actions = new ChannelAdminLogActivity(MessagesController.getInstance(page.getCurrentAccount()).getChat(990_003L));
        actions.setParentLayout(page.getParentLayout());
        // an emoji where a long address is cut
        final String head = "https://web-telegram.example.org/" + new String(new char[86]).replace('\0', 'a');
        return new QuestionsTest()
                .add(() -> Browser.openUrl(here, "https://web-telegram.example.com/k"), "Suspicious link", "web-telegram.example.com/k", "uses the name Telegram", "Open anyway")
                .add(() -> Browser.openUrl(here, "https://example.org/photo.apk?from=chat"), "Suspicious link", "leads to an app file")
                .add(() -> Browser.openInTelegramBrowser(here, "https://click-uz.example.org", null), "Suspicious link", "uses the name Click")
                .add(() -> Browser.openInExternalBrowser(here, "http://198.51.100.7/login", false), "Suspicious link", "a bare number")
                .add(() -> AlertsCreator.showOpenUrlAlert(page, "https://p\u0430yme.example.com", true, true), "Suspicious link", "look like another site")
                .add(() -> AlertsCreator.showOpenExternalBrowserAlert(here, null, outside, true, true, (yes, always) -> {
                    if (yes) Browser.openInExternalBrowser(here, outside, false);
                }), "Suspicious link", "uses the name Uzum")
                .add(() -> AlertsCreator.showOpenUrlAlert(page, "https://example.com/page", true, true), "Open Link", "example.com/page")
                .add(() -> actions.showOpenUrlAlert("https://payme-uz.example.com", true), "Suspicious link", "uses the name Payme")
                .add(() -> actions.showOpenUrlAlert("https://example.com/page", true), "Open Link", "example.com/page")
                .add(() -> Browser.openUrl(here, head + "\ud83d\ude00aaa"), "Suspicious link", head + "…")
                .run();
    }

    /** An article whose only link borrows a name. */
    public static String article() {
        final TL_iv.textUrl link = new TL_iv.textUrl();
        link.text = text("Take your gift now");
        link.url = "https://telegram-gift.example.com";
        final TLGen_WebPage_webPage page = new TLGen_WebPage_webPage();
        page.id = 790001;
        page.url = page.display_url = "https://example.com/article";
        page.site_name = page.title = "Example";
        page.cached_page = new TLGen_Page_page();
        page.cached_page.url = page.url;
        page.cached_page.blocks.add(paragraph(text("An article.")));
        page.cached_page.blocks.add(paragraph(link));
        return "article " + LaunchActivity.getLastFragment().createArticleViewer(false).open(page, page.url);
    }

    private static TL_iv.pageBlockParagraph paragraph(TL_iv.RichText text) {
        final TL_iv.pageBlockParagraph paragraph = new TL_iv.pageBlockParagraph();
        paragraph.text = text;
        return paragraph;
    }

    private static TL_iv.RichText text(String of) {
        final TL_iv.textPlain text = new TL_iv.textPlain();
        text.text = of;
        return text;
    }

    /** How many pages the browser of Telegram has open, and whether the newest link of the chat would bring a question again. The browser is closed then. */
    public static String pages() {
        final ArticleViewer browser = LaunchActivity.getLastFragment().getArticleViewer();
        final int n = browser == null ? 0 : browser.pagesStack.size();
        if (browser != null) browser.sheet.dismiss(false);
        return "pages " + n + " again " + LinkCheck.suspects(SENT[SENT.length - 1]);
    }

    /** With the switch off nothing is asked. */
    public static String off() {
        int asked = 0;
        LinkCheck.on.set(0);
        for (String[] trap : TRAPS) if (LinkCheck.suspects(trap[0])) asked++;
        LinkCheck.on.set(1);
        return "off " + asked;
    }
}
