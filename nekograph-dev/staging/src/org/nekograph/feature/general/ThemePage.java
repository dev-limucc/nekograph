package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.design.ColorChoice;
import org.nekograph.design.Pages;
import org.nekograph.design.RowPage;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The colors of a pro theme. Its first page has the general ones and the way to one page for each part of the app. A tap changes a color, holding it takes back that of the base. */
final class ThemePage extends RowPage implements NotificationCenter.NotificationCenterDelegate {

    private static final int RESET = 1;
    /** The rows have the numbers from 1 on. */
    private static final int SCREENS = 1000;

    private final ProTheme pro;
    private final ThemeRows.Page part;
    private final List<ThemeRows.Row> rows;

    ThemePage(ProTheme pro) {
        this(pro, ThemeRows.GENERAL);
    }

    ThemePage(ProTheme pro, ThemeRows.Page part) {
        this.pro = pro;
        this.part = part;
        rows = part.rows();
    }

    private boolean isFirst() {
        return part == ThemeRows.GENERAL;
    }

    @Override
    public boolean onFragmentCreate() {
        if (isFirst()) pro.opened();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.themeListUpdated);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.themeListUpdated);
        if (isFirst()) pro.closed();
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (Theme.themes.contains(pro.theme)) refresh();
        else removeSelfFromStack();
    }

    private void refresh() {
        if (listView != null) listView.adapter.update(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected CharSequence getTitle() {
        return getString(part.name);
    }

    @Override
    protected CharSequence subtitle() {
        return pro.name();
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(RESET, R.drawable.msg_reset).setContentDescription(getString(isFirst() ? R.string.NekoTpReset : R.string.NekoTpResetPart));
    }

    @Override
    protected void onMenu(int id) {
        if (isFirst()) Ask.confirm(this, getString(R.string.NekoTpReset), getString(R.string.NekoTpResetText), getString(R.string.Reset), true, () -> changed(pro::resetAll));
        else Ask.confirm(this, getString(R.string.NekoTpResetPart), formatString(R.string.NekoResetSectionText, getString(part.name)), getString(R.string.Reset), true, () -> changed(() -> pro.reset(rows)));
    }

    /** A theme that is not in use says nothing when it changes. The pages below this one are away and miss new colors. */
    private void changed(Runnable change) {
        change.run();
        refresh();
        if (Theme.getActiveTheme() == pro.theme) Pages.rebuild();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        int id = 1;
        for (ThemeRows.Group group : part.groups) {
            if (id > 1) items.add(UItem.asShadow(null));
            items.add(UItem.asHeader(getString(group.name)));
            for (ThemeRows.Row row : group.rows) items.add(UItem.asButton(id++, getString(row.name), NekoSettingsActivity.colorName(pro.color(row))));
        }
        if (isFirst()) {
            items.add(UItem.asShadow(null));
            items.add(UItem.asHeader(getString(R.string.NekoTpScreens)));
            for (int i = 0; i < ThemeRows.SCREENS.size(); i++) items.add(UItem.asButton(SCREENS + i, ThemeRows.SCREENS.get(i).icon, getString(ThemeRows.SCREENS.get(i).name)));
        }
        items.add(UItem.asShadow(getString(R.string.NekoTpInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id >= SCREENS) {
            presentFragment(new ThemePage(pro, ThemeRows.SCREENS.get(item.id - SCREENS)));
        } else if (item.id > 0) {
            final ThemeRows.Row row = rows.get(item.id - 1);
            ColorChoice.any(this, pro.color(row), !row.solid, color -> changed(() -> pro.set(row, color)));
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        if (item.id <= 0 || item.id >= SCREENS) return false;
        changed(() -> pro.reset(Collections.singletonList(rows.get(item.id - 1))));
        return true;
    }
}
