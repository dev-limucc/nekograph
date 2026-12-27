package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.content.Context;
import android.text.SpannableString;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.widget.NestedScrollView;

import org.nekograph.core.Setting;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.RadioColorCell;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.NumberPicker;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

public final class Ask {

    private Ask() {
    }

    /** A text to read; what is selected there is copied, or all of it. */
    public static AlertDialog.Builder piece(Context context, Theme.ResourcesProvider colors, CharSequence title, CharSequence text, Consumer<CharSequence> copy) {
        final EditTextBoldCursor field = new EditTextBoldCursor(context);
        field.setText(text);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        ThemeBind.textColor(field, Theme.key_dialogTextBlack, colors);
        ThemeBind.highlightColor(field, Theme.key_chat_inTextSelectionHighlight, colors);
        field.setBackground(null);
        field.setShowSoftInputOnFocus(false);
        field.setKeyListener(null);
        field.setTextIsSelectable(true);
        field.setMaxLines(14);
        field.setPadding(dp(24), dp(4), dp(24), dp(4));
        return new AlertDialog.Builder(context, colors).setTitle(title).setView(field)
                .setNegativeButton(getString(R.string.Close), null)
                .setPositiveButton(getString(R.string.Copy), (d, w) -> {
                    final int a = Math.min(field.getSelectionStart(), field.getSelectionEnd()), b = Math.max(field.getSelectionStart(), field.getSelectionEnd());
                    copy.accept(a >= 0 && a < b ? field.getText().subSequence(a, b) : field.getText());
                });
    }

    /** Gives back what is shown, or null when the page can show nothing now. */
    public static AlertDialog confirm(BaseFragment page, CharSequence title, CharSequence text, CharSequence button, boolean red, Runnable yes) {
        if (page.getParentActivity() == null) return null;
        final AlertDialog dialog = new AlertDialog.Builder(page.getParentActivity(), page.getResourceProvider())
                .setTitle(title)
                .setMessage(AndroidUtilities.replaceTags(text.toString()))
                .setPositiveButton(button, (d, w) -> yes.run())
                .setNegativeButton(getString(R.string.Cancel), null)
                .create();
        if (page.showDialog(dialog) == null) return null;
        if (red) dialog.redPositive();
        return dialog;
    }

    /** Turns until it is dismissed; null when the page can show nothing now. */
    public static AlertDialog wait(BaseFragment page) {
        if (page.getParentActivity() == null) return null;
        final AlertDialog dialog = new AlertDialog(page.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER, page.getResourceProvider());
        dialog.setCanCancel(false);
        dialog.show();
        return dialog;
    }

    /** What a setting is for, as the text of its dialog; null when there is nothing to say. */
    public static String about(Setting setting) {
        return setting.info == 0 ? null : getString(setting.info);
    }

    /** One of the values of a setting, which has it when done runs. */
    public static void pick(BaseFragment page, Setting setting, Runnable done) {
        final int account = page.getCurrentAccount();
        final CharSequence[] names = new CharSequence[setting.options.length];
        for (int i = 0; i < names.length; i++) {
            names[i] = getString(setting.options[i]);
            if (setting.pictures == null) continue;
            final SpannableString name = new SpannableString("*   " + names[i]);
            name.setSpan(new ColoredImageSpan(setting.pictures[i]), 0, 1, 0);
            names[i] = name;
        }
        pick(page, getString(setting.title), about(setting), names, setting.get(account), value -> {
            setting.set(account, value);
            done.run();
        });
    }

    /** One of several; done gets its place. What follows a line end in a name stands small below it. */
    public static void pick(BaseFragment page, CharSequence title, CharSequence[] names, int chosen, IntConsumer done) {
        pick(page, title, null, names, chosen, done);
    }

    /** With a text above them, or null. */
    public static void pick(BaseFragment page, CharSequence title, CharSequence info, CharSequence[] names, int chosen, IntConsumer done) {
        if (page.getParentActivity() != null) page.showDialog(pick(page.getParentActivity(), page.getResourceProvider(), title, info, names, chosen, done));
    }

