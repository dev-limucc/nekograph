package org.nekograph.feature.links;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Names that fakes borrow from the services people here use, and the addresses of the real ones. Nothing is looked up. */
public final class KnownNames {

    private enum Rule {
        /** Anywhere: no other word has these letters. */
        INSIDE,
        /** A word of its own, for payment is not Payme. */
        WORD,
        /** An everyday word too, so every other word has to fit it: "click pay", but not "auto click". */
        ALONE
    }

    private static final Pattern MARK = Pattern.compile("[`´ʻʼ‘’′]"), MARKS_AROUND = Pattern.compile("^'+|'+$");
    private static final Pattern GAP = Pattern.compile("[^\\p{L}']+"), GAP_OR_HUMP = Pattern.compile("[^\\p{L}']+|(?<=\\p{Ll})(?=\\p{Lu})|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})");
    private static final Pattern NOT_IN_WORD = Pattern.compile("[^\\p{L}\\p{N}\\p{M}]+"), ACCENT = Pattern.compile("\\p{Mn}+");
    private static final Pattern GOVERNMENT = Pattern.compile("(.+\\.)?gov(\\.[a-z]{2})?");

    /** Letters of other alphabets and digits, and under each the Latin letter it is read as; i and l are one. */
    private static final String STRANGE = "аеорсухіјѕһԁԛԝӏкмт" + "οαρνκιτυχε" + "ıłøđɡɑi" + "0134579";
    private static final String FAMILIAR = "aeopcyxljshdqwlkmt" + "oapvkltuxe" + "llodgal" + "oleastg";

    private static final Name[] ALL = {
            new Name("Telegram", Rule.INSIDE, "telegram teleqram телеграм", "telegram.org t.me telegram.me telegram.dog telegra.ph legra.ph graph.org telesco.pe fragment.com tdesktop.com telegram-cdn.org cdn-telegram.org"
                    // other sites with an honest right to the word
                    + " python-telegram-bot.org go-telegram-bot-api.dev telegram-bot-sdk.com telegrambots.github.io telegram.com telegram.hr thetelegram.com star-telegram.com presstelegram.com"),
            new Name("WhatsApp", Rule.INSIDE, "whatsapp ватсап вотсап вацап", "whatsapp.com whatsapp.net wa.me whatsappbrand.com whatsappbusiness.com"),
            new Name("Instagram", Rule.INSIDE, "instagram инстаграм", "instagram.com cdninstagram.com fbcdn.net ig.me instagr.am kkinstagram.com ddinstagram.com vxinstagram.com"),
            new Name("Click", Rule.ALONE, "click клик", "click.uz"),
            new Name("Payme", Rule.WORD, "payme пейми", "payme.uz paycom.uz payme.hsbc.com.hk"),
            new Name("Uzum", Rule.WORD, "uzum узум uzumbank uzummarket uzumnasiya uzumtezkor", "uzum.uz uzum.com uzumbank.uz uzummarket.uz uzumnasiya.uz uzumtezkor.uz uzumavto.uz"),
            new Name("Paynet", Rule.WORD, "paynet пайнет", "paynet.uz"),
            new Name("Humo", Rule.WORD, "humo хумо humocard", "humocard.uz humo.uz humo.tj humo.be"),
            new Name("Uzcard", Rule.WORD, "uzcard узкард", "uzcard.uz"),
            new Name("Soliq", Rule.WORD, "soliq солиқ mysoliq", "soliq.uz"),
            new Name("my.gov.uz", Rule.WORD, "mygov my-gov", "gov.uz egov.uz mygov.in mygov.scot"),
            new Name("Kapitalbank", Rule.WORD, "kapitalbank kapital-bank", "kapitalbank.uz kapitalbank.az"),
            new Name("Hamkorbank", Rule.WORD, "hamkorbank hamkor-bank", "hamkorbank.uz"),
            new Name("Agrobank", Rule.WORD, "agrobank agro-bank", "agrobank.uz"),
            new Name("Anorbank", Rule.WORD, "anorbank anor-bank", "anorbank.uz"),
            new Name("Xalq banki", Rule.WORD, "xalqbank xalqbanki xalq-bank xalq-banki", "xb.uz"),
            new Name("Asakabank", Rule.WORD, "asakabank asaka-bank", "asakabank.uz"),
            new Name("Aloqabank", Rule.WORD, "aloqabank aloqa-bank", "aloqabank.uz"),
            new Name("Ipak Yo'li", Rule.WORD, "ipakyuli ipakyoli ipakyulibank ipak-yuli ipak-yoli ipak-yo'li", "ipakyulibank.uz"),
            new Name("Ipoteka-bank", Rule.WORD, "ipotekabank ipoteka-bank", "ipotekabank.uz"),
            new Name("TBC Bank", Rule.WORD, "tbcbank tbc-bank", "tbcbank.uz tbcbank.ge"),
            new Name("Infinbank", Rule.WORD, "infinbank infin-bank", "infinbank.com infinbank.uz"),
            new Name("Davr Bank", Rule.WORD, "davrbank davr-bank", "davrbank.uz"),
            new Name("Turonbank", Rule.WORD, "turonbank turon-bank", "turonbank.uz"),
    };

