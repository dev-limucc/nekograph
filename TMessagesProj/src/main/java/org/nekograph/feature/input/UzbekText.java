package org.nekograph.feature.input;

import static org.telegram.messenger.LocaleController.getString;

import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import org.nekograph.core.RichText;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Clip;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LinkifyPort;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.BitSet;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uzbek in Cyrillic, in Latin and in the new Latin (ş ç ö ğ), changed on the phone. */
public final class UzbekText {

    static final int CYRILLIC = 1, LATIN = 2, NEW = 3;

    public static final Setting typed = Setting.pick("uzbek_typed", R.string.NekoUzbekTyped, 0, R.string.NekoUzbekAsTyped, R.string.NekoUzbekCyrillic, R.string.NekoUzbekLatin, R.string.NekoUzbekNew).aside()
            .info(R.string.NekoUzbekTypedInfo).keywords("alphabet cyrillic latin lotin kirill alifbo o'zbek");

    private static final String MARK = "['`´ʻʼ‘’]";
    /** ʻ and ʼ count as letters, but no word begins with one: Googleʼsiz. */
    static final String WORD = "(?![ʻʼ])\\p{L}+(?:" + MARK + "+\\p{L}+)*(?:(?<=[oOgG])" + MARK + ")?";
    private static final String ALONE = "(?<![\\p{L}\\p{N}])", ENDS = "(?![\\p{L}\\p{N}])", FILE = "\\p{L}\\p{N}_.'`´‘’\\-";
    /** What stays as it is; the first that fits is taken. */
    private static final String KEPT = String.join("|",
            // code, addresses, names, and tags and commands at the start of a word or in quotes, but not (kVt)/yil
            RichText.TYPED_CODE, "(?<![^\\s(\\[])(?:[^\\s(\\[]*(?:://|@)\\S*|[/#$]\\S+)",
            "(?<![\\p{L}\\p{N}/#$])(?:[#$]|(?<![)\\]\\}%°€₽.!?,»”’]|[\\p{L}\\p{N}.!?][\"'`´*_~])/)[\\p{L}\\p{N}_]+(?:(?:[/#$]|" + MARK + ")[\\p{L}\\p{N}_]+)*",
            // files, also with an ending behind them; C:\Users\Ali, localhost:8080/a
            "(?<![" + FILE + "])[" + FILE + "]+\\.(?i:jpe?g|png|gif|webp|hei[cf]|bmp|tiff?|svg|psd|cdr|mp[34]|m4[av]|mov|mkv|avi|webm|3gp|wav|ogg|flac|opus|pdf|docx?|xls[xm]?|pptx?|txt|rtf|csv|json|xml|html?|epub|fb2|djvu"
                    + "|zip|rar|7z|apk[sm]?|xapk|exe|msi|bat|log|torrent|dwg|dxf|rvt|stl|glb|blend)(?=(?:lar)?(?:ni|ning|ga|da|dan|dagi|mi)?" + ENDS + ")",
            ALONE + "(?:[A-Za-z]:\\\\|localhost[:/])\\S*",
            // wallets, the numbers of passports and cars
            "(?<![\\p{L}\\p{N}_+/=:\\-])[A-Za-z0-9_+/\\-]{48}(?![A-Za-z0-9_+/=:\\-])", ALONE + "(?:[A-Z]{2}[ №\\-]{1,3}\\d{7}|\\d{2} ?[A-Z] ?\\d{3} ?[A-Z]{2})" + ENDS,
            // A4 and mp3, 5G and 1080p, 60 Hz, Wi-Fi, XXI, I and XL, but V. Karimov is a name and 9-V a class of a school
            ALONE + "(?:[\\p{L}\\p{N}]*\\p{L}\\d[\\p{L}\\p{N}]*|\\d+(?:[DGKVpx]|FA|fps|[KMGT]B)" + ENDS + ")", "(?<!\\p{L})(?:[kMG]?Hz(?!\\p{L})|(?i:wi[\\-‑]?fi))",
            ALONE + "(?:(?<!\\d-)[IVX](?!\\.)|(?=[IVX]{2})X{0,3}(?:IX|IV|V?I{0,3})|X{1,3}[LS])(?!" + MARK + "?[\\p{L}\\p{N}])");
    /** The group is a word. */
    private static final Pattern PARTS = Pattern.compile(KEPT + "|(" + WORD + ")");
    /** Words that end in gʻ, also in quotes: bogʻ, togʻ, ulugʻ, mablagʻ. */
    private static final Pattern LETTER_AT_END = Pattern.compile("(?:[bsty]og|ulug|[ou]rug|mablag|^jag)$", Pattern.CASE_INSENSITIVE);
    /** Words that never do, nor in oʻ: behind video, keling and blog it is a quote, behind obro and ohho a letter. */
    private static final Pattern QUOTE_AT_END = Pattern.compile("(?:[a-z]{3}(?<!obr|h)o|[ae]g|(?<!do)ng|[gl]og)$", Pattern.CASE_INSENSITIVE);
    /** Telegram knows only the endings of its list; with a path every site is meant. */
    private static final Pattern SITE_WITH_PATH = Pattern.compile("(?<![a-z0-9_\\-])(?:[a-z0-9_\\-]+\\.){1,9}[a-z]{2,}/\\S*", Pattern.CASE_INSENSITIVE);
    /** Without a path no address is longer, and with the pattern of Telegram a token of a thousand signs takes seconds. */
    private static final Pattern SHORT = Pattern.compile("(?<!\\S)\\S{1,300}(?!\\S)");
    /** Behind Keldi.so in Keldi.so'ng: a word went on, it was no address. */
    private static final Pattern WORD_GOES_ON = Pattern.compile(MARK + "\\p{L}");
    /** Uzbek has no w, no c without h and no capital inside a word, but for units like kVt and kPa, OʻzR and SamDU, MChJ and YaTT. */
    private static final Pattern FOREIGN = Pattern.compile("[wW]|[cC](?![hH])|\\p{Ll}(?!DT?U|Om)\\p{Lu}(?<!^k[VPJN]|^[oO]" + MARK + "z\\p{Lu}|[CS]h\\p{Lu}|Y[aou]\\p{Lu})");
    private static final Pattern CYRILLIC_LETTER = Pattern.compile("[\\u0400-\\u04ff]");