    /** The same for a window without a page. */
    public static Dialog pick(Context context, Theme.ResourcesProvider colors, CharSequence title, CharSequence[] names, int chosen, IntConsumer done) {
        return pick(context, colors, title, null, names, chosen, done);
    }

    private static Dialog pick(Context context, Theme.ResourcesProvider colors, CharSequence title, CharSequence info, CharSequence[] names, int chosen, IntConsumer done) {
        final Dialog[] dialog = new Dialog[1];
        dialog[0] = new AlertDialog.Builder(context, colors).setTitle(title).setMessage(info).setView(circles(context, colors, names, chosen, done, dialog)).setNegativeButton(getString(R.string.Cancel), null).create();
        return dialog[0];
    }

    /** The same as a sheet at the bottom. */
    public static void pickSheet(BaseFragment page, CharSequence title, CharSequence[] names, int chosen, IntConsumer done) {
        final Context context = page.getParentActivity();
        if (context == null) return;
        final Dialog[] dialog = new Dialog[1];
        dialog[0] = new BottomSheet.Builder(context, false, page.getResourceProvider()).setTitle(title).setCustomView(circles(context, page.getResourceProvider(), names, chosen, done, dialog)).create();
        page.showDialog(dialog[0]);
    }

    private static View circles(Context context, Theme.ResourcesProvider colors, CharSequence[] names, int chosen, IntConsumer done, Dialog[] dialog) {
        final LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < names.length; i++) {
            final int value = i;
            final RadioColorCell cell = new RadioColorCell(context, colors);
            cell.setPadding(dp(4), 0, dp(4), 0);
            final int end = TextUtils.indexOf(names[i], '\n');
            if (end < 0) cell.setTextAndValue(names[i], i == chosen);
            else cell.setTextAndText2AndValue(names[i].subSequence(0, end), names[i].subSequence(end + 1, names[i].length()), i == chosen);
            Press.row(cell, colors);
            cell.setOnClickListener(v -> {
                dialog[0].dismiss();
                done.accept(value);
            });
            list.addView(cell);
        }
        final ScrollView scroll = new ScrollView(context);
        scroll.addView(list);
        return scroll;
    }

    /** A wheel with the values of a slider. */
    public static void number(BaseFragment page, Setting setting, IntFunction<String> name, Runnable done) {
        if (page.getParentActivity() != null) page.showDialog(number(page.getParentActivity(), page.getResourceProvider(), setting, name, done));
    }

    public static Dialog number(Context context, Theme.ResourcesProvider colors, Setting setting, IntFunction<String> name, Runnable done) {
        final NumberPicker wheel = new NumberPicker(context, colors);
        final String[] names = new String[setting.max - setting.min + 1];
        for (int i = 0; i < names.length; i++) names[i] = name.apply(setting.min + i);
        wheel.setMinValue(0);
        wheel.setMaxValue(names.length - 1);
        wheel.setDisplayedValues(names);
        wheel.setValue(setting.get() - setting.min);
        return new AlertDialog.Builder(context, colors).setTitle(getString(setting.title)).setMessage(about(setting)).setView(wheel)
                .setPositiveButton(getString(R.string.Set), (d, w) -> {
                    setting.set(setting.min + wheel.getValue());
                    done.run();
                }).setNegativeButton(getString(R.string.Cancel), null).create();
    }

    /** The ticked ones in words. */
    public static String names(int bits, int[] boxes) {
        final int all = (1 << boxes.length) - 1;
        if ((bits & all) == all) return getString(R.string.NekoFlagsAll);
        final StringBuilder names = new StringBuilder();
        for (int i = 0; i < boxes.length; i++) {
            if ((bits & 1 << i) != 0) names.append(names.length() == 0 ? "" : ", ").append(getString(boxes[i]));
        }
        return names.length() == 0 ? getString(R.string.NekoFlagsNone) : names.toString();
    }

    /** Several boxes in a sheet; done gets one bit for each. */
    public static void tick(BaseFragment page, CharSequence title, int bits, int[] boxes, IntConsumer done) {
        tick(page, title, bits, boxes, R.string.OK, done);
    }

    public static void tick(BaseFragment page, CharSequence title, int bits, int[] boxes, int ok, IntConsumer done) {
        tick(page, title, null, bits, boxes, ok, done);
    }

    /** With a text above them, or null. */
    public static void tick(BaseFragment page, CharSequence title, CharSequence info, int bits, int[] boxes, int ok, IntConsumer done) {
        final Context context = page.getParentActivity();
        if (context != null) page.showDialog(ticks(context, page.getResourceProvider(), title, info, bits, boxes, ok, done));
    }

    /** The same sheet for a place that is no page; the title may be null. */
    public static BottomSheet ticks(Context context, Theme.ResourcesProvider colors, CharSequence title, CharSequence info, int bits, int[] boxes, int ok, IntConsumer done) {
        final int[] ticked = {bits & (1 << boxes.length) - 1};
        final LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        if (info != null) {
            final TextView text = new TextView(context);
            text.setText(info);
            text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            ThemeBind.textColor(text, Theme.key_dialogTextGray3, colors);
            list.addView(text, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 21, 0, 21, 8));
        }
        for (int i = 0; i < boxes.length; i++) {
            final int bit = 1 << i;
            final CheckBoxCell cell = new CheckBoxCell(context, 1, colors);
            Press.row(cell, colors);
            cell.setPadding(dp(8), 0, dp(8), 0);
            cell.setText(getString(boxes[i]), "", (ticked[0] & bit) != 0, true);
            cell.setOnClickListener(v -> {
                ticked[0] ^= bit;
                cell.setChecked((ticked[0] & bit) != 0, true);
            });
            list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        }
        // the button stays in sight when the boxes need more room than the screen has
        final NestedScrollView scroll = new NestedScrollView(context);
        scroll.addView(list);
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 1f));
        final BottomSheet sheet = new BottomSheet.Builder(context, false, colors).setTitle(title, true).setCustomView(box).create();
        sheet.setCanDismissWithSwipe(false);
        final ButtonWithCounterView button = new ButtonWithCounterView(context, colors).setRound();
        button.setText(getString(ok), false);
        button.setOnClickListener(v -> {
            sheet.dismiss();
            done.accept(ticked[0]);
        });
        box.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 8, 16, 8));
        return sheet;
    }

    /** Boxes of which at most one can be ticked. @param ticked its number, -1 for none; it follows the taps */
    public static LinearLayout boxes(Context context, Theme.ResourcesProvider colors, int[] ticked, int... boxes) {
        final CheckBoxCell[] cells = new CheckBoxCell[boxes.length];
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < boxes.length; i++) {
            final int at = i;
            cells[i] = new CheckBoxCell(context, 1, colors);
            Press.row(cells[i], colors);
            cells[i].setPadding(dp(LocaleController.isRTL ? 16 : 8), 0, dp(LocaleController.isRTL ? 8 : 16), 0);
            cells[i].setText(getString(boxes[i]), "", ticked[0] == i, false);
            cells[i].setOnClickListener(v -> {
                ticked[0] = ticked[0] == at ? -1 : at;
                for (int j = 0; j < cells.length; j++) cells[j].setChecked(ticked[0] == j, true);
            });
            box.addView(cells[i], LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        }
        return box;
    }

    /** At most one of the boxes can be ticked; yes gets its number or -1. */
    public static void choose(BaseFragment page, CharSequence title, CharSequence text, IntConsumer yes, int... boxes) {
        final Context context = page.getParentActivity();
        if (context == null) return;
        final int[] ticked = {-1};
        final View box = boxes(context, page.getResourceProvider(), ticked, boxes);
        page.showDialog(new AlertDialog.Builder(context, page.getResourceProvider())
                .setTitle(title)
                .setMessage(text)
                .setView(boxes.length == 0 ? null : box)
                .setPositiveButton(getString(R.string.OK), (d, w) -> yes.accept(ticked[0]))
                .setNegativeButton(getString(R.string.Cancel), null)
                .create());
    }
}
