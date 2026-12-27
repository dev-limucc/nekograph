package org.nekograph.feature.account;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.nekograph.feature.lock.HiddenAccounts;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.util.List;
import java.util.Locale;

/** "Manage Accounts". */
public final class AccountsPage extends ManagePage<Integer> {

    /** So far from its start a row belongs to the picture. */
    private static final int PICTURE = 58;

    private List<Integer> accounts = Accounts.list();

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoAcManage);
    }

    @Override
    protected List<Integer> rows() {
        return accounts;
    }

    @Override
    protected int infoText() {
        return R.string.NekoAcManageInfo;
    }

    @Override
    protected void bind(ManageCell cell, Integer account, boolean divider) {
        cell.setTag(account);
        final TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
        final AvatarDrawable letters = new AvatarDrawable();
        letters.setInfo(account, user);
        final BackupImageView photo = cell.setPicture(Accounts.title(account), Accounts.state(account), false, divider);
        photo.setRoundRadius(dp(20));
        photo.getImageReceiver().setCurrentAccount(account);
        photo.setForUserOrChat(user, letters);
        AccountMarks.show(photo, 40, account, resourceProvider);
        cell.setGear(true);
        cell.settings.setImageResource(R.drawable.ic_ab_other);
        cell.settings.setContentDescription(getString(R.string.AccDescrMoreOptions));
        cell.setCounter(Accounts.isOff(account) ? 0 : Math.max(0, MessagesStorage.getInstance(account).getMainUnreadCount()));
    }

    /** The picture of another account shows its chats. */
    @Override
    protected boolean holds(Integer account, View row, float x) {
        return account != UserConfig.selectedAccount && !Accounts.isOff(account) && (LocaleController.isRTL ? row.getWidth() - x : x) < dp(PICTURE);
    }

    /** A look at the chats of another account; opened, the app changes to it. */
    private static final class Peek extends DialogsActivity {

        Peek(int account) {
            super(null);
            setCurrentAccount(account);
        }

        @Override
        public void onPreviewOpenAnimationEnd() {
            super.onPreviewOpenAnimationEnd();
            if (LaunchActivity.instance != null) LaunchActivity.instance.switchToAccount(getCurrentAccount(), true);
        }
    }

    @Override
    protected void onTap(Integer account) {
        if (account != UserConfig.selectedAccount && LaunchActivity.instance != null) LaunchActivity.instance.switchToAccount(account, true);
    }

    @Override
    protected void onGear(Integer account, View anchor) {
        AccountMenu.show(this, anchor, account, this::reload);
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        HiddenAccounts.hold(this, button, () -> { }, () -> { });
        list.setOnItemLongClickListener(new RecyclerListView.OnItemLongClickListenerExtended() {
            @Override
            public boolean onItemClick(View row, int position, float x, float y) {
                final Integer account = (Integer) row.getTag();
                return account != null && holds(account, row, x) && presentFragmentAsPreview(new Peek(account));
            }

            @Override
            public void onMove(float dx, float dy) {
                movePreviewFragment(dy);
            }

            @Override
            public void onLongClickRelease() {
                finishPreviewFragment();
            }
        });
        return fragmentView;
    }

    @Override
    protected void onBin(Integer account) {
    }

    @Override
    protected void onAdd(View anchor) {
        Accounts.add(this);
    }

    @Override
    protected boolean canSort() {
        return Accounts.manual.on();
    }

    @Override
    protected void saveOrder() {
        Accounts.saveOrder(accounts);
    }

    @Override
    protected boolean canSearch() {
        return true;
    }

    /** Only a search can leave the list without a row. */
    @Override
    protected int emptyText() {
        return R.string.NoResult;
    }

    @Override
    protected boolean matches(Integer account, String query) {
        final TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
        final String login = UserObject.getPublicUsername(user);
        return (Accounts.name(account) + "\n" + UserObject.getUserName(user) + (login == null ? "" : "\n" + login)).toLowerCase(Locale.getDefault()).contains(query);
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        if (isMoving()) return;
        accounts = Accounts.list();
        refresh();
        simpleActionBar.setSubtitle(HiddenAccounts.title());
    }
}
