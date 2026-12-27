package org.nekograph.design;

import androidx.core.graphics.ColorUtils;

/** A theme makes its colours for the places it knows. Where ours puts one on another ground, this keeps it readable; the themes of Telegram pass as they are. */
public final class Readable {

    /** Text on our glass: every theme and accent of Telegram has 4 or more there. */
    public static final float TEXT = 3.9f;
    /** What stands on a ground that it was not made for. */
    public static final float READ = 3f;
    /** On its own ground the taste of a theme counts, as long as something can be seen at all: the palest colour of Telegram has 1.96. */
    public static final float SEEN = 1.9f;
    private static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF;

    private Readable() {
    }

    public static double contrast(int color, int ground) {
        return ColorUtils.calculateContrast(color, ground | BLACK);
    }

    /** The colour itself, or as much of black or white in it as it needs. */
    public static int text(int color, int ground) {
        if (contrast(color, ground) >= TEXT) return color;
        final int far = far(ground);
        for (float part = .2f; part < 1; part += .2f) {
            final int mixed = ColorUtils.blendARGB(color | BLACK, far, part);
            if (contrast(mixed, ground) >= TEXT) return mixed;
        }
        return far;
    }

    /** A sign, or black or white in its place where nobody would see it. */
    public static int seen(int sign, int ground) {
        return contrast(sign, ground) < SEEN ? far(ground) : sign;
    }

    /** Black or white. */
    public static int far(int ground) {
        return contrast(BLACK, ground) > contrast(WHITE, ground) ? BLACK : WHITE;
    }
}
