package org.nekograph.feature.proxy;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Clip;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.SharedConfig.ProxyInfo;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProxySettingsActivity;
import org.telegram.utils.proxy.ProxySettings;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Menus of the proxy list. Proxies come only from the user: a file, the clipboard or a link. */
public final class ProxyTools {

    /** Off: the order in which they are kept. */
    public static final Setting sorted = Setting.toggle("proxy_sort_by_ping", R.string.NekoPxSort, true).when(() -> false);

    public static final Setting offWithVpn = Setting.toggle("proxy_off_with_vpn", R.string.NekoPxVpn, false).info(R.string.NekoPxVpnInfo).onChange(ProxyTools::apply).keywords("proxy tunnel");

    private static final int MORE = 9490, PASTE = 9491, IMPORT = 9492, EXPORT_ALL = 9493, COPY_ALL = 9494, SHARE_ALL = 9495, CHECK_ALL = 9496, DELETE_DEAD = 9497, DELETE_ALL = 9498, SORT = 9499;
    private static final int PICKED = 9500, EDIT = 9501, COPY = 9502, CHECK = 9503, EXPORT = 9504;
    private static final int READ_FILE = 9505, WRITE_FILE = 9506, FILE_MAX = 1 << 20;
    /** The ending of a list that Telegraph writes. */
    private static final String LIST = ".atproxy";
    private static final Pattern LINK = Pattern.compile("(?:https?://(?:t\\.me|telegram\\.me|telegram\\.dog)/|tg:)[^\\s\"'<>]+", Pattern.CASE_INSENSITIVE);

    private static String toWrite = "";
    private static volatile Boolean vpn;

    private ProxyTools() {
    }

    // region vpn

    /** The proxy stays chosen, it only rests. */
    public static boolean rests() {
        if (!offWithVpn.on()) return false;
        if (vpn == null) {
            final ConnectivityManager networks = ApplicationLoader.applicationContext.getSystemService(ConnectivityManager.class);
            vpn = isVpn(networks.getNetworkCapabilities(networks.getActiveNetwork()));
        }
        return vpn;
    }

    private static boolean isVpn(NetworkCapabilities of) {
        return of != null && of.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
    }

    public static void networkChanged(NetworkCapabilities now) {
        final Boolean was = vpn;
        vpn = isVpn(now);
        if (offWithVpn.on() && !vpn.equals(was)) AndroidUtilities.runOnUIThread(ProxyTools::apply);
    }

    private static void apply() {
        if (SharedConfig.isProxyEnabled()) ConnectionsManager.setProxySettings(true, ProxySettings.fromSharedPreferences(MessagesController.getGlobalMainSettings()));
    }

    // endregion
    // region menus

    public static void menu(SimpleActionBar bar) {
        final ActionBarMenuItem more = bar.createMenu().addItem(MORE, R.drawable.ic_ab_other);
        more.setContentDescription(getString(R.string.AccDescrMoreOptions));
        more.addSubItem(PASTE, R.drawable.msg_addbot, getString(R.string.NekoPxPaste));
        more.addSubItem(IMPORT, R.drawable.msg_addbot, getString(R.string.NekoPxImport));
        more.addSubItem(EXPORT_ALL, R.drawable.msg_download, getString(R.string.NekoPxExportAll));
        more.addSubItem(COPY_ALL, R.drawable.msg_copy, getString(R.string.NekoPxCopyAll));
        more.addSubItem(SHARE_ALL, R.drawable.msg_shareout, getString(R.string.NekoPxShareAll));
        more.addSubItem(CHECK_ALL, R.drawable.msg_retry, getString(R.string.NekoPxCheckAll));
        more.addSubItem(DELETE_DEAD, R.drawable.msg_delete, getString(R.string.NekoPxDeleteDead));
        more.addSubItem(DELETE_ALL, R.drawable.msg_delete, getString(R.string.NekoPxDeleteAll));
        final ActionBarMenuSubItem sort = more.addSubItem(SORT, 0, getString(R.string.NekoPxSort), true);
        sort.setChecked(sorted.on());
        more.setTag(R.id.neko_icon, sort);
    }

