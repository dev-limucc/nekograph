package org.nekograph.feature.ai;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.nekograph.core.RichText;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BottomSheetWithRecyclerListView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.LoadingSpan;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.TranslateAlert3;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.ArrayList;

/** The text that is being written and what Claude made of it, in the look of Telegram's AI editor. */
final class AiSheet extends BottomSheetWithRecyclerListView {

    private static final int BEFORE = 1, BEFORE_TEXT = 2, AFTER = 3, AFTER_TEXT = 4;

    private final AiTool tool;
    private final TLRPC.TL_textWithEntities before;
    private final LinearLayout row;
    private final ButtonWithCounterView add, apply;
    private final FrameLayout bulletins;
    private UniversalAdapter adapter;
    private TLRPC.TL_textWithEntities after;
    private Claude.Call call;

    AiSheet(BaseFragment page, AiTool tool, RichText text, ChatActivityEnterView field) {
        super(page.getContext(), null, false, false, false, false, ActionBarType.SLIDING, page.getResourceProvider());
        this.tool = tool;
        before = AiMarkup.plain(text.text);
        before.entities = text.entities;
        topPadding = 0.35f;
        setBackgroundColorKey(Theme.key_windowBackgroundGray);
        actionBar.setTitle(getTitle());
        recyclerListView.setPadding(backgroundPaddingLeft, 0, backgroundPaddingLeft, dp(6 + 48 + 12));
        recyclerListView.setClipToPadding(false);
        recyclerListView.setSections();

        row = new LinearLayout(getContext());
        add = new ButtonWithCounterView(getContext(), false, resourcesProvider).setRound();
        add.setText(getString(R.string.NekoAiAdd), false);
        add.setEnabled(false);
        add.setOnClickListener(v -> {
            field.replaceWithText(field.getEditField().length(), 0, new SpannableStringBuilder("\n\n").append(answer()), false);
            dismiss();
        });
        row.addView(add, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 8, 0));
        apply = new ButtonWithCounterView(getContext(), resourcesProvider).setRound();
        apply.setText(getString(R.string.NekoAiUse), false);
        apply.setOnClickListener(v -> {
            if (call != null) return;
            if (after == null) {
                ask();
                return;
            }
            field.setFieldText(answer());
            dismiss();
        });
        row.addView(apply, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 0, 0));
        row.setPadding(dp(16), dp(6), dp(16), dp(12));
        fade();
        final FrameLayout.LayoutParams place = LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM);
        place.leftMargin += backgroundPaddingLeft;
        place.rightMargin += backgroundPaddingLeft;
        containerView.addView(row, place);
        bulletins = new FrameLayout(getContext());
        containerView.addView(bulletins, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 200, Gravity.BOTTOM, 6, 0, 6, 12 + 48));
        adapter.update(false);
        ask();
    }

    private void fade() {
        final int back = getThemedColor(Theme.key_windowBackgroundGray);
        row.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Theme.multAlpha(back, 0), back, back}));
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        fade();
    }

    private void ask() {
        call = AiWork.run(tool.order(), before, answer -> {
            after = answer;
            ended(R.string.NekoAiUse);
        }, error -> {
            ended(R.string.NekoAiRetry);
            BulletinFactory.of(bulletins, resourcesProvider).createErrorBulletin(error).show();
        });
        apply.setLoading(true);
        adapter.update(true);
    }

    private void ended(int button) {
        call = null;
        apply.setLoading(false);
        apply.setText(getString(button), false);
        add.setEnabled(after != null);
        adapter.update(true);
    }

    private CharSequence answer() {
        return RichText.show(after.text, after.entities, Theme.chat_msgTextPaint);
    }

    @Override
    public void dismiss() {
        if (call != null) call.cancel();
        super.dismiss();
    }

    @Override
    protected CharSequence getTitle() {
        return tool == null ? "" : getString(tool.title);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter(RecyclerListView listView) {
        adapter = new UniversalAdapter(listView, getContext(), currentAccount, 0, true, this::fillItems, resourcesProvider);
        adapter.setApplyBackground(false);
        return adapter;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (before == null) return;
        adapter.itemsOffset = 1;
        items.add(UItem.asShadow(null));
        adapter.whiteSectionStart();
        items.add(TranslateAlert3.Header.Factory.of(BEFORE, getString(R.string.AIEditorOriginal), null, null, null));
        items.add(TranslateAlert3.Text.Factory.of(BEFORE_TEXT, MessageObject.formatTextWithEntities(before), false, false, null, null, null));
        if (after != null || call != null) {
            items.add(TranslateAlert3.Header.Factory.of(AFTER, getString(tool.title), null, null, null));
            items.add(TranslateAlert3.Text.Factory.of(AFTER_TEXT, after == null ? waiting() : MessageObject.formatTextWithEntities(after), false, false, null, null, after == null ? null : v -> copy()));
        }
        adapter.whiteSectionEnd();
        items.add(UItem.asSpace(dp(32)));
    }

    private void copy() {
        if (AndroidUtilities.addToClipboard(answer())) BulletinFactory.of(bulletins, resourcesProvider).createCopyBulletin(getString(R.string.TextCopied)).show();
    }

    private static CharSequence waiting() {
        final SpannableStringBuilder lines = new SpannableStringBuilder();
        for (int i = 0; i < 3; i++) {
            if (i > 0) lines.append("\n");
            final int start = lines.length();
            lines.append(getString(R.string.Loading));
            lines.setSpan(new LoadingSpan(null, dp(15 * i), 0).setHeight(dp(6)).setAlpha(0.5f).setFullWidth(true), start, lines.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return lines;
    }
}
