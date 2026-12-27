package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.glass.GlassTabView;

/** One pill of glass behind the chosen tab; it slides, where Telegram fades one out and another one in. */
public final class GlassTabs {

    private static final float TINT = .09f;
    private static final RectF PILL = new RectF();

    private GlassTabs() {
    }

    /** held: a finger pulls the pill to this middle and width */
    public static void draw(Canvas canvas, ViewGroup bar, boolean held, float middle, float width, Theme.ResourcesProvider colors) {
        final GlassBead pill = GlassBead.of(bar);
        if (held) {
            pill.put(middle - width / 2, middle + width / 2);
        } else {
            float left = 0, right = 0, pulled = 0;
            View chosen = null;
            for (int i = 0; i < bar.getChildCount(); i++) {
                final View v = bar.getChildAt(i);
                if (!(v instanceof GlassTabView) || v.getVisibility() != View.VISIBLE || v.getWidth() == 0) continue;
                final float part = ((GlassTabView) v).pulled();
                if (part > 0) {
                    pulled += part;
                    left += part * v.getX();
                    right += part * (v.getX() + v.getWidth());
                }
                if (((GlassTabView) v).isTabSelected()) chosen = v;
            }
            if (pulled > 0) pill.put(left / pulled, right / pulled);
            else if (chosen != null) pill.follow(bar, chosen.getX(), chosen.getX() + chosen.getWidth());
            else return;
        }
        PILL.set(pill.left.at, bar.getPaddingTop(), pill.right.at, bar.getHeight() - bar.getPaddingBottom());
        Glass.draw(canvas, PILL, PILL.height() / 2, Theme.multAlpha(Theme.getColor(Theme.key_glass_tabSelected, colors), TINT), null);
    }

    /** The pill of the folders and of the tabs above lists. */
    public static void pill(Canvas canvas, GradientDrawable pill) {
        if (!Glass.on() || Build.VERSION.SDK_INT < 33 || pill.getColor() == null) {
            pill.draw(canvas);
            return;
        }
        PILL.set(pill.getBounds());
        Glass.draw(canvas, PILL, dp(16), color(pill), null);
    }

    /** The colour of the theme as Telegram has it there, a little stronger: glass hides some of it. */
    static int color(GradientDrawable pill) {
        final float seen = pill.getAlpha() / 255f * (GlassTint.dark() ? 2.6f : 1.6f);
        return Theme.multAlpha(pill.getColor().getDefaultColor(), Math.min(1, seen));
    }
}
