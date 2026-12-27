package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;

import org.nekograph.core.Setting;
import org.nekograph.core.Texts;
import org.nekograph.feature.files.AppName;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LinkifyPort;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.LaunchActivity;

import java.net.IDN;
import java.text.Normalizer;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Asks before a link that looks like a trap. Only the address is read, nothing is looked up. */
public final class LinkCheck {

    public static final Setting on = Setting.toggle("link_check", R.string.NekoLinkCheck, true).info(R.string.NekoLinkCheckInfo).keywords("phishing fake scam virus");

    enum Reason { APP, DISGUISE, NUMBER, NAME, BAIT }

    private static final int LENGTH = 120;
    /** All that stands before the path. */
    private static final Pattern START = Pattern.compile("(?:[^:/?#]+:)?/*[^/?#]*");

    /** A Latin letter beside a Greek, Cyrillic or Armenian one. */
    private static final Pattern MIXED = Pattern.compile("[a-z\\u00df-\\u024f][\\u0370-\\u058f]|[\\u0370-\\u058f][a-z\\u00df-\\u024f]");
    /** A word of Cyrillic letters that all have a Latin twin, under a Latin top domain: apple.com can be written so. */
    private static final Pattern TWINS = Pattern.compile("(?:^|\\.)[\\u0430\\u0435\\u043e\\u0440\\u0441\\u0443\\u0445\\u0455\\u0456\\u0458\\u04bb\\u04cf\\u0501\\u051b\\u051d]{3,}\\.(?:.+\\.)?[a-z]+$");
    private static final Pattern UNSEEN = Pattern.compile("[\\p{Cc}\\p{Cf}]+"), DOTS = Pattern.compile("\\.+$");

    /** All ways to write one that a browser takes: 185.1.2.3, 0xb9010203, [2a00::1]. */
    private static final Pattern NUMBER = Pattern.compile("(?:0x[0-9a-f]*|\\d+)(?:\\.(?:0x[0-9a-f]*|\\d+)){0,3}|\\[?[0-9a-f:.]*:[0-9a-f:.]*\\]?");
    /** The router, this phone, a VPN between own devices, and 1.1.1.1, which is a site. */
    private static final Pattern HOME = Pattern.compile("(?:10|127)\\.\\d+\\.\\d+\\.\\d+|192\\.168\\.\\d+\\.\\d+|172\\.(?:1[6-9]|2\\d|3[01])\\.\\d+\\.\\d+|169\\.254\\.\\d+\\.\\d+"
            + "|100\\.(?:6[4-9]|[7-9]\\d|1[01]\\d|12[0-7])\\.\\d+\\.\\d+|0\\.0\\.0\\.0|1\\.1\\.1\\.1|1\\.0\\.0\\.1|\\[?(?:::1|f[cde][0-9a-f]{2}:.*)\\]?");

    /** Top domains that cost nothing or a few cents. */
    private static final Set<String> BAD = KnownNames.set("top xyz icu buzz click rest monster cfd sbs cyou lat bond lol quest mom pw tk ml ga cf gq");
    /** Cheap too, but many honest sites are there, so only the clear words count. */
    private static final Set<String> CHEAP = KnownNames.set("online site live fun space website vip");
    private static final Pattern LURE = Pattern.compile(KnownNames.LURE + "|gift|bonus|(?<![a-z])(?:claim|prizes?)(?![a-z])");
    /** Contests that want a vote, and with it the account, are among them. */
    private static final Pattern LURE_OF_BAD = Pattern.compile("premium|verify|reward|konkurs|login(?![a-z])|(?<![a-z])(?:" + KnownNames.LURE_TOO + "|golos|ovoz|(?:vot(?:e|es|ing)|free|stars|promo|bepul|tekin)(?![a-z]))");

    /** Hosts the user has said yes to since the app was started. */
    private static final Set<String> accepted = new HashSet<>();

    private LinkCheck() {
    }

