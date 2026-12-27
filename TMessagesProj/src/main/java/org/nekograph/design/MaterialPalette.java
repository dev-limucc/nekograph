package org.nekograph.design;

import android.content.Context;
import android.graphics.Color;
import android.os.Build;

import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;

/**
 * Four tonal colour ranges, each readable at any brightness (CIE L*, 0 black to 100 white).
 * They come from the phone's own Material You colours, or are computed from one seed colour.
 */
public final class MaterialPalette {

    public static final int DEFAULT_SEED = 0xFF3F7CAC;

    /** L* of the system colour steps 0, 10, 50, 100 ... 1000 */
    private static final int[] SYSTEM_TONES = {100, 99, 95, 90, 80, 70, 60, 49, 40, 30, 20, 10, 0};
    private static final int[] SEED_TONES = {100, 98, 95, 90, 80, 70, 60, 50, 40, 30, 20, 10, 0};

    /** main colour, quiet greys, greys with a little colour */
    public final Range accent, neutral, neutralVariant;

    private MaterialPalette(Range accent, Range neutral, Range neutralVariant) {
        this.accent = accent;
        this.neutral = neutral;
        this.neutralVariant = neutralVariant;
    }

    public static boolean hasSystemColors() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    @RequiresApi(Build.VERSION_CODES.S)
    public static MaterialPalette system(Context context) {
        return new MaterialPalette(
                Range.of(context, android.R.color.system_accent1_0),
                Range.of(context, android.R.color.system_neutral1_0),
                Range.of(context, android.R.color.system_neutral2_0));
    }

    public static MaterialPalette seed(int color) {
        return from(color, 32);
    }

    /** The main colour is at least this strong, unless it is a grey. */
    static MaterialPalette from(int color, double least) {
        final double[] lab = new double[3];
        ColorUtils.colorToLAB(color, lab);
        final double chroma = Math.hypot(lab[1], lab[2]), hue = Math.atan2(lab[2], lab[1]);
        return new MaterialPalette(Range.of(hue, chroma < 6 ? chroma : Math.max(least, chroma)), Range.of(hue, Math.min(chroma, 3)), Range.of(hue, Math.min(chroma, 7)));
    }

    /** Changes when any of the colours change. */
    @Override
    public int hashCode() {
        return (accent.hash() * 31 + neutral.hash()) * 31 + neutralVariant.hash();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MaterialPalette && o.hashCode() == hashCode();
    }

    public static final class Range {
        private final int[] colors;
        private final int[] tones;

        private Range(int[] colors, int[] tones) {
            this.colors = colors;
            this.tones = tones;
        }

        /** The 13 steps of a system range have consecutive resource ids. */
        private static Range of(Context context, int firstId) {
            final int[] colors = new int[SYSTEM_TONES.length];
            for (int i = 0; i < colors.length; i++) colors[i] = context.getColor(firstId + i);
            return new Range(colors, SYSTEM_TONES);
        }

        private static Range of(double hue, double chroma) {
            final int[] colors = new int[SEED_TONES.length];
            for (int i = 0; i < colors.length; i++) {
                final double tone = SEED_TONES[i];
                // very light and very dark colours cannot hold much chroma
                final double c = chroma * Math.min(1, Math.min(tone, 100 - tone) / 38);
                colors[i] = ColorUtils.LABToColor(tone, c * Math.cos(hue), c * Math.sin(hue));
            }
            return new Range(colors, SEED_TONES);
        }

        public int tone(double tone) {
            if (tone >= 100) return colors[0];
            for (int i = 1; i < tones.length; i++) {
                if (tone >= tones[i]) {
                    return 0xFF000000 | ColorUtils.blendARGB(colors[i], colors[i - 1], (float) ((tone - tones[i]) / (tones[i - 1] - tones[i])));
                }
            }
            return Color.BLACK;
        }

        private int hash() {
            return java.util.Arrays.hashCode(colors);
        }
    }
}
