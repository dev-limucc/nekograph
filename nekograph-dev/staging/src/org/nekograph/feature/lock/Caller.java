package org.nekograph.feature.lock;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.feature.account.Accounts;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.GroupCallActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.RtmpStreamActivity;
import org.telegram.ui.VoIPFragment;

import java.util.function.BiPredicate;

/**
 * A call stands over every page, in Android's notifications and on the lock screen. There a hidden chat has the name of all hidden chats,
 * and with notifications off a hidden account has the name of the app; neither has a photo or a number.
 */
public final class Caller {

    /** The last one that got another name: the bar of a voice chat asks for its group in every frame. */
    private static volatile Mask last;

    private static final class Mask {
        final TLObject real, shown;
        final String name;

        Mask(TLObject real, String name) {
            this.real = real;
            this.name = name;
            shown = real instanceof TLGen_User ? person((TLGen_User) real, name) : group((TLGen_Chat) real, name);
        }
    }

    private Caller() {
    }

    /** Its call does not ring: the account is quiet, or hidden chats make no notifications and this one is closed. For the other side it is as if this phone were off, and the chat keeps the missed call. */
    public static boolean isIgnored(int account, long dialog) {
        return Accounts.ignoresCalls(account) || Locks.silent(account, dialog) && Locks.covers(account, dialog);
    }

    // names

    /** What the app itself may show of a person or a group. */
    public static <T extends TLObject> T inside(int account, T one) {
        return shown(account, one, false);
    }

    /** What Android's notifications may show of it. */
    public static <T extends TLObject> T outside(int account, T one) {
        return shown(account, one, true);
    }

    @SuppressWarnings("unchecked")
    private static <T extends TLObject> T shown(int account, T one, boolean outside) {
        final String name = one == null ? null : cover(account, DialogObject.getDialogId(one), outside);
        if (name == null) return one;
        Mask mask = last;
        if (mask == null || mask.real != one && mask.shown != one || !mask.name.equals(name)) last = mask = new Mask(one, name);
        return (T) mask.shown;
    }

    /** The name in the place of the real one; null when that may be shown. */
    private static String cover(int account, long dialog, boolean outside) {
        return isNameless(account, outside) ? getString(R.string.AppName) : isHidden(account, dialog) ? Locks.shownName(account, dialog, null) : null;
    }

    /** "Saved Messages" can be hidden, the user himself takes part under his name. */
    private static boolean isHidden(int account, long dialog) {
        return Locks.isHidden(account, dialog) && dialog != UserConfig.getInstance(account).getClientUserId();
    }

    /** Nobody of this account has a name: it is hidden and silent, and another one is in use or Android asks. */
    private static boolean isNameless(int account, boolean outside) {
        return HiddenAccounts.isSilent(account) && (outside || HiddenAccounts.isUnseen(account));
    }

    private static TLGen_User person(TLGen_User user, String name) {
        final TLGen_User copy = new TLGen_User_user();
        copy.id = user.id;
        copy.access_hash = user.access_hash;
        copy.first_name = name;
        copy.photo = new TLRPC.TL_userProfilePhotoEmpty();
        return copy;
    }

    /** With what the bars and pages ask for: the kind of the group and the rights of the user. */
    private static TLGen_Chat group(TLGen_Chat chat, String name) {
        final TLGen_Chat copy = ChatObject.isChannel(chat) ? new TLGen_Chat_channel() : new TLGen_Chat_chat();
        copy.id = chat.id;
        copy.access_hash = chat.access_hash;
        copy.title = name;
        copy.photo = new TLRPC.TL_chatPhotoEmpty();
        copy.creator = chat.creator;
        copy.admin_rights = chat.admin_rights;
        copy.megagroup = chat.megagroup;
        copy.gigagroup = chat.gigagroup;
        copy.broadcast = chat.broadcast;
        return copy;
    }

    /** The short name of somebody who takes part. */
    public static String name(int account, long dialog) {
        final String name = cover(account, dialog, false);
        return name != null ? name : DialogObject.getShortName(account, dialog);
    }

    /** An invitation comes with the names of all who take part as one text, and nobody can tell whether a hidden person is among them. */
    public static boolean hidesNames(int account) {
        return isNameless(account, true) || !Vault.HIDDEN.isEmpty(account);
    }

    /** Whose photos and names stand in the bar of a voice chat. Null when they, or the title of the voice chat, would tell of something hidden. */
    public static ChatObject.Call people(VoIPService call) {
        final int account = call.getAccount();
        return isNameless(account, false) || isHidden(account, dialog(account, call.getChat(), call.groupCall)) ? null : call.groupCall;
    }

    // the page of a voice chat or a live stream

    /** The chat that this page names: its group, or a hidden person in a call without a group; else 0. */
    private static long dialog(int account, TLGen_Chat chat, ChatObject.Call call) {
        if (chat != null) return -chat.id;
        if (call != null) for (TLGen_GroupCallParticipant one : call.sortedParticipants) {
            final long person = DialogObject.getPeerDialogId(one.peer);
            if (isHidden(account, person)) return person;
        }
        return 0;
    }

    /** True: it may not open now, and does so by itself after the code. */
    public static boolean asksFirst(LaunchActivity activity, Runnable open) {
        final VoIPService call = VoIPService.getSharedInstance();
        final int account = call.getAccount();
        return activity == null || HiddenAccounts.isSealed(account) || Gate.holds(account, dialog(account, call.getChat(), call.groupCall), open);
    }

    /** Those that are unwanted close like a picture, and the call goes on. */
    static void closePages(BiPredicate<Integer, Long> unwanted) {
        final GroupCallActivity page = GroupCallActivity.groupCallInstance;
        if (page != null && unwanted.test(page.getCurrentAccount(), dialog(page.getCurrentAccount(), page.currentChat, page.call))) {
            page.skipDismissAnimation();
            page.dismiss();
        }
        final VoIPService call = VoIPService.getSharedInstance();
        if (RtmpStreamActivity.instance != null && call != null && unwanted.test(call.getAccount(), dialog(call.getAccount(), call.getChat(), call.groupCall))) RtmpStreamActivity.instance.dismissInternal();
    }

    /** With a hidden account all of them close, also that of a call with one person. */
    static void closeHidden() {
        closePages((account, dialog) -> HiddenAccounts.isHidden(account));
        final VoIPService call = VoIPService.getSharedInstance();
        if (call != null && HiddenAccounts.isHidden(call.getAccount()) && VoIPFragment.getInstance() != null) VoIPFragment.getInstance().finish();
    }
}
