package org.nekograph.feature.proxy;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.os.SystemClock;
import android.view.View;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.timeline.TimelinePage;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProxyListActivity;
import org.telegram.utils.proxy.ProxySettings;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Proxies out of a file, the icons of the proxy list and the shield in other pages. The addresses are kept free for examples; nothing is connected. */
public final class ProxyTest {

    private static final String FIRST = "203.0.113.11", SECOND = "203.0.113.12", LIST = "List.ATPROXY";
    private static final String TEXT = "https://t.me/socks?server=" + FIRST + "&port=1080\nhttps://t.me/durov https://example.com/proxy?server=203.0.113.14&port=1\n"
            + "tg://proxy?server=" + SECOND + "&port=443&secret=00112233445566778899aabbccddeeff\nhttps://telegram.me/socks?server=" + FIRST + "&port=1080\nhttps://t.me/socks?server=203.0.113.13\n";

    private ProxyTest() {
    }

    public static String run() throws Exception {
        Check.same("every proxy of a text is found once, other links and one without a port are not", FIRST + " " + SECOND + " ", addresses(ProxyTools.find(TEXT)));
        final File file = new File(ApplicationLoader.applicationContext.getCacheDir(), LIST);
        Files.write(file.toPath(), TEXT.getBytes(StandardCharsets.UTF_8));
        Proof.that(!ProxyTools.opens(file, "List.txt") && ProxyTools.opens(file, LIST), "a tap on a list of proxies asks, a tap on another text does not", Proof.dialog());
        final ProxyListActivity page = new ProxyListActivity();
        final TimelinePage timeline = new TimelinePage();
        return new Proof("proxies")
                .then(900, () -> {
                    Proof.that(Proof.dialog().contains(formatString(R.string.NekoPxFromFileAsk, 2)) && kept().isEmpty(), "the question says how many there are and adds none yet", kept() + Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(600, () -> {
                    Check.same("Add keeps them in the order of the file, none is switched on", FIRST + " " + SECOND + " , on false", kept() + ", on " + SharedConfig.isProxyEnabled());
                    // the page tries every proxy that has no fresh result
                    for (SharedConfig.ProxyInfo p : SharedConfig.proxyList) p.availableCheckTime = SystemClock.elapsedRealtime();
                    LaunchActivity.getLastFragment().presentFragment(page, false, true);
                })
                .then(700, () -> {
                    toggle(page, 0);
                    Check.same("one selected proxy", names(R.string.NekoSelectAll, R.string.Edit, R.string.CopyLink, R.string.NekoPxCheck, R.string.Delete, R.string.AccDescrMoreOptions), icons(page));
                    toggle(page, 1);
                    Check.same("two selected proxies", names(R.string.NekoSelectAll, R.string.NekoSelectBetween, R.string.CopyLink, R.string.NekoPxCheck, R.string.Delete, R.string.AccDescrMoreOptions), icons(page));
                    page.finishFragment(false);
                })
                .then(400, () -> LaunchActivity.getLastFragment().presentFragment(timeline, false, true))
                .then(900, () -> {
                    final boolean before = shield(timeline);
                    choose(SharedConfig.proxyList.get(0));
                    final boolean with = shield(timeline);
                    choose(null);
                    Check.same("the timeline has the shield only while a proxy is on", "false true false", before + " " + with + " " + shield(timeline));
                    timeline.finishFragment(false);
                    for (SharedConfig.ProxyInfo p : new ArrayList<>(SharedConfig.proxyList)) SharedConfig.deleteProxy(p);
                    file.delete();
                })
                .run();
    }

    private static String addresses(List<ProxySettings> proxies) {
        final StringBuilder all = new StringBuilder();
        for (ProxySettings p : proxies) all.append(p.getAddress()).append(' ');
        return all.toString();
    }

    private static String kept() {
        final List<ProxySettings> all = new ArrayList<>();
        for (SharedConfig.ProxyInfo p : SharedConfig.proxyList) all.add(p.settings);
        return addresses(all);
    }

    private static void toggle(ProxyListActivity page, int at) throws Exception {
        final Object list = SaveTest.field(page, "listAdapter");
        final Method toggle = list.getClass().getMethod("toggleSelected", int.class);
        toggle.setAccessible(true);
        toggle.invoke(list, (int) SaveTest.field(page, "proxyStartRow") + at);
    }

    private static String icons(ProxyListActivity page) throws Exception {
        final SimpleActionBarMenu bar = ((SimpleActionBar) SaveTest.field(page, "simpleActionBar")).createActionMode();
        final StringBuilder all = new StringBuilder();
        for (int i = 0; i < bar.getChildCount(); i++) if (bar.getChildAt(i).getVisibility() == View.VISIBLE) all.append(bar.getChildAt(i).getContentDescription()).append('|');
        return all.toString();
    }

    private static String names(int... texts) {
        final StringBuilder all = new StringBuilder();
        for (int text : texts) all.append(getString(text)).append('|');
        return all.toString();
    }

    private static boolean shield(TimelinePage page) {
        final View shield = Check.find(page.getActionBar(), getString(R.string.ProxySettings));
        return shield != null && shield.getVisibility() == View.VISIBLE;
    }

    /** Only what the pages look at: the connection stays as it is. */
    private static void choose(SharedConfig.ProxyInfo proxy) {
        SharedConfig.currentProxy = proxy;
        MessagesController.getGlobalMainSettings().edit().putBoolean("proxy_enabled", proxy != null).commit();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }
}
