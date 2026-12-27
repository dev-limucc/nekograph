package org.nekograph.feature.voice;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.Random;

/** Changes 16 bit mono sound while it is recorded. As much comes out as goes in, a little later. */
final class VoiceFilter {

    enum Kind {ROBOT, ALIEN, HOARSE, PITCH, ECHO, NOISE}

    /** The longest window; the waves are laid down for it. */
    private static final int SIZE = 2048;

    private final Kind kind;
    private final float factor, level;
    private final Random random = new Random();

    /** The samples of a window, from the start of one to the start of the next, and the highest tone in it. */
    private final int length, step, top;
    private final float[] window, in, out, re, im;
    private final float[] lastPhase, sumPhase, size, turn;
    private int filled;

    private final float[] echo;
    private int echoAt;

    /**
     * @param factor for PITCH: 2 is one octave up
     * @param level  loudness of the echo or the noise, 0 to 1
     * @param delay  of the echo in seconds
     */
    VoiceFilter(Kind kind, int rate, float factor, float level, float delay) {
        this.kind = kind;
        this.factor = factor;
        this.level = level;
        echo = new float[Math.max(1, (int) (rate * delay))];
        // at most 50 ms: a longer window blurs the words
        length = Math.min(SIZE, Integer.highestOneBit(rate / 20));
        step = length / 4;
        top = length / 2;
        window = new float[length];
        in = new float[length];
        out = new float[length];
        re = new float[length];
        im = new float[length];
        lastPhase = new float[top + 1];
        sumPhase = new float[top + 1];
        size = new float[top + 1];
        turn = new float[top + 1];
        for (int i = 0; i < length; i++) window[i] = (float) (.5 - .5 * Math.cos(2 * Math.PI * i / length));
    }

    void process(ByteBuffer bytes, int count) {
        final ByteBuffer all = bytes.duplicate().order(ByteOrder.nativeOrder());
        all.clear();
        final ShortBuffer whole = all.asShortBuffer();
        final int start = bytes.position() / 2;
        for (int i = start; i < start + count / 2; i++) whole.put(i, limit(next(whole.get(i))));
    }

    private static short limit(float value) {
        return (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
    }

    private float next(float sample) {
        switch (kind) {
            case ECHO:
                final float old = echo[echoAt];
                echo[echoAt] = sample * level + old * .45f;
                echoAt = (echoAt + 1) % echo.length;
                return sample + old;
            case NOISE:
                return sample + (float) random.nextGaussian() * level * 3000;
            default:
                final float result = out[filled];
                in[length - step + filled] = sample;
                if (++filled == step) {
                    filled = 0;
                    frame();
                }
                return result;
        }
    }

    /** One step of overlapping windows: into frequencies, changed, and back. */
    private void frame() {
        for (int i = 0; i < length; i++) {
            re[i] = in[i] * window[i];
            im[i] = 0;
        }
        fft(false);
        change();
        for (int i = 1; i < top; i++) {
            re[length - i] = re[i];
            im[length - i] = -im[i];
        }
        im[0] = im[top] = 0;
        fft(true);
        System.arraycopy(out, step, out, 0, length - step);
        for (int i = length - step; i < length; i++) out[i] = 0;
        for (int i = 0; i < length; i++) out[i] += re[i] * window[i] / 1.5f;
        System.arraycopy(in, step, in, 0, length - step);
    }

    private void change() {
        if (kind == Kind.PITCH) {
            shift();
            return;
        }
        for (int i = 0; i <= top; i++) {
            if (kind == Kind.ALIEN) {
                im[i] = -im[i];
                continue;
            }
            final double loud = Math.hypot(re[i], im[i]), phase = kind == Kind.ROBOT ? i * Math.PI : random.nextDouble() * 2 * Math.PI;
            re[i] = (float) (loud * Math.cos(phase));
            im[i] = (float) (loud * Math.sin(phase));
        }
    }

    /** Every tone moves to factor times its frequency; its exact frequency comes from how far its phase went in one step. */
    private void shift() {
        final double wave = 2 * Math.PI * step / length;
        final float[] newSize = new float[top + 1], newTurn = new float[top + 1];
        for (int i = 0; i <= top; i++) {
            final float phase = (float) Math.atan2(im[i], re[i]);
            size[i] = (float) Math.hypot(re[i], im[i]);
            final double off = phase - lastPhase[i] - i * wave;
            turn[i] = (float) (i * wave + off - 2 * Math.PI * Math.rint(off / (2 * Math.PI)));
            lastPhase[i] = phase;
        }
        for (int i = 0; i <= top; i++) {
            final int to = Math.round(i * factor);
            if (to > top) break;
            newSize[to] += factor > 1 ? size[i] * 1.6f : size[i];
            newTurn[to] = turn[i] * factor;
        }
        for (int i = 0; i <= top; i++) {
            sumPhase[i] = (float) ((sumPhase[i] + newTurn[i]) % (2 * Math.PI));
            re[i] = (float) (newSize[i] * Math.cos(sumPhase[i]));
            im[i] = (float) (newSize[i] * Math.sin(sumPhase[i]));
        }
    }

    private void fft(boolean back) {
        for (int i = 1, j = 0; i < length; i++) {
            int bit = top;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i >= j) continue;
            final float r = re[i], m = im[i];
            re[i] = re[j];
            im[i] = im[j];
            re[j] = r;
            im[j] = m;
        }
        for (int part = 2; part <= length; part <<= 1) {
            final int half = part / 2, skip = SIZE / part;
            for (int k = 0; k < half; k++) {
                final float c = COS[k * skip], s = back ? SIN[k * skip] : -SIN[k * skip];
                for (int a = k; a < length; a += part) {
                    final int b = a + half;
                    final float r = re[b] * c - im[b] * s, m = re[b] * s + im[b] * c;
                    re[b] = re[a] - r;
                    im[b] = im[a] - m;
                    re[a] += r;
                    im[a] += m;
                }
            }
        }
        if (back) for (int i = 0; i < length; i++) re[i] /= length;
    }

    private static final float[] COS = new float[SIZE / 2], SIN = new float[SIZE / 2];

    static {
        for (int i = 0; i < COS.length; i++) {
            COS[i] = (float) Math.cos(2 * Math.PI * i / SIZE);
            SIN[i] = (float) Math.sin(2 * Math.PI * i / SIZE);
        }
    }
}
