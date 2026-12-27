package org.nekograph.feature.files;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** A file that Android reads as an app: a manifest and nothing else. Without code and signature it can never be installed. */
final class MadeApp {

    private static final String SPACE = "http://schemas.android.com/apk/res/android";
    /** Android knows the attributes by these numbers, not by their names. */
    private static final String[] NAMES = {"label", "name", "permission", "versionName", "targetSdkVersion"};
    private static final int[] IDS = {0x01010001, 0x01010003, 0x01010006, 0x0101021c, 0x01010270};

    private static final int NONE = -1, TEXT = 0x03000008, NUMBER = 0x10000008;

    private final List<String> words = new ArrayList<>(Arrays.asList(NAMES));
    private final ByteArrayOutputStream nodes = new ByteArrayOutputStream();

    /** @param guard the right that Android itself needs to use the only service of the app, or null: no service */
    static void write(File to, String id, String label, String guard, String... rights) throws IOException {
        final MadeApp app = new MadeApp();
        app.node(0x0100, app.word("android"), app.word(SPACE));
        app.start("manifest", "versionName", "1.0", "package", id);
        app.start("uses-sdk", "targetSdkVersion", 30);
        app.end("uses-sdk");
        for (String right : rights) {
            app.start("uses-permission", "name", right);
            app.end("uses-permission");
        }
        app.start("application", "label", label);
        if (guard != null) {
            app.start("service", "name", ".Helper", "permission", guard);
            app.end("service");
        }
        app.end("application");
        app.end("manifest");
        app.node(0x0101, app.word("android"), app.word(SPACE));
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(to))) {
            zip.putNextEntry(new ZipEntry("AndroidManifest.xml"));
            zip.write(app.file());
            zip.closeEntry();
        }
    }

    private int word(String text) {
        if (!words.contains(text)) words.add(text);
        return words.indexOf(text);
    }

    private static void put(ByteArrayOutputStream to, int... numbers) {
        for (int n : numbers) for (int i = 0; i < 4; i++) to.write(n >> 8 * i);
    }

    /** All nodes begin with their kind and size, the line in the source and the place of a comment. */
    private void node(int kind, int... rest) {
        put(nodes, kind | 16 << 16, 16 + 4 * rest.length, 1, NONE);
        put(nodes, rest);
    }

    /** @param attributes name, value, name, value; those with a number first, in the order of the numbers */
    private void start(String tag, Object... attributes) {
        final int count = attributes.length / 2;
        final int[] all = new int[5 + 5 * count];
        all[0] = NONE;
        all[1] = word(tag);
        all[2] = 20 | 20 << 16;
        all[3] = count;
        for (int i = 0; i < count; i++) {
            final int name = word((String) attributes[2 * i]), at = 5 + 5 * i;
            final Object value = attributes[2 * i + 1];
            all[at] = name < NAMES.length ? word(SPACE) : NONE;
            all[at + 1] = name;
            all[at + 2] = value instanceof String ? word((String) value) : NONE;
            all[at + 3] = value instanceof String ? TEXT : NUMBER;
            all[at + 4] = value instanceof String ? word((String) value) : (Integer) value;
        }
        node(0x0102, all);
    }

    private void end(String tag) {
        node(0x0103, NONE, word(tag));
    }

    private byte[] file() throws IOException {
        final ByteArrayOutputStream texts = new ByteArrayOutputStream();
        final int[] starts = new int[words.size()];
        for (int i = 0; i < starts.length; i++) {
            final String text = words.get(i);
            starts[i] = texts.size();
            texts.write(text.length());
            texts.write(text.length() >> 8);
            texts.write(text.getBytes(StandardCharsets.UTF_16LE));
            texts.write(0);
            texts.write(0);
        }
        while (texts.size() % 4 != 0) texts.write(0);
        final int head = 28 + 4 * starts.length, ids = 8 + 4 * IDS.length;
        final ByteArrayOutputStream file = new ByteArrayOutputStream();
        put(file, 0x0003 | 8 << 16, 8 + head + texts.size() + ids + nodes.size());
        put(file, 0x0001 | 28 << 16, head + texts.size(), starts.length, 0, 0, head, 0);
        put(file, starts);
        file.write(texts.toByteArray());
        put(file, 0x0180 | 8 << 16, ids);
        put(file, IDS);
        file.write(nodes.toByteArray());
        return file.toByteArray();
    }
}
