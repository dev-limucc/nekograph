package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.function.IntConsumer;

/** The groups people can be sorted out by: in the contacts, among the members of a chat and among blocked people. */
public final class PeopleFilter {

    public static final int ALL = 0, MUTUAL = 1, NOT_MUTUAL = 2, ONLINE = 3, BLOCKED = 4, BLOCKED_ME = 5, PREMIUM = 6, NOT_PREMIUM = 7, ADMINS = 8, BOTS = 9, CONTACTS = 10, DELETED = 11, NOT_ADMINS = 12, USERS = 13;
    public static final int[] OF_CONTACTS = {ALL, MUTUAL, NOT_MUTUAL, ONLINE, BLOCKED, BLOCKED_ME, PREMIUM, NOT_PREMIUM}, OF_MEMBERS = {ALL, ADMINS, BOTS, CONTACTS, MUTUAL, DELETED, PREMIUM, NOT_PREMIUM},
            OF_BLOCKED = {ALL, USERS, BOTS, CONTACTS, MUTUAL, PREMIUM, NOT_PREMIUM, DELETED};
    private static final int[] NAMES = {R.string.NekoPfAll, R.string.NekoPfMutual, R.string.NekoPfNotMutual, R.string.NekoPfOnline, R.string.NekoPfBlocked, R.string.NekoPfBlockedMe, R.string.NekoPfPremium, R.string.NekoPfNotPremium,
            R.string.NekoPfAdmins, R.string.NekoPfBots, R.string.NekoPfContacts, R.string.NekoPfDeleted, R.string.NekoPfNotAdmins, R.string.NekoPfUsers};

    private PeopleFilter() {
    }

    /** Admins are known to the chat, not to the user, so the caller sorts them out itself. */
    public static boolean fits(int account, TLRPC.User user, int kind) {
        if (user == null) return false;
        final MessagesController mc = MessagesController.getInstance(account);
        switch (kind) {
            case MUTUAL: return user.mutual_contact;
            case NOT_MUTUAL: return !user.mutual_contact;
            case ONLINE: return isOnline(account, user);
            case BLOCKED: return mc.blockePeers.indexOfKey(user.id) >= 0;
            case BLOCKED_ME: return !user.bot && !UserObject.isUserSelf(user) && (user.status == null || user.status.expires == 0 || UserObject.isDeleted(user));
            case PREMIUM: return user.premium;
            case NOT_PREMIUM: return !user.premium;
            case BOTS: return user.bot;
            case USERS: return !user.bot;
            case CONTACTS: return user.contact;
            case DELETED: return UserObject.isDeleted(user);
            default: return true;
        }
    }

    public static boolean isOnline(int account, TLRPC.User user) {
        return user.id != UserConfig.getInstance(account).getClientUserId()
                && (user.status != null && user.status.expires > ConnectionsManager.getInstance(account).getCurrentTime() || MessagesController.getInstance(account).onlinePrivacy.containsKey(user.id));
    }

    public static CharSequence name(int kind) {
        return getString(NAMES[kind]);
    }

    public static void pick(BaseFragment page, CharSequence title, int[] kinds, int now, IntConsumer done) {
        final CharSequence[] names = new CharSequence[kinds.length];
        int chosen = -1;
        for (int i = 0; i < kinds.length; i++) {
            names[i] = name(kinds[i]);
            if (kinds[i] == now) chosen = i;
        }
        Ask.pick(page, title, names, chosen, i -> done.accept(kinds[i]));
    }
}
