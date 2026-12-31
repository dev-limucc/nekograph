package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatDateAudio;
import static org.telegram.messenger.LocaleController.formatDateChat;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.database.Cursor;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.Hook;
import org.nekograph.core.NekoDb;
import org.nekograph.core.Peers;
import org.nekograph.design.Ask;
import org.nekograph.design.ChatFace;
import org.nekograph.design.ListPage;
import org.nekograph.design.ManageCell;
import org.nekograph.design.Rows;
import org.nekograph.feature.lock.Locks;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.ProfileActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

/** What people have changed, or when one of them was online. */
public final class PersonEventsPage extends ListPage {

    private static final int FILTER = 1, CLEAR = 2, SETTINGS = 3, SWITCH = 4, MORE = 5, STOP = 6, TRACK = 7, STEP = 100;
    private static final int TIMES = 0, COMES = 1, GOES = 2;
    private static final int[] PRESENCE_FILTER = {R.string.NekoTrTimes, R.string.NekoPeOnline, R.string.NekoPeOffline, R.string.NekoTrAll};

    private static final class Row {
        long id, person;
        int type, date, count, unseen;
        String old, now;
        TLRPC.UserProfilePhoto photo;
    }

    /** 0 for everybody. */
    private final long person;
    private final boolean presence;
    private boolean grouped;
    private ActionBarMenuItem more;
    private View kindsIcon;
    private ActionBarMenuSubItem view;
    private int filter, limit = STEP;
    private List<Row> rows = new ArrayList<>();
    private final Runnable listener = this::read;
    private final IntConsumer timesListener = account -> {
        if (account == currentAccount) read();
    };

    public PersonEventsPage() {
        this(0, PersonEvents.CHANGES);
        grouped = PersonEvents.view.get() == 0;
    }

    /** kinds: PersonEvents.CHANGES or PRESENCE. */
    public PersonEventsPage(long person, int kinds) {
        this.person = person;
        presence = kinds == PersonEvents.PRESENCE;
    }

    /** 0 when it is about everybody. */
    public long getPerson() {
        return person;
    }

    /** id: 0 for every change of this person. */
    private static void delete(int account, long person, long id) {
        final long me = UserConfig.getInstance(account).getClientUserId();
        NekoDb.write(db -> db.execSQL("DELETE FROM person_event WHERE user_id=? AND person_id=? AND (?=0 OR id=?)", new Object[]{me, person, id, id}));
        NekoDb.queue.postRunnable(PersonEvents::tell);
    }

    private void read() {
        if (presence) OnlineTimes.load(currentAccount, person, this::show);
        else readChanges();
    }

    private void show(List<OnlineTimes.Period> times) {
        final int now = getConnectionsManager().getCurrentTime();
        rows = new ArrayList<>();
        for (OnlineTimes.Period p : times) {
            if (filter == TIMES) {
                addRow(OnlineTimes.describe(p, now), p.start);
                continue;
            }
            if (filter != COMES && p.end != 0) addRow(getString(R.string.NekoPeOffline), p.end);
            if (filter != GOES && p.start != p.end) addRow(getString(R.string.NekoPeOnline), p.start);
        }
        if (list != null) list.getAdapter().notifyDataSetChanged();
    }

    private void addRow(String text, int date) {
        final Row r = new Row();
        r.now = text;
        r.date = date;
        rows.add(r);
    }

    /** The changes that the filter shows, for a query. {@link #isLeftOut} has to leave out more of them. */
    private String which() {
        final int kinds = filter == 0 ? PersonEvents.CHANGES : 1 << filter - 1;
        return " FROM person_event WHERE user_id=" + getUserConfig().getClientUserId() + (person == 0 ? "" : " AND person_id=" + person) + " AND type&" + kinds + "!=0 ";
    }

