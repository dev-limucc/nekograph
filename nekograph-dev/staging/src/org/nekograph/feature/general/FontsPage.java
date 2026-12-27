package org.nekograph.feature.general;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.View;
import android.widget.TextView;

import org.nekograph.core.Restart;
import org.nekograph.core.Setting;
import org.nekograph.design.FilePick;
import org.nekograph.design.ListPage;
import org.nekograph.design.Rows;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Cells.RadioButtonCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.RecyclerListView;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** What one of the fonts can be, each written in itself. A tap uses it. */
final class FontsPage extends ListPage {

    /** All letters that are needed here: Latin, Uzbek in both writings, Russian. */
    static final String SAMPLE = "The quick brown fox 0123. Oʻzbek, gʻoz\nСъешь ещё булок. Ўзбек, қўй, ғоз, ҳаво";
    private static final String EMOJI_SAMPLE = "😀 😍 😂 👍 🔥 🎉 🐱 🍎";
    private static final int TABLE_OF_LETTERS = 0x636D6170;

    private static final class Row {
        /** null for the one that asks for a file */
        final String value;
        /** Where the font lies when it came from the user. */
        final File file;
        final Typeface look;

        Row(String value, File file, Typeface look) {
            this.value = value;
            this.file = file;
            this.look = look;
        }
    }

    private final Setting font;
    private final List<Row> rows = new ArrayList<>();
    private final Rows<RadioButtonCell> adapter = new Rows<>(rows::size, RadioButtonCell::new, this::fill);

    FontsPage(Setting font) {
        this.font = font;
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(font.title);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return adapter;
    }

    @Override
    public boolean onFragmentCreate() {
        show();
        return super.onFragmentCreate();
    }

    @Override
    protected void onRow(View view, int position) {
        final Row row = rows.get(position);
        if (now().equals(row.value)) return;
        if (row.value == null) FilePick.open(this, uri -> take(null, uri));
        else if (row.file != null) take(row.value, Uri.fromFile(row.file));
        else use(row.value);
    }

    private String now() {
        return font.getText(UserConfig.selectedAccount);
    }

    private void fill(RadioButtonCell cell, int position, boolean divider) {
        final Row row = rows.get(position);
        final boolean shown = row.look != null, emoji = font == Fonts.emoji;
        cell.setTextAndValue(row.value == null ? getString(R.string.NekoFontFile) : Fonts.name(row.value), emoji ? EMOJI_SAMPLE : SAMPLE, divider, now().equals(row.value));
        cell.valueTextView.setTypeface(row.look);
        cell.valueTextView.setVisibility(shown ? View.VISIBLE : View.GONE);
        final TextView name = (TextView) cell.getChildAt(1);
        name.setTypeface(emoji ? null : row.look);
        name.setPadding(0, 0, 0, shown ? 0 : dp(12));
    }

    /** @param name what it is called, null when the file knows it */
    private void take(String name, Uri from) {
        MediaFile.disk.postRunnable(() -> {
            final String called = name == null ? String.valueOf(MediaController.getFileName(from)) : name;
            final boolean taken = Fonts.take(font, from);
            AndroidUtilities.runOnUIThread(() -> {
                if (taken) {
                    use(called);
                    show();
                } else {
                    BulletinFactory.of(this).createErrorBulletin(getString(R.string.NekoFontWrong)).show();
                }
            });
        });
    }

    private void use(String value) {
        font.setText(UserConfig.selectedAccount, value);
        update();
        Restart.offer(this);
    }

    private void show() {
        MediaFile.disk.postRunnable(() -> {
            final List<Row> all = all();
            AndroidUtilities.runOnUIThread(() -> {
                rows.clear();
                rows.addAll(all);
                update();
            });
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void update() {
        adapter.notifyDataSetChanged();
    }

    private List<Row> all() {
        final List<Row> all = new ArrayList<>();
        if (font == Fonts.bold || font == Fonts.italic) all.add(row(Fonts.FROM_NORMAL));
        all.add(new Row(null, null, null));
        if (font != Fonts.emoji) all.add(row(Fonts.DEVICE));
        all.add(row(Fonts.TELEGRAM));
        Fonts.own(font).forEach((name, file) -> all.add(new Row(name, file, Fonts.inPlace(font, Fonts.read(file)))));
        final String[] files = new File(Fonts.PHONE).list((folder, name) -> font == Fonts.emoji ? name.matches("(?i)(?!.*flags).*emoji.*\\.[ot]tf") : name.matches("(?i)(?!noto|.*emoji|.*symbols).*\\.[ot]tf") && hasLetters(new File(folder, name)));
        if (files == null) return all;
        Arrays.sort(files, String.CASE_INSENSITIVE_ORDER);
        for (String name : files) {
            final Row row = row(Fonts.PHONE + name);
            if (row.look != null) all.add(row);
        }
        return all;
    }

    private Row row(String value) {
        return new Row(value, null, Fonts.look(font, value));
    }

    /** Android would quietly take the letters from another font: some have only digits, or only the letters of one country. */
    private static boolean hasLetters(File file) {
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            final ByteBuffer font = in.getChannel().map(FileChannel.MapMode.READ_ONLY, 0, in.length());
            for (int i = 0, tables = font.getShort(4); i < tables; i++) {
                if (font.getInt(12 + i * 16) == TABLE_OF_LETTERS) return hasLetter(font, font.getInt(12 + i * 16 + 8), 'a');
            }
        } catch (IOException | RuntimeException e) {
            FileLog.e(e);
        }
        return false;
    }

    /** Format 4 is the one that every font for texts has: the last letter of each range, a gap, the first of each. */
    private static boolean hasLetter(ByteBuffer font, int letters, char letter) {
        for (int i = 0, tables = font.getShort(letters + 2); i < tables; i++) {
            final int table = letters + font.getInt(letters + 4 + i * 8 + 4), size = font.getChar(table + 6);
            if (font.getShort(table) != 4) continue;
            for (int at = 0; at < size; at += 2) {
                if (font.getChar(table + 14 + at) >= letter) return font.getChar(table + 16 + size + at) <= letter;
            }
        }
        return false;
    }
}
