package org.nekograph.feature.select;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.nekograph.feature.lock.LockSettings;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.Collections;
import java.util.List;
import java.util.function.IntFunction;

/** Selecting several blocked people: to hide them, or to take them off the list. */
public final class BlockedSelection extends RowSelection<Long> {

    private static final int HIDE = 9443, UNBLOCK = 9444;

    private final RecyclerView list;
    private final IntFunction<Long> row;
    private final Runnable changed;
    private final ActionBarMenuItem hide;

    /** changed: somebody was hidden, the page has to look again who is on its list. */
    public BlockedSelection(BaseFragment page, RecyclerView list, IntFunction<Long> row, Runnable changed) {
        super(page, page.getSimpleActionBar());
        this.list = list;
        this.row = row;
        this.changed = changed;
        hide = bar.addItemWithWidth(HIDE, R.drawable.neko_hide, dp(48));
        bar.addItemWithWidth(UNBLOCK, R.drawable.msg_block, dp(48)).setContentDescription(getString(R.string.Unblock));
    }

    @Override
    RecyclerView list() {
        return list;
    }

    @Override
    Long at(int position) {
        return row.apply(position);
    }

    @Override
    long id(Long who) {
        return who;
    }

    @Override
    void showIcons() {
        PeopleActions.showHide(hide, fragment.getCurrentAccount(), ids());
    }

    @Override
    boolean act(int id) {
        if (id == HIDE) hide(ids());
        else if (id == UNBLOCK) askUnblock();
        else return false;
        return true;
    }

    /** What the small menu of one person offers. */
    public static CharSequence hideName(int account, long who) {
        return getString(LockSettings.hides(account, Collections.singletonList(who)) ? R.string.Hide : R.string.Unhide);
    }

    public void hide(List<Long> people) {
        LockSettings.toggleHiddenPeople(fragment, people, () -> {
            close();
            changed.run();
        });
    }

    private void askUnblock() {
        final List<Long> people = ids();
        final CharSequence who = people.size() == 1 ? fragment.getMessagesController().getPeerName(people.get(0)) : formatPluralString("Users", people.size());
        final String button = getString(R.string.Unblock);
        Ask.confirm(fragment, button, formatString(R.string.NekoUnblockPeopleAsk, who), button, false, () -> {
            close();
            people.removeIf(id -> fragment.getMessagesController().blockePeers.indexOfKey(id) < 0);
            oneByOne(people, fragment.getMessagesController()::unblockPeer);
        });
    }
}
