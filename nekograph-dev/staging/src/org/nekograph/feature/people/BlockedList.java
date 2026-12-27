package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.HeaderSearch;
import org.nekograph.feature.select.BlockedSelection;
import org.telegram.PhoneFormat.PhoneFormat;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.EmptyTextProgressView;

import java.util.ArrayList;
import java.util.Locale;
import java.util.function.IntFunction;

/** What Telegram's page of blocked people has in addition: a filter, a search and selecting several of them. */
public final class BlockedList {

    private static final int FILTER = 9445;

    public final BlockedSelection selection;
    private final BaseFragment page;
    private final EmptyTextProgressView empty;
    private final Runnable changed;
    private int kind = PeopleFilter.ALL, count;
    private String query = "";

    /** row: who is at a place of the list, or null; changed: the page has to make its rows anew. */
    public BlockedList(BaseFragment page, RecyclerView list, EmptyTextProgressView empty, IntFunction<Long> row, Runnable changed) {
        this.page = page;
        this.empty = empty;
        this.changed = changed;
        final SimpleActionBarMenu menu = page.getSimpleActionBar().createMenu();
        menu.addItem(FILTER, R.drawable.neko_filter).setContentDescription(getString(R.string.NekoPfPeople));
        HeaderSearch.add(menu, this::find);
        selection = new BlockedSelection(page, list, row, changed);
    }

    public boolean click(int id) {
        if (id != FILTER) return selection.click(id);
        PeopleFilter.pick(page, getString(R.string.NekoPfPeople), PeopleFilter.OF_BLOCKED, kind, chosen -> {
            kind = chosen;
            changed.run();
        });
        return true;
    }

    private void find(String text) {
        query = text.trim().toLowerCase(Locale.getDefault());
        changed.run();
    }

    /** Only the people found are shown then. */
    public boolean isSearching() {
        return !query.isEmpty();
    }

    public boolean isFiltered() {
        return kind != PeopleFilter.ALL;
    }

    /** Found people have only their small menu. */
    public boolean longPress(int position) {
        if (isSearching() || !selection.longPress(position)) return false;
        Blocked.load(page.getCurrentAccount());
        return true;
    }

    /** Those of the loaded people who fit. Telegram gives the list in parts; the rest follows while somebody is looked for or selected. */
    public ArrayList<Long> shown(ArrayList<Long> people) {
        final boolean all = !isFiltered() && !isSearching(), end = page.getMessagesController().blockedEndReached;
        final ArrayList<Long> fitting = new ArrayList<>(people);
        if (!all) {
            fitting.removeIf(id -> !fits(id));
            Blocked.load(page.getCurrentAccount());
        }
        count = all ? page.getMessagesController().totalBlockedCount - page.getMessagesController().blockePeers.size() + people.size() : fitting.size();
        empty.setText(getString(all ? R.string.NoBlocked : R.string.NoResult));
        if (!all && !end) empty.showProgress();
        else empty.showTextView();
        return fitting;
    }

    /** The number over the list: those found, or everybody on the server without the hidden ones. */
    public int count() {
        return count;
    }

    private boolean fits(long id) {
        final MessagesController controller = page.getMessagesController();
        if (isFiltered() && !PeopleFilter.fits(page.getCurrentAccount(), controller.getUser(id), kind)) return false;
        if (!isSearching()) return true;
        final String text = id + "\n" + controller.getPeerName(id) + contact(controller.getUserOrChat(id));
        return text.toLowerCase(Locale.getDefault()).contains(query) || AndroidUtilities.translitSafe(text).contains(AndroidUtilities.translitSafe(query));
    }

    private static String contact(TLObject peer) {
        final String name = DialogObject.getPublicUsername(peer), phone = peer instanceof TLRPC.User ? ((TLRPC.User) peer).phone : null;
        return (name == null ? "" : "\n@" + name) + (phone == null ? "" : "\n+" + phone + "\n" + PhoneFormat.getInstance().format("+" + phone));
    }
}
