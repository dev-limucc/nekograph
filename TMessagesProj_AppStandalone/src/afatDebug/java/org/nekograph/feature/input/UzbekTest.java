package org.nekograph.feature.input;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.util.Log;

import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.forward.MessageCopies;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.send.CleanLinks;
import org.nekograph.feature.send.Outgoing;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.localization.LocalizationUtils;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SendMessagesHelper.SendMessageParams;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.utils.localization.Localization;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/** Uzbek alphabets, clean links and the language of the app: tables of what goes in and what must come out, and what really arrives in the database and on the screen. */
public final class UzbekTest {

    private static final int CYRILLIC = UzbekText.CYRILLIC, LATIN = UzbekText.LATIN, NEW = UzbekText.NEW;

    private static final String[] TO_CYRILLIC = {
            "O'zbekiston, yo'q, Is'hoq, ma'no, SHAHAR, e'lon, poema, bog'", "Ўзбекистон, йўқ, Исҳоқ, маъно, ШАҲАР, эълон, поэма, боғ",
            "dieta aksiya litsenziya obyekt kompyuter konsert sentabr syezd", "диета акция лицензия объект компьютер концерт сентябрь съезд",
            "Obyektlar SUBYEKT sentabrda oktabrning avgust", "Объектлар СУБЪЕКТ сентябрда октябрнинг август",
            "korrupsiya konferensiya kvitansiya politsiya refleksiya anneksiya pensiya", "коррупция конференция квитанция полиция рефлексия аннексия пенсия",
            "parol parolni parolingiz profil profili film albom", "пароль паролни паролингиз профиль профили фильм альбом",
            "Panel panellar MODEL modellashtirish piksel pikselga profillar kod-parol", "Панель панеллар МОДЕЛЬ моделлаштириш пиксель пикселга профиллар код-пароль",
            "patsiyent koeffitsiyent sotsial", "пациент коэффициент социал",
            "ma'yus premyera poyezd Yevropa keyin ertaga choyxona aeroport", "маъюс премьера поезд Европа кейин эртага чойхона аэропорт",
            "sirka sirk konsepsiya", "сирка цирк концепция",
            "facebook YouTube iPhone WhatsApp", "facebook YouTube iPhone WhatsApp",
            "A4 mp3 5G 3D 2ta 5-sinf", "A4 mp3 5G 3D 2та 5-синф",
            "O`zbek bo‘ldi g’alaba toʻgʻri soʼz", "Ўзбек бўлди ғалаба тўғри сўз",
            "\"yo'q\" 'salom' (choy)", "\"йўқ\" 'салом' (чой)",
            "Öz şahar çoy toğ", "Ўз шаҳар чой тоғ",
            // the mark behind a word closes a quotation or is a part of oʻ and gʻ
            "'video' 'blog' ‘kino’ ‘Menga keling’ 'bizning blog' VIDEO'", "'видео' 'блог' ‘кино’ ‘Менга келинг’ 'бизнинг блог' ВИДЕО'",
            "bog' 'bog'' ‘tog‘’ «ulug'» yo', obro' ohho'! 'Katta tog''", "боғ 'боғ' ‘тоғ’ «улуғ» йў, обрў оҳҳў! 'Катта тоғ'",
            // units and names of offices
            "100 kVt 5 kPa 5kg OʻzR O'zMU SamDU", "100 кВт 5 кПа 5кг ЎзР ЎзМУ СамДУ",
            "Nur MChJ bilan, YaTT ochdim, ShNQ 2.01.04, 9-V sinf, 9-A, 9-B", "Нур МЧЖ билан, ЯТТ очдим, ШНҚ 2.01.04, 9-В синф, 9-А, 9-Б",
            // two words with a slash between them, and the hard sign in capitals
            "bog'/hovli borasizmi?/yo'qmi? \"kino\"/serial 50 ₽/oy *kun*/tun", "боғ/ҳовли борасизми?/йўқми? \"кино\"/сериал 50 ₽/ой *кун*/тун",
            "E'LON! MA'LUMOT QAT'IY E'lon mablag' yo'q jag' og'rig'i", "ЭЪЛОН! МАЪЛУМОТ ҚАТЪИЙ Эълон маблағ йўқ жағ оғриғи"};
    private static final String[] TO_LATIN = {
            "Ўзбекистон елка поезд съезд объект маъюс маъно", "Oʻzbekiston yelka poyezd syezd obyekt maʼyus maʼno",
            "сентябрь октябрда компьютер концерт процент станция акция полиция цирк", "sentabr oktabrda kompyuter konsert protsent stansiya aksiya politsiya sirk",
            "ЎЗБЕКИСТОН Чой ЧОЙ Я ёш ЮРТ исҳоқ ғалаба қишлоқ", "OʻZBEKISTON Choy CHOY Ya yosh YURT isʼhoq gʻalaba qishloq",
            "yo'q bo'ldi", "yo'q bo'ldi", "şahar ÇOY", "shahar CHOY"};
    private static final String[] TO_NEW = {
            "Shahar choy tog' yo'q O'ZBEK 'video' ‘keling’", "Şahar çoy toğ yöq ÖZBEK 'video' ‘keling’", "Исҳоқ шаҳарда чой ичди", "Ishoq şaharda çoy içdi", "съезд маъно", "syezd maʼno"};
    /** Addresses, names, tags, commands, code, a wallet, files, papers, units and Roman numbers. */
    private static final String[] KEPT = {
            "https://t.me/x @name #tag /start t.me/abc welcome", "https://t.me/x @name #tag /start t.me/abc welcome",
            "youtu.be/abc bit.ly/x twitch.tv", "youtu.be/abc bit.ly/x twitch.tv", "yaxshi.ha Keldi.so'ng", "яхши.ҳа Келди.сўнг",
            "[bu matn](https://x.uz/a) (https://x.uz/salom)", "[бу матн](https://x.uz/a) (https://x.uz/salom)",
            "`salom` va ```yaxshi kod``` so'z", "`salom` ва ```yaxshi kod``` сўз", "akmal@mail.uz ga, va/yoki", "akmal@mail.uz га, ва/ёки",
            "UQ-salomaleykum_yaxshimisizlar-bugunhammajoyda-k hamyon", "UQ-salomaleykum_yaxshimisizlar-bugunhammajoyda-k ҳамён",
            "\"#salom\" «#salom» **#salom** \ud83d\udccc#salom “/start” */start* «$TON» «#O'zbekiston»", "\"#salom\" «#salom» **#salom** \ud83d\udccc#salom “/start” */start* «$TON» «#O'zbekiston»",
            "kg/m (kVt)/yil 12%/yil «ha»/yo'q $100 100$ berdim", "кг/м (кВт)/йил 12%/йил «ҳа»/йўқ $100 100$ бердим",
            "rasm.jpg (rasm.png) photo.final.JPG hujjat.pdfni kitob.docx. to'lov.pdf Tugadi.Keyin", "rasm.jpg (rasm.png) photo.final.JPG hujjat.pdfни kitob.docx. to'lov.pdf Тугади.Кейин",
            "C:\\Users\\Ali localhost:8080/salom 1.1.1.1/salom", "C:\\Users\\Ali localhost:8080/salom 1.1.1.1/salom",
            "Pasport: AB 7654321 AA1234567 AA №1234567 AB 12345678", "Паспорт: AB 7654321 AA1234567 AA №1234567 АБ 12345678",
            "40 B 777 AA 01A777AA uy 12 A blok", "40 B 777 AA 01A777AA уй 12 А блок",
            "II kurs, VI sinf XXI asr I bob XIX-XX XL V. Karimov V.I. Lenin XO'P", "II курс, VI синф XXI аср I боб XIX-XX XL В. Каримов В.И. Ленин ХЎП",
            "Wi-Fi paroli WiFi 1080p 60Hz 2.4 GHz 220V 2FA 8GB 60fps 100K 5G 2ta", "Wi-Fi пароли WiFi 1080p 60Hz 2.4 GHz 220V 2FA 8GB 60fps 100K 5G 2та",
            "WI-FI paroli wifi '/start' (/start) «/start»", "WI-FI пароли wifi '/start' (/start) «/start»"};
    private static final String[] CLEANED = {
            "https://www.instagram.com/p/Abc/?igsh=MzRlODBiNWFlZA==", "https://www.instagram.com/p/Abc/",
            "https://youtu.be/abc?si=Xy-Z_123_&t=42", "https://youtu.be/abc?t=42", "youtu.be/abc?si=Xy-Z_123_", "youtu.be/abc",
            "https://www.youtube.com/watch?v=a_b&list=PL1&feature=shared&pp=ygU%3D", "https://www.youtube.com/watch?v=a_b&list=PL1",
            "https://open.spotify.com/track/1?si=abc", "https://open.spotify.com/track/1", "https://vm.tiktok.com/ZM1/?_t=8a&_r=1", "https://vm.tiktok.com/ZM1/",
            "https://x.uz/a?utm_source=tg&utm_medium=s#bo'lim", "https://x.uz/a#bo'lim", "https://x.uz/?b=1&utm_source=c&a=%2F2", "https://x.uz/?b=1&a=%2F2",
            "Qarang: https://x.uz/?fbclid=abc, keyin (x.uz?gclid=1).", "Qarang: https://x.uz/, keyin (x.uz).",
            "**https://x.uz/?utm_source=a** [matn](https://x.uz/?yclid=1)", "**https://x.uz/** [matn](https://x.uz/)"};
    private static final String[] UNTOUCHED = {
            "https://t.me/bot?start=utm_source_1", "https://t.me/c/1/2?thread=3&single", "https://example.com/?si=abc&feature=x&igsh=1", "https://youtu.be/abc?t=42",
            "https://s3.example.com/b?X-Signature=ab%2Fcd&Expires=20260101T000000Z", "https://example.com/r?u=https%3A%2F%2Fx.uz%3Futm_source%3Da", "https://example.com/r?u=https://x.uz/?utm_source=a",
            "`https://x.uz/?utm_source=a`", "nima?utm_source=a", "a@x.uz?utm_source=a", "https://x.uz/?utm_source=a__ b", "Qayerda? Shu yerda."};