    private void readChanges() {
        final int most = limit;
        final long me = getUserConfig().getClientUserId();
        final boolean people = grouped;
        final String which = which();
        final String sql = people
                ? "SELECT person_id, type, MAX(date) AS newest, old, now, NULL, COUNT(*), SUM(seen=0) AS unseen, 0" + which + "GROUP BY person_id ORDER BY " + (PersonEvents.unseenFirst.on() ? "unseen>0 DESC, " : "") + "newest DESC"
                : "SELECT person_id, type, date, old, now, photo, 1, seen=0, id" + which + "ORDER BY date DESC, id DESC";
        NekoDb.queue.postRunnable(() -> {
            final List<Row> found = new ArrayList<>();
            final List<Long> who = new ArrayList<>();
            try (Cursor c = NekoDb.db().rawQuery(sql, null)) {
                while (found.size() < most && c.moveToNext()) {
                    if (isLeftOut(c.getLong(0))) continue;
                    final Row r = new Row();
                    r.person = c.getLong(0);
                    r.type = c.getInt(1);
                    r.date = c.getInt(2);
                    r.old = c.getString(3);
                    r.now = c.getString(4);
                    r.photo = PersonEvents.unpack(c.getBlob(5));
                    r.count = c.getInt(6);
                    r.unseen = c.getInt(7);
                    r.id = c.getLong(8);
                    found.add(r);
                    who.add(r.person);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
            final String shown = person != 0 ? "person_id=" + person : "id IN(" + found.stream().map(r -> "" + r.id).collect(Collectors.joining(",")) + ")";
            if (!people) NekoDb.write(db -> db.execSQL("UPDATE person_event SET seen=1 WHERE seen=0 AND user_id=" + me + " AND " + shown));
            AndroidUtilities.runOnUIThread(() -> Peers.load(currentAccount, who, Collections.emptyList(), () -> {
                rows = found;
                if (list != null) list.getAdapter().notifyDataSetChanged();
            }));
        });
    }

    @Override
    public boolean onFragmentCreate() {
        if (presence) OnlineTimes.listen(timesListener);
        else PersonEvents.listen(listener);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        PersonEvents.unlisten(listener);
        OnlineTimes.unlisten(timesListener);
        super.onFragmentDestroy();
    }

    @Override
    public void onResume() {
        super.onResume();
        read();
        if (presence) showTracking();
    }

    /** Times that are not written any more can begin again here; what goes on without the list cannot be stopped here. */
    private void showTracking() {
        final boolean on = OnlineTimes.isWatched(currentAccount, person);
        more.setSubItemShown(TRACK, !on);
        more.setSubItemShown(STOP, on && !OnlineTimes.isWatchedAnyway(currentAccount, person));
        simpleActionBar.setSubtitle(on ? null : getString(R.string.NekoTrOff));
    }

    @Override
    protected CharSequence pageTitle() {
        return person != 0 ? ChatFace.name(currentAccount, person) : getString(R.string.NekoPeTitle);
    }

    @Override
    protected int emptyText() {
        return presence ? R.string.NekoTrEmpty : R.string.NekoPeEmpty;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        kindsIcon = menu.addItem(FILTER, R.drawable.neko_filter);
        kindsIcon.setContentDescription(getString(R.string.NekoPeFilter));
        more = menu.addItem(MORE, R.drawable.ic_ab_other);
        more.setContentDescription(getString(R.string.AccDescrMoreOptions));
        more.addSubItem(CLEAR, R.drawable.msg_delete, getString(R.string.NekoPeClear));
        if (presence) {
            more.addSubItem(TRACK, R.drawable.msg_stats, getString(R.string.NekoTrTrack));
            more.addSubItem(STOP, R.drawable.msg_cancel, getString(R.string.NekoTrRemove));
        }
        if (person != 0) return;
        more.addSubItem(SETTINGS, R.drawable.msg_settings, getString(R.string.Settings));
        view = more.addSubItem(SWITCH, R.drawable.msg_list, viewName());
        showView();
    }

    /** People have no kinds to choose from. */
    private void showView() {
        view.setText(viewName());
        kindsIcon.setVisibility(grouped ? View.GONE : View.VISIBLE);
        simpleActionBar.setSubtitle(grouped ? null : getString(R.string.NekoPeViewAll));
    }

    private String viewName() {
        return getString(grouped ? R.string.NekoPeViewAll : R.string.NekoPeViewPeople);
    }

    @Override
    protected void onMenu(int id) {
        if (id == SETTINGS) NekoSettingsActivity.open(this, PersonEvents.unseenFirst);
        else if (id == CLEAR) Ask.confirm(this, getString(R.string.NekoPeClear), getString(presence ? R.string.NekoTrClearAsk : R.string.NekoPeClearAsk), getString(R.string.Delete), true, this::clear);
        else if (id == TRACK) {
            WatchPage.track(this, person);
            showTracking();
        } else if (id == STOP) Ask.confirm(this, getString(R.string.NekoTrRemove), getString(R.string.NekoTrRemoveAsk), getString(R.string.Remove), true, () -> {
            Watch.setTracked(currentAccount, person, false);
            finishFragment();
        });
        else if (id == SWITCH) {
            grouped = !grouped;
            filter = 0;
            showView();
            read();
        } else if (id == FILTER) {
            final CharSequence[] names = new CharSequence[presence ? PRESENCE_FILTER.length : PersonEvents.CHANGE_NAMES.length + 1];
            for (int i = 0; i < names.length; i++) names[i] = getString(presence ? PRESENCE_FILTER[i] : i == 0 ? R.string.NekoTrAll : PersonEvents.CHANGE_NAMES[i - 1]);
            Ask.pick(this, getString(R.string.NekoPeFilter), names, filter, chosen -> {
                filter = chosen;
                read();
            });
        }
    }

    /** Exactly what the list has. */
    private void clear() {
        if (presence) {
            OnlineTimes.delete(currentAccount, person);
            return;
        }
        final String which = which();
        NekoDb.write(db -> {
            final List<Long> kept = new ArrayList<>();
            try (Cursor c = db.rawQuery("SELECT DISTINCT person_id" + which, null)) {
                while (c.moveToNext()) if (isLeftOut(c.getLong(0))) kept.add(c.getLong(0));
            }
            db.execSQL("DELETE" + which + "AND person_id NOT IN(" + TextUtils.join(",", kept) + ")");
        });
        NekoDb.queue.postRunnable(PersonEvents::tell);
    }

    /** Locked and hidden people are not in the list of everybody. */
    private boolean isLeftOut(long id) {
        return person == 0 && Locks.isGuarded(currentAccount, id);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Rows<>(() -> rows.size(), ManageCell::new, this::bind);
    }

    private void bind(ManageCell cell, int position, boolean divider) {
        final Row r = rows.get(position);
        if (presence) {
            cell.set(0, r.now, filter == TIMES ? formatDateChat(r.date) : formatDateAudio(r.date, true), 0, null, false, divider);
            cell.settings.setVisibility(View.GONE);
            return;
        }
        final String when = formatDateAudio(r.date, true);
        cell.setChat(currentAccount, r.person, grouped ? formatString(R.string.NekoPeCount, r.count) + ", " + when : PersonEvents.describe(r.type, r.old, r.now) + "\n" + when, false, divider);
        cell.setCounter(grouped ? r.unseen : 0);
        final TLGen_User user = getMessagesController().getUser(r.person);
        cell.setBadge(Hook.mutual(user), getString(R.string.NekoMutual), Theme.key_windowBackgroundWhiteGrayIcon);
        if (r.photo == null || user == null) return;
        final TLGen_User then = new TLGen_User_user();
        then.id = user.id;
        then.access_hash = user.access_hash;
        then.first_name = user.first_name;
        then.photo = r.photo;
        cell.setPast(then);
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                if (dy <= 0 || view.canScrollVertically(AndroidUtilities.dp(400)) || rows.size() < limit) return;
                limit += STEP;
                read();
            }
        });
        list.setOnItemLongClickListener((v, position) -> {
            if (presence) return false;
            final Row r = rows.get(position);
            if (r.id == 0) askDelete(R.string.NekoPeDelete, formatString(R.string.NekoPeDeleteAsk, ChatFace.name(currentAccount, r.person)), r);
            else hold(v, r);
            return true;
        });
        return fragmentView;
    }

    private void hold(View v, Row r) {
        ItemOptions.makeOptions(this, v)
                .addText(ChatFace.name(currentAccount, r.person), 14, AndroidUtilities.bold(), AndroidUtilities.dp(240)).addGap()
                .addIf(person == 0, R.drawable.msg_list, getString(R.string.NekoPeOfPerson), () -> presentFragment(new PersonEventsPage(r.person, PersonEvents.CHANGES)))
                .add(R.drawable.msg_openprofile, getString(R.string.OpenProfile), () -> presentFragment(ProfileActivity.of(r.person)))
                .add(R.drawable.msg_delete, getString(R.string.NekoPeDeleteOne), true, () -> askDelete(R.string.NekoPeDeleteOne, getString(R.string.AreYouSure), r))
                .show();
    }

    private void askDelete(int title, String text, Row r) {
        Ask.confirm(this, getString(title), text, getString(R.string.Delete), true, () -> delete(currentAccount, r.person, r.id));
    }

    @Override
    protected void onRow(View row, int position) {
        if (presence) return;
        final long id = rows.get(position).person;
        presentFragment(grouped ? new PersonEventsPage(id, PersonEvents.CHANGES) : ProfileActivity.of(id));
    }
}
