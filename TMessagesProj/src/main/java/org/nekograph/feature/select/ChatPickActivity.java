package org.nekograph.feature.select;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.nekograph.design.ListPage;
import org.nekograph.design.Rows;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Cells.GroupCreateUserCell;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Tick any number of the given chats. */
public final class ChatPickActivity extends ListPage {

    private static final int ALL = 1;

    private final String title;
    private final List<Long> chats;
    private final Consumer<Set<Long>> done;
    private final Set<Long> picked = new LinkedHashSet<>();
    private List<Long> shown;
    private Runnable otherwise;

    public ChatPickActivity(String title, Collection<Long> chats, Consumer<Set<Long>> done) {
        this.title = title;
        this.chats = new ArrayList<>(chats);
        this.done = done;
        shown = this.chats;
    }

    /** What happens when the page is left without a choice. */
    public ChatPickActivity orElse(Runnable otherwise) {
        this.otherwise = otherwise;
        return this;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (otherwise != null) AndroidUtilities.runOnUIThread(otherwise);
    }

    @Override
    protected CharSequence pageTitle() {
        return title;
    }

    @Override
    protected int emptyText() {
        return R.string.NoResult;
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Rows<>(() -> shown.size(), context -> new GroupCreateUserCell(context, 1, 0, true), (cell, i, divider) -> {
            cell.setObject(peer(shown.get(i)), null, null, divider);
            cell.setChecked(picked.contains(shown.get(i)), false);
        });
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        addSearch(menu, this::find);
        menu.addItem(ALL, R.drawable.msg_select).setContentDescription(getString(R.string.SelectAll));
    }

    @Override
    protected void onMenu(int id) {
        if (id != ALL) return;
        if (picked.containsAll(shown)) picked.removeAll(shown);
        else picked.addAll(shown);
        refresh();
    }

    @Override
    protected void onRow(View view, int position) {
        final long id = shown.get(position);
        final boolean on = picked.add(id) || !picked.remove(id);
        ((GroupCreateUserCell) view).setChecked(on, true);
        count();
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        addButton(R.drawable.floating_check, R.string.Done, v -> {
            otherwise = null;
            finishFragment();
            done.accept(picked);
        });
        button.setButtonVisible(false, false);
        return fragmentView;
    }

    private void find(String text) {
        final String q = text.trim().toLowerCase(Locale.getDefault());
        if (q.isEmpty()) {
            shown = chats;
        } else {
            final String latin = AndroidUtilities.translitSafe(q);
            shown = new ArrayList<>();
            for (long id : chats) {
                final String name = String.valueOf(name(id)).toLowerCase(Locale.getDefault());
                if (name.contains(q) || String.valueOf(AndroidUtilities.translitSafe(name)).contains(String.valueOf(latin))) shown.add(id);
            }
        }
        refresh();
    }

    private CharSequence name(long id) {
        return DialogObject.isEncryptedDialog(id) ? secretName(id) : getMessagesController().getPeerName(id);
    }

    private CharSequence secretName(long id) {
        final TLRPC.EncryptedChat chat = getMessagesController().getEncryptedChat(DialogObject.getEncryptedChatId(id));
        return chat == null ? "" : getMessagesController().getPeerName(chat.user_id);
    }

    private TLObject peer(long id) {
        if (!DialogObject.isEncryptedDialog(id)) return getMessagesController().getUserOrChat(id);
        final TLRPC.EncryptedChat chat = getMessagesController().getEncryptedChat(DialogObject.getEncryptedChatId(id));
        return chat == null ? null : getMessagesController().getUser(chat.user_id);
    }

    private void refresh() {
        list.getAdapter().notifyDataSetChanged();
        count();
    }

    private void count() {
        button.setButtonVisible(!picked.isEmpty(), true);
        simpleActionBar.setTitle(picked.isEmpty() ? title : LocaleController.formatPluralString("Chats", picked.size()));
    }
}
