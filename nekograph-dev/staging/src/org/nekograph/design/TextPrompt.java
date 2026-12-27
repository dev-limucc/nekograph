package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.OutlineTextContainerView;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** A dialog with one line of text. It stays open and shakes when the text is not accepted. */
public final class TextPrompt {

    public static final int NAME = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, ADDRESS = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI;

    private TextPrompt() {
    }

    /** A field with a frame around it that carries the title. */
    public static EditTextBoldCursor field(BaseFragment f, FrameLayout into, CharSequence title, int type) {
        final Context context = into.getContext();
        final EditTextBoldCursor field = new EditTextBoldCursor(context);
        field.setSingleLine((type & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0);
        field.setInputType(type);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        ThemeBind.textColor(field, Theme.key_dialogTextBlack, f.getResourceProvider());
        ThemeBind.cursorColor(field, Theme.key_windowBackgroundWhiteInputFieldActivated, f.getResourceProvider());
        field.setBackground(null);
        field.setPadding(dp(14), dp(14), dp(14), dp(14));
        final OutlineTextContainerView outline = new OutlineTextContainerView(context);
        outline.setText(title.toString());
        outline.addView(field, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        outline.attachEditText(field);
        outline.animateSelection(1f, false);
        into.addView(outline, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER, 24, 8, 24, 8));
        return field;
    }

    /** done gets the text without spaces around it and says whether it took it. */
    public static void show(BaseFragment f, CharSequence title, CharSequence text, int button, int type, Predicate<String> done) {
        open(f, title, null, text, button, type, done, 0, null, 0);
    }

    /** wrong: what the field says when done does not take the text. */
    public static void show(BaseFragment f, CharSequence title, CharSequence text, int button, int type, int wrong, Predicate<String> done) {
        open(f, title, null, text, button, type, done, 0, null, wrong);
    }

    /** other: a third button, 0 for none. */
    public static void show(BaseFragment f, CharSequence title, CharSequence text, int button, int type, Predicate<String> done, int other, Runnable otherDone) {
        open(f, title, null, text, button, type, done, other, otherDone, 0);
    }

    /** The field is empty and has some words above it. */
    public static void explained(BaseFragment f, CharSequence title, CharSequence info, int button, int type, Predicate<String> done) {
        open(f, title, info, "", button, type, done, 0, null, 0);
    }

    /** Asks for an address over an open sheet: words above the field, a box to tick under it and a button that puts in what was copied last. done gets both. */
    public static void address(BaseFragment f, CharSequence title, CharSequence info, CharSequence text, int button, int box, BiPredicate<String, Boolean> done) {
        final Context context = f.getParentActivity();
        if (context == null) return;
        final LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout place = new FrameLayout(context);
        final EditTextBoldCursor field = field(f, place, getString(R.string.URL), ADDRESS);
        final CheckBoxCell tick = new CheckBoxCell(context, 1, f.getResourceProvider());
        Press.row(tick, f.getResourceProvider());
        tick.setPadding(dp(8), 0, dp(8), 0);
        tick.setText(getString(box), "", false, false);
        tick.setOnClickListener(v -> tick.setChecked(!tick.isChecked(), true));
        list.addView(place);
        list.addView(tick, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        final AlertDialog dialog = dialog(f, title, info, list, field, text, button, typed -> done.test(typed, tick.isChecked()), R.string.Paste, null, 0);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            field.setText(Clip.read());
            field.setSelection(field.length());
        });
    }

    private static void open(BaseFragment f, CharSequence title, CharSequence info, CharSequence text, int button, int type, Predicate<String> done, int other, Runnable otherDone, int wrong) {
        if (f.getParentActivity() == null) return;
        final FrameLayout box = new FrameLayout(f.getParentActivity());
        f.showDialog(dialog(f, title, info, box, field(f, box, title, type), text, button, done, other, otherDone, wrong));
    }

    private static AlertDialog dialog(BaseFragment f, CharSequence title, CharSequence info, View view, EditTextBoldCursor field, CharSequence text, int button, Predicate<String> done, int other, Runnable otherDone, int wrong) {
        final Context context = f.getParentActivity();
        final View outline = (View) field.getParent();
        field.setText(text);
        field.setSelection(field.length());
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        final TextView reason = new TextView(context);
        reason.setText(wrong == 0 ? null : getString(wrong));
        reason.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        reason.setVisibility(View.GONE);
        ThemeBind.textColor(reason, Theme.key_text_RedRegular, f.getResourceProvider());
        final LinearLayout all = new LinearLayout(context);
        all.setOrientation(LinearLayout.VERTICAL);
        all.addView(view);
        all.addView(reason, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 38, 0, 38, 8));
        final AlertDialog.Builder builder = new AlertDialog.Builder(context, f.getResourceProvider()).setTitle(title).setMessage(info).setView(all)
                .setPositiveButton(getString(button), null).setNegativeButton(getString(R.string.Cancel), null);
        if (other != 0) builder.setNeutralButton(getString(other), (d, w) -> otherDone.run());
        final AlertDialog dialog = builder.create();
        final Runnable accept = () -> {
            if (done.test(field.getText().toString().trim())) {
                AndroidUtilities.hideKeyboard(field);
                dialog.dismiss();
            } else {
                if (wrong != 0) reason.setVisibility(View.VISIBLE);
                BotWebViewVibrationEffect.APP_ERROR.vibrate();
                AndroidUtilities.shakeViewSpring(outline, 4);
            }
        };
        field.setOnEditorActionListener((v, action, event) -> {
            accept.run();
            return true;
        });
        dialog.setOnShowListener(d -> {
            final View ok = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (ok != null) ok.setOnClickListener(v -> accept.run());
            field.requestFocus();
            AndroidUtilities.showKeyboard(field);
        });
        return dialog;
    }
}
