package org.nekograph.feature.select;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.nekograph.feature.people.MemberFilter;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ChatUsersActivity;

import java.util.ArrayList;
import java.util.List;

/** Selecting people in the lists of a group or channel: members, removed users, exceptions. */
public final class MemberSelection extends RowSelection<TLObject> {

    private static final int ADD = 9440, REMOVE = 9441;

    /** What the page knows. A row may be null (header, button) or a user found by the search. */
    public interface Page {
        RecyclerView list();

        TLObject row(int position);

        TLObject participant(long id);

        TLGen_Chat chat();

        /** Takes the person out of the chat, or off the list of removed users. */
        void remove(long id);
    }

    private final View remove;
    private final Page page;
    private final int type;
    /** Where the page has one. */
    public MemberFilter filter;

    public MemberSelection(BaseFragment fragment, SimpleActionBar actionBar, int type, Page page) {
        super(fragment, actionBar);
        this.type = type;
        this.page = page;
        bar.addItemWithWidth(ADD, R.drawable.msg_contact_add, dp(48)).setContentDescription(getString(R.string.NekoAddToChat));
        remove = bar.addItemWithWidth(REMOVE, isUnblock() ? R.drawable.msg_block : R.drawable.msg_delete, dp(48));
        remove.setContentDescription(getString(isUnblock() ? R.string.Unblock : R.string.Delete));
    }

    private boolean isUnblock() {
        return type == ChatUsersActivity.TYPE_BANNED || type == ChatUsersActivity.TYPE_KICKED;
    }

    @Override
    RecyclerView list() {
        return page.list();
    }

    @Override
    long id(TLObject member) {
        if (member instanceof TLRPC.ChannelParticipant) return MessageObject.getPeerId(((TLRPC.ChannelParticipant) member).peer);
        if (member instanceof TLRPC.ChatParticipant) return ((TLRPC.ChatParticipant) member).user_id;
        return 0;
    }

    /** Not me, not the owner and no strangers. */
    @Override
    TLObject at(int position) {
        TLObject row = page.row(position);
        if (row instanceof TLGen_User) row = page.participant(((TLGen_User) row).id);
        final long id = id(row);
        if (id == 0 || id == UserConfig.getInstance(fragment.getCurrentAccount()).getClientUserId()) return null;
        return row instanceof TLRPC.TL_channelParticipantCreator || row instanceof TLRPC.TL_chatParticipantCreator ? null : row;
    }

    private boolean canRemove(TLObject member) {
        final TLGen_Chat chat = page.chat();
        if (chat == null) return false;
        if (isUnblock()) return ChatObject.canBlockUsers(chat);
        if (member instanceof TLRPC.ChannelParticipant) {
            return ChatObject.canBlockUsers(chat) && (!(member instanceof TLRPC.TL_channelParticipantAdmin) || ((TLRPC.ChannelParticipant) member).can_edit);
        }
        if (!(member instanceof TLRPC.ChatParticipant)) return false;
        return chat.creator || member instanceof TLRPC.TL_chatParticipant
            && (ChatObject.canBlockUsers(chat) || ((TLRPC.ChatParticipant) member).inviter_id == UserConfig.getInstance(fragment.getCurrentAccount()).getClientUserId());
    }

    @Override
    void showIcons() {
        boolean all = true;
        for (int i = 0; all && i < selected.size(); i++) all = canRemove(selected.valueAt(i));
        remove.setVisibility(all ? View.VISIBLE : View.GONE);
    }

    @Override
    boolean act(int id) {
        if (id == ADD) add();
        else if (id == REMOVE) askRemove();
        else return false;
        return true;
    }

    @Override
    void all() {
        if (filter == null || !filter.hasMore()) {
            super.all();
            return;
        }
        Ask.pick(fragment, getString(R.string.NekoSelectAll), new CharSequence[]{getString(R.string.NekoPfLoadAll), getString(R.string.NekoPfLoaded)}, -1, which -> {
            if (which == 0) filter.all(super::all);
            else super.all();
        });
    }

    private void add() {
        final MessagesController controller = fragment.getMessagesController();
        final ArrayList<TLGen_User> users = new ArrayList<>();
        for (long id : ids()) {
            final TLGen_User user = id > 0 ? controller.getUser(id) : null;
            if (user != null) users.add(user);
        }
        PeopleActions.addToChat(fragment, users, this::close);
    }

    private void askRemove() {
        if (selected.isEmpty()) return;
        final String button = getString(isUnblock() ? R.string.Unblock : R.string.Delete);
        final String text = LocaleController.formatString(isUnblock() ? R.string.NekoUnblockAsk : R.string.NekoRemoveAsk, formatPluralString("Members", selected.size()));
        Ask.confirm(fragment, button, text, button, !isUnblock(), () -> {
            final List<Long> ids = ids();
            ids.removeIf(id -> !canRemove(selected.get(id)));
            close();
            oneByOne(ids, page::remove);
        });
    }
}