    /** {@code share}: the official icon, which gives its place to ours and goes behind the three dots. */
    public static void icons(SimpleActionBarMenu bar, View share, int shareId) {
        share.setVisibility(View.GONE);
        final int at = bar.indexOfChild(share);
        bar.addItemAt(at, CHECK, R.drawable.msg_retry, null, null, dp(48), getString(R.string.NekoPxCheck));
        bar.addItemAt(at, COPY, R.drawable.msg_copy, null, null, dp(48), getString(R.string.CopyLink));
        bar.addItemAt(at, EDIT, R.drawable.msg_edit, null, null, dp(48), getString(R.string.Edit));
        final ActionBarMenuItem more = bar.addItemWithWidth(PICKED, R.drawable.ic_ab_other, dp(48));
        more.setContentDescription(getString(R.string.AccDescrMoreOptions));
        more.addSubItem(EXPORT, R.drawable.msg_download, getString(R.string.NekoPxExport));
        more.addSubItem(shareId, R.drawable.msg_shareout, getString(R.string.ShareFile));
    }

    public static void count(SimpleActionBarMenu bar, int count) {
        final View edit = bar.getItem(EDIT);
        if (edit != null) edit.setVisibility(count == 1 ? View.VISIBLE : View.GONE);
    }

    /** True when the click was one of ours. close ends the selection. */
    public static boolean click(BaseFragment page, SimpleActionBar bar, int id, Collection<ProxyInfo> selected, Runnable close) {
        final List<ProxyInfo> all = new ArrayList<>(SharedConfig.proxyList), picked = new ArrayList<>(selected);
        switch (id) {
            case PASTE: add(page, find(clipboard(page))); return true;
            case IMPORT: pickFile(page, READ_FILE); return true;
            case EXPORT_ALL: write(page, all); return true;
            case COPY_ALL: Clip.links(page, links(all)); return true;
            case SHARE_ALL: share(page, all); return true;
            case CHECK_ALL: check(all); return true;
            case DELETE_DEAD: deleteDead(page, all); return true;
            case DELETE_ALL:
                if (!all.isEmpty()) delete(page, all, getString(R.string.DeleteAllProxiesConfirm));
                return true;
            case SORT:
                sorted.set(!sorted.on());
                ((ActionBarMenuSubItem) bar.getMenu().getItem(MORE).getTag(R.id.neko_icon)).setChecked(sorted.on());
                changed();
                return true;
            case EDIT: page.presentFragment(new ProxySettingsActivity(picked.get(0))); break;
            case COPY: Clip.links(page, links(picked)); break;
            case CHECK: check(picked); break;
            case EXPORT: write(page, picked); break;
            default: return false;
        }
        close.run();
        return true;
    }

    // endregion