    /** Key, text of the translation, in Cyrillic, in the new Latin. */
    private static final String[][] TEXTS = {
            {null, "%1$s un1 yozdi", "%1$s un1 ёзди", "%1$s un1 yozdi"}, {"ActionAddUser", "un1 un2 ni qoʻshdi", "un1 un2 ни қўшди", "un1 un2 ni qöşdi"},
            {null, "**%1$d** ta xabar, %2$.1f%% oʻqildi", "**%1$d** та хабар, %2$.1f%% ўқилди", "**%1$d** ta xabar, %2$.1f%% öqildi"}, {null, "%1$dta %s chat", "%1$dта %s чат", "%1$dta %s çat"},
            {null, "<b>Sozlamalar</b> {shu} 100% bepul", "<b>Созламалар</b> {shu} 100% бепул", "<b>Sozlamalar</b> {shu} 100% bepul"},
            {null, "Telegramda @username va https://t.me/abc, telegram.org sayti", "Telegramда @username ва https://t.me/abc, telegram.org сайти", "Telegramda @username va https://t.me/abc, telegram.org sayti"},
            {null, "Kod-parol, PIN-kod, IPv6 ni tekshirish", "Код-пароль, PIN-код, IPv6 ни текшириш", "Kod-parol, PIN-kod, IPv6 ni tekşiriş"}, {null, "Soʻnggi oʻyin", "Сўнгги ўйин", "Sönggi öyin"},
            {null, "[Maxfiylik siyosati](https://t.me/privacy#ads) va **@SpamBot**", "[Махфийлик сиёсати](https://t.me/privacy#ads) ва **@SpamBot**", "[Maxfiylik siyosati](https://t.me/privacy#ads) va **@SpamBot**"},
            {null, "Yangi lotin (ş ç ö ğ)", "Янги лотин (ş ç ö ğ)", "Yangi lotin (ş ç ö ğ)"},
            {null, "MTProto proksi, mp3 yoki ogg", "MTProto прокси, mp3 ёки ogg", "MTProto proksi, mp3 yoki ogg"},
            {null, "Googleʼsiz, Telegramʼda va Premiumʼga 'Video' ham, ‘kino’ ham", "Googleʼсиз, Telegramʼда ва Premiumʼга 'Видео' ҳам, ‘кино’ ҳам", "Googleʼsiz, Telegramʼda va Premiumʼga 'Video' ham, ‘kino’ ham"},
            {"formatterGiveawayMonthDayYear", "d-MMMM, yyyy 'yil'", "d-MMMM, yyyy 'йил'", "d-MMMM, yyyy 'yil'"}, {"SendDayAt", "MMM d 'kuni soat' HH:mm 'da yuborish'", "MMM d 'куни соат' HH:mm 'да юбориш'", "MMM d 'kuni soat' HH:mm 'da yuboriş'"}};

