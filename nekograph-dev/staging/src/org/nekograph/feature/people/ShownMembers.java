package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.TextCell;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The filter of the members in the profile of a group. What it finds stands in a list of its own: the one of Telegram is shared with the chat. */
public final class ShownMembers {

    private static final int SCREEN = 50, BEFORE_END = 8;

    private final BaseFragment page;
    private final Runnable redraw;
    /** Only for a big group. Telegram knows a part of its members, so the server is asked for those who fit. */
    private final List<TLRPC.ChatParticipant> loaded = new ArrayList<>();
    private final Set<Long> known = new HashSet<>();
    private TLGen_ChatFull group;
    private int kind = PeopleFilter.ALL, offset, wanted, round;
    private boolean loading, end;

    public ShownMembers(BaseFragment page, Runnable redraw) {
        this.page = page;
        this.redraw = redraw;
    }

    public void bind(TextCell row, boolean divider) {
        row.setTextAndValueAndIcon(getString(R.string.NekoPfMembers), PeopleFilter.name(kind), R.drawable.msg_groups, divider);
    }

    public void ask(TLGen_ChatFull info, Runnable done) {
        PeopleFilter.pick(page, getString(R.string.NekoPfMembers), PeopleFilter.OF_MEMBERS, kind, chosen -> {
            group = info;
            kind = chosen;
            round++;
            offset = 0;
            wanted = SCREEN;
            loading = end = false;
            loaded.clear();
            known.clear();
            if (kind == PeopleFilter.ALL || !isBig()) redraw.run(); // else it waits for the first answer
            done.run();
            more();
        });
    }

    /** What the media tab gets: the group as it is, or a copy with only those who fit, already in the right order. */
    public TLGen_ChatFull of(TLGen_ChatFull info, List<Integer> order) {
        if (!isOn(info)) return info;
        group = info;
        final TLGen_ChatFull shown = new TLGen_ChatFull_channelFull();
        shown.id = info.id;
        shown.participants = new TLGen_ChatParticipants_chatParticipants();
        final List<TLRPC.ChatParticipant> all = isBig() ? loaded : info.participants.participants, fitting = shown.participants.participants;
        if (isBig() || order.size() != all.size()) fitting.addAll(all);
        else for (int place : order) fitting.add(all.get(place));
        fitting.removeIf(member -> !Members.fits(page, member, kind));
        return shown;
    }

    public ArrayList<Integer> order(TLGen_ChatFull info, ArrayList<Integer> order) {
        return isOn(info) ? new ArrayList<>() : order;
    }

    /** The rows of the profile itself. @return how many there are */
    public int fill(TLGen_ChatFull info, List<Integer> order, List<TLRPC.ChatParticipant> people, List<Integer> places) {
        people.addAll(of(info, order).participants.participants);
        if (isOn(info)) for (int i = 0; i < people.size(); i++) places.add(i);
        else if (order != null) places.addAll(order);
        return people.size();
    }

    /** Who stands in this row: what is on screen counts, the lists of the page may have changed since. */
    public static TLRPC.ChatParticipant at(List<TLRPC.ChatParticipant> people, List<Integer> places, int row) {
        return people.get(places.isEmpty() ? row : places.get(row));
    }

    /** beyond: how far the last visible row is from the end of the list. */
    public void scrolled(int beyond) {
        if (kind == PeopleFilter.ALL || loading || beyond < -BEFORE_END) return;
        wanted = loaded.size() + SCREEN;
        more();
    }

    /** @return whether somebody left the list */
    public boolean remove(long person) {
        return loaded.removeIf(member -> member.user_id == person);
    }

    private boolean isOn(TLGen_ChatFull info) {
        return kind != PeopleFilter.ALL && info != null && info.participants != null;
    }

    private boolean isBig() {
        return group instanceof TLGen_ChatFull_channelFull && group.participants_count > Members.PART;
    }

    private void more() {
        if (loading || end || kind == PeopleFilter.ALL || !isBig()) return;
        final int asked = round;
        loading = true;
        Members.load(page, group.id, Members.filter(kind), offset, (part, error) -> {
            if (asked != round || page.getParentLayout() == null) return;
            loading = false;
            end = part == null || part.participants.isEmpty();
            if (!end) {
                offset += part.participants.size();
                for (TLRPC.ChannelParticipant member : part.participants) if (known.add(Members.id(member)) && Members.fits(page, member, kind)) loaded.add(Members.row(member));
            }
            redraw.run();
            if (loaded.size() < wanted) more();
        });
    }
}
