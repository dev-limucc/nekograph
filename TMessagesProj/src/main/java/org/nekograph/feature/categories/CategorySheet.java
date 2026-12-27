package org.nekograph.feature.categories;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.nekograph.design.Press;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.IntConsumer;

/** "Select category": all of them as icons, with a gear that opens the page to manage them. */
public final class CategorySheet {

    private static final int NEW = Integer.MIN_VALUE;

    private CategorySheet() {
    }

    /** The button of the chat list: what is chosen is shown in all tabs. */
    public static void filter(BaseFragment f) {
        pick(f, Categories.active(f.getCurrentAccount()), id -> Categories.activate(f.getCurrentAccount(), id));
    }

    public static void pick(BaseFragment f, int selected, IntConsumer chosen) {
        final int account = f.getCurrentAccount();
        final List<Integer> ids = new ArrayList<>();
        ids.add(NEW);
        ids.add(Categories.ALL);
        ids.add(Categories.NONE);
        for (Category c : Categories.sorted(account)) if (!Categories.shown(account, c.id).isEmpty()) ids.add(c.id);
        show(f, ids, selected, id -> {
            if (id == NEW) CategoryEditor.show(f, null, c -> CategoriesActivity.fill(f, c));
            else chosen.accept(id);
        });
    }

    /** Puts chats into a category, also into a new one. */
    public static void add(BaseFragment f, Collection<Long> dialogs, Runnable done) {
        final int account = f.getCurrentAccount();
        final List<Integer> ids = new ArrayList<>();
        ids.add(NEW);
        for (Category c : Categories.sorted(account)) ids.add(c.id);
        final IntConsumer put = id -> {
            Categories.add(account, id, dialogs);
            BulletinFactory.of(f).createSimpleBulletin(R.raw.folder_in, LocaleController.formatString(R.string.NekoCatAdded, Categories.title(id))).show();
            done.run();
        };
        show(f, ids, NEW, id -> {
            if (id == NEW) CategoryEditor.show(f, null, c -> put.accept(c.id));
            else put.accept(id);
        });
    }

    /** Takes chats out of one of the categories they are in. */
    public static void remove(BaseFragment f, Collection<Long> dialogs, Runnable done) {
        final int account = f.getCurrentAccount();
        final List<Integer> ids = new ArrayList<>();
        for (Category c : Categories.sorted(account)) if (has(account, c.id, dialogs)) ids.add(c.id);
        final IntConsumer take = id -> {
            Categories.remove(account, id, dialogs);
            BulletinFactory.of(f).createSimpleBulletin(R.raw.folder_out, LocaleController.formatString(R.string.NekoCatRemoved, Categories.title(id))).show();
            done.run();
        };
        if (ids.size() == 1) take.accept(ids.get(0));
        else show(f, ids, NEW, take);
    }

    static boolean has(int account, int id, Collection<Long> dialogs) {
        for (long d : dialogs) if (Categories.chats(account, id).contains(d)) return true;
        return false;
    }

    private static void show(BaseFragment f, List<Integer> ids, int selected, IntConsumer chosen) {
        final Context context = f.getParentActivity();
        if (context == null) return;
        final int account = f.getCurrentAccount();
        final BottomSheet sheet = new BottomSheet(context, false, f.getResourceProvider());
        final LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);

        final boolean rtl = LocaleController.isRTL;
        final FrameLayout header = new FrameLayout(context);
        final TextView title = new TextView(context);
        title.setText(getString(R.string.NekoCatSelect));
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        title.setTypeface(AndroidUtilities.bold());
        title.setGravity(Gravity.CENTER_VERTICAL);
        ThemeBind.textColor(title, Theme.key_dialogTextBlack);
        header.addView(title, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48, Gravity.TOP, rtl ? 64 : 21, 4, rtl ? 21 : 64, 0));
        final ImageView gear = new ImageView(context);
        gear.setScaleType(ImageView.ScaleType.CENTER);
        gear.setImageResource(R.drawable.msg_settings);
        gear.setContentDescription(getString(R.string.NekoCategories));
        ThemeBind.colorFilter(gear, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        Press.icon(gear, null);
        gear.setOnClickListener(v -> {
            sheet.dismiss();
            f.presentFragment(new CategoriesActivity());
        });
        header.addView(gear, LayoutHelper.createFrame(48, 48, (rtl ? Gravity.LEFT : Gravity.RIGHT) | Gravity.TOP, 10, 4, 10, 0));
        root.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 56));

        final CategoryGrid grid = new CategoryGrid(context, true) {
            @Override
            public int count() {
                return ids.size();
            }

            @Override
            public void bind(CategoryCell cell, int position) {
                final int id = ids.get(position);
                final Category c = Categories.get(id);
                if (id == NEW) cell.set(R.drawable.msg_add, getString(R.string.Add), false);
                else if (c == null) cell.set(id == Categories.NONE ? R.drawable.msg_folders : R.drawable.neko_tab_all, Categories.title(id), id == selected);
                else cell.set(c.drawable(), c.name + " (" + Categories.shown(account, id).size() + ")", id == selected);
            }
        };
        grid.setOnItemClickListener((view, position) -> {
            sheet.dismiss();
            chosen.accept(ids.get(position));
        });
        root.addView(grid, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        sheet.setCustomView(root);
        sheet.fixNavigationBar();
        f.showDialog(sheet);
    }
}