    /** A made-up language pack. */
    private static final String[] PACK = {"LanguageName", "Oʻzbekcha", "LanguageNameInEnglish", "Uzbek", "Delete", "Oʻchirish", "ActionAddUser", "un1 un2 ni qoʻshdi", "Members_other", "%1$d kishi",
            "SendTodayAt", "'Bugun' HH:mm 'da yuborish'", "chatFullDate", "d-MMMM, yyyy"};
    /** What it says in each choice: as in the language, Cyrillic, new. */
    private static final String[][] SHOWN = {{"Oʻchirish", "Person 1 Person 2 ni qoʻshdi", "5 kishi", "Bugun 14:05 da yuborish", "25-dekabr, 2025", "payshanba", "Hikoyani koʻrganingiz", "uz", "Oʻzbekiston"},
            {"Ўчириш", "Person 1 Person 2 ни қўшди", "5 киши", "Бугун 14:05 да юбориш", "25-декабр, 2025", "пайшанба", "Ҳикояни кўрганингиз", "uz-Cyrl", "Ўзбекистон"},
            {"Öçiriş", "Person 1 Person 2 ni qöşdi", "5 kişi", "Bugun 14:05 da yuboriş", "25-dekabr, 2025", "payşanba", "Hikoyani körganingiz", "uz", "Oʻzbekiston"}};
    /** Texts of ours without letters, such as names and sizes, are the same in every language. */
    private static final int SAME_IN_ENGLISH = 60;

