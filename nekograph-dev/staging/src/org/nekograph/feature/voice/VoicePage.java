package org.nekograph.feature.voice;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.LinearLayoutManager;

import org.nekograph.design.ListPage;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

/** The voice changer: one side for messages, one for calls. */
public final class VoicePage extends ListPage {

    private VoiceRows rows;

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoVoice);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        rows = new VoiceRows(this);
        return rows.adapter;
    }

    @Override
    protected void onRow(View row, int position) {
        rows.tap(row, position);
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        addSides(side -> rows.show(side == 0 ? Voice.MESSAGE : Voice.CALL), R.string.NekoVoiceMessage, R.string.NekoVoiceCall);
        return fragmentView;
    }

    /** One side of it over a chat or a call. */
    static void sheet(Context context, Theme.ResourcesProvider colors, Voice voice, Runnable closed) {
        if (context == null) return;
        final VoiceRows rows = new VoiceRows(context, colors, voice);
        final RecyclerListView list = new RecyclerListView(context, colors);
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setAdapter(rows.adapter);
        list.setOnItemClickListener(rows::tap);
        final FrameLayout box = new FrameLayout(context);
        box.addView(list, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 420));
        final BottomSheet sheet = new BottomSheet.Builder(context, false, colors).setTitle(getString(R.string.NekoVoice), true).setCustomView(box).create();
        sheet.fixNavigationBar();
        sheet.setOnHideListener(d -> closed.run());
        sheet.show();
    }
}
