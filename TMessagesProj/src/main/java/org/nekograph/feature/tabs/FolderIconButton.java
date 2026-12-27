package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.nekograph.design.Press;
import org.nekograph.feature.categories.CategoryCell;
import org.nekograph.feature.categories.CategoryGrid;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.EditEmojiTextCell;
import org.telegram.ui.Components.LayoutHelper;

/** The icon beside the name on the page of one folder; a tap opens all of them. */
public final class FolderIconButton {

    private final BaseFragment page;
    private DialogFilter folder;
    /** The emoji as it is saved and as it is chosen here; null until the row of the name is there. */
    private String saved, chosen;
    private ImageView view;

    public FolderIconButton(BaseFragment page) {
        this.page = page;
    }

    /** The list may build the row of the name more than once. */
    public void attach(EditEmojiTextCell row, DialogFilter folder, boolean creating, Runnable changed) {
        if (chosen == null) {
            this.folder = folder;
            chosen = saved = creating ? "" : FolderIcons.of(page.getCurrentAccount(), folder.id);
        }
        final boolean rtl = LocaleController.isRTL;
        view = new ImageView(row.getContext());
        view.setScaleType(ImageView.ScaleType.CENTER);
        view.setContentDescription(getString(R.string.NekoFolderIcon));
        ThemeBind.colorFilter(view, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        Press.icon(view, null);
        view.setOnClickListener(v -> choose(changed));
        row.addView(view, LayoutHelper.createFrame(48, 48, (rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL, 6, 0, 6, 0));
        final FrameLayout.LayoutParams place = (FrameLayout.LayoutParams) row.editTextEmoji.getLayoutParams();
        if (rtl) place.rightMargin = dp(41);
        else place.leftMargin = dp(41);
        draw();
    }

    private void draw() {
        final int[] picture = FolderIcons.picture(chosen);
        view.setImageResource((picture == null ? TabTitle.icons(page.getCurrentAccount(), folder) : picture)[0]);
    }

    public boolean isChanged() {
        return chosen != null && !chosen.equals(saved);
    }

    /** Before the folder is sent: the request takes the icon from there. */
    public void save() {
        if (!isChanged()) return;
        saved = chosen;
        FolderIcons.set(page.getCurrentAccount(), folder.id, chosen);
    }

    private void choose(Runnable changed) {
        final Context context = page.getParentActivity();
        if (context == null) return;
        AndroidUtilities.hideKeyboard(view);
        final int now = FolderIcons.indexOf(chosen);
        final BottomSheet sheet = new BottomSheet(context, false, page.getResourceProvider());
        final CategoryGrid grid = new CategoryGrid(context, false) {
            @Override
            public int count() {
                return FolderIcons.EMOJI.length;
            }

            @Override
            public void bind(CategoryCell cell, int position) {
                final String emoji = FolderIcons.EMOJI[position];
                cell.set(FolderIcons.picture(emoji)[0], emoji, position == now);
            }
        };
        grid.setOnItemClickListener((v, position) -> {
            sheet.dismiss();
            chosen = FolderIcons.EMOJI[position];
            draw();
            changed.run();
        });
        final FrameLayout root = new FrameLayout(context);
        root.addView(grid, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 0, 12, 0, 0));
        sheet.setCustomView(root);
        sheet.fixNavigationBar();
        page.showDialog(sheet);
        if (now >= 0) grid.scrollToPosition(now);
    }
}