    private static final long PERSON = 880_000_001L, OTHER = 880_000_005L;

    private static int cases, wrong;

    private UzbekTest() {
    }

    private static void check(String what, Object now, Object wanted) {
        cases++;
        if (wanted.equals(now)) return;
        wrong++;
        Log.i("NekoTest", "FAIL " + what + ": " + now + " | " + wanted);
    }

    private static String result(String what) {
        final String said = (wrong == 0 ? "ok: " : "FAIL ") + what + " wrong " + wrong + " of " + cases;
        cases = wrong = 0;
        return said;
    }

    private static void typed(int alphabet, String[] pairs) {
        UzbekText.typed.set(alphabet);
        for (int i = 0; i < pairs.length; i += 2) {
            final String[] in = pairs[i].split(" "), out = pairs[i + 1].split(" "), now = UzbekText.outgoing(pairs[i]).toString().split(" ");
            for (int k = 0; k < Math.max(in.length, now.length); k++) check(in[Math.min(k, in.length - 1)], k < now.length ? now[k] : "", k < out.length ? out[k] : "");
        }
        UzbekText.typed.set(0);
    }

    /** One command of the test script. */
    public static String run(int account, String what, int n) throws Exception {
        switch (what) {
            case "links": return links();
            case "door": return door(account);
            case "texts": return texts();
            case "send": return send(account);
            case "sent": return sent(account);
            case "pack": return pack(account, n == 1 ? "ru" : "uz");
            case "shown": return shown(account, n);
            case "ours": return ours();
            case "speed": return speed();
            default: return words();
        }
    }

    private static String words() {
        typed(CYRILLIC, TO_CYRILLIC);
        typed(LATIN, TO_LATIN);
        typed(NEW, TO_NEW);
        // there and back
        for (String word : "oʻzbekiston yaʼni maʼno koʻcha yigirma televizor choyxona ustoz eʼlon isʼhoq aksiya politsiya obyekt kompyuter sentabr noyabrda gʻisht yoʻlovchi".split(" ")) {
            check(word + " and back", UzbekText.word(UzbekText.word(word, CYRILLIC), LATIN), word);
        }
        return result("uzbek");
    }

    private static String links() {
        typed(CYRILLIC, KEPT);
        CleanLinks.on.set(true);
        for (int i = 0; i < CLEANED.length; i += 2) check("link", CleanLinks.apply(CLEANED[i]).toString(), CLEANED[i + 1]);
        for (String same : UNTOUCHED) check("left alone " + same, CleanLinks.apply(same) == same, true);
        CleanLinks.on.set(false);
        check("switched off", CleanLinks.apply(CLEANED[0]), CLEANED[0]);
        CleanLinks.on.set(true);
        return result("links");
    }

