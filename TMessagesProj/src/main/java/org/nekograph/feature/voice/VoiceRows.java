package org.nekograph.feature.voice;

import android.app.Dialog;
import android.content.Context;
import android.view.View;

import org.nekograph.design.Rows;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.RadioButtonCell;
import org.telegram.ui.Cells.RadioColorCell;
import org.telegram.ui.Components.RecyclerListView;

import java.util.function.Consumer;

/** All voices with a round mark, for the page and for the sheet while recording or in a call. */
final class VoiceRows {

    final RecyclerListView.SelectionAdapter adapter;
    private final Context context;
    private final Theme.ResourcesProvider colors;
    private final Consumer<Dialog> shower;
    private Voice voice = Voice.MESSAGE;

    VoiceRows(BaseFragment page) {
        context = page.getParentActivity();
        colors = page.getResourceProvider();
        shower = page::showDialog;
        adapter = new Rows<>(this::count, RadioButtonCell::new, this::fill);
    }

    /** The cells of a dialog: they take the colors of the chat or the call below. */
    VoiceRows(Context context, Theme.ResourcesProvider colors, Voice voice) {
        this.context = context;
        this.colors = colors;
        this.voice = voice;
        shower = Dialog::show;
        adapter = new Rows<>(this::count, c -> new RadioColorCell(c, colors), this::fillSheet);
    }

    void show(Voice voice) {
        this.voice = voice;
        adapter.notifyDataSetChanged();
    }

    private int count() {
        return voice.count();
    }

    private void fill(RadioButtonCell cell, int row, boolean divider) {
        final int kind = voice.at(row);
        cell.setTextAndValue(voice.name(kind), voice.value(kind), divider, voice.kind.get() == kind);
    }

    private void fillSheet(RadioColorCell cell, int row, boolean divider) {
        final int kind = voice.at(row);
        final String value = voice.value(kind);
        if (value.isEmpty()) {
            cell.setTextAndValue(voice.name(kind), voice.kind.get() == kind);
        } else {
            cell.setTextAndText2AndValue(voice.name(kind), value, voice.kind.get() == kind);
        }
    }

    void tap(View cell, int row) {
        voice.choose(context, colors, shower, voice.at(row), adapter::notifyDataSetChanged);
    }
}
