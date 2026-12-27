package org.nekograph.feature.categories;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.RecyclerListView;

/** Four cells in a row, in a bottom sheet: as high as needed, but the list behind it stays visible. */
public abstract class CategoryGrid extends RecyclerListView {

    private final int rowHeight;

    public CategoryGrid(Context context, boolean named) {
        super(context);
        rowHeight = named ? 104 : 72;
        setLayoutManager(new GridLayoutManager(context, 4));
        setPadding(dp(8), 0, dp(8), dp(8));
        setClipToPadding(false);
        setVerticalScrollBarEnabled(false);
        setAdapter(new SelectionAdapter() {
            @Override
            public boolean isEnabled(RecyclerView.ViewHolder holder) {
                return true;
            }

            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
                return new Holder(new CategoryCell(context, named));
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                bind((CategoryCell) holder.itemView, position);
            }

            @Override
            public int getItemCount() {
                return count();
            }
        });
    }

    public abstract int count();

    public abstract void bind(CategoryCell cell, int position);

    @Override
    protected void onMeasure(int w, int h) {
        final int rows = (count() + 3) / 4;
        final int height = Math.min(rows * dp(rowHeight) + dp(8), (int) (AndroidUtilities.displaySize.y * .5f));
        super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
    }
}