    /** What is put beside a name, also without a gap: clickuz, paymebonus. */
    private static final Set<String> COMPANIONS = set("uz uzb uzbekistan my pay app ilova new yangi official rasmiy bonus sovga sovg'a sovgalar sovg'alar gift yutuq mukofot aksiya karta kredit qarz pul pullar cashback keshbek premium evolution"
            + " tolov to'lov tolovlar to'lovlar tolash to'lash otkazma o'tkazma chek cheki kvitansiya yordam support xizmat kabinet kirish login versiya version yangilanish yangilash update");
    /** Says nothing in the name of a package. */
    private static final Set<String> PACKAGE = set("com org net android apk");

    /** Bait in Latin letters, as beginnings of words: gifts, prizes, sales, fines. */
    public static final String LURE = "sovg'|sovga|sovrin|tuhfa|tuxfa|yutu[qg]|aksiya|jarima|shtraf|lotere|lotter|giveaway|airdrop";
    /** Bait that honest people use more often: debtors, summons, rulings, parcels, invitations, congratulations, cards, gifts. */
    public static final String LURE_TOO = "qarzdor|chaqiruv|povestk|qaror(?!g)|postanovl|posilk|taklifnoma|tabri[kg]|otkritk|podar[oi]";

    private KnownNames() {
    }

    public static Set<String> set(String words) {
        return new HashSet<>(Arrays.asList(words.split(" ")));
    }

    private static final class Name {
        final String shown;
        final Rule rule;
        /** A dash parts two words. */
        final String[] spellings;
        /** The spellings as a quick look takes them. */
        final String[] looks;
        final String[] hosts;

        Name(String shown, Rule rule, String spellings, String hosts) {
            this.shown = shown;
            this.rule = rule;
            this.spellings = spellings.split(" ");
            this.looks = new String[this.spellings.length];
            for (int i = 0; i < looks.length; i++) looks[i] = seen(this.spellings[i]);
            this.hosts = hosts.split(" ");
        }

        boolean isIn(List<String> words) {
            for (String spelling : spellings) {
                if (rule == Rule.INSIDE ? String.join("", words).contains(spelling) : rule == Rule.ALONE ? isAlone(words, spelling) : isWord(words, spelling)) return true;
            }
            return false;
        }

        /** @param seen the word as a quick look takes it */
        boolean isImitated(String word, String seen) {
            for (int i = 0; i < looks.length; i++) {
                if (!word.contains(spellings[i]) && (rule == Rule.INSIDE ? seen.contains(looks[i]) : seen.equals(looks[i]))) return true;
            }
            return false;
        }

        private static boolean isWord(List<String> words, String spelling) {
            for (String word : words) if (word.equals(spelling) || isGlued(word, spelling)) return true;
            return (" " + String.join(" ", words) + " ").contains(" " + spelling.replace('-', ' ') + " ");
        }