    /** The door for captions and comments, with the messages that nobody may change. */
    private static String door(int account) {
        UzbekText.typed.set(CYRILLIC);
        final String text = "Salom Akmal https://x.uz/?utm_source=a yo'qmi kod";
        final ArrayList<TLRPC.MessageEntity> styles = new ArrayList<>(Arrays.asList(style(new TLRPC.TL_messageEntityBold(), text, "Salom Akmal https://x.uz/?utm_source=a yo'qmi kod"),
                style(new TLRPC.TL_inputMessageEntityMentionName(), text, "Akmal"), style(new TLRPC.TL_messageEntityUrl(), text, "https://x.uz/?utm_source=a"),
                style(new TLRPC.TL_messageEntityItalic(), text, "mi"), style(new TLRPC.TL_messageEntityCode(), text, "kod"), style(new TLRPC.TL_messageEntityTextUrl(), text, "yo'q")));
        styles.get(5).url = "https://youtu.be/a?si=b";
        final String before = show(text, styles), wanted = "Салом Akmal https://x.uz/ йўқми kod {Bold Салом Akmal https://x.uz/ йўқми kod} {MentionName Akmal} {Url https://x.uz/} {Italic ми} {Code kod} {TextUrl йўқ https://youtu.be/a}";

        final SendMessageParams caption = photo(text, styles);
        Outgoing.message(account, caption);
        check("caption", show(caption.caption, caption.entities), wanted);
        check("the list of an album is not touched", show(text, styles), before);
        Outgoing.message(account, caption);
        check("once", show(caption.caption, caption.entities), wanted);

        final SendMessageParams comment = SendMessageParams.of("yo'q", 1L, null, null, null, true, null, null, null, true, 0, 0, null, false);
        Outgoing.message(account, comment);
        check("comment", comment.message + " " + comment.entities, "йўқ null");

        final SendMessageParams ours = photo(text, styles), bots = photo(text, styles), again = photo(text, styles), copy = photo(text, styles);
        ours.asIs = true;
        bots.params = new HashMap<>();
        bots.params.put("query_id", "1");
        final TLRPC.TL_message message = new TLRPC.TL_message();
        message.message = text;
        message.media = new TLRPC.TL_messageMediaEmpty();
        copy.parentObject = again.retryMessageObject = new MessageObject(account, message, false, false);
        for (SendMessageParams p : new SendMessageParams[]{ours, bots, again, copy}) {
            Outgoing.message(account, p);
            check("not ours", show(p.caption, p.entities), before);
        }

        copy.parentObject = null;
        final MessageObject edited = new MessageObject(account, message, false, false);
        edited.editingMessage = text;
        edited.editingMessageEntities = styles;
        Outgoing.caption(account, edited);
        check("caption of another photo", show(edited.editingMessage.toString(), edited.editingMessageEntities), wanted);
        check("the first list is not touched", show(text, styles), before);

        final TLGen_WebPage_webPage page = new TLGen_WebPage_webPage();
        page.url = "https://youtu.be/a?si=b";
        check("preview", Outgoing.preview(page).url, "https://youtu.be/a");
        UzbekText.typed.set(0);
        return result("door");
    }

    private static SendMessageParams photo(String caption, ArrayList<TLRPC.MessageEntity> styles) {
        return SendMessageParams.of(new TLRPC.TL_photo(), null, 1L, null, null, caption, styles, null, null, true, 0, 0, 0, null, false);
    }

    private static TLRPC.MessageEntity style(TLRPC.MessageEntity style, String text, String part) {
        style.offset = text.indexOf(part);
        style.length = part.length();
        if (style instanceof TLRPC.TL_inputMessageEntityMentionName) ((TLRPC.TL_inputMessageEntityMentionName) style).user_id = new TLGen_InputUser_inputUserSelf();
        return style;
    }

    // region through the sender into the database

