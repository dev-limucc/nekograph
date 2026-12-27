package org.nekograph.feature.stats;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.Emoji;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The emojis that were used most, each over its number. */
final class EmojiRow extends UItem.UItemFactory<LinearLayout> {
    static { setup(new EmojiRow()); }

    private static final int MOST = 5;

    /** null when there are none. */
    static UItem of(Count count) {
        final List<String> shown = new ArrayList<>();
        for (Map.Entry<String, Integer> emoji : Count.top(count.emojis, count.emojis.size())) {
            if (shown.size() == 2 * MOST) break;
            if (Emoji.getEmojiDrawable(emoji.getKey()) == null) continue;
            shown.add(emoji.getKey());
            shown.add(StatRows.number(emoji.getValue()));
        }
        if (shown.isEmpty()) return null;
        final UItem item = UItem.ofFactory(EmojiRow.class);
        item.texts = shown.toArray(new String[0]);
        return item;
    }

    @Override
    public LinearLayout createView(Context context, RecyclerListView list, int account, int guid, Theme.ResourcesProvider colors) {
        final LinearLayout row = new LinearLayout(context);
        row.setLayoutParams(new RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        row.setPadding(dp(9), dp(4), dp(9), dp(12));
        for (int i = 0; i < MOST; i++) {
            final LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            column.addView(StatRows.line(context, 28, Theme.key_windowBackgroundWhiteBlackText, colors), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            column.addView(StatRows.line(context, 13, Theme.key_windowBackgroundWhiteGrayText2, colors), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            row.addView(column, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        }
        return row;
    }

    @Override
    public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView list) {
        for (int i = 0; i < MOST; i++) {
            final LinearLayout column = (LinearLayout) ((LinearLayout) view).getChildAt(i);
            final TextView emoji = (TextView) column.getChildAt(0);
            final boolean used = 2 * i < item.texts.length;
            emoji.setText(used ? Emoji.replaceEmoji(item.texts[2 * i], emoji.getPaint().getFontMetricsInt(), false) : null);
            ((TextView) column.getChildAt(1)).setText(used ? item.texts[2 * i + 1] : null);
        }
    }

    @Override
    public boolean isClickable() {
        return false;
    }
}
