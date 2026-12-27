package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.TextView;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.Paint.Views.StickerCutOutBtn;

import java.util.Map;
import java.util.WeakHashMap;

/** Answers to choose from, as GlassButton of MaterialGlass: the one that matters in the accent, the others in its container. What Telegram writes in red is red glass. */
public final class GlassChoice {

    private static final Map<TextView, Integer> ASKED = new WeakHashMap<>();

    private GlassChoice() {
    }

    private static boolean main(View button) {
        return button.getTag() instanceof Integer && (int) button.getTag() == DialogInterface.BUTTON_POSITIVE;
    }

    /** color: Telegram's one for the text. theme: of the window it is in */
    public static int text(TextView button, int color, Theme.ResourcesProvider theme) {
        return text(button, main(button), color, theme);
    }

    private static int text(TextView button, boolean main, int color, Theme.ResourcesProvider theme) {
        ASKED.put(button, color);
        return GlassMelt.works() ? label(main, GlassTint.solid(color, theme), theme) : color;
    }

    /** The colour Telegram gave: with a new theme it renews only one that is still its own. */
    public static int asked(TextView view) {
        final Integer color = ASKED.get(view);
        return color == null ? view.getCurrentTextColor() : color;
    }

    private static int label(boolean main, int color, Theme.ResourcesProvider theme) {
        return main ? GlassTint.onAccent(theme) : color;
    }

    /** A plain background that comes after the colour of the words: they were made for the glass, so it stays. */
    public static boolean stays(View button, Drawable other) {
        return GlassMelt.works() && button.getBackground() instanceof GlassRim && !(other instanceof GlassRim);
    }

    public static Drawable face(TextView button, int color, Drawable theirs, Theme.ResourcesProvider theme) {
        if (!GlassMelt.works()) return theirs;
        if (button.getStateListAnimator() == null) GlassPress.apply(button, .02f);
        return face(main(button), color, 100, 0, theme).again(() -> button.setTextColor(asked(button)));
    }

    private static GlassRim face(boolean main, int color, int radius, int inset, Theme.ResourcesProvider theme) {
        color = GlassTint.solid(color, theme);
        return new GlassRim(dp(radius), main ? color : GlassTint.quiet(color, Theme.key_dialogBackground, theme), dp(inset));
    }

    /** The buttons at the end of a sheet. color: of the text of one that is not filled, 0 keeps it */
    public static void sheet(View button, boolean filled, int radius, int color, AnimatedTextView.AnimatedTextDrawable text, Theme.ResourcesProvider theme) {
        if (button instanceof StickerCutOutBtn) return; // it draws a small one of its own
        GlassRim.set(button, filled, radius);
        if (filled || color == 0 || !GlassMelt.works()) return;
        button.setBackground(face(false, color, radius, 0, theme).again(() -> sheet(button, false, radius, color, text, theme)));
        text.setTextColor(label(false, GlassTint.solid(color, theme), theme));
        GlassRim.plain(button);
    }

    /** One of the two over a chat: add to the contacts, or block. */
    @SuppressLint("ViewConstructor")
    public static final class Button extends TextView {

        private final boolean main;
        private final Theme.ResourcesProvider theme;

        public Button(Context context, boolean main, Theme.ResourcesProvider theme) {
            super(context);
            this.main = main;
            this.theme = theme;
            if (GlassMelt.works()) GlassPress.apply(this, .02f);
        }

        @Override
        public void setTextColor(int color) {
            super.setTextColor(text(this, main, color, theme));
            if (GlassMelt.works()) setBackground(face(main, color, 100, 4, theme).again(() -> setTextColor(asked(this))));
        }

        @Override
        public void setBackgroundDrawable(Drawable back) {
            if (!GlassMelt.works() || back instanceof GlassRim) super.setBackgroundDrawable(back);
        }
    }
}
