package org.nekograph.design;

import android.content.Context;
import android.view.View;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalFragment;

/** A page of rounded groups of rows under Telegram's title bar. */
public abstract class RowPage extends UniversalFragment {

    /** The line under the title. */
    protected CharSequence subtitle() {
        return null;
    }

    protected abstract void fillMenu(SimpleActionBarMenu menu);

    protected abstract void onMenu(int id);

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    /** This is what puts the title bar over the list and keeps the rows clear of the system bars. */
    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        simpleActionBar.setSubtitle(subtitle());
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
                else onMenu(id);
            }
        });
        fillMenu(simpleActionBar.createMenu());
        return fragmentView;
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
