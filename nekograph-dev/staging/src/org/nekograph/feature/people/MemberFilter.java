package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import androidx.collection.LongSparseArray;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Progress;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.BulletinFactory;

import java.util.List;
import java.util.function.BooleanSupplier;

/** Who is shown in the member list of a group, and more of them while scrolling: Telegram's page ends after the first part. */
public final class MemberFilter {

    private static final int FILTER = 9442, BEFORE_END = 12;

    private final BaseFragment page;
    private final long chat;
    private final List<List<TLObject>> lists;
    private final List<LongSparseArray<TLObject>> maps;
    private final BooleanSupplier busy;
    private final Runnable show, reload;
    private RecyclerView list;
    private Progress progress;
    private Runnable whenAll;
    private int kind, offset = Members.PART, round;
    private boolean loading, end;

    /** lists and maps: the plain members first. busy: the page itself is loading; show draws the changed lists. */
    public MemberFilter(BaseFragment page, long chat, List<List<TLObject>> lists, List<LongSparseArray<TLObject>> maps, BooleanSupplier busy, Runnable show, Runnable reload) {
        this.page = page;
        this.chat = chat;
        this.lists = lists;
        this.maps = maps;
        this.busy = busy;
        this.show = show;
        this.reload = reload;
    }

    public void add(SimpleActionBarMenu menu) {
        menu.addItem(FILTER, R.drawable.neko_filter).setContentDescription(getString(R.string.NekoPfMembers));
    }

    public boolean click(int id) {
        if (id != FILTER) return false;
        PeopleFilter.pick(page, getString(R.string.NekoPfMembers), PeopleFilter.OF_MEMBERS, kind, chosen -> {
            kind = chosen;
            round++;
            offset = Members.PART;
            loading = end = false;
            for (List<TLObject> people : lists) people.clear();
            for (LongSparseArray<TLObject> map : maps) map.clear();
            show.run();
            reload.run();
        });
        return true;
    }

    /** Some kinds the server can pick out itself. */
    public TLGen_ChannelParticipantsFilter server(TLGen_ChannelParticipantsFilter official) {
        return official instanceof TLGen_ChannelParticipantsFilter_channelParticipantsRecent ? Members.filter(kind) : official;
    }

    /** Before the page counts its rows. */
    public void sort() {
        if (kind != PeopleFilter.ALL) for (List<TLObject> people : lists) people.removeIf(member -> !fits(member));
        if (list != null) list.post(() -> scrolled(list));
    }

    private boolean fits(TLObject member) {
        return Members.fits(page, member, kind);
    }

    public boolean hasMore() {
        final TLGen_Chat group = page.getMessagesController().getChat(chat);
        return !end && ChatObject.isChannel(group) && (group.participants_count == 0 || group.participants_count > Members.PART);
    }

    public void scrolled(RecyclerView list) {
        this.list = list;
        final LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
        if (manager != null && list.isAttachedToWindow() && hasMore() && manager.findLastVisibleItemPosition() >= manager.getItemCount() - BEFORE_END) more();
    }

    /** Loads everybody; done is not called when that fails or is stopped. */
    public void all(Runnable done) {
        progress = new Progress(page);
        whenAll = done;
        say();
        more();
    }

    private void say() {
        if (progress != null) progress.say(formatString(R.string.NekoRemoveLoading, offset, Math.max(offset, page.getMessagesController().getChat(chat).participants_count)));
    }

    private void more() {
        if (loading || busy.getAsBoolean()) return;
        final int asked = round;
        loading = true;
        Members.load(page, chat, server(new TLGen_ChannelParticipantsFilter_channelParticipantsRecent()), offset, (part, error) -> {
            if (asked != round) return;
            loading = false;
            end = part == null || part.participants.isEmpty();
            if (!end) {
                offset += part.participants.size();
                for (TLRPC.ChannelParticipant member : part.participants) take(member);
                say();
                show.run();
            }
            if (progress != null) allNext(part == null ? error : null);
        });
    }

    private void take(TLRPC.ChannelParticipant member) {
        final long id = Members.id(member);
        for (LongSparseArray<TLObject> map : maps) if (map.indexOfKey(id) >= 0) return;
        maps.get(0).put(id, member);
        if (fits(member)) lists.get(0).add(member);
    }

    private void allNext(String error) {
        if (!end && !progress.stopped) {
            more();
            return;
        }
        final boolean stopped = progress.stopped;
        progress.hide();
        progress = null;
        if (error != null) BulletinFactory.of(page).createErrorBulletin(error).show();
        else if (!stopped) whenAll.run();
    }
}
