package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.ContactsEmptyView;
import org.telegram.ui.ContactsActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** The rows of Telegram's contacts page, sorted out by a filter. */
public final class ContactFilter implements NotificationCenter.NotificationCenterDelegate {

    public static final int FILTER = 9490, MORE = 9491, REFRESH = 9492;
    private static final String KIND = "nekoFilter";

    private final int account;
    private int kind;
    private HashMap<String, ArrayList<TLRPC.TL_contact>> source, sections;
    private ArrayList<String> letters;
    private Runnable redraw;

    public ContactFilter(BaseFragment page, int account) {
        this.account = account;
        kind = of(page);
    }

    public static ContactsActivity online() {
        final Bundle args = new Bundle();
        args.putInt(KIND, PeopleFilter.ONLINE);
        return new ContactsActivity(args);
    }

    private static int of(BaseFragment page) {
        return page == null || page.getArguments() == null ? PeopleFilter.ALL : page.getArguments().getInt(KIND);
    }

    public static int title(BaseFragment page) {
        return of(page) == PeopleFilter.ONLINE ? R.string.NekoOnlineContacts : R.string.Contacts;
    }

    /** The sorting moves under the three dots, next to the filter. */
    public static void add(BaseFragment page, SimpleActionBarMenu menu, View sortIcon, int sort) {
        sortIcon.setVisibility(View.GONE);
        final ActionBarMenuItem more = menu.addItem(MORE, R.drawable.ic_ab_other);
        more.setContentDescription(getString(R.string.AccDescrMoreOptions));
        more.addSubItem(sort, R.drawable.msg_contacts_time, getString(R.string.AccDescrContactSorting));
        more.addSubItem(FILTER, R.drawable.neko_filter, getString(R.string.NekoPfTitle));
        if (of(page) == PeopleFilter.ONLINE) more.addSubItem(REFRESH, R.drawable.msg_retry, getString(R.string.Refresh));
    }

    public boolean click(BaseFragment page, int id, Consumer<CharSequence> title, Runnable changed) {
        if (id == FILTER) ask(page, title, changed);
        else if (id == REFRESH) refresh(changed);
        else return false;
        return true;
    }

    private void refresh(Runnable changed) {
        final NotificationCenter center = NotificationCenter.getInstance(account);
        center.addObserver(new NotificationCenter.NotificationCenterDelegate() {
            @Override
            public void didReceivedNotification(int id, int account, Object... args) {
                if (((int) args[0] & MessagesController.UPDATE_MASK_STATUS) == 0) return;
                center.removeObserver(this, id);
                source = null;
                changed.run();
            }
        }, NotificationCenter.updateInterfaces);
        ContactsController.getInstance(account).reloadContactsStatusesMaybe(true);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (kind != PeopleFilter.BLOCKED) return;
        source = null;
        redraw.run();
    }

    private void ask(BaseFragment page, Consumer<CharSequence> title, Runnable changed) {
        PeopleFilter.pick(page, getString(R.string.NekoPfTitle), PeopleFilter.OF_CONTACTS, kind, chosen -> {
            kind = chosen;
            source = null;
            redraw = changed;
            if (kind == PeopleFilter.BLOCKED) {
                NotificationCenter.getInstance(account).addWeakObserver(this, NotificationCenter.blockedUsersDidLoad);
                Blocked.load(account);
            }
            title.accept(kind == PeopleFilter.ALL ? getString(R.string.Contacts) : PeopleFilter.name(kind));
            changed.run();
        });
    }

    public void bound(View row) {
        final View inside = row instanceof FrameLayout ? ((FrameLayout) row).getChildAt(0) : null;
        if (inside instanceof ContactsEmptyView) ((ContactsEmptyView) inside).nekoFiltered(kind != PeopleFilter.ALL);
    }

    public HashMap<String, ArrayList<TLRPC.TL_contact>> sections() {
        final ContactsController all = ContactsController.getInstance(account);
        if (kind == PeopleFilter.ALL) return all.usersSectionsDict;
        if (source != all.usersSectionsDict) {
            source = all.usersSectionsDict;
            sections = new HashMap<>();
            letters = new ArrayList<>();
            for (String letter : all.sortedUsersSectionsArray) {
                final ArrayList<TLRPC.TL_contact> found = fitting(source.get(letter));
                if (found.isEmpty()) continue;
                sections.put(letter, found);
                letters.add(letter);
            }
        }
        return sections;
    }

    public ArrayList<String> letters() {
        sections();
        return kind == PeopleFilter.ALL ? ContactsController.getInstance(account).sortedUsersSectionsArray : letters;
    }

    /** The list sorted by time; who is online changes all the time, so it is made anew. */
    public ArrayList<TLRPC.TL_contact> byTime(ArrayList<TLRPC.TL_contact> list) {
        if (kind == PeopleFilter.ALL) return list;
        final long me = UserConfig.getInstance(account).getClientUserId();
        final ArrayList<TLRPC.TL_contact> found = fitting(Locks.contacts(account));
        found.removeIf(c -> c.user_id == me);
        return found;
    }

    private ArrayList<TLRPC.TL_contact> fitting(List<TLRPC.TL_contact> list) {
        if (list == null) return new ArrayList<>();
        final MessagesController mc = MessagesController.getInstance(account);
        return list.stream().filter(c -> PeopleFilter.fits(account, mc.getUser(c.user_id), kind)).collect(Collectors.toCollection(ArrayList::new));
    }
}
