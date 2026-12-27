package org.nekograph.feature.tabs;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.ChatFlags;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;

/** A tab that exists only on this phone. It is a folder to the chat list, but never part of the account's folder list, so it is never sent anywhere. */
public final class LocalTab extends MessagesController.DialogFilter {

    public enum Type {
        UNREAD("unread", R.string.NekoTabUnread, R.drawable.neko_tab_unread, 1 | 2 | 4 | 8 | 16 | 64 | 128, true),
        FAVORITE("favorite", R.string.NekoTabFavorite, R.drawable.neko_tab_favorite, 128, true),
        USER("user", R.string.NekoTabUser, R.drawable.neko_tab_user, 1 | 2 | 128, true),
        SECRET("secret", R.string.NekoTabSecret, R.drawable.neko_tab_secret, 128, false),
        GROUP("group", R.string.NekoTabGroup, R.drawable.neko_tab_group, 4 | 128, true),
        CHANNEL("channel", R.string.NekoTabChannel, R.drawable.neko_tab_channel, 8 | 128, true),
        ADMIN("admin", R.string.NekoTabAdmin, R.drawable.neko_tab_admin, 128, false),
        ADMIN_GROUP("admin_group", R.string.NekoTabAdminGroup, R.drawable.neko_tab_admin, 128, false),
        ADMIN_CHANNEL("admin_channel", R.string.NekoTabAdminChannel, R.drawable.neko_tab_admin, 128, false),
        BOT("robot", R.string.NekoTabBot, R.drawable.neko_tab_bot, 16 | 128, true);

        public final String key;
        public final int title, icon, flags;
        public final boolean shown;

        Type(String key, int title, int icon, int flags, boolean shown) {
            this.key = key;
            this.title = title;
            this.icon = icon;
            this.flags = flags;
            this.shown = shown;
        }
    }

    public final Type type;

    LocalTab(Type type) {
        this.type = type;
        id = 10001 + type.ordinal();
        flags = type.flags;
        refreshName();
    }

    void refreshName() {
        name = getString(type.title);
    }

    @Override
    public boolean includesDialog(AccountInstance account, long dialogId, TLRPC.Dialog d, boolean ignoreRead) {
        switch (type) {
            case FAVORITE:
                return inList(d) && ChatFlags.has(account.getCurrentAccount(), d.id, ChatFlags.FAVORITE);
            case SECRET:
                return inList(d) && DialogObject.isEncryptedDialog(d.id);
            case ADMIN:
            case ADMIN_GROUP:
            case ADMIN_CHANNEL:
                return inList(d) && isAdmin(DialogObject.isChatDialog(d.id) ? account.getMessagesController().getChat(-d.id) : null);
            default:
                return super.includesDialog(account, dialogId, d, ignoreRead);
        }
    }

    /** The archive has its own tabs, see {@link Tabs#archived}. */
    private boolean inList(TLRPC.Dialog d) {
        return d.folder_id == 0 || (flags & MessagesController.DIALOG_FILTER_FLAG_EXCLUDE_ARCHIVED) == 0;
    }

    boolean isAdmin(TLRPC.Chat chat) {
        if (chat == null || !chat.creator && !ChatObject.hasAdminRights(chat)) return false;
        final boolean channel = ChatObject.isChannelAndNotMegaGroup(chat);
        return type == Type.ADMIN || channel == (type == Type.ADMIN_CHANNEL);
    }
}
