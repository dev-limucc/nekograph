package org.nekograph.feature.emoji;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.nekograph.design.ManagePage;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;

import java.util.List;

/** Order of favourites: drag, remove, clear. */
abstract class OrderPage<T> extends ManagePage<T> {

    private static final int CLEAR = 1;

    protected final List<T> items;

    OrderPage(List<T> items) {
        this.items = items;
    }

    @Override
    protected List<T> rows() {
        return items;
    }

    @Override
    protected int infoText() {
        return R.string.NekoOrderInfo;
    }

    @Override
    protected boolean canAdd() {
        return false;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        super.fillMenu(menu);
        menu.addItem(CLEAR, R.drawable.msg_clear).setContentDescription(getString(R.string.Clear));
    }

    @Override
    protected void onMenu(int id) {
        if (id != CLEAR) super.onMenu(id);
        else if (!items.isEmpty()) Ask.confirm(this, pageTitle(), getString(R.string.AreYouSure), getString(R.string.Clear), true, () -> {
            for (T item : List.copyOf(items)) remove(item);
        });
    }

    @Override
    protected void onTap(T item) {
        onBin(item);
    }

    @Override
    protected void onBin(T item) {
        Ask.confirm(this, pageTitle(), getString(R.string.NekoOrderRemove), getString(R.string.Remove), true, () -> remove(item));
    }

    private void remove(T item) {
        items.remove(item);
        onRemoved(item);
        refresh();
    }

    protected void onRemoved(T item) {
        saveOrder();
    }
}