    private static final String LATIN_LETTERS = "abdefghijklmnopqrstuvxyz", CYRILLIC_LETTERS = "абдефгҳижклмнопқрстувхйз";
    private static final String VOWELS = "аеёиоуўэюяы", CONSONANTS = "бвгғджзйкқлмнпрстфхҳцчшщ";

    /**
     * What stands there, what it becomes, and the letters it must follow; ^ is the start of the word, $ its end. The first that fits is taken.
     * Loanwords are spelled as in the dictionary: a word that ends in ь loses it before an ending.
     */
    private static final String[][] TO_CYRILLIC = {
            {"obyekt", "объект", "^"}, {"subyekt", "субъект", "^"}, {"syezd", "съезд", "^"}, {"kompyuter", "компьютер", "^"}, {"intervyu", "интервью", "^"},
            {"litsenziya", "лицензия", "^"}, {"litsey", "лицей", "^"}, {"konsert", "концерт", "^"}, {"konsep", "концеп", "^"}, {"sement", "цемент", "^"}, {"sentner", "центнер", "^"},
            {"sex", "цех", "^"}, {"sikl", "цикл", "^"}, {"sirka", "сирка", "^"}, {"sirk", "цирк", "^"}, {"sitata", "цитата", "^"}, {"silindr", "цилиндр", "^"}, {"siviliz", "цивилиз", "^"},
            {"protse", "проце", "^"}, {"retse", "реце", "^"}, {"ofitser", "офицер", "^"}, {"meditsina", "медицина", "^"}, {"vaksina", "вакцина", "^"}, {"aksent", "акцент", "^"},
            {"fransiya", "франция", "^"}, {"fransuz", "француз", "^"}, {"potensial", "потенциал", "^"}, {"provinsiya", "провинция", "^"},
            {"yanvar$", "январь", "^"}, {"fevral$", "февраль", "^"}, {"aprel$", "апрель", "^"}, {"iyun$", "июнь", "^"}, {"iyul$", "июль", "^"}, {"sentabr$", "сентябрь", "^"},
            {"oktabr$", "октябрь", "^"}, {"noyabr$", "ноябрь", "^"}, {"dekabr$", "декабрь", "^"}, {"sentabr", "сентябр", "^"}, {"oktabr", "октябр", "^"},
            {"parol$", "пароль", "^"}, {"profil$", "профиль", "^"}, {"model$", "модель", "^"}, {"panel$", "панель", "^"}, {"piksel$", "пиксель", "^"}, {"ult", "ульт", "^"},
            {"albom", "альбом", "^"}, {"filtr", "фильтр", "^"}, {"film", "фильм", "^"}, {"anneksiya", "аннексия", "^"}, {"refleksiya", "рефлексия", "^"}, {"biopsiya", "биопсия", "^"},
            {"epilepsiya", "эпилепсия", "^"}, {"pensiya", "пенсия", "^"}, {"inersiya", "инерция", "^"}, {"porsiya", "порция"}, {"ensiya", "енция"}, {"tansiya", "танция"},
            {"tsiya", "ция"}, {"tsion", "цион"}, {"siya", "ция", "kp"}, {"tsiyent", "циент"}, {"tsient", "циент"}, {"sotsial", "социал", "^"},
            {"s'h", "сҳ"}, {"yo'", "йў"}, {"o'", "ў"}, {"g'", "ғ"}, {"sh", "ш"}, {"ch", "ч"}, {"yo", "ё"}, {"yu", "ю"}, {"ya", "я"},
            {"ye", "ье", "bdfghjklmnpqrstvxz"}, {"ye", "е"}, {"e", "э", "^aeou"}, {"'", "ъ"}};
    private static final String[][] TO_LATIN = {
            {"сентябр", "sentabr", "^"}, {"октябр", "oktabr", "^"}, {"ъе", "ye", CONSONANTS}, {"ъё", "yo", CONSONANTS}, {"ъю", "yu", CONSONANTS}, {"ъя", "ya", CONSONANTS},
            {"сҳ", "sʼh"}, {"ў", "oʻ"}, {"ғ", "gʻ"}, {"ш", "sh"}, {"щ", "sh"}, {"ч", "ch"}, {"ё", "yo"}, {"ю", "yu"}, {"я", "ya"},
            {"е", "ye", "^ъь" + VOWELS}, {"э", "e"}, {"ы", "i"}, {"ц", "ts", VOWELS}, {"ц", "s"}, {"ъ", "ʼ"}, {"ь", ""}};
    private static final String[][] FROM_NEW = {{"ş", "sh"}, {"ç", "ch"}, {"ö", "oʻ"}, {"ğ", "gʻ"}};
    private static final String[][] TO_NEW = {{"s'h", "sh"}, {"sh", "ş"}, {"ch", "ç"}, {"o'", "ö"}, {"g'", "ğ"}};

