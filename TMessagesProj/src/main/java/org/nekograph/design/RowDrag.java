package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;

/** Sorting a list by dragging its rows. Positions are adapter positions. */
public abstract class RowDrag extends ItemTouchHelper.Callback {

    private final RecyclerListView list;
    /** Where the finger came down on the list. */
    private float down;

    protected RowDrag(RecyclerListView list) {
        this.list = list;
        list.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView view, @NonNull MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) down = event.getX();
                return false;
            }
        });
    }

    protected abstract boolean canMove(int position);

    /** A hold at x of this row starts to drag it. */
    protected boolean canStart(int position, View row, float x) {
        return canMove(position);
    }

    /** A fast drag can skip rows: take the row out and put it in, never swap. False refuses the move. */
    protected abstract boolean move(int from, int to);

    protected abstract void dropped();

    @Override
    public int getMovementFlags(@NonNull RecyclerView view, @NonNull RecyclerView.ViewHolder holder) {
        return canStart(holder.getAdapterPosition(), holder.itemView, down - holder.itemView.getX()) ? makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) : 0;
    }

    @Override
    public boolean onMove(@NonNull RecyclerView view, @NonNull RecyclerView.ViewHolder from, @NonNull RecyclerView.ViewHolder to) {
        final int a = from.getAdapterPosition(), b = to.getAdapterPosition();
        if (a < 0 || !canMove(b) || !move(a, b)) return false;
        list.getAdapter().notifyItemMoved(a, b);
        from.itemView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        return true;
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder holder, int direction) {
    }

    @Override
    public void onSelectedChanged(RecyclerView.ViewHolder holder, int state) {
        super.onSelectedChanged(holder, state);
        if (state != ItemTouchHelper.ACTION_STATE_DRAG) return;
        list.cancelClickRunnables(false);
        final View row = holder.itemView;
        row.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        row.setTag(R.id.dragging, true); // its card stays where it is
        row.setBackground(Theme.createRoundRectDrawable(dp(12), Theme.getColor(Theme.key_windowBackgroundWhite)));
        row.animate().translationZ(dp(6)).setDuration(150).start();
    }

    @Override
    public void clearView(@NonNull RecyclerView view, @NonNull RecyclerView.ViewHolder holder) {
        super.clearView(view, holder);
        holder.itemView.animate().cancel();
        holder.itemView.setTranslationZ(0);
        holder.itemView.setTag(R.id.dragging, null);
        holder.itemView.setBackground(null);
        dropped();
    }
}