    /** A photo with a caption as from the gallery, and a message of somebody else that is copied. */
    private static String send(int account) {
        final CharSequence[] caption = {"salom @user https://x.uz/?utm_source=a **qalin**"};
        final ArrayList<TLRPC.MessageEntity> styles = MediaDataController.getInstance(account).getEntities(caption, true);
        final SendMessagesHelper sender = SendMessagesHelper.getInstance(account);
        sender.sendMessage(SendMessageParams.of((TLRPC.TL_photo) ProtectedTest.photo(771_001).photo, null, PERSON, null, null, caption[0].toString(), styles, null, null, true, 0, 0, 0, null, false));
        sender.sendMessage(SendMessageParams.of("yo'q https://youtu.be/a?si=b", PERSON));

        final List<MessageObject> theirs = new ArrayList<>();
        for (TLRPC.MessageMedia media : new TLRPC.MessageMedia[]{new TLRPC.TL_messageMediaEmpty(), ProtectedTest.photo(771_002)}) {
            final TLRPC.TL_message message = new TLRPC.TL_message();
            message.id = 71 + theirs.size();
            message.date = 1766600000;
            message.dialog_id = PERSON;
            message.peer_id = new TLGen_Peer_peerUser();
            message.peer_id.user_id = PERSON;
            message.from_id = message.peer_id;
            message.message = "salom https://x.uz/?utm_source=a";
            message.media = media;
            theirs.add(new MessageObject(account, message, false, false));
        }
        return "sends " + theirs.size() + " copies, waits " + MessageCopies.of(true, false, true, 0, 0, null, 0, 0).send(account, theirs, OTHER);
    }

    /** What stands in the database, one line for each message. */
    private static String sent(int account) throws Exception {
        final StringBuilder said = new StringBuilder("sent");
        final SQLiteCursor rows = MessagesStorage.getInstance(account).getDatabase().queryFinalized("SELECT data, uid FROM messages_v2 WHERE mid < 0 ORDER BY uid, mid DESC");
        while (rows.next()) {
            final NativeByteBuffer data = rows.byteBufferValue(0);
            final TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
            data.reuse();
            said.append("\n").append(rows.longValue(1) == PERSON ? "mine" : "copy").append(m.media instanceof TLRPC.TL_messageMediaPhoto ? " photo: " : ": ").append(show(m.message, m.entities));
        }
        rows.dispose();
        return said.toString();
    }

    // endregion
    // region the language of the app

    private static String texts() {
        final int before = UzbekScreen.letters.get();
        final Locale uzbek = new Locale("uz"), russian = new Locale("ru");
        for (int choice = 0; choice < 3; choice++) {
            UzbekScreen.letters.set(choice);
            for (String[] one : TEXTS) {
                for (int again = 0; again < 2; again++) check(choice + " " + one[1], UzbekScreen.text(one[0], one[1], uzbek), one[choice + 1]);
                check("in Russian " + one[1], UzbekScreen.text(one[0], one[1], russian) == one[1], true);
            }
            check("nothing", UzbekScreen.text("key", null, uzbek) == null, true);
            check("language", UzbekScreen.locale(uzbek).toLanguageTag(), choice == 1 ? "uz-Cyrl" : "uz");
            check("Russian language", UzbekScreen.dates(russian), russian);
        }
        UzbekScreen.letters.set(2);
        final DateFormatSymbols names = UzbekScreen.dateNames(new DateFormatSymbols(uzbek), UzbekScreen.dates(uzbek));
        check("Thursday", names.getWeekdays()[Calendar.THURSDAY].toLowerCase(Locale.ROOT), "payşanba");
        check("Thursday in Russian", UzbekScreen.dateNames(new DateFormatSymbols(russian), russian).getWeekdays()[Calendar.THURSDAY], "четверг");
        UzbekScreen.letters.set(before);
        return result("texts");
    }

