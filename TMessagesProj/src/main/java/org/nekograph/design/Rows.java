package org.nekograph.design;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.ui.Components.RecyclerListView;

import java.util.function.Function;
import java.util.function.IntSupplier;

/** A list whose rows are all of one kind and can all be tapped. */
public final class Rows<V extends View> extends RecyclerListView.SelectionAdapter {

    public interface Bind<V> {
        void row(V view, int position, boolean divider);
    }

    private final IntSupplier count;
    private final Function<Context, V> make;
    private final Bind<V> bind;

    public Rows(IntSupplier count, Function<Context, V> make, Bind<V> bind) {
        this.count = count;
        this.make = make;
        this.bind = bind;
    }

    @Override
    public int getItemCount() {
        return count.getAsInt();
    }

    @Override
    public boolean isEnabled(RecyclerView.ViewHolder holder) {
        return true;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new RecyclerListView.Holder(make.apply(parent.getContext()));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        bind.row((V) holder.itemView, position, position < getItemCount() - 1);
    }
}
