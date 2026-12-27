package org.nekograph.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Holiday;
import org.nekograph.feature.bubble.BubbleShape;
import org.nekograph.feature.bubble.Tick;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;

/** The looks of a chat that have rows on Telegram's page "Chat Settings" too, as in Telegraph: what falls behind the messages, their shape, their ticks. */
public final class LookRows {

    private static final Setting[] SETTINGS = {Holiday.chat, BubbleShape.style, Tick.style};
    private static final int[] ICONS = {R.drawable.menu_premium_effects, R.drawable.msg_msgbubble3, R.drawable.msg_seen};

    public static final int COUNT = SETTINGS.length;

    private LookRows() {
    }

    /** first: the place of the first one, or -1 when the page has none. */
    public static boolean has(int first, int position) {
        return first >= 0 && position >= first && position < first + COUNT;
    }

    public static void bind(TextCell row, int index) {
        final Setting s = SETTINGS[index];
        row.setSubtitle(null);
        row.setColors(Theme.key_windowBackgroundWhiteBlueText4, Theme.key_windowBackgroundWhiteBlueText4);
        row.setTextAndValueAndIcon(getString(s.title), getString(s.options[s.get()]), ICONS[index], index < COUNT - 1);
    }

    /** row: the tapped one. The effect is asked for here, the others have their own page, which builds this one again. */
    public static void open(BaseFragment page, View row, int index) {
        final Setting s = SETTINGS[index];
        if (s.open != null) {
            s.open.run(page);
            return;
        }
        final RecyclerView list = (RecyclerView) row.getParent();
        final int position = list.getChildAdapterPosition(row);
        Ask.pick(page, s, () -> {
            list.getAdapter().notifyItemChanged(position, s);
            // the messages above show it at once
            for (int i = 0; i < list.getChildCount(); i++) list.getChildAt(i).invalidate();
        });
    }
}