    /** The page builds its list again and checks what has no fresh result. */
    private static void changed() {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged);
    }

    private static void check(List<ProxyInfo> list) {
        for (ProxyInfo p : list) if (!p.checking) p.availableCheckTime = 0;
        changed();
    }

    private static void deleteDead(BaseFragment page, List<ProxyInfo> all) {
        final List<ProxyInfo> dead = all.stream().filter(p -> !p.available && !p.checking && p.availableCheckTime != 0).collect(Collectors.toList());
        if (dead.isEmpty()) say(page, getString(R.string.NekoPxNoDead));
        else delete(page, dead, formatString(R.string.NekoPxDeleteDeadInfo, dead.size()));
    }

    private static void delete(BaseFragment page, List<ProxyInfo> list, String question) {
        Ask.confirm(page, getString(R.string.DeleteProxyTitle), question, getString(R.string.Delete), true, () -> {
            for (ProxyInfo p : list) SharedConfig.deleteProxy(p);
            changed();
        });
    }

    private static List<String> links(List<ProxyInfo> list) {
        return list.stream().map(p -> p.settings.getLink()).collect(Collectors.toList());
    }

    private static void share(BaseFragment page, List<ProxyInfo> list) {
        if (list.isEmpty() || page.getParentActivity() == null) return;
        page.getParentActivity().startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, String.join("\n\n", links(list))), getString(R.string.ShareLinks)));
    }

    private static String clipboard(BaseFragment page) {
        final ClipData clip = ((ClipboardManager) page.getContext().getSystemService(Context.CLIPBOARD_SERVICE)).getPrimaryClip();
        return clip == null || clip.getItemCount() == 0 ? "" : clip.getItemAt(0).coerceToText(page.getContext()).toString();
    }

    /** The proxies whose links are in the text, each once. */
    static List<ProxySettings> find(String text) {
        final Set<ProxySettings> found = new LinkedHashSet<>();
        final Matcher m = LINK.matcher(text);
        while (m.find()) {
            final ProxySettings p = ProxySettings.fromUri(Uri.parse(m.group()));
            if (p != null && p.isValid()) found.add(p);
        }
        return new ArrayList<>(found);
    }

    /** None of them is switched on. */
    private static void add(BaseFragment page, List<ProxySettings> found) {
        SharedConfig.loadProxyList();
        final int before = SharedConfig.proxyList.size();
        // each new one goes to the top
        for (int i = found.size() - 1; i >= 0; i--) SharedConfig.addProxy(new ProxyInfo(found.get(i)));
        final int added = SharedConfig.proxyList.size() - before;
        if (added > 0) changed();
        say(page, added > 0 ? formatString(R.string.NekoPxAdded, added) : getString(R.string.NekoPxNothing));
    }

    private static void say(BaseFragment page, String text) {
        BulletinFactory.of(page).createSimpleBulletin(R.raw.info, text).show();
    }

    // region files

    private static void write(BaseFragment page, List<ProxyInfo> list) {
        if (list.isEmpty()) return;
        toWrite = String.join("\n", links(list));
        pickFile(page, WRITE_FILE);
    }

    private static void pickFile(BaseFragment page, int request) {
        final boolean write = request == WRITE_FILE;
        final Intent intent = new Intent(write ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(write ? "text/plain" : "*/*");
        if (write) intent.putExtra(Intent.EXTRA_TITLE, "proxies.txt");
        try {
            page.startActivityForResult(intent, request);
        } catch (Exception e) {
            failed(page, e);
        }
    }

    public static void picked(BaseFragment page, int request, int result, Intent data) {
        if (result != Activity.RESULT_OK || data == null || data.getData() == null || page.getParentActivity() == null) return;
        final ContentResolver files = page.getParentActivity().getContentResolver();
        final Uri file = data.getData();
        final byte[] text = toWrite.getBytes(StandardCharsets.UTF_8);
        if (request == READ_FILE) load(page, () -> files.openInputStream(file), found -> add(page, found));
        else if (request == WRITE_FILE) work(page, () -> {
            try (OutputStream out = files.openOutputStream(file, "wt")) {
                out.write(text);
            }
            return () -> say(page, getString(R.string.NekoPxSaved));
        });
    }

    private static void load(BaseFragment page, Callable<InputStream> file, Consumer<List<ProxySettings>> then) {
        work(page, () -> {
            final List<ProxySettings> found = find(read(file.call()));
            return () -> then.accept(found);
        });
    }

    /** What touches a file, then what is shown for it: another app may take its time with a file of the web. */
    private static void work(BaseFragment page, Callable<Runnable> task) {
        MediaFile.disk.postRunnable(() -> {
            try {
                final Runnable then = task.call();
                AndroidUtilities.runOnUIThread(() -> {
                    if (page.getParentActivity() != null) then.run();
                });
            } catch (Exception e) {
                AndroidUtilities.runOnUIThread(() -> failed(page, e));
            }
        });
    }

    private static String read(InputStream file) throws IOException {
        try (InputStream in = file) {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            final byte[] part = new byte[8192];
            for (int n; out.size() < FILE_MAX && (n = in.read(part)) > 0; ) out.write(part, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /** Whether the file of this message may hold proxies: a short text. */
    public static boolean canRead(MessageObject m) {
        final TLRPC.Document file = m.getDocument();
        return file != null && file.size <= FILE_MAX && ("text/plain".equals(file.mime_type) || FileLoader.getDocumentFileName(file).toLowerCase(Locale.US).endsWith(LIST));
    }

    /** @return whether this is a list of proxies, which asks before they are added */
    public static boolean opens(File file, String name) {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page == null || name == null || !name.toLowerCase(Locale.US).endsWith(LIST)) return false;
        addFrom(page, file);
        return true;
    }

    /** Asks with the number of proxies in the file before it adds them. */
    public static void addFrom(BaseFragment page, File file) {
        load(page, () -> new FileInputStream(file), found -> {
            if (found.isEmpty()) say(page, getString(R.string.NekoPxNothing));
            else Ask.confirm(page, getString(R.string.NekoPxFromFile), formatString(R.string.NekoPxFromFileAsk, found.size()), getString(R.string.Add), false, () -> add(page, found));
        });
    }

    private static void failed(BaseFragment page, Exception e) {
        FileLog.e(e);
        BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoPxFailed)).show();
    }

    // endregion
}