        private static boolean isAlone(List<String> words, String spelling) {
            boolean found = false;
            for (String word : words) {
                if (word.equals(spelling) || isGlued(word, spelling)) found = true;
                else if (!COMPANIONS.contains(word)) return false;
            }
            return found;
        }

        private static boolean isGlued(String word, String spelling) {
            return word.startsWith(spelling) && COMPANIONS.contains(word.substring(spelling.length()))
                    || word.endsWith(spelling) && COMPANIONS.contains(word.substring(0, word.length() - spelling.length()));
        }
    }

    /** The words of a name in small letters; digits and signs part them, an apostrophe is a letter. */
    public static List<String> words(String text) {
        return words(text, GAP_OR_HUMP);
    }

    private static List<String> words(String text, Pattern gap) {
        final List<String> words = new ArrayList<>();
        for (String part : gap.split(Normalizer.normalize(MARK.matcher(text).replaceAll("'"), Normalizer.Form.NFKC))) {
            final String word = MARKS_AROUND.matcher(part).replaceAll("");
            if (!word.isEmpty()) words.add(word.toLowerCase(Locale.ROOT));
        }
        return words;
    }

    /** The name that a file, an app or a package uses, also with strange letters, or null. */
    public static String in(String text) {
        final List<String> whole = words(text, GAP), parts = words(text);
        whole.removeAll(PACKAGE);
        parts.removeAll(PACKAGE);
        for (Name name : ALL) if (name.isIn(whole) || name.isIn(parts)) return name.shown;
        return imitated(text);
    }

    /** The name that a text only seems to have: te1egram, or payme in Cyrillic letters. */
    static String imitated(String text) {
        for (String word : NOT_IN_WORD.split(text.toLowerCase(Locale.ROOT))) {
            final String seen = seen(word);
            for (Name name : ALL) if (name.isImitated(word, seen)) return name.shown;
        }
        return null;
    }

    /** A word as a quick look takes it. */
    private static String seen(String word) {
        final StringBuilder seen = new StringBuilder();
        for (char c : ACCENT.matcher(Normalizer.normalize(word, Normalizer.Form.NFKD)).replaceAll("").toLowerCase(Locale.ROOT).toCharArray()) {
            final int at = STRANGE.indexOf(c);
            seen.append(at < 0 ? c : FAMILIAR.charAt(at));
        }
        return seen.toString().replace("rn", "m").replace("vv", "w");
    }

    /** Whether an address belongs to one of them. */
    static boolean isReal(String host) {
        if (GOVERNMENT.matcher(host).matches()) return true;
        for (Name name : ALL) for (String real : name.hosts) if (host.equals(real) || host.endsWith("." + real)) return true;
        return false;
    }

    /** The name that an address uses which is not {@link #isReal real}, or null. */
    static String inHost(String host) {
        final String site = host.substring(0, Math.max(0, host.lastIndexOf('.'))), parts = "." + site.replace('-', '.') + ".";
        final List<String> words = words(site, GAP);
        for (Name name : ALL) {
            // click.uz.example.com, t.me-gift.com; not for .com and .org, which stand before a country too
            for (String real : name.hosts) if (real.charAt(real.length() - 3) == '.' && parts.contains("." + real + ".")) return name.shown;
            if (name.rule != Rule.ALONE ? name.isIn(words) : isInLabel(name, host, site)) return name.shown;
        }
        return null;
    }

    /** An everyday word is a name only together with something, or under the top domain of the real one; click.example.com counts clicks. */
    private static boolean isInLabel(Name name, String host, String site) {
        for (String label : site.split("\\.")) {
            if (!Arrays.asList(name.spellings).contains(label) && name.isIn(words(label, GAP))) return true;
        }
        for (String spelling : name.spellings) if (host.matches("(.+\\.)?" + spelling + "\\.(com|co|net|org)\\.uz")) return true;
        return false;
    }
}
