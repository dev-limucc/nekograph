package org.nekograph.feature.account;

import static org.telegram.messenger.LocaleController.getString;

import android.graphics.PorterDuff;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.nekograph.design.Press;
import org.nekograph.feature.lock.HiddenAccounts;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;

/** Our parts of the popup that changes to another account. */
public final class Switcher {

    private Switcher() {
    }

    /** While the lists show the hidden accounts, a title says so and "Hide" stands where a new one is added else. */
    public static boolean hidden(BaseFragment page, ItemOptions popup, View anchor, Runnable open) {
        final String title = HiddenAccounts.title();
        if (title == null) return false;
        popup.addText(title, 14, AndroidUtilities.bold(), 0);
        popup.addGap();
        popup.add(R.drawable.msg_topic_close, getString(R.string.Hide), () -> HiddenAccounts.turn(page, () -> again(anchor, open)));
        return true;
    }

    /** The popup with the other accounts, unless the app has changed to one of them. */
    public static void again(View anchor, Runnable open) {
        AndroidUtilities.runOnUIThread(() -> {
            if (anchor.isAttachedToWindow()) open.run();
        }, 200);
    }

    /** A gear at the end of the row, or a hold on it, turns the popup to the menu of the account. */
    public static void gear(BaseFragment page, ItemOptions popup, LinearLayout row, int account) {
        final ItemOptions menu = popup.makeSwipeback();
        menu.add(R.drawable.msg_arrow_back, getString(R.string.Back), popup::closeSwipeback);
        menu.addGap();
        menu.addText(Accounts.title(account), 14, AndroidUtilities.bold(), 0);
        menu.addGap();
        AccountMenu.fill(page, menu, account, () -> { });
        menu.setOnDismiss(popup::dismiss);
        menu.getLinearLayout().measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        row.setMinimumWidth(menu.getLinearLayout().getMeasuredWidth());

        final ImageView gear = new ImageView(row.getContext());
        gear.setScaleType(ImageView.ScaleType.CENTER);
        gear.setImageResource(R.drawable.msg_settings);
        gear.setContentDescription(getString(R.string.AccDescrMoreOptions));
        ThemeBind.colorFilter(gear, Theme.key_actionBarDefaultSubmenuItemIcon, page.getResourceProvider(), PorterDuff.Mode.SRC_IN);
        Press.icon(gear, page.getResourceProvider());
        gear.setOnClickListener(v -> turn(popup, menu));
        row.addView(gear, LayoutHelper.createLinear(40, 40, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));
        row.setOnLongClickListener(v -> {
            turn(popup, menu);
            return true;
        });
    }

    private static void turn(ItemOptions popup, ItemOptions menu) {
        popup.openSwipeback(menu);
        popup.dismiss(); // the popup waits for the one that follows a tap on its own rows, and stays
    }

    /** The popup is as wide as its wider page: a narrower one would not reach the edge of the screen. */
    public static void fit(ItemOptions popup) {
        int width = 0;
        for (int i = 0; i < popup.getItemsCount(); i++) width = Math.max(width, popup.getItemAt(i).getMinimumWidth());
        for (int i = 0; i < popup.getItemsCount(); i++) {
            final View row = popup.getItemAt(i);
            row.setMinimumWidth(width);
            if (row.getLayoutParams().width > 0) row.getLayoutParams().width = Math.max(row.getLayoutParams().width, width);
        }
    }
}
