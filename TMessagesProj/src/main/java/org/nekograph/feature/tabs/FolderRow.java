package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.PorterDuff;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.nekograph.design.Press;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

/** A row of the page with all folders: the icon of the tab, and an eye that hides it above the chat list and brings it back. */
public final class FolderRow {

    private static final int ICON = 34, EYE = 46;
    private static final float HIDDEN = .4f;

    private final ImageView icon, eye;
    private final View name, handle;

    private FolderRow(FrameLayout row, View handle, View name) {
        this.name = name;
        this.handle = handle;
        final int start = LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT, end = LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT;
        icon = new ImageView(row.getContext());
        ThemeBind.colorFilter(icon, Theme.key_stickers_menu, PorterDuff.Mode.SRC_IN);
        row.addView(icon, LayoutHelper.createFrame(24, 24, start | Gravity.CENTER_VERTICAL, 64, 0, 64, 0));
        eye = new ImageView(row.getContext());
        eye.setScaleType(ImageView.ScaleType.CENTER);
        ThemeBind.colorFilter(eye, Theme.key_stickers_menu, PorterDuff.Mode.SRC_IN);
        Press.icon(eye, null);
        row.addView(eye, LayoutHelper.createFrame(40, 40, end | Gravity.CENTER_VERTICAL));
        final ViewGroup.MarginLayoutParams place = (ViewGroup.MarginLayoutParams) name.getLayoutParams();
        if (LocaleController.isRTL) place.rightMargin += dp(ICON);
        else place.leftMargin += dp(ICON);
    }

    /** share: the button beside the menu, which only some folders have. */
    public static void show(FrameLayout row, View handle, View name, View share, int account, DialogFilter folder) {
        FolderRow parts = (FolderRow) row.getTag(R.id.neko_folder_row);
        if (parts == null) row.setTag(R.id.neko_folder_row, parts = new FolderRow(row, handle, name));
        parts.bind(share.getVisibility() == View.VISIBLE, account, folder);
    }

    private void bind(boolean shared, int account, DialogFilter folder) {
        icon.setImageResource(TabTitle.icons(account, folder)[0]);
        handle.setVisibility(folder.isDefault() ? View.INVISIBLE : View.VISIBLE);
        final int side = dp(6 + EYE + (shared ? EYE : 0));
        side(eye, side);
        side(name, side + dp(EYE));
        look(account, folder);
        eye.setOnClickListener(v -> {
            Tabs.setPlaces(account, folder, Tabs.places(account, folder) ^ Tabs.IN_LIST);
            look(account, folder);
        });
    }

    private void look(int account, DialogFilter folder) {
        final boolean shown = (Tabs.places(account, folder) & Tabs.IN_LIST) != 0;
        eye.setImageResource(shown ? R.drawable.neko_eye : R.drawable.neko_hide);
        eye.setContentDescription(getString(shown ? R.string.Hide : R.string.Unhide));
        icon.setAlpha(shown ? 1 : HIDDEN);
        name.setAlpha(shown ? 1 : HIDDEN);
    }

    private static void side(View view, int margin) {
        final ViewGroup.MarginLayoutParams place = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        if ((LocaleController.isRTL ? place.leftMargin : place.rightMargin) == margin) return;
        if (LocaleController.isRTL) place.leftMargin = margin;
        else place.rightMargin = margin;
        view.requestLayout();
    }
}