    /** The app gets a language pack with a few texts, as if Telegram had sent it. */
    private static String pack(int account, String language) throws Exception {
        final StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n<string name=\"LanguageCode\">" + language + "</string>\n");
        for (int i = 0; i < PACK.length; i += 2) xml.append("<string name=\"").append(PACK[i]).append("\">").append(PACK[i + 1]).append("</string>\n");
        final File file = new File(ApplicationLoader.applicationContext.getCacheDir(), "pack.xml");
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(xml.append("</resources>").toString().getBytes(StandardCharsets.UTF_8));
        }
        return "pack " + language + " " + LocaleController.getInstance().applyLanguageFile(file, account);
    }

    /** n = the choice that was made before; the app was not started again. */
    private static String shown(int account, int n) throws Exception {
        final LocaleController texts = LocaleController.getInstance();
        final long day = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("2025-12-25 14:05").getTime();
        final TLRPC.TL_messageService added = new TLRPC.TL_messageService();
        added.action = new TLGen_MessageAction_messageActionChatAddUser();
        added.action.users.add(PERSON + 1);
        added.peer_id = new TLGen_Peer_peerChannel();
        added.peer_id.channel_id = 990_003;
        added.from_id = new TLGen_Peer_peerUser();
        added.from_id.user_id = PERSON;
        final String[] now = {getString(R.string.Delete), new MessageObject(account, added, false, false).messageText.toString(), formatPluralString("Members", 5), texts.getFormatterScheduleSend(0).format(day),
                texts.getChatFullDate().format(day), texts.getFormatterWeekLong().format(day).toLowerCase(Locale.ROOT), getString(R.string.NekoGhostStories), Locale.getDefault().toLanguageTag(), new Locale("", "UZ").getDisplayCountry()};
        for (int i = 0; i < now.length; i++) check("choice " + n, now[i], SHOWN[n][i]);
        check("from the server", LocaleController.getServerString("Delete"), SHOWN[n][0]);
        check("not translated yet", getString(R.string.Cancel), "Cancel");
        return result("shown " + n);
    }

    /** What the app brings along in a language; for Uzbek these are only our texts. */
    private static Localization table(Locale locale) {
        final String file = LocalizationUtils.getLocalizationAsset(locale);
        return file == null ? Localization.EMPTY : new Localization.Builder().addResLocalization(ApplicationLoader.applicationContext, file).build();
    }

    /** Each of our texts is in the APK in the language of the app, and that one is shown. */
    private static String ours() throws Exception {
        final Context context = ApplicationLoader.applicationContext;
        final Locale locale = LocaleController.getInstance().getCurrentLocale();
        final String language = locale.getLanguage();
        final Localization translated = table(locale), english = table(Locale.ENGLISH);
        int same = 0, all = 0;
        for (Field text : R.string.class.getFields()) {
            if (!text.getName().startsWith("Neko")) continue;
            final String own = translated.getByResId(context, text.getInt(null)), plain = english.getByResId(context, text.getInt(null));
            all++;
            if (own == null || own.equals(plain)) same++;
            check(text.getName(), getString(text.getInt(null)), own == null ? plain : own);
        }
        check("still in English", same < SAME_IN_ENGLISH ? 0 : same, 0);
        check("the alphabet can be chosen", UzbekScreen.letters.isVisible(), "uz".equals(language));
        check("found with a typed mark", "uz".equals(language) && SettingsRegistry.search("ko'rsatish").isEmpty(), false);
        return result("ours in " + language + ", " + all + " texts");
    }

    /** The first look at many texts in Cyrillic. */
    private static String speed() throws Exception {
        final int before = UzbekScreen.letters.get();
        final Localization uzbek = table(new Locale("uz"));
        final List<String> texts = new ArrayList<>();
        for (Field text : R.string.class.getFields()) if (text.getName().startsWith("Neko") && texts.size() < 500) texts.add(uzbek.getByResId(ApplicationLoader.applicationContext, text.getInt(null)) + " ");
        UzbekScreen.letters.set(1);
        final long start = System.nanoTime();
        for (String text : texts) UzbekScreen.text(null, text, new Locale("uz"));
        final long first = System.nanoTime();
        for (String text : texts) UzbekScreen.text(null, text, new Locale("uz"));
        final long again = System.nanoTime();
        UzbekScreen.letters.set(before);
        return texts.size() + " texts: the first time " + (first - start) / 1_000_000 + " ms, then " + (again - first) / 1_000 + " us";
    }

    // endregion

    /** A text, and what each of its styles stands on. */
    private static String show(String text, ArrayList<TLRPC.MessageEntity> styles) {
        final StringBuilder said = new StringBuilder(text);
        for (TLRPC.MessageEntity one : styles) {
            said.append(" {").append(one.getClass().getSimpleName().replaceAll("TL_(input)?[mM]essageEntity", "")).append(' ').append(text, one.offset, one.offset + one.length);
            if (one instanceof TLRPC.TL_messageEntityTextUrl) said.append(' ').append(one.url);
            said.append('}');
        }
        return said.toString();
    }
}
