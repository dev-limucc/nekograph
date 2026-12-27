package org.nekograph.feature.bubble;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.util.LongSparseArray;

/** The few icons all bubbles draw, by color. */
final class SideIcons {

    private static final LongSparseArray<Drawable> icons = new LongSparseArray<>();

    private SideIcons() {
    }

    static Drawable get(Context context, int id, int tint) {
        final long key = (long) id << 32 | tint & 0xFFFFFF;
        Drawable icon = icons.get(key);
        if (icon == null) {
            icon = context.getApplicationContext().getDrawable(id).mutate();
            icon.setColorFilter(new PorterDuffColorFilter(tint | 0xFF000000, PorterDuff.Mode.SRC_IN));
            if (icons.size() > 40) icons.clear();
            icons.put(key, icon);
        }
        icon.setAlpha(tint >>> 24);
        return icon;
    }
}
