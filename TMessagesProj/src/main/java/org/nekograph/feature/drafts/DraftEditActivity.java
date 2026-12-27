package org.nekograph.feature.drafts;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.RichText;
import org.nekograph.design.TextPage;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.EditEmojiTextCell;

import java.util.List;

/** Writes a new draft text or changes one. */
final class DraftEditActivity extends TextPage {

    private static final int TITLE_MAX = 100;

    private final int index;
    private final List<DraftText> drafts = DraftTexts.load();
    private final DraftText draft;
    private EditEmojiTextCell title, text;

    /** -1: a new one. */
    DraftEditActivity(int index) {
        this.index = index;
        draft = index < 0 ? new DraftText() : drafts.get(index);
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(index < 0 ? R.string.NekoDraftNew : R.string.NekoDraftEdit);
    }

    @Override
    protected void addFields() {
        title = field(R.string.NekoDraftTitle, false, TITLE_MAX, draft.title);
        text = field(R.string.NekoDraftText, true, TEXT_MAX, draft.body.show(Theme.chat_msgTextPaint));
    }

    @Override
    protected void store() {
        draft.title = title.getText().toString().trim();
        draft.body = RichText.of(currentAccount, text.getText());
        if (index < 0) drafts.add(draft);
        DraftTexts.save(drafts);
    }
}
