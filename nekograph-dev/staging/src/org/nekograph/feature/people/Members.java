package org.nekograph.feature.people;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.function.BiConsumer;

/** The members of a group, part by part. */
public final class Members {

    public static final int PART = 200;

    private Members() {
    }

    /** done gets the part, or null and what the server said. */
    public static void load(BaseFragment page, long chat, TLGen_ChannelParticipantsFilter filter, int offset, BiConsumer<TLGen_channels_ChannelParticipants_channelParticipants, String> done) {
        final TLMethod_channels_getParticipants req = new TLMethod_channels_getParticipants();
        req.channel = page.getMessagesController().getInputChannel(chat);
        req.filter = filter;
        req.offset = offset;
        req.limit = PART;
        page.getConnectionsManager().sendRequest(req, (answer, error) -> AndroidUtilities.runOnUIThread(() -> {
            final TLGen_channels_ChannelParticipants_channelParticipants part = answer instanceof TLGen_channels_ChannelParticipants_channelParticipants ? (TLGen_channels_ChannelParticipants_channelParticipants) answer : null;
            if (part != null) {
                page.getMessagesController().putUsers(part.users, false);
                page.getMessagesController().putChats(part.chats, false);
            }
            done.accept(part, error == null ? "" : error.text);
        }));
    }

    /** Some kinds the server can pick out itself; the others are sorted out here. */
    public static TLGen_ChannelParticipantsFilter filter(int kind) {
        switch (kind) {
            case PeopleFilter.ADMINS: return new TLGen_ChannelParticipantsFilter_channelParticipantsAdmins();
            case PeopleFilter.BOTS: return new TLGen_ChannelParticipantsFilter_channelParticipantsBots();
            case PeopleFilter.CONTACTS:
            case PeopleFilter.MUTUAL: return new TLGen_ChannelParticipantsFilter_channelParticipantsContacts();
            default: return new TLGen_ChannelParticipantsFilter_channelParticipantsRecent();
        }
    }

    public static boolean fits(BaseFragment page, TLObject member, int kind) {
        if (kind == PeopleFilter.ALL) return true;
        return kind == PeopleFilter.ADMINS ? isAdmin(member) : PeopleFilter.fits(page.getCurrentAccount(), page.getMessagesController().getUser(id(member)), kind);
    }

    /** A member of a big group as the lists of a small one want it. */
    public static TLRPC.ChatParticipant row(TLRPC.ChannelParticipant member) {
        final TLRPC.TL_chatChannelParticipant row = new TLRPC.TL_chatChannelParticipant();
        row.channelParticipant = member;
        row.user_id = id(member);
        row.inviter_id = member.inviter_id;
        row.date = member.date;
        return row;
    }

    public static long id(TLObject member) {
        if (member instanceof TLRPC.ChannelParticipant) return MessageObject.getPeerId(((TLRPC.ChannelParticipant) member).peer);
        return member instanceof TLRPC.ChatParticipant ? ((TLRPC.ChatParticipant) member).user_id : 0;
    }

    public static boolean isAdmin(TLObject member) {
        if (member instanceof TLRPC.TL_chatChannelParticipant) member = ((TLRPC.TL_chatChannelParticipant) member).channelParticipant;
        return member instanceof TLRPC.TL_channelParticipantAdmin || member instanceof TLRPC.TL_channelParticipantCreator || member instanceof TLRPC.TL_chatParticipantAdmin || member instanceof TLRPC.TL_chatParticipantCreator;
    }
}
