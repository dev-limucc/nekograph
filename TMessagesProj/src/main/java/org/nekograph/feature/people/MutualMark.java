package org.nekograph.feature.people;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.ui.Cells.UserCell;

/** The mark of a mutual contact at the end of a row. Telegram's place for a picture is the start, and there most rows have the photo. */
public final class MutualMark {

    private MutualMark() {
    }

    /** @param rank the word "admin" or a tag; it has the same place and goes first. Null in rows that never have one */
    public static void show(UserCell row, ImageView mark, TextView rank, int picture) {
        final boolean taken = rank != null && rank.getVisibility() == View.VISIBLE && rank.length() > 0, on = picture != 0 && !taken;
        if (!on && mark.getVisibility() != View.VISIBLE) return;
        mark.setVisibility(on ? View.VISIBLE : View.GONE);
        if (on) mark.setImageResource(picture);
        row.setRightPadding(on ? dp(24) : 0, !taken, true);
    }
}
