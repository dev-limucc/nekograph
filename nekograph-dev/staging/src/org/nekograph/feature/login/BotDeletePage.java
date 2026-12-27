package org.nekograph.feature.login;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.nekograph.design.ListPage;
import org.nekograph.design.Progress;
import org.nekograph.design.Rows;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Cells.GroupCreateUserCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

/** The chats that a filter has found, all of them ticked. What stays ticked can be deleted from this phone. */
final class BotDeletePage extends ListPage {

    private static final int ALL = 1;

    private final String filter;
    private final List<Long> chats;
    private final Map<Long, Integer> dates;
    private final Set<Long> ticked;
    private final IntConsumer done;
    private ButtonWithCounterView delete;

    /** @param chats with the time of their last message
     *  @param done  gets the number of deleted chats when this page is closed */
    BotDeletePage(int account, String filter, Map<Long, Integer> chats, IntConsumer done) {
        setCurrentAccount(account);
        this.filter = filter;
        this.chats = new ArrayList<>(chats.keySet());
        dates = chats;
        ticked = new LinkedHashSet<>(this.chats);
        this.done = done;
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoBotDelete);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Rows<>(chats::size, context -> new GroupCreateUserCell(context, 1, 0, true), (cell, i, divider) -> {
            final long id = chats.get(i);
            cell.setObject(getMessagesController().getUser(id), null, LocaleController.formatDateAudio(dates.get(id), true), divider);
            cell.setChecked(ticked.contains(id), false);
        });
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(ALL, R.drawable.msg_select).setContentDescription(getString(R.string.SelectAll));
    }

    @Override
    protected void onMenu(int id) {
        if (id != ALL) return;
        if (ticked.size() == chats.size()) ticked.clear();
        else ticked.addAll(chats);
        list.getAdapter().notifyDataSetChanged();
        showCount();
    }

    /** The side with the picture ticks, the rest opens the chat. */
    private void tapped(View row, int position, float x, float y) {
        final long id = chats.get(position);
        if (LocaleController.isRTL ? x < row.getWidth() - dp(72) : x > dp(72)) {
            if (getMessagesController().getUser(id) != null) presentFragment(ChatActivity.of(id));
            return;
        }
        final boolean on = ticked.add(id) || !ticked.remove(id);
        ((GroupCreateUserCell) row).setChecked(on, true);
        showCount();
    }

    @Override
    protected void onRow(View row, int position) {
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        simpleActionBar.setSubtitle(filter);
        list.setOnItemClickListener((RecyclerListView.OnItemClickListener) null);
        list.setOnItemClickListener((RecyclerListView.OnItemClickListenerExtended) this::tapped);
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect out, @NonNull View row, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                out.bottom = parent.getChildAdapterPosition(row) == chats.size() - 1 ? dp(72) : 0;
            }
        });
        delete = new ButtonWithCounterView(context, resourceProvider).setRound();
        delete.setOnClickListener(v -> ask());
        ((FrameLayout) fragmentView).addView(delete, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 48, Gravity.BOTTOM, 16, 0, 16, 12));
        showCount();
        return fragmentView;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        super.onInsets(left, top, right, bottom);
        if (delete != null) delete.setTranslationY(-bottom);
    }

    private void showCount() {
        delete.setText(getString(ticked.size() == chats.size() ? R.string.DeleteAll : R.string.NekoBotDeleteChosen), true);
        delete.setEnabled(!ticked.isEmpty());
    }

    private void ask() {
        if (ticked.isEmpty()) return;
        final String title = formatString(R.string.DeleteFewChatsTitle, formatPluralString("ChatsSelected", ticked.size()));
        Ask.confirm(this, title, getString(R.string.NekoBotDeleteAsk), getString(R.string.Delete), true, () -> {
            final List<Long> gone = new ArrayList<>(ticked);
            gone.removeIf(this::hasNews);
            // the chat list is drawn again when all are gone
            getMessagesController().setDialogsInTransaction(true);
            delete(gone, 0, new Progress(this));
        });
    }

    /** Somebody has written since the filter was asked. */
    private boolean hasNews(long id) {
        final TLRPC.Dialog chat = getMessagesController().dialogs_dict.get(id);
        return chat != null && chat.last_message_date > dates.get(id);
    }

    private void delete(List<Long> gone, int count, Progress progress) {
        if (count == gone.size() || progress.stopped) {
            getMessagesController().setDialogsInTransaction(false);
            progress.hide();
            removeSelfFromStack();
            done.accept(count);
            return;
        }
        progress.say(formatString(R.string.Of, count, gone.size()), count, gone.size());
        getMessagesController().deleteDialog(gone.get(count), 0, false);
        // the first turn asks for its last message, the second one takes it out of the database
        afterStorage(() -> afterStorage(() -> delete(gone, count + 1, progress)));
    }

    private void afterStorage(Runnable next) {
        getMessagesStorage().getStorageQueue().postRunnable(() -> AndroidUtilities.runOnUIThread(next));
    }
}
