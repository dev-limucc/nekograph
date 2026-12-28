package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.FilterTabsView;

import java.util.List;

/** The quiet line between our tabs and the folders of the account. It has room of its own, so the mark of the open tab never lies on it. */
public final class TabBorder extends RecyclerView.ItemDecoration {

    private static final int ROOM = 9, HEIGHT = 16;
    private static final float STRENGTH = .3f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Theme.ResourcesProvider colors;
    private final int color;
    /** Of the tab behind the line; 0 without a line. */
    private int place;

    private TabBorder(Theme.ResourcesProvider colors, int color) {
        this.colors = colors;
        this.color = color;
    }

    /** Whenever the tabs of the chat list or of the forward sheet are made. No line without ours, and none at an end of the bar. */
    public static void show(FilterTabsView bar, List<DialogFilter> tabs, Theme.ResourcesProvider colors) {
        final boolean list = bar.getTag() != TabLook.FORWARD;
        TabBorder border = of(bar);
        if (border == null) {
            bar.setTag(R.id.neko_tab_border, border = new TabBorder(colors, list ? Theme.key_actionBarTabUnactiveText : Theme.key_dialogTextBlack));
            bar.getTabsContainer().addItemDecoration(border);
        }
        final int place = Tabs.border(list ? TabLook.LIST : TabLook.FORWARD, tabs);
        border.place = place < tabs.size() && tabs.stream().anyMatch(f -> Tabs.kind(f) == Tabs.BUILT_IN) ? place : 0;
    }

    private static TabBorder of(FilterTabsView bar) {
        return (TabBorder) bar.getTag(R.id.neko_tab_border);
    }

    /** What the line takes from the width of the bar. */
    public static int room(FilterTabsView bar) {
        final TabBorder border = of(bar);
        return border == null || border.place == 0 ? 0 : dp(ROOM);
    }

    /** What lies between this tab and the one before it. */
    public static int before(FilterTabsView bar, int tab) {
        return tab > 0 && of(bar) != null && of(bar).place == tab ? dp(ROOM) : 0;
    }

    @Override
    public void getItemOffsets(@NonNull Rect out, @NonNull View tab, @NonNull RecyclerView list, @NonNull RecyclerView.State state) {
        out.set(place > 0 && list.getChildAdapterPosition(tab) == place ? dp(ROOM) : 0, 0, 0, 0);
    }

    /** It stays where it is while a tab beside it is dragged or changes its place. */
    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView list, @NonNull RecyclerView.State state) {
        final RecyclerView.ViewHolder behind = place == 0 ? null : list.findViewHolderForAdapterPosition(place);
        if (behind == null) return;
        final float x = behind.itemView.getLeft() - dp(ROOM) / 2f, middle = list.getHeight() / 2f, half = Math.max(1, dp(1)) / 2f;
        paint.setColor(Theme.multAlpha(Theme.getColor(color, colors), STRENGTH));
        canvas.drawRoundRect(x - half, middle - dp(HEIGHT) / 2f, x + half, middle + dp(HEIGHT) / 2f, half, half, paint);
    }
}
