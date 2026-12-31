package org.nekograph.feature.message;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;

import org.nekograph.design.Clip;
import org.nekograph.design.Hint;
import org.nekograph.feature.chatmenu.PartOfChat;
import org.nekograph.feature.files.FilesPage;
import org.nekograph.feature.general.PictureTouch;
import org.nekograph.feature.people.Members;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.AvatarPreviewer.MenuItem;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatRightsEditActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.TypefaceSpan;
import org.telegram.ui.ProfileActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The lines about one member, wherever members have a menu. */
public final class MemberMenu {

    private MemberMenu() {
    }

    public static void messages(BaseFragment page, long chat, long member) {
        page.presentFragment(new PartOfChat(-chat, member));
    }

    public static void media(BaseFragment page, long chat, long member) {
        page.presentFragment(new FilesPage(-chat, member));
    }

    public static void username(BaseFragment page, long member) {
        Clip.text(page, "@" + UserObject.getPublicUsername(page.getMessagesController().getUser(member)));
    }

    /** Name, username and since when, above the lines of the menu. */
    public static CharSequence head(TLGen_User member, int date) {
        final SpannableStringBuilder text = new SpannableStringBuilder(UserObject.getUserName(member));
        text.setSpan(new TypefaceSpan(AndroidUtilities.bold()), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (hasUsername(member)) text.append("\n@").append(UserObject.getPublicUsername(member));
        if (date != 0) text.append('\n').append(LocaleController.formatDateTime(date, true));
        return text;
    }

    /** Who made this member an admin, or null: nobody, or me. */
    public static TLGen_User promoter(BaseFragment page, TLObject member) {
        final TLObject p = plain(member);
        return p instanceof TLRPC.TL_channelParticipantAdmin ? other(page, ((TLRPC.TL_channelParticipantAdmin) p).promoted_by, Members.id(p)) : null;
    }

    public static ItemOptions promotedBy(BaseFragment page, TLObject member, ItemOptions menu) {
        final TLGen_User by = promoter(page, member);
        return by == null ? menu : menu.add(R.drawable.msg_admin_add, formatString(R.string.EditAdminPromotedBy, UserObject.getUserName(by)), () -> page.presentFragment(ProfileActivity.of(by.id)));
    }

    public static ItemOptions invitedBy(BaseFragment page, TLObject member, ItemOptions menu) {
        final TLObject p = plain(member);
        final TLGen_User by = other(page, p instanceof TLRPC.ChannelParticipant ? ((TLRPC.ChannelParticipant) p).inviter_id : p instanceof TLRPC.ChatParticipant ? ((TLRPC.ChatParticipant) p).inviter_id : 0, Members.id(p));
        return by == null ? menu : menu.addGap().addProfile(by, getString(R.string.NekoInvitedBy), () -> page.presentFragment(ProfileActivity.of(by.id)));
    }

    /** The rights of an admin whom I may not change; whom I may change has the official line. */
    public static void rights(BaseFragment page, long chat, TLObject member) {
        final TLObject p = plain(member);
        final boolean big = p instanceof TLRPC.ChannelParticipant;
        page.presentFragment(new ChatRightsEditActivity(Members.id(p), chat, big ? ((TLRPC.ChannelParticipant) p).admin_rights : null, null, null, big ? ((TLRPC.ChannelParticipant) p).rank : ((TLRPC.ChatParticipant) p).rank, ChatRightsEditActivity.TYPE_ADMIN, false, false, null));
    }

    private static TLObject plain(TLObject member) {
        return member instanceof TLRPC.TL_chatChannelParticipant ? ((TLRPC.TL_chatChannelParticipant) member).channelParticipant : member;
    }

    private static TLGen_User other(BaseFragment page, long id, long member) {
        return id == 0 || id == member || id == page.getUserConfig().getClientUserId() ? null : page.getMessagesController().getUser(id);
    }

    public static boolean hasUsername(TLGen_User member) {
        return !TextUtils.isEmpty(UserObject.getPublicUsername(member));
    }

    /** What the menu of a picture beside the messages has besides Telegram's lines, and what they do. The writer is a person, a channel or a group. */
    public static Map<MenuItem, Runnable> more(ChatActivity page, ChatMessageCell cell, TLObject writer) {
        Hint.PICTURE.done();
        final Map<MenuItem, Runnable> more = new LinkedHashMap<>();
        final TLGen_User user = writer instanceof TLGen_User ? (TLGen_User) writer : null;
        final TLGen_Chat channel = user == null ? (TLGen_Chat) writer : null, here = page.getCurrentChat();
        final long id = user == null ? -channel.id : user.id;
        if (here != null && !ChatObject.isChannelAndNotMegaGroup(here)) {
            more.put(MenuItem.MESSAGES, () -> messages(page, here.id, id));
            more.put(MenuItem.MEDIA, () -> media(page, here.id, id));
        }
        final String name = user == null ? ChatObject.getPublicUsername(channel) : UserObject.getPublicUsername(user);
        if (!TextUtils.isEmpty(name)) more.put(MenuItem.USERNAME, () -> Clip.text(page, "@" + name));
        if (PictureTouch.picture(writer) != null) more.put(MenuItem.AVATAR, () -> PictureTouch.showPictures(page, page.getChatListView(), cell, cell.getAvatarImage(), writer));
        if (here == null || !ChatObject.canBlockUsers(here) || id == -here.id || id == page.getUserConfig().getClientUserId()) return more;
        if (user != null) more.put(MenuItem.PERMISSION, () -> page.presentFragment(new ChatRightsEditActivity(id, here.id, null, here.default_banned_rights, null, "", ChatRightsEditActivity.TYPE_BANNED, true, false, null)));
        more.put(MenuItem.KICK, () -> {
            page.getMessagesController().deleteParticipantFromChat(here.id, user, channel, false, false);
            if (user != null) BulletinFactory.createRemoveFromChatBulletin(page, user, here.title).show();
        });
        return more;
    }

    public static MenuItem[] items(MenuItem[] official, Map<MenuItem, Runnable> more) {
        final List<MenuItem> items = new ArrayList<>(Arrays.asList(official));
        items.addAll(more.keySet());
        return items.toArray(new MenuItem[0]);
    }

    public static boolean click(Map<MenuItem, Runnable> more, MenuItem item) {
        final Runnable run = more.get(item);
        if (run != null) run.run();
        return run != null;
    }

    /** The same for somebody without a picture. */
    public static ItemOptions rows(ItemOptions menu, Map<MenuItem, Runnable> more) {
        row(menu, more, MenuItem.MESSAGES, R.drawable.msg_message, R.string.NekoShowMessages);
        row(menu, more, MenuItem.MEDIA, R.drawable.msg_media, R.string.NekoShowMedia);
        row(menu, more, MenuItem.USERNAME, R.drawable.msg_copy, R.string.NekoCopyUsername);
        row(menu, more, MenuItem.PERMISSION, R.drawable.msg_permissions, R.string.ChangePermissions);
        row(menu, more, MenuItem.KICK, R.drawable.msg_remove, R.string.KickFromGroup);
        return menu;
    }

    private static void row(ItemOptions menu, Map<MenuItem, Runnable> more, MenuItem item, int icon, int title) {
        if (more.containsKey(item)) menu.add(icon, getString(title), item == MenuItem.KICK, more.get(item));
    }
}