    private UzbekText() {
    }

    public static CharSequence outgoing(CharSequence text) {
        return typed.get() == 0 || TextUtils.isEmpty(text) ? text : convert(text, typed.get());
    }

    /** A message in the other alphabet. */
    public static void show(BaseFragment page, CharSequence text) {
        final CharSequence other = convert(text, isCyrillic(text) ? LATIN : CYRILLIC);
        page.showDialog(Ask.piece(page.getParentActivity(), page.getResourceProvider(), getString(R.string.NekoUzbekOther), other, piece -> Clip.text(page, piece)).create());
    }

    /** When something goes wrong, the text goes out as it was typed. */
    private static CharSequence convert(CharSequence text, int to) {
        try {
            final String before = text.toString();
            final SpannableStringBuilder result = new SpannableStringBuilder(text);
            final BitSet links = links(before);
            final Matcher parts = PARTS.matcher(before);
            while (parts.find()) {
                if (parts.group(1) == null || links.get(parts.start())) continue;
                final int moved = result.length() - before.length(), start = parts.start() + moved, end = end(before, parts.start(), parts.end()) + moved;
                if (!RichText.isFixed(result, start, end)) rewrite(result, start, end, to);
            }
            return result;
        } catch (RuntimeException | StackOverflowError e) {
            FileLog.e(e);
            return text;
        }
    }

