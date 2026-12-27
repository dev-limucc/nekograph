package org.nekograph.feature.voice;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** A tone of 220 Hz and speech-like pulses through every filter: strongest frequency, loudness, time. */
public final class Check {
    static final int RATE = 48000;

    public static void main(String[] a) {
        run("pitch +12 (440 Hz)", VoiceFilter.Kind.PITCH, 2f, 440);
        run("pitch  +9 (370 Hz)", VoiceFilter.Kind.PITCH, (float) Math.pow(2, 9 / 12.), 370);
        run("pitch  -8 (139 Hz)", VoiceFilter.Kind.PITCH, (float) Math.pow(2, -8 / 12.), 139);
        run("pitch   0 (220 Hz)", VoiceFilter.Kind.PITCH, 1f, 220);
        run("robot", VoiceFilter.Kind.ROBOT, 1, 0);
        run("alien", VoiceFilter.Kind.ALIEN, 1, 0);
        run("hoarse", VoiceFilter.Kind.HOARSE, 1, 0);
        run("echo", VoiceFilter.Kind.ECHO, 1, 220);
        run("noise", VoiceFilter.Kind.NOISE, 1, 220);
    }

    static void run(String name, VoiceFilter.Kind kind, float factor, int want) {
        final VoiceFilter f = new VoiceFilter(kind, RATE, factor, .7f, .1f);
        final int n = RATE * 3, chunk = 1920;
        final float[] out = new float[n];
        final ByteBuffer b = ByteBuffer.allocateDirect(chunk * 2).order(ByteOrder.nativeOrder());
        final long t = System.nanoTime();
        for (int at = 0; at + chunk <= n; at += chunk) {
            for (int i = 0; i < chunk; i++) b.putShort(i * 2, (short) (8000 * Math.sin(2 * Math.PI * 220 * (at + i) / RATE)));
            b.position(0);
            f.process((ByteBuffer) b.duplicate().position(0), chunk * 2); // a duplicate forgets the byte order, as in calls
            for (int i = 0; i < chunk; i++) out[at + i] = b.getShort(i * 2);
        }
        final double ms = (System.nanoTime() - t) / 1e6;
        double sum = 0, best = 0;
        int hz = 0;
        for (int i = RATE; i < 2 * RATE; i++) sum += out[i] * out[i];
        for (int k = 50; k < 2000; k++) {
            double r = 0, m = 0;
            for (int i = RATE; i < 2 * RATE; i++) { r += out[i] * Math.cos(2 * Math.PI * k * i / RATE); m += out[i] * Math.sin(2 * Math.PI * k * i / RATE); }
            if (Math.hypot(r, m) > best) { best = Math.hypot(r, m); hz = k; }
        }
        System.out.printf("%-20s strongest %4d Hz, loudness %5.0f (in 5657), %4.1f ms for 1 s%s%n", name, hz, Math.sqrt(sum / RATE), ms / 3, want == 0 ? "" : Math.abs(hz - want) <= 2 ? "  OK" : "  WRONG");
    }
}
