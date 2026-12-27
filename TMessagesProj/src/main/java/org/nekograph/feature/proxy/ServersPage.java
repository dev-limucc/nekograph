package org.nekograph.feature.proxy;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.os.SystemClock;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.design.RowPage;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

/** How fast each server of Telegram answers, over the connection and the proxy in use. */
public final class ServersPage extends RowPage {
    public static final Setting open = Setting.open("servers", R.string.NekoServers, f -> f.presentFragment(new ServersPage())).keywords("datacenter dc ping");
    public static final Setting ipv6 = Setting.toggle("prefer_ipv6", R.string.NekoIpv6, false).info(R.string.NekoIpv6Info).onChange(ServersPage::connectAgain);

    private static final int AGAIN = 1, TIMEOUT = 15_000, WAITING = 0, SILENT = -1;
    private static final String[] CITIES = {"Miami", "Amsterdam", "Miami", "Amsterdam", "Singapore"};

    private final int[] times = new int[CITIES.length];
    private final int[] rounds = new int[CITIES.length];

    private static void connectAgain() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.isValidAccount(a)) ConnectionsManager.getInstance(a).checkConnection();
        }
    }

    @Override
    public boolean onFragmentCreate() {
        askAll();
        return super.onFragmentCreate();
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NekoServers);
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(AGAIN, R.drawable.msg_retry).setContentDescription(getString(R.string.NekoServersAgain));
    }

    @Override
    protected void onMenu(int id) {
        if (id == AGAIN) askAll();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        for (int i = 0; i < CITIES.length; i++) {
            final String time = times[i] == WAITING ? "…" : times[i] == SILENT ? getString(R.string.NekoServersSilent) : formatString(R.string.NekoServersTime, times[i]);
            items.add(UItem.asButton(i + 1, "DC" + (i + 1) + ", " + CITIES[i], time));
        }
        final int own = getConnectionsManager().getCurrentDatacenterId();
        items.add(UItem.asShadow(getString(R.string.NekoServersInfo) + (own > 0 && own <= CITIES.length && getUserConfig().isClientActivated() ? "\n" + formatString(R.string.NekoServersOwn, own) : "")));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id > 0 && item.id <= CITIES.length) ask(item.id);
    }

    private void askAll() {
        for (int dc = 1; dc <= CITIES.length; dc++) ask(dc);
    }

    private void ask(int dc) {
        final int round = ++rounds[dc - 1];
        show(dc, WAITING);
        // the first answer includes connecting, so the second one is timed
        send(dc, round, () -> {
            final long start = SystemClock.elapsedRealtime();
            send(dc, round, () -> show(dc, Math.max(1, (int) (SystemClock.elapsedRealtime() - start))));
        });
        AndroidUtilities.runOnUIThread(() -> {
            if (rounds[dc - 1] == round && times[dc - 1] == WAITING) show(dc, SILENT);
        }, TIMEOUT);
    }

    private void send(int dc, int round, Runnable answered) {
        final int flags = ConnectionsManager.RequestFlagEnableUnauthorized | ConnectionsManager.RequestFlagWithoutLogin | ConnectionsManager.RequestFlagFailOnServerErrors;
        final int request = getConnectionsManager().sendRequest(new TLRPC.TL_help_getNearestDc(), (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (rounds[dc - 1] != round) return;
            if (response != null) answered.run();
            else show(dc, SILENT);
        }), null, null, null, flags, dc, ConnectionsManager.ConnectionTypeGeneric, true);
        getConnectionsManager().bindRequestToGuid(request, classGuid);
    }

    private void show(int dc, int time) {
        times[dc - 1] = time;
        if (listView != null) listView.adapter.update(true);
    }
}
