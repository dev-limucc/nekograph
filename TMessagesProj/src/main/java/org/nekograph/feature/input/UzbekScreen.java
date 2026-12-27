package org.nekograph.feature.input;

import org.nekograph.core.Setting;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;

import java.text.DateFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The app in Uzbek Cyrillic or in the new Latin, made on the phone from its Uzbek translation. */
public final class UzbekScreen {

    private static final int[] LETTERS = {0, UzbekText.CYRILLIC, UzbekText.NEW};

    public static final Setting letters = Setting.pick("uzbek_interface", R.string.NekoUzbekScreen, 0, R.string.NekoUzbekAsLanguage, R.string.NekoUzbekCyrillic, R.string.NekoUzbekNew).aside()
            .info(R.string.NekoUzbekScreenInfo).when(() -> isUzbek(LocaleController.getInstance().getCurrentLocale())).onChange(UzbekScreen::reload)
            .keywords("alphabet language interface cyrillic latin lotin kirill alifbo o'zbek");

    /** Android knows the names of days, months and countries in Cyrillic, but not in the new Latin. */
    private static final Locale IN_CYRILLIC = Locale.forLanguageTag("uz-Cyrl"), IN_NEW = new Locale("uz", "", "YANGI");

    /** Names keep their letters, an Uzbek ending behind them does not. */
    private static final String NAMES = "Telegram|Telegraph|Nekograph|Premium|Stars|Fragment|Passport|Business|Desktop|Android|Google Play|Google|App Store|Apple|Chrome|Instagram|Reddit|Hangouts|Material (?:You|iOS)|Instant View"
            + "|Bluetooth|Wi-Fi|MTProto|MTProxy|RNNoise|mp3|ogg|Face ID|Touch ID|Enter|Bing|Yahoo|Brave|Claude|Anthropic|Opus|Sonnet|Haiku|[Ee]-?mail|reserved|igsh|utm_source|ş ç ö ğ|[RX](?!\\p{L})"
            + "|(?:AI|API|APK|DC|FAQ|FPS|GIF|GPS|HD|HTTPS?|ID|IP(?:v\\d)?|JSON|LED|NFT|PDF|PIN|QR|RTMP|SD|SIM|SMS|SOCKS|TON|URL|USB|USD|VPN)(?!\\p{Lu})";
    /** The group is a word. All before it stays: the marks of String.format and of service messages (un1), tags, addresses and names. */
    private static final Pattern PARTS = Pattern.compile("%(?:\\d+\\$)?[\\-+#0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]|(?<!\\p{L})un\\d|<[^<>]*>|\\{[^\\{\\}]*\\}|[^\\s(\\[]*(?:://|@)\\S*|(?:[A-Za-z0-9_\\-]+\\.)+[a-z]{2,}(?:/\\S*)?"
            + "|(?<!\\p{L})(?:" + NAMES + ")|(" + UzbekText.WORD + ")");
    private static final Pattern DATE_KEYS = Pattern.compile("formatter.*|formatDateSchedule.*|chat(?:Full)?Date.*|(?:Send|Remind|Starts?|StartShort|Publish)(?:Today|Day|DayYear)At");

    /** What was asked for already, for each choice. */
    private static final List<Map<String, String>> SHOWN = List.of(new ConcurrentHashMap<>(), new ConcurrentHashMap<>());

    private UzbekScreen() {
    }

    private static boolean isUzbek(Locale locale) {
        return locale != null && "uz".equals(locale.getLanguage());
    }

    private static int alphabet(Locale locale) {
        return isUzbek(locale) ? LETTERS[letters.get()] : 0;
    }

    public static boolean isChosen(Locale locale) {
        return alphabet(locale) != 0;
    }

    /** A text of the Uzbek translation. */
    public static String text(String key, String text, Locale locale) {
        final int choice = letters.get();
        if (choice == 0 || text == null || !isUzbek(locale)) return text;
        final Map<String, String> shown = SHOWN.get(choice - 1);
        String now = shown.get(text);
        if (now != null) return now;
        if (key != null && DATE_KEYS.matcher(key).matches()) return pattern(text, LETTERS[choice]);
        shown.put(text, now = change(text, LETTERS[choice]));
        return now;
    }

    /** In a date pattern only what stands between ' is text. */
    private static String pattern(String text, int to) {
        final String[] parts = text.split("'", -1);
        for (int i = 1; i < parts.length; i += 2) parts[i] = change(parts[i], to);
        return String.join("'", parts);
    }

    private static String change(String text, int to) {
        final StringBuilder result = new StringBuilder(text.length() + 8);
        int done = 0;
        for (Matcher parts = PARTS.matcher(text); parts.find(); ) {
            if (parts.group(1) == null) continue;
            final int end = UzbekText.end(text, parts.start(), parts.end());
            result.append(text, done, parts.start()).append(UzbekText.word(text.substring(parts.start(), end), to));
            done = end;
        }
        return result.append(text, done, text.length()).toString();
    }

    /** The language for names that Android knows: days, months, countries. */
    public static Locale locale(Locale locale) {
        return alphabet(locale) == UzbekText.CYRILLIC ? IN_CYRILLIC : locale;
    }

    /** Telegram keeps the formats of each language, so the new Latin is one of its own. */
    public static Locale dates(Locale locale) {
        return alphabet(locale) == UzbekText.NEW ? IN_NEW : locale(locale);
    }

    public static DateFormatSymbols dateNames(DateFormatSymbols names, Locale locale) {
        if (!IN_NEW.equals(locale)) return names;
        names.setMonths(renamed(names.getMonths()));
        names.setShortMonths(renamed(names.getShortMonths()));
        names.setWeekdays(renamed(names.getWeekdays()));
        names.setShortWeekdays(renamed(names.getShortWeekdays()));
        return names;
    }

    private static String[] renamed(String[] names) {
        for (int i = 0; i < names.length; i++) names[i] = change(names[i], UzbekText.NEW);
        return names;
    }

    /** As after another language was chosen. */
    private static void reload() {
        AndroidUtilities.runOnUIThread(() -> {
            final LocaleController texts = LocaleController.getInstance();
            if (!isUzbek(texts.getCurrentLocale())) return;
            Locale.setDefault(texts.getCurrentLocale());
            texts.recreateFormatters();
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface);
        });
    }
}
