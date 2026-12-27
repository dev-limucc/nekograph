package org.nekograph.feature.select;

import android.view.View;

/** An entry that does something of its own when it is held. A hold takes the way of the tap, so a page has to know only one; {@link #now} tells which it is. */
public final class Hold {

    private static boolean now;

    private Hold() {
    }

    public static void on(View entry) {
        entry.setOnLongClickListener(v -> {
            now = true;
            try {
                v.performClick();
            } finally {
                now = false;
            }
            return true;
        });
    }

    /** What is handled now was held, not tapped. */
    public static boolean now() {
        return now;
    }
}
