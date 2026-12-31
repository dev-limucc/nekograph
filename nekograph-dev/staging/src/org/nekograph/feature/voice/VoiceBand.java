package org.nekograph.feature.voice;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

/** Keeps the tones a lower rate could hold, in 16 bit mono sound of a higher rate: two low passes of the second order in a row. */
final class VoiceBand {

    private final float b0, b1, b2, a1, a2;
    private final float[] x1 = new float[2], x2 = new float[2], y1 = new float[2], y2 = new float[2];

    /** @param kept the rate whose tones stay, below the rate of the sound */
    VoiceBand(int rate, int kept) {
        final double w = 2 * Math.PI * (kept * .45) / rate, cos = Math.cos(w), alpha = Math.sin(w) / Math.sqrt(2), a0 = 1 + alpha;
        b0 = b2 = (float) ((1 - cos) / 2 / a0);
        b1 = (float) ((1 - cos) / a0);
        a1 = (float) (-2 * cos / a0);
        a2 = (float) ((1 - alpha) / a0);
    }

    void process(ByteBuffer bytes, int count) {
        final ByteBuffer all = bytes.duplicate().order(ByteOrder.nativeOrder());
        all.clear();
        final ShortBuffer whole = all.asShortBuffer();
        final int start = bytes.position() / 2;
        for (int i = start; i < start + count / 2; i++) {
            float sample = whole.get(i);
            for (int stage = 0; stage < 2; stage++) {
                final float out = b0 * sample + b1 * x1[stage] + b2 * x2[stage] - a1 * y1[stage] - a2 * y2[stage];
                x2[stage] = x1[stage];
                x1[stage] = sample;
                y2[stage] = y1[stage];
                y1[stage] = sample = out;
            }
            whole.put(i, (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sample)));
        }
    }
}
