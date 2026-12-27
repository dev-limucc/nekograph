package org.nekograph.feature.favorite;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.database.Cursor;
import android.view.View;

import org.nekograph.core.NekoDb;
import org.nekograph.core.Peers;
import org.nekograph.design.ListPage;
import org.nekograph.design.ManageCell;
import org.nekograph.design.Rows;
import org.nekograph.feature.lock.Locks;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;

/** The chats that have favorite messages. */
public final class FavoriteChatsActivity extends ListPage {

    private static final int ALL = 1, SETTINGS = 2;

    private static final class Row {
        long dialog;
        int count, unseen;
    }

    private List<Row> rows = new ArrayList<>();
    private final IntConsumer listener = account -> {
        if (account == currentAccount) read();
    };

    private void read() {
        final String user = "" + getUserConfig().getClientUserId(), order = FavoritesPage.unseenFirst.on() ? "unseen DESC, " : "";
        NekoDb.queue.postRunnable(() -> {
            final List<Row> found = new ArrayList<>();
            final List<Long> chats = new ArrayList<>();
            try (Cursor c = NekoDb.db().rawQuery("SELECT dialog_id, COUNT(*), SUM(seen = 0) AS unseen FROM favorite_message WHERE user_id=? GROUP BY dialog_id ORDER BY " + order + "MAX(added) DESC", new String[]{user})) {
                while (c.moveToNext()) {
                    if (Locks.covers(currentAccount, c.getLong(0))) continue;
                    final Row r = new Row();
                    r.dialog = c.getLong(0);
                    r.count = c.getInt(1);
                    r.unseen = c.getInt(2);
                    found.add(r);
                    chats.add(r.dialog);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
            AndroidUtilities.runOnUIThread(() -> Peers.load(currentAccount, chats, Collections.emptyList(), () -> {
                rows = found;
                if (list != null) list.getAdapter().notifyDataSetChanged();
            }));
        });
    }

    @Override
    public boolean onFragmentCreate() {
        FavoriteMessages.MARKED.listen(listener);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        FavoriteMessages.MARKED.unlisten(listener);
        super.onFragmentDestroy();
    }

    @Override
    public void onResume() {
        super.onResume();
        read();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoFavMessages);
    }

    @Override
    protected int emptyText() {
        return R.string.NekoFavEmpty;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(ALL, R.drawable.msg_discussion).setContentDescription(getString(R.string.NekoFavShowAll));
        menu.addItem(SETTINGS, R.drawable.msg_settings).setContentDescription(getString(R.string.Settings));
    }

    @Override
    protected void onMenu(int id) {
        if (id == ALL) presentFragment(new FavoritesPage(0));
        else if (id == SETTINGS) NekoSettingsActivity.open(this, FavoritesPage.unseenFirst);
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        list.setOnItemLongClickListener((v, position) -> {
            FavoriteMessages.askDeleteAll(this, rows.get(position).dialog);
            return true;
        });
        return fragmentView;
    }

    @Override
    protected void onRow(View row, int position) {
        presentFragment(new FavoritesPage(rows.get(position).dialog));
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Rows<>(() -> rows.size(), ManageCell::new, (cell, i, divider) -> {
            final Row r = rows.get(i);
            cell.setChat(currentAccount, r.dialog, formatPluralString("messages", r.count), false, divider);
            cell.setCounter(r.unseen);
        });
    }
}