    /** Where a word really ends: the last mark is a part of bogʻ and yoʻ, but closes the quotation in 'video' and in ‘Menga keling’. */
    static int end(String text, int start, int end) {
        // ʻ and ‘ never close one
        if ("'`´ʼ’".indexOf(text.charAt(end - 1)) < 0) return end;
        final String word = text.substring(start, end - 1);
        final boolean quoted = start > 0 && isMark(text.charAt(start - 1)) && (end == text.length() || !isMark(text.charAt(end)));
        return !LETTER_AT_END.matcher(word).find() && (quoted || QUOTE_AT_END.matcher(word).find()) ? end - 1 : end;
    }

    private static boolean isMark(char c) {
        return MARK.indexOf(c, 1) > 0 && c != ']';
    }

    /** The letters of the text that belong to a web address. */
    private static BitSet links(String text) {
        final BitSet links = new BitSet();
        if (text.indexOf('.') < 0) return links;
        links(SITE_WITH_PATH.matcher(text), text, links);
        if (LinkifyPort.WEB_URL == null) return links;
        final Matcher link = LinkifyPort.WEB_URL.matcher(text), piece = SHORT.matcher(text);
        while (piece.find()) links(link.region(piece.start(), piece.end()), text, links);
        return links;
    }

    private static void links(Matcher link, String text, BitSet links) {
        while (link.find()) {
            if (!WORD_GOES_ON.matcher(text).region(link.end(), text.length()).lookingAt()) links.set(link.start(), link.end());
        }
    }

    private static boolean isCyrillic(CharSequence text) {
        return CYRILLIC_LETTER.matcher(text).find();
    }

    /** One word without styles. */
    static String word(String word, int to) {
        final SpannableStringBuilder result = new SpannableStringBuilder(word);
        rewrite(result, 0, word.length(), to);
        return result.toString();
    }

    private static void rewrite(SpannableStringBuilder text, int start, int end, int to) {
        final CharSequence word = text.subSequence(start, end);
        final boolean cyrillic = isCyrillic(word);
        if (cyrillic ? to == CYRILLIC : FOREIGN.matcher(word).find()) return;
        final int latinEnd = cyrillic ? replace(text, start, end, TO_LATIN, CYRILLIC_LETTERS, LATIN_LETTERS) : replace(text, start, end, FROM_NEW, "", "");
        if (to == NEW) replace(text, start, latinEnd, TO_NEW, "", "");
        else if (to == CYRILLIC) replace(text, start, latinEnd, TO_CYRILLIC, LATIN_LETTERS, CYRILLIC_LETTERS);
    }

    /** Letter by letter, so a style that covers a part of the word stays on that part. Returns where the word ends then. */
    private static int replace(SpannableStringBuilder text, int start, int end, String[][] rules, String from, String to) {
        final String word = TextUtils.substring(text, start, end), low = low(word) + '$';
        final boolean loud = word.length() > 1 && word.equals(word.toUpperCase(Locale.ROOT));
        int at = start;
        for (int i = 0, taken; i < word.length(); i += taken) {
            String now = null;
            taken = 1;
            for (String[] rule : rules) {
                if (!low.startsWith(rule[0], i) || rule.length > 2 && rule[2].indexOf(i == 0 ? '^' : low.charAt(i - 1)) < 0) continue;
                now = rule[1];
                taken = Math.min(rule[0].length(), word.length() - i);
                break;
            }
            if (now == null) {
                final int letter = from.indexOf(low.charAt(i));
                now = letter < 0 ? word.substring(i, i + 1) : to.substring(letter, letter + 1);
            }
            if ((Character.isUpperCase(word.charAt(i)) || loud && now.equals("ъ")) && !now.isEmpty()) now = loud ? now.toUpperCase(Locale.ROOT) : Character.toUpperCase(now.charAt(0)) + now.substring(1);
            if (!word.startsWith(now, i) || now.length() != taken) text.replace(at, at + taken, now);
            at += now.length();
        }
        return at;
    }

    /** Small letters; every mark as '. */
    private static String low(String word) {
        final char[] letters = word.toCharArray();
        for (int i = 0; i < letters.length; i++) letters[i] = Character.isLetter(letters[i]) && letters[i] != 'ʻ' && letters[i] != 'ʼ' ? Character.toLowerCase(letters[i]) : '\'';
        return new String(letters);
    }
}
