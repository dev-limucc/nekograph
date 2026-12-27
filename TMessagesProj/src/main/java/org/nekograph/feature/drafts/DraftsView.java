package org.nekograph.feature.drafts;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.Editable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;

import org.nekograph.design.ManageCell;
import org.nekograph.design.Rows;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.utils.TextWatcherImpl;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.FragmentSearchField;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** The tab with draft texts beside emoji, GIFs and stickers. */
public final class DraftsView extends FrameLayout {

    private final ChatActivity chat;
    private final FragmentSearchField search;
    private final RecyclerListView list;
    private final List<DraftText> shown = new ArrayList<>();
    public final ImageView settings;
    private final TextView title, empty;
    private Consumer<CharSequence> take;

    public DraftsView(ChatActivity chat, Runnable openSearch) {
        super(chat.getParentActivity());
        this.chat = chat;
        final Context context = getContext();
        title = text(15, Theme.key_windowBackgroundWhiteBlackText, R.string.NekoDrafts);
        addView(title, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 36, Gravity.TOP, 20, 0, 20, 0));
        search = new FragmentSearchField(context, chat.getResourceProvider());
        search.editText.setHint(getString(R.string.Search));
        search.setSectionBackground();
        search.editText.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) openSearch.run();
            return false;
        });
        search.editText.addTextChangedListener(new TextWatcherImpl() {
            @Override
            public void afterTextChanged(Editable s) {
                load();
            }
        });
        addView(search, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 40, Gravity.TOP, 10, 38, 10, 0));

        empty = text(14, Theme.key_windowBackgroundWhiteGrayText2, R.string.NekoDraftsEmpty);
        empty.setGravity(Gravity.CENTER);
        addView(empty, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 72, Gravity.TOP, 32, 86, 32, 0));
        list = new RecyclerListView(context, chat.getResourceProvider());
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setClipToPadding(false);
        list.setPadding(0, 0, 0, dp(48) + AndroidUtilities.navigationBarHeight);
        list.setAdapter(new Rows<>(shown::size, c -> {
            final ManageCell cell = new ManageCell(c);
            cell.settings.setVisibility(GONE);
            return cell;
        }, (cell, i, divider) -> cell.setRound(R.drawable.neko_document, Theme.key_avatar_backgroundBlue, shown.get(i).title, shown.get(i).body.text, divider)));
        list.setEmptyView(empty);
        list.setOnItemClickListener((v, position) -> use(shown.get(position)));
        addView(list, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.TOP, 0, 84, 0, 0));

        settings = new ImageView(context);
        settings.setScaleType(ImageView.ScaleType.CENTER);
        settings.setImageResource(R.drawable.smiles_tab_settings);
        settings.setContentDescription(getString(R.string.Settings));
        settings.setVisibility(GONE);
        settings.setOnClickListener(v -> chat.presentFragment(new DraftsActivity()));
    }

    private TextView text(int size, int color, int text) {
        final TextView v = new TextView(getContext());
        v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setText(getString(text));
        ThemeBind.textColor(v, color, chat.getResourceProvider());
        return v;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        load();
    }

    /** once: gets the next chosen text in the place of the input field; null for the field again. */
    public void setTake(Consumer<CharSequence> once) {
        take = once;
        title.setText(getString(once == null ? R.string.NekoDrafts : R.string.NekoDraftsReplace));
    }

    /** Leaving the tab gives up a replacement that was not chosen. */
    public void setShown(boolean shown) {
        settings.setVisibility(shown ? VISIBLE : GONE);
        if (!shown) setTake(null);
    }

    private void use(DraftText d) {
        if (take == null) {
            DraftTexts.insert(chat, d);
        } else {
            take.accept(d.body.show(title.getPaint()));
            setTake(null);
        }
    }

    public void closeSearch() {
        search.editText.setText("");
        search.editText.clearFocus();
    }

    private void load() {
        final String query = search.editText.getText().toString().trim().toLowerCase(Locale.getDefault());
        shown.clear();
        for (DraftText d : DraftTexts.load()) if (DraftTexts.matches(d, query)) shown.add(d);
        empty.setText(getString(query.isEmpty() ? R.string.NekoDraftsEmpty : R.string.NoResult));
        list.getAdapter().notifyDataSetChanged();
    }
}
