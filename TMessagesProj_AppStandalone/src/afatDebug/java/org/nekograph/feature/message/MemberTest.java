package org.nekograph.feature.message;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.AvatarPreviewer.MenuItem;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatRightsEditActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PhotoViewer;

import java.util.ArrayList;

/** The menu of a picture beside the messages of an open group: who gets which lines, and what the last ones do. Without a network. */
public final class MemberTest {

    private static final String READ = "MESSAGES MEDIA USERNAME";

    private MemberTest() {
    }

    public static String run(int account) {
        final ChatActivity chat = Proof.chat();
        final TLGen_Chat group = chat.getCurrentChat();
        final ChatMessageCell cell = written(chat);
        final TLGen_User person = chat.getMessagesController().getUser(cell.getMessageObject().getSenderId());
        final TLRPC.UserProfilePhoto before = person.photo;
        final boolean owner = group.creator;
        final TLGen_Chat_channel channel = new TLGen_Chat_channel();
        channel.id = 990_900;
        channel.title = "Made up";
        channel.username = "made_up_channel";
        channel.broadcast = true;
        return new Proof("member")
                .then(0, () -> {
                    group.creator = false;
                    person.photo = null;
                    Check.same("who may not remove anybody has no line for it", READ, lines(chat, cell, person));
                    group.creator = true;
                    Check.same("the owner of the group has them, as in Telegraph", READ + " PERMISSION KICK", lines(chat, cell, person));
                    person.photo = new TLRPC.TL_userProfilePhoto();
                    person.photo.dc_id = 2;
                    person.photo.photo_id = 77;
                    person.photo.photo_big = place();
                    person.photo.photo_small = place();
                    Check.same("a person with a picture has the pictures too", READ + " AVATAR PERMISSION KICK", lines(chat, cell, person));
                    Check.same("a channel that writes here has all but the permissions", READ + " KICK", lines(chat, cell, channel));
                    Check.same("the group itself cannot be removed from itself", false, lines(chat, cell, group).contains("KICK"));
                    final TLGen_User_user me = new TLGen_User_user();
                    me.id = chat.getUserConfig().getClientUserId();
                    Check.same("neither can I", false, lines(chat, cell, me).contains("KICK"));
                    MemberMenu.more(chat, cell, person).get(MenuItem.AVATAR).run();
                })
                .until(4000, () -> PhotoViewer.getInstance().isVisible())
                .then(500, () -> {
                    Proof.that(PhotoViewer.getInstance().isVisible(), "the line of the pictures opens them", "nothing opens");
                    PhotoViewer.getInstance().closePhoto(false, false);
                })
                .then(700, () -> MemberMenu.more(chat, cell, person).get(MenuItem.PERMISSION).run())
                .then(1200, () -> {
                    final BaseFragment top = LaunchActivity.getLastFragment();
                    Proof.that(top instanceof ChatRightsEditActivity, "the line of the permissions opens those of this person", top.getClass().getSimpleName());
                    top.finishFragment(false);
                    Proof.forget(account, TLMethod_channels_editBanned.class);
                    MemberMenu.more(chat, cell, person).get(MenuItem.KICK).run();
                })
                .until(3000, () -> Proof.asked(account, TLMethod_channels_editBanned.class) != null)
                .then(0, () -> {
                    final TLMethod_channels_editBanned asked = Proof.asked(account, TLMethod_channels_editBanned.class) == null ? null : Proof.asked(account, TLMethod_channels_editBanned.class).getValue();
                    Proof.that(asked != null && asked.channel.channel_id == group.id && asked.participant.user_id == person.id, "and the last one removes this person from this group", asked == null ? "nothing is asked for" : asked.participant.user_id);
                    Proof.forget(account, TLMethod_channels_editBanned.class);
                    group.creator = owner;
                    person.photo = before;
                })
                .run();
    }

    private static ChatMessageCell written(ChatActivity chat) {
        for (int i = 0; i < chat.getChatListView().getChildCount(); i++) {
            if (!(chat.getChatListView().getChildAt(i) instanceof ChatMessageCell)) continue;
            final ChatMessageCell cell = (ChatMessageCell) chat.getChatListView().getChildAt(i);
            final MessageObject m = cell.getMessageObject();
            if (m != null && !m.isOutOwner() && m.getSenderId() > 0 && chat.getMessagesController().getUser(m.getSenderId()) != null) return cell;
        }
        throw new IllegalStateException("nobody writes here");
    }

    private static TLRPC.FileLocation place() {
        final TLRPC.TL_fileLocationToBeDeprecated place = new TLRPC.TL_fileLocationToBeDeprecated();
        place.volume_id = -77;
        place.local_id = 1;
        return place;
    }

    private static String lines(ChatActivity chat, ChatMessageCell cell, TLObject writer) {
        final ArrayList<String> names = new ArrayList<>();
        for (MenuItem item : MemberMenu.more(chat, cell, writer).keySet()) names.add(item.name());
        return String.join(" ", names);
    }
}
