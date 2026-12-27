package org.nekograph.design;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

/** A row with a second line under its name. */
public final class ValueRow extends UItem.UItemFactory<TextDetailSettingsCell> {
    static { setup(new ValueRow()); }

    public static UItem of(int id, CharSequence name, CharSequence value) {
        final UItem item = UItem.ofFactory(ValueRow.class);
        item.id = id;
        item.text = name;
        item.subtext = value;
        return item;
    }

    @Override
    public TextDetailSettingsCell createView(Context context, RecyclerListView list, int account, int guid, Theme.ResourcesProvider colors) {
        final TextDetailSettingsCell cell = new TextDetailSettingsCell(context);
        cell.setMultilineDetail(true);
        return cell;
    }

    @Override
    public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView list) {
        ((TextDetailSettingsCell) view).setTextAndValue(item.text, item.subtext, divider);
    }

    @Override
    public boolean equals(UItem a, UItem b) {
        return a.id == b.id;
    }

    @Override
    public boolean contentsEquals(UItem a, UItem b) {
        return TextUtils.equals(a.text, b.text) && TextUtils.equals(a.subtext, b.subtext);
    }
}
