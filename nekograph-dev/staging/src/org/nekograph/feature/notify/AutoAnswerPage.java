package org.nekograph.feature.notify;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.RichText;
import org.nekograph.design.TextPage;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.EditEmojiTextCell;

/** The text of the answer. Emptied, nothing is sent. */
final class AutoAnswerPage extends TextPage {

    private EditEmojiTextCell text;

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoAaText);
    }

    @Override
    protected void addFields() {
        text = field(R.string.NekoAaText, true, TEXT_MAX, AutoAnswer.text(currentAccount).show(Theme.chat_msgTextPaint));
    }

    @Override
    protected boolean mayBeEmpty() {
        return true;
    }

    @Override
    protected void store() {
        AutoAnswer.save(currentAccount, RichText.of(currentAccount, text.getText()));
    }
}
