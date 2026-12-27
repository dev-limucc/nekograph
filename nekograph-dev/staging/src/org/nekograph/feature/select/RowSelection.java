package org.nekograph.feature.select;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.collection.LongSparseArray;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ManageChatUserCell;
import org.telegram.ui.Cells.UserCell;
import org.telegram.ui.Components.CheckBox2;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongConsumer;

/** Selecting several people in a list of an official page: a long press starts it, the bar shows what can be done with all of them. */
public abstract class RowSelection<T> {

    /** Between two requests of a series; the server refuses a burst. */
    private static final int PAUSE = 50;

    final BaseFragment fragment;
    final SimpleActionBarMenu bar;
    final LongSparseArray<T> selected = new LongSparseArray<>();
    private final SimpleActionBar actionBar;

    RowSelection(BaseFragment fragment, SimpleActionBar actionBar) {
        this.fragment = fragment;
        this.actionBar = actionBar;
        bar = actionBar.createActionMode();
        ListSelection.icons(bar);
    }

    abstract RecyclerView list();

    /** Who is behind a row, or null for one that cannot be selected. */
    abstract T at(int position);

    abstract long id(T who);

    /** After every change: not each icon fits everybody. */
    abstract void showIcons();

    /** One of the own icons; true when it was one. */
    abstract boolean act(int id);

    public final boolean isOn() {
        return actionBar.isActionModeShowed();
    }

    /** While selecting it does the same as a tap. */
    public final boolean longPress(int position) {
        return tap(position) || take(position);
    }

    /** True while selecting: the tap opens nothing then. */
    public final boolean tap(int position) {
        if (!isOn()) return false;
        take(position);
        return true;
    }

    private boolean take(int position) {
        final T who = at(position);
        if (who == null) return false;
        toggle(who);
        changed();
        return true;
    }

    private void toggle(T who) {
        final long id = id(who);
        if (selected.indexOfKey(id) >= 0) selected.remove(id);
        else selected.put(id, who);
    }

    private void changed() {
        final int count = selected.size();
        if (count == 0) {
            close();
            return;
        }
        ListSelection.count(bar, count);
        showIcons();
        final boolean open = isOn();
        actionBar.setActionModeCount(count, open);
        if (!open) {
            AndroidUtilities.hideKeyboard(fragment.getFragmentView().findFocus());
            actionBar.showActionMode();
        }
        redraw();
    }

    public final boolean close() {
        if (!isOn()) return false;
        selected.clear();
        actionBar.hideActionMode();
        redraw();
        return true;
    }

    /** True when the click was one of ours. */
    public final boolean click(int id) {
        if (id == -1) return close();
        if (id == ListSelection.BETWEEN) between();
        else if (id == ListSelection.ALL) all();
        else return act(id);
        return true;
    }

    private void between() {
        Between.select(everybody(), who -> selected.indexOfKey(id(who)) >= 0, this::toggle);
        changed();
    }

    /** The second time takes all of it back. */
    void all() {
        final int before = selected.size();
        Between.all(everybody(), who -> selected.indexOfKey(id(who)) >= 0, this::toggle);
        if (selected.size() == before) close();
        else changed();
    }

    private List<T> everybody() {
        final List<T> result = new ArrayList<>();
        final RecyclerView.Adapter<?> adapter = list().getAdapter();
        for (int i = 0, n = adapter == null ? 0 : adapter.getItemCount(); i < n; i++) {
            final T who = at(i);
            if (who != null) result.add(who);
        }
        return result;
    }

    final List<Long> ids() {
        final List<Long> ids = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) ids.add(selected.keyAt(i));
        return ids;
    }

    static void oneByOne(List<Long> ids, LongConsumer request) {
        if (ids.isEmpty()) return;
        request.accept(ids.get(0));
        AndroidUtilities.runOnUIThread(() -> oneByOne(ids.subList(1, ids.size()), request), PAUSE);
    }

    // region ticks

    private void redraw() {
        final RecyclerView list = list();
        for (int i = 0; i < list.getChildCount(); i++) check(list.getChildAt(i), list.getChildAdapterPosition(list.getChildAt(i)), true);
    }

    public final void bound(View row, int position) {
        check(row, position, false);
    }

    private void check(View row, int position, boolean animated) {
        final View picture = picture(row);
        if (picture == null) return;
        final T who = selected.isEmpty() ? null : at(position);
        final boolean on = who != null && selected.indexOfKey(id(who)) >= 0;
        CheckBox2 box = (CheckBox2) row.getTag(R.id.neko_icon);
        if (box == null) {
            if (!on) return;
            box = addBox((ViewGroup) row, (FrameLayout.LayoutParams) picture.getLayoutParams());
        }
        box.setChecked(on, animated);
    }

    private static View picture(View row) {
        if (row instanceof ManageChatUserCell) return ((ManageChatUserCell) row).getAvatarImageView();
        return row instanceof UserCell ? ((UserCell) row).avatarImageView : null;
    }

    private CheckBox2 addBox(ViewGroup row, FrameLayout.LayoutParams picture) {
        final CheckBox2 box = new CheckBox2(row.getContext(), 21, fragment.getResourceProvider());
        box.setDrawUnchecked(false);
        box.setDrawBackgroundAsArc(3);
        box.setColor(-1, Theme.key_windowBackgroundWhite, Theme.key_checkboxCheck);
        final boolean rtl = LocaleController.isRTL;
        final FrameLayout.LayoutParams place = LayoutHelper.createFrame(24, 24, (rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);
        place.topMargin = picture.topMargin + dp(26);
        if (rtl) place.rightMargin = picture.rightMargin + dp(26);
        else place.leftMargin = picture.leftMargin + dp(26);
        row.addView(box, place);
        row.setTag(R.id.neko_icon, box);
        return box;
    }

    // endregion
}
