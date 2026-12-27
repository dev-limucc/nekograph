package org.nekograph.feature.categories;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

import java.util.function.Consumer;

/** Name and icon of a new or an existing category: the icons above, the name and the round button below. */
final class CategoryEditor {

    private CategoryEditor() {
    }

    /** category: null for a new one. */
    static void show(BaseFragment f, Category category, Consumer<Category> done) {
        final Context context = f.getParentActivity();
        if (context == null) return;
        if (category == null && Categories.manual().size() >= Categories.MAX) {
            BulletinFactory.of(f).createErrorBulletin(LocaleController.formatString(R.string.NekoCatTooMany, Categories.MAX)).show();
            return;
        }
        final int[] icon = {category == null ? 0 : category.icon};
        final BottomSheet sheet = new BottomSheet(context, true, f.getResourceProvider());
        final LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        final CategoryGrid grid = new CategoryGrid(context, false) {
            @Override
            public int count() {
                return Category.ICONS.length;
            }

            @Override
            public void bind(CategoryCell cell, int position) {
                cell.set(Category.ICONS[position], LocaleController.formatString(R.string.NekoCatIcon, position + 1), position == icon[0]);
            }
        };
        grid.setOnItemClickListener((view, position) -> {
            final int old = icon[0];
            icon[0] = position;
            grid.getAdapter().notifyItemChanged(old);
            grid.getAdapter().notifyItemChanged(position);
        });
        root.addView(grid, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 0));
        final View line = new View(context);
        ThemeBind.backgroundColor(line, Theme.key_divider);
        root.addView(line, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));

        final boolean rtl = LocaleController.isRTL;
        final FrameLayout bottom = new FrameLayout(context);
        final EditTextBoldCursor name = new EditTextBoldCursor(context);
        name.setHint(getString(R.string.NekoCatName));
        name.setSingleLine(true);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        ThemeBind.textColor(name, Theme.key_dialogTextBlack);
        ThemeBind.hintTextColor(name, Theme.key_dialogTextHint);
        ThemeBind.cursorColor(name, Theme.key_dialogTextBlack);
        name.setCursorSize(dp(20));
        name.setCursorWidth(1.5f);
        name.setBackground(null);
        if (category != null) {
            name.setText(category.name);
            name.setSelection(name.length());
        }
        bottom.addView(name, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 64, Gravity.TOP, rtl ? 84 : 21, 0, rtl ? 21 : 84, 0));
        final ImageView ok = new ImageView(context);
        ok.setScaleType(ImageView.ScaleType.CENTER);
        ok.setImageResource(R.drawable.input_done);
        ok.setContentDescription(getString(R.string.Done));
        ThemeBind.colorFilter(ok, Theme.key_dialogFloatingIcon, PorterDuff.Mode.SRC_IN);
        ThemeBind.selectorBackground(ok, Theme.createSimpleSelectorCircleDrawable(dp(48), Theme.getColor(Theme.key_dialogFloatingButton), Theme.getColor(Theme.key_dialogFloatingButtonPressed)),
                ThemeBind.of(Theme.key_dialogFloatingButton), ThemeBind.of(Theme.key_dialogFloatingButtonPressed));
        bottom.addView(ok, LayoutHelper.createFrame(48, 48, (rtl ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL, 14, 0, 14, 0));
        root.addView(bottom, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 64));

        final Runnable save = () -> {
            final String text = name.getText().toString().trim();
            if (text.isEmpty()) {
                BotWebViewVibrationEffect.NOTIFICATION_ERROR.vibrate();
                AndroidUtilities.shakeView(name);
                return;
            }
            AndroidUtilities.hideKeyboard(name);
            sheet.dismiss();
            Category result = category;
            if (category == null) result = Categories.create(text, icon[0]);
            else Categories.edit(category, text, icon[0]);
            if (result != null) done.accept(result);
        };
        ok.setOnClickListener(v -> save.run());
        name.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            save.run();
            return true;
        });
        sheet.setCustomView(root);
        sheet.fixNavigationBar();
        f.showDialog(sheet);
        name.requestFocus();
        if (category != null) grid.scrollToPosition(category.icon);
    }
}
