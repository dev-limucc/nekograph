package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.core.Setting;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** A list the user looks after: info, tap, hold to sort, gear, bin, round button to add. */
public abstract class ManagePage<T> extends ListPage {

    private static final int INFO = 100;

    private boolean infoShown, moved;
    private String query = "";
    private List<T> found;

    protected abstract List<T> rows();

    /** Text behind the info button, 0 for none. */
    protected int infoText() {
        return 0;
    }

    /** A switch above the rows. */
    protected Setting head() {
        return null;
    }

    protected abstract void bind(ManageCell cell, T item, boolean divider);

    protected abstract void onTap(T item);

    protected void onGear(T item, View anchor) {
    }

    protected abstract void onBin(T item);

    protected boolean canAdd() {
        return true;
    }

    protected void onAdd(View anchor) {
    }

    protected abstract void saveOrder();

    protected boolean canSort() {
        return true;
    }

    /** Said to somebody who wants to move a row of a list that is sorted by itself; 0 for a list that can never be sorted. */
    protected int cannotSortText() {
        return 0;
    }

    /** A hold at x of this row does something else than drag it. */
    protected boolean holds(T item, View row, float x) {
        return false;
    }

    protected boolean canSearch() {
        return false;
    }

    /** query is in small letters. */
    protected boolean matches(T item, String query) {
        return false;
    }

    private List<T> items() {
        return found == null ? rows() : found;
    }

    private void find(String text) {
        query = text.trim().toLowerCase(Locale.getDefault());
        refresh();
    }

    protected void move(int from, int to) {
        rows().add(to, rows().remove(from));
    }

    protected final boolean isMoving() {
        return moved;
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        if (canAdd()) {
            addButton(R.drawable.msg_filled_plus, R.string.Add, this::onAdd);
            hideButtonOnScroll();
        }
        new ItemTouchHelper(new RowDrag(list) {
            @Override
            protected boolean canMove(int position) {
                return canSort() && found == null && at(position) != null;
            }

            @Override
            protected boolean canStart(int position, View row, float x) {
                return canMove(position) && !holds(at(position), row, x);
            }

            @Override
            protected boolean move(int from, int to) {
                ManagePage.this.move(from - first(), to - first());
                return moved = true;
            }

            @Override
            protected void dropped() {
                finishMove();
                list.post(ManagePage.this::refresh);
            }
        }).attachToRecyclerView(list);
        if (cannotSortText() != 0) list.setOnItemLongClickListener((row, position) -> {
            if (canSort() || at(position) == null) return false;
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(cannotSortText())).show();
            return true;
        });
        return fragmentView;
    }

    @Override
    public void onFragmentDestroy() {
        finishMove();
        super.onFragmentDestroy();
    }

    private void finishMove() {
        if (!moved) return;
        moved = false;
        saveOrder();
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        if (canSearch()) addSearch(menu, this::find);
        if (infoText() != 0) menu.addItem(INFO, R.drawable.msg_info).setContentDescription(getString(R.string.Info));
    }

    @Override
    protected void onMenu(int id) {
        if (id != INFO) return;
        final int before = list.getAdapter().getItemCount();
        infoShown = !infoShown;
        final int more = list.getAdapter().getItemCount() - before;
        if (infoShown) {
            list.getAdapter().notifyItemRangeInserted(0, more);
            list.scrollToPosition(0);
        } else {
            list.getAdapter().notifyItemRangeRemoved(0, -more);
        }
    }

    @Override
    protected void onRow(View row, int position) {
        final T item = at(position);
        if (item != null) onTap(item);
        else if (row instanceof TextCheckCell) {
            head().set(!head().on());
            ((TextCheckCell) row).setChecked(head().on());
        }
    }

    protected void refresh() {
        if (list == null || moved) return;
        found = query.isEmpty() ? null : rows().stream().filter(item -> matches(item, query)).collect(Collectors.toList());
        if (empty != null) empty.setText(getString(found == null ? emptyText() : R.string.NoResult));
        list.getAdapter().notifyDataSetChanged();
        if (canAdd()) button.setButtonVisible(true, true);
    }

    protected final void scrollToEnd() {
        list.smoothScrollToPosition(list.getAdapter().getItemCount() - 1);
    }

    private int first() {
        return head() != null ? 2 : infoShown ? 1 : 0;
    }

    /** Under a switch or the info the list itself is never empty, so its text is a row there. */
    private boolean saysEmpty() {
        return first() > 0 && items().isEmpty() && (emptyText() != 0 || !query.isEmpty());
    }

    private T at(int position) {
        final int i = position - first();
        return i < 0 || i >= items().size() ? null : items().get(i);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Adapter();
    }

    private final class Adapter extends RecyclerListView.SelectionAdapter {

        @Override
        public int getItemCount() {
            return first() + (saysEmpty() ? 1 : items().size());
        }

        @Override
        public int getItemViewType(int position) {
            return position >= first() ? saysEmpty() ? 3 : 0 : head() != null && position == 0 ? 2 : 1;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == 0 || holder.getItemViewType() == 2;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            if (type == 2) return new RecyclerListView.Holder(new TextCheckCell(parent.getContext()));
            if (type == 1) {
                final TextInfoPrivacyCell info = new TextInfoPrivacyCell(parent.getContext());
                info.setText(getString(head() != null ? head().info : infoText()));
                return new RecyclerListView.Holder(info);
            }
            if (type == 3) {
                final TextInfoPrivacyCell empty = new TextInfoPrivacyCell(parent.getContext());
                empty.setTopPadding(40);
                empty.getTextView().setGravity(Gravity.CENTER);
                return new RecyclerListView.Holder(empty);
            }
            final ManageCell cell = new ManageCell(parent.getContext());
            final RecyclerListView.Holder holder = new RecyclerListView.Holder(cell);
            cell.settings.setOnClickListener(v -> {
                final T item = at(holder.getAdapterPosition());
                if (item != null) onGear(item, v);
            });
            cell.remove.setOnClickListener(v -> {
                final T item = at(holder.getAdapterPosition());
                if (item != null) onBin(item);
            });
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder.getItemViewType() == 2) ((TextCheckCell) holder.itemView).setTextAndCheck(getString(head().title), head().on(), false);
            if (holder.getItemViewType() == 3) ((TextInfoPrivacyCell) holder.itemView).setText(getString(query.isEmpty() ? emptyText() : R.string.NoResult));
            if (holder.getItemViewType() == 0) bind((ManageCell) holder.itemView, at(position), position < getItemCount() - 1);
        }
    }
}
