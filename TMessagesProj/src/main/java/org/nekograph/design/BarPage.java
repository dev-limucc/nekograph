package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.FragmentFloatingButton;

/** A page with the title bar of glass, and a round button if it wants one. Telegram shows the bar only over something that scrolls: {@link ListPage} or {@link ScrollPage}. */
abstract class BarPage extends BaseFragment {

    protected FragmentFloatingButton button;

    protected abstract CharSequence pageTitle();

    protected void fillMenu(SimpleActionBarMenu menu) {
    }

    protected void onMenu(int id) {
    }

    /** The arrow in the title bar. */
    protected void leave() {
        finishFragment();
    }

    @Override
    protected final boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public final boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        if (button != null) button.setTranslationY(-bottom);
    }

    final void fillBar() {
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(pageTitle());
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) leave();
                else onMenu(id);
            }
        });
        fillMenu(simpleActionBar.createMenu());
    }

    protected final void addButton(int icon, int name, View.OnClickListener click) {
        button = new FragmentFloatingButton(getContext(), resourceProvider);
        button.setImageResource(icon);
        button.setContentDescription(getString(name));
        button.setOnClickListener(click);
        ((FrameLayout) fragmentView).addView(button, FragmentFloatingButton.createDefaultLayoutParams());
    }
}
