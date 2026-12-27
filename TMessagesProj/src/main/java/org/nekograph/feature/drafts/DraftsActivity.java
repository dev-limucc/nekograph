package org.nekograph.feature.drafts;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.Clip;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;
import java.util.List;

/** The user's draft texts. */
public final class DraftsActivity extends ManagePage<DraftText> {

    private List<DraftText> drafts = new ArrayList<>();

    @Override
    protected List<DraftText> rows() {
        return drafts;
    }

    @Override
    public void onResume() {
        super.onResume();
        drafts = DraftTexts.load();
        refresh();
    }

    @Override
    protected void saveOrder() {
        DraftTexts.save(drafts);
    }

    @Override
    protected boolean canSearch() {
        return true;
    }

    @Override
    protected boolean matches(DraftText d, String query) {
        return DraftTexts.matches(d, query);
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoDrafts);
    }

    @Override
    protected int infoText() {
        return R.string.NekoDraftsInfo;
    }

    @Override
    protected int emptyText() {
        return R.string.NekoDraftsEmpty;
    }

    @Override
    protected void bind(ManageCell cell, DraftText d, boolean divider) {
        cell.setRound(R.drawable.neko_document, Theme.key_avatar_backgroundBlue, d.title, d.body.text, divider);
    }

    @Override
    protected void onTap(DraftText d) {
        new Choices().add(R.drawable.msg_copy, getString(R.string.Copy), () -> Clip.text(this, d.body.show(Theme.chat_msgTextPaint)))
                .add(R.drawable.msg_edit, getString(R.string.Edit), () -> presentFragment(new DraftEditActivity(drafts.indexOf(d))))
                .add(R.drawable.msg_delete, getString(R.string.Delete), () -> onBin(d)).red()
                .sheet(this);
    }

    @Override
    protected void onGear(DraftText d, View anchor) {
        onTap(d);
    }

    @Override
    protected void onAdd(View anchor) {
        presentFragment(new DraftEditActivity(-1));
    }

    @Override
    protected void onBin(DraftText d) {
        Ask.confirm(this, d.title, getString(R.string.NekoDmSure), getString(R.string.Delete), true, () -> {
            drafts.remove(d);
            saveOrder();
            refresh();
        });
    }
}
