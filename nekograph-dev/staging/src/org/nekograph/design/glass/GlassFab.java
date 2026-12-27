package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.RectF;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.FragmentFloatingButton;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;

/** The two round buttons over a list are the same glass, over the list itself: the main one above it the small one. */
public final class GlassFab {

    private GlassFab() {
    }

    public static void glass(BlurredBackgroundDrawableViewFactory list, FragmentFloatingButton small, FragmentFloatingButton big) {
        if (!GlassMelt.works()) return;
        small.setGlass(piece(list, small, false));
        big.setGlass(piece(list, big, true));
    }

    private static BlurredBackgroundDrawable piece(BlurredBackgroundDrawableViewFactory list, FragmentFloatingButton button, boolean main) {
        final BlurredBackgroundDrawable glass = list.create(button).setColorProvider(new Body(main)).setRadius(dp(24)).setPadding(main ? 0 : dp(5.66f));
        GlassMelt.piece(button, glass);
        return glass;
    }

    /** Telegram takes a picture of the list for its bars alone. other: there is one at the bottom already. @return whether there is one now */
    public static boolean seen(RectF bottom, boolean other, View page, FragmentFloatingButton big) {
        if (big == null || big.getHeight() == 0 || !(big.getTag(R.id.neko_glass_piece) instanceof BlurredBackgroundDrawable)) return other;
        final float top = big.getTop() - dp(120), low = big.getBottom() + dp(24);
        if (other) bottom.union(0, top, page.getWidth(), low);
        else bottom.set(big.getLeft() - dp(24), top, big.getRight() + dp(24), low);
        return true;
    }

    /** Telegram has given the sign its colour. */
    public static void colors(FragmentFloatingButton button, BlurredBackgroundDrawable glass) {
        if (glass == null || !(glass.getColorProvider() instanceof Body)) return;
        glass.updateColors();
        if (((Body) glass.getColorProvider()).main) button.setBackground(null);
    }

    /** The one that comes out of the other one. */
    static boolean small(View button) {
        final Object glass = button.getTag(R.id.neko_glass_piece);
        return glass instanceof BlurredBackgroundDrawable && !(((BlurredBackgroundDrawable) glass).getColorProvider() instanceof Body && ((Body) ((BlurredBackgroundDrawable) glass).getColorProvider()).main);
    }

    /** The main one is full of the accent, the small one has the ground that Telegram gives it. */
    private static final class Body implements BlurredBackgroundColorProvider {

        private final boolean main;

        Body(boolean main) {
            this.main = main;
        }

        @Override
        public int getBackgroundColor() {
            return main ? GlassTint.accent() : Theme.multAlpha(Theme.getColor(Theme.key_dialogBackground), .85f);
        }

        @Override
        public int getShadowColor() {
            return GlassTint.dark() ? 0x40000000 : 0x26000000;
        }

        @Override
        public int getStrokeColorTop() {
            return 0;
        }

        @Override
        public int getStrokeColorBottom() {
            return 0;
        }
    }
}
