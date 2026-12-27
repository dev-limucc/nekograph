package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Rect;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.EmptyTextProgressView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** A page with one list in rounded sections. */
public abstract class ListPage extends BarPage {

    protected RecyclerListView list;
    protected EmptyTextProgressView empty;
    private LinearLayout sides;

    protected abstract RecyclerListView.SelectionAdapter createAdapter();

    protected abstract void onRow(View row, int position);

    /** Text of the empty list, 0 for none. */
    protected int emptyText() {
        return 0;
    }

    protected void styleList() {
        list.setSections();
        list.setSectionsDrawBackground(true);
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return list;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        super.onInsets(left, top, right, bottom);
        if (sides != null) sides.setTranslationY(top + ActionBar.getCurrentActionBarHeight() + dp(4));
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fillBar();
        final FrameLayout root = new FrameLayout(context);
        list = new RecyclerListView(context);
        styleList();
        list.setVerticalScrollBarEnabled(false);
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setAdapter(createAdapter());
        list.setOnItemClickListener(this::onRow);
        root.addView(list, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        // above the list, which paints the background of the page
        if (emptyText() != 0) {
            empty = new EmptyTextProgressView(context);
            empty.setText(getString(emptyText()));
            empty.showTextView();
            root.addView(empty, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
            list.setEmptyView(empty);
        }
        return fragmentView = root;
    }

    protected final void addSearch(SimpleActionBarMenu menu, Consumer<String> find) {
        HeaderSearch.add(menu, find);
    }

    /** A switch over the whole width under the header; the list starts below it. */
    protected final void addSides(IntConsumer shown, int... names) {
        final Context context = getContext();
        sides = new LinearLayout(context);
        sides.setPadding(dp(4), dp(4), dp(4), dp(4));
        ThemeBind.fillBackground(sides, Theme.createRoundRectDrawable(dp(20), getThemedColor(Theme.key_windowBackgroundWhite)), ThemeBind.of(Theme.key_windowBackgroundWhite), resourceProvider);
        final TextView[] all = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int at = i;
            all[i] = new TextView(context);
            all[i].setText(getString(names[i]));
            all[i].setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            all[i].setTypeface(AndroidUtilities.bold());
            all[i].setGravity(Gravity.CENTER);
            all[i].setOnClickListener(v -> {
                paintSides(all, at);
                shown.accept(at);
            });
            sides.addView(all[i], LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f));
        }
        paintSides(all, 0);
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect out, @NonNull View row, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                out.top = parent.getChildAdapterPosition(row) == 0 ? dp(48) : 0;
            }
        });
        ((FrameLayout) fragmentView).addView(sides, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 40, Gravity.TOP, 12, 0, 12, 0));
    }

    private void paintSides(TextView[] all, int chosen) {
        for (int i = 0; i < all.length; i++) {
            all[i].setSelected(i == chosen);
            ThemeBind.textColor(all[i], i == chosen ? Theme.key_featuredStickers_addButton : Theme.key_windowBackgroundWhiteGrayText2, resourceProvider);
            ThemeBind.fillBackground(all[i], i == chosen ? Theme.createRoundRectDrawable(dp(16), Theme.multAlpha(getThemedColor(Theme.key_featuredStickers_addButton), .12f)) : null, ThemeBind.multAlpha(Theme.key_featuredStickers_addButton, .12f), resourceProvider);
        }
    }

    protected final void hideButtonOnScroll() {
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                if (dy != 0) button.setButtonVisible(dy < 0, true);
            }
        });
    }
}