    /** @return whether open waits for an answer; after a yes it finds the host known */
    public static boolean asks(Context context, String url, Theme.ResourcesProvider colors, Runnable open) {
        final Set<Reason> doubts = doubts(url);
        final Activity own = AndroidUtilities.findActivity(context), activity = own != null ? own : LaunchActivity.instance;
        if (doubts.isEmpty() || !AndroidUtilities.isContextSafe(activity)) return false;
        final String host = host(web(url));
        final StringBuilder text = new StringBuilder(address(url)).append('\n');
        for (Reason reason : doubts) text.append("\n• ").append(text(reason, host));
        text.append("\n\n").append(getString(R.string.NekoLinkAdvice));
        new AlertDialog.Builder(activity, colors)
                .setTitle(getString(R.string.NekoLinkSuspicious))
                .setMessage(text)
                .setPositiveButton(getString(R.string.NekoLinkOpen), (d, w) -> {
                    accepted.add(host);
                    open.run();
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show()
                .redPositive();
        return true;
    }

    /** Whether {@link #asks} would ask, so that nothing else has to. */
    public static boolean suspects(String url) {
        return !doubts(url).isEmpty();
    }

    private static Set<Reason> doubts(String url) {
        try {
            final Set<Reason> reasons = url != null && on.on() ? reasons(url) : Collections.emptySet();
            return reasons.isEmpty() || accepted.contains(host(web(url))) ? Collections.emptySet() : reasons;
        } catch (RuntimeException e) {
            FileLog.e(e);
            return Collections.emptySet();
        }
    }

    /** Nothing for links into Telegram and for the real sites of known names. */
    static Set<Reason> reasons(String url) {
        final Set<Reason> reasons = EnumSet.noneOf(Reason.class);
        final Uri web = web(url);
        final String host = web == null ? "" : host(web);
        if (host.isEmpty() || Browser.isInternalUri(web, null) || KnownNames.isReal(host)) return reasons;
        if (isApp(web.getLastPathSegment())) reasons.add(Reason.APP);
        if (isDisguised(web, host)) reasons.add(Reason.DISGUISE);
        if (NUMBER.matcher(host).matches() && !HOME.matcher(host).matches()) reasons.add(Reason.NUMBER);
        if (KnownNames.inHost(host) != null) reasons.add(Reason.NAME);
        if (isBait(host)) reasons.add(Reason.BAIT);
        return reasons;
    }

    /** A page called only .apk is about the ending. */
    private static boolean isApp(String file) {
        return file != null && !file.startsWith(".") && AppName.isApp(file, null);
    }

    private static String text(Reason reason, String host) {
        switch (reason) {
            case APP:
                return getString(R.string.NekoLinkApp);
            case DISGUISE:
                return formatString(R.string.NekoLinkDisguise, Browser.IDN_toUnicode(host));
            case NUMBER:
                return getString(R.string.NekoLinkNumber);
            case NAME:
                return formatString(R.string.NekoLinkName, KnownNames.inHost(host));
            default:
                return getString(R.string.NekoLinkBait);
        }
    }

    /** The link as a browser takes it, or null when it is not one of the web. */
    private static Uri web(String url) {
        final String scheme = Uri.parse(url).getScheme();
        if (scheme != null && !scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) return null;
        return Uri.parse("http://" + url.replace('\\', '/').replaceFirst("^(?i:https?:)?/*", ""));
    }

    /** In small letters as people read them, never as xn--, and without what cannot be seen. */
    private static String host(Uri web) {
        if (web.getHost() == null) return "";
        final String seen = UNSEEN.matcher(Normalizer.normalize(web.getHost(), Normalizer.Form.NFKC)).replaceAll("").replace('。', '.').toLowerCase(Locale.ROOT);
        return DOTS.matcher(IDN.toUnicode(seen, IDN.ALLOW_UNASSIGNED)).replaceFirst("");
    }

    private static boolean isDisguised(Uri web, String host) {
        return isSite(web.getEncodedUserInfo()) || MIXED.matcher(host).find() || TWINS.matcher(host).find() || KnownNames.imitated(host) != null;
    }

    /** In https://telegram.org@example.com the first part is only a login that reads like a site; ivan.petrov and an e-mail address (with %40) are honest ones. */
    private static boolean isSite(String login) {
        if (login == null) return false;
        final String start = login.split("%40|[:_]", 2)[0];
        return start.indexOf('.') >= 0 && (start.length() > LENGTH || LinkifyPort.WEB_URL == null || LinkifyPort.WEB_URL.matcher(start).find());
    }

    private static boolean isBait(String host) {
        final int end = host.lastIndexOf('.');
        final String zone = host.substring(end + 1), site = host.substring(0, Math.max(0, end));
        final boolean bad = BAD.contains(zone);
        return (bad || CHEAP.contains(zone)) && LURE.matcher(site).find() || bad && LURE_OF_BAD.matcher(site.substring(site.lastIndexOf('.') + 1)).find();
    }

    /** Short, but never without the end of the host: that is where the link leads. */
    private static String address(String url) {
        final String address = UNSEEN.matcher(Browser.formatUrlForDisplay(url, true)).replaceAll("");
        final Matcher start = START.matcher(address);
        return Texts.shortened(address, Math.max(LENGTH, start.lookingAt() ? start.end() : 0));
    }
}
