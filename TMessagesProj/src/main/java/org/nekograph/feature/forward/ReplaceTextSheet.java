package org.nekograph.feature.forward;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.nekograph.design.Press;
import org.nekograph.design.TextPrompt;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

/** A text to put at the start, at the end or in the place of another one. */
final class ReplaceTextSheet extends BottomSheet {

    private static final int TEXT = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;

    private final LinearLayout box;

    ReplaceTextSheet(BaseFragment page, Utilities.Callback<Utilities.Callback<SpannableStringBuilder>> done) {
        super(page.getParentActivity(), true, page.getResourceProvider());
        fixNavigationBar();
        setTitle(getString(R.string.NekoSfText), true);
        final Context context = getContext();
        box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        final EditTextBoldCursor text = field(page, R.string.NekoSfNewText);
        final TextCheckCell start = check(R.string.NekoSfStart), end = check(R.string.NekoSfEnd), replace = check(R.string.NekoSfReplace);
        final EditTextBoldCursor search = field(page, R.string.NekoSfSearch);
        final View searchBox = box.getChildAt(box.getChildCount() - 1);
        searchBox.setVisibility(View.GONE);
        replace.setOnClickListener(v -> {
            replace.setChecked(!replace.isChecked());
            searchBox.setVisibility(replace.isChecked() ? View.VISIBLE : View.GONE);
        });
        final ButtonWithCounterView button = new ButtonWithCounterView(context, resourcesProvider).setRound();
        button.setText(getString(R.string.Done), false);
        button.setOnClickListener(v -> {
            final boolean atStart = start.isChecked(), atEnd = end.isChecked(), instead = replace.isChecked();
            if (!atStart && !atEnd && !instead || text.length() == 0 && !instead) {
                AndroidUtilities.shakeViewSpring(text.length() == 0 ? (View) text.getParent() : start, 4);
                return;
            }
            final CharSequence added = new SpannableStringBuilder(text.getText());
            final String gone = search.getText().toString();
            done.run(old -> {
                if (instead) MessageText.replace(old, gone, added);
                if (atStart) MessageText.add(old, added, true);
                if (atEnd) MessageText.add(old, added, false);
            });
            AndroidUtilities.hideKeyboard(text);
            dismiss();
        });
        box.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 12, 16, 12));
        setCustomView(box);
    }

    private EditTextBoldCursor field(BaseFragment page, int title) {
        final FrameLayout into = new FrameLayout(getContext());
        final EditTextBoldCursor field = TextPrompt.field(page, into, getString(title), TEXT);
        field.setMaxLines(5);
        box.addView(into, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return field;
    }

    private TextCheckCell check(int title) {
        final TextCheckCell cell = new TextCheckCell(getContext(), resourcesProvider);
        cell.setTextAndCheck(getString(title), false, false);
        Press.row(cell, resourcesProvider);
        cell.setOnClickListener(v -> cell.setChecked(!cell.isChecked()));
        box.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return cell;
    }
}
