package org.nekograph.feature.download;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Arrays;

/** Writes pictures one after another as a GIF that starts again at its end. Each has colours of its own; what is hardly seen is left out. */
final class GifWriter {

    /** The place of "nothing" among the 256 colours of a picture. */
    private static final int CLEAR = 255;
    /** Colours are counted with 5 bits for each of red, green and blue. */
    private static final int KINDS = 1 << 15;
    /** The codes of the format: 0-255 colours, then "forget all", "end" and what is learned, up to 12 bits. */
    private static final int RESET = 256, END = 257, FIRST = 258, LAST = 1 << 12;

    private final OutputStream out;
    private final int width, height;

    private final int[] count = new int[KINDS], red = new int[KINDS], green = new int[KINDS], blue = new int[KINDS], sorted = new int[KINDS];
    private final byte[] place = new byte[KINDS], palette = new byte[256 * 3];
    /** What is learned: a code and the colour behind it, and the code for both. */
    private final int[] known = new int[LAST * 4], codes = new int[LAST * 4];
    private final byte[] block = new byte[255];
    private int filled, bits, bitCount;

    GifWriter(OutputStream out, int width, int height) throws IOException {
        this.out = out;
        this.width = width;
        this.height = height;
        text("GIF89a");
        number(width);
        number(height);
        out.write(new byte[]{0x70, 0, 0});
        out.write(new byte[]{0x21, (byte) 0xFF, 11});
        text("NETSCAPE2.0");
        out.write(new byte[]{3, 1, 0, 0, 0});
    }

    /** @param pixels ARGB, not multiplied with the alpha. @param time in 1/100 of a second */
    void add(int[] pixels, int time) throws IOException {
        choose(pixels);
        // the place of this picture is empty again before the next one
        out.write(new byte[]{0x21, (byte) 0xF9, 4, 2 << 2 | 1});
        number(time);
        out.write(new byte[]{(byte) CLEAR, 0});
        out.write(0x2C);
        number(0);
        number(0);
        number(width);
        number(height);
        out.write(0x87);
        out.write(palette);
        pack(pixels);
    }

    void end() throws IOException {
        out.write(0x3B);
    }

    private void text(String text) throws IOException {
        for (int i = 0; i < text.length(); i++) out.write(text.charAt(i));
    }

    private void number(int n) throws IOException {
        out.write(n);
        out.write(n >> 8);
    }

    private static boolean isSeen(int pixel) {
        return pixel >>> 24 >= 128;
    }

    private static int kind(int pixel) {
        return pixel >> 9 & 0x7C00 | pixel >> 6 & 0x3E0 | pixel >> 3 & 0x1F;
    }

    /** Puts the colours of a picture into at most 255 groups; each becomes the middle of what is in it. */
    private void choose(int[] pixels) {
        for (int[] sum : new int[][]{count, red, green, blue}) Arrays.fill(sum, 0);
        for (int p : pixels) {
            if (!isSeen(p)) continue;
            final int kind = kind(p);
            count[kind]++;
            red[kind] += p >> 16 & 0xFF;
            green[kind] += p >> 8 & 0xFF;
            blue[kind] += p & 0xFF;
        }
        int used = 0;
        for (int kind = 0; kind < KINDS; kind++) if (count[kind] > 0) sorted[used++] = kind;
        final Group[] groups = new Group[CLEAR];
        int size = 0;
        if (used > 0) groups[size++] = new Group(0, used);
        while (size > 0 && size < CLEAR) {
            Group widest = groups[0];
            for (int i = 1; i < size; i++) if (groups[i].weight > widest.weight) widest = groups[i];
            if (widest.weight == 0) break;
            groups[size++] = widest.split();
        }
        for (int i = 0; i < size; i++) groups[i].write(i);
    }

    /** A part of the sorted colours. */
    private final class Group {

        private final int from;
        private int to, shift;
        /** How much a split would help: 0 for a single colour. */
        long weight;

        Group(int from, int to) {
            this.from = from;
            this.to = to;
            measure();
        }

        private void measure() {
            long all = 0;
            for (int i = from; i < to; i++) all += count[sorted[i]];
            int widest = 0;
            for (int s = 0; s <= 10; s += 5) {
                int min = 31, max = 0;
                for (int i = from; i < to; i++) {
                    final int part = sorted[i] >> s & 31;
                    min = Math.min(min, part);
                    max = Math.max(max, part);
                }
                if (max - min <= widest) continue;
                widest = max - min;
                shift = s;
            }
            weight = all * widest * widest;
        }

        /** Keeps one half of what is seen in it. @return the other half */
        Group split() {
            // sorted by the colour that differs most
            for (int i = from; i < to; i++) sorted[i] |= (sorted[i] >> shift & 31) << 15;
            Arrays.sort(sorted, from, to);
            long all = 0, half = 0;
            for (int i = from; i < to; i++) {
                sorted[i] &= KINDS - 1;
                all += count[sorted[i]];
            }
            int middle = from;
            while (middle < to - 1 && (middle == from || (half + count[sorted[middle]]) * 2 <= all)) half += count[sorted[middle++]];
            final Group other = new Group(middle, to);
            to = middle;
            measure();
            return other;
        }

        void write(int number) {
            long all = 0, r = 0, g = 0, b = 0;
            for (int i = from; i < to; i++) {
                final int kind = sorted[i];
                all += count[kind];
                r += red[kind];
                g += green[kind];
                b += blue[kind];
                place[kind] = (byte) number;
            }
            palette[number * 3] = (byte) (r / all);
            palette[number * 3 + 1] = (byte) (g / all);
            palette[number * 3 + 2] = (byte) (b / all);
        }
    }

    /** LZW as the format wants it: a row of colours that was there before becomes one code. */
    private void pack(int[] pixels) throws IOException {
        out.write(8);
        int size = 9, next = FIRST, row = -1;
        Arrays.fill(known, -1);
        put(RESET, size);
        for (int p : pixels) {
            final int colour = isSeen(p) ? place[kind(p)] & 0xFF : CLEAR;
            if (row < 0) {
                row = colour;
                continue;
            }
            final int longer = row << 8 | colour;
            int at = longer * 0x9E3779B1 >>> 18;
            while (known[at] != longer && known[at] >= 0) at = at + 1 & known.length - 1;
            if (known[at] == longer) {
                row = codes[at];
                continue;
            }
            put(row, size);
            if (next == 1 << size && size < 12) size++;
            if (next < LAST) {
                known[at] = longer;
                codes[at] = next++;
            } else {
                put(RESET, size);
                Arrays.fill(known, -1);
                size = 9;
                next = FIRST;
            }
            row = colour;
        }
        put(row, size);
        if (next == 1 << size && size < 12) size++;
        put(END, size);
        if (bitCount > 0) put(0, 8 - bitCount);
        flush();
        out.write(0);
    }

    /** The lowest bit first, in blocks of at most 255 bytes. */
    private void put(int code, int size) throws IOException {
        bits |= code << bitCount;
        bitCount += size;
        while (bitCount >= 8) {
            block[filled++] = (byte) bits;
            bits >>>= 8;
            bitCount -= 8;
            if (filled == block.length) flush();
        }
    }

    private void flush() throws IOException {
        if (filled == 0) return;
        out.write(filled);
        out.write(block, 0, filled);
        filled = 0;
    }
}
