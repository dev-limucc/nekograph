package org.nekograph.feature.proxy;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.ProxyDrawable;
import org.telegram.ui.ProxyListActivity;

/** The shield in the header of a page: there while a proxy is switched on, and it shows whether it is connected. */
public final class ProxyButton implements View.OnAttachStateChangeListener, NotificationCenter.NotificationCenterDelegate {

    private static final int ID = 9507;

    private final int account;
    private final ProxyDrawable shield;
    private final View button;

    private ProxyButton(BaseFragment page, ActionBarMenu menu) {
        account = page.getCurrentAccount();
        shield = new ProxyDrawable(menu.getContext());
        button = menu.addItem(ID, shield);
        button.setContentDescription(getString(R.string.ProxySettings));
        button.setOnClickListener(v -> page.presentFragment(new ProxyListActivity()));
        button.addOnAttachStateChangeListener(this);
        show(false);
    }

    public static void add(BaseFragment page, ActionBarMenu menu) {
        new ProxyButton(page, menu);
    }

    private void show(boolean animated) {
        final int state = ConnectionsManager.getInstance(account).getConnectionState();
        final boolean on = SharedConfig.isProxyEnabled();
        shield.setConnected(on, state == ConnectionsManager.ConnectionStateConnected || state == ConnectionsManager.ConnectionStateUpdating, animated);
        button.setVisibility(on ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onViewAttachedToWindow(View v) {
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.proxySettingsChanged);
        NotificationCenter.getInstance(account).addObserver(this, NotificationCenter.didUpdateConnectionState);
        show(false);
    }

    @Override
    public void onViewDetachedFromWindow(View v) {
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.proxySettingsChanged);
        NotificationCenter.getInstance(account).removeObserver(this, NotificationCenter.didUpdateConnectionState);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        show(true);
    }
}
