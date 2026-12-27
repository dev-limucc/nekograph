package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;

/** Name and picture of a chat in a list; the chat with yourself is Saved Messages, a secret chat is its person. */
public final class ChatFace {

    private ChatFace() {
    }

    public static boolean isSaved(int account, long dialog) {
        return dialog == UserConfig.getInstance(account).getClientUserId();
    }

    public static CharSequence name(int account, long dialog) {
        return isSaved(account, dialog) ? getString(R.string.SavedMessages) : MessagesController.getInstance(account).getPeerName(peer(account, dialog));
    }

    public static long peer(int account, long dialog) {
        if (!DialogObject.isEncryptedDialog(dialog)) return dialog;
        final TLRPC.EncryptedChat secret = MessagesController.getInstance(account).getEncryptedChat(DialogObject.getEncryptedChatId(dialog));
        return secret == null ? dialog : secret.user_id;
    }

    public static void show(BackupImageView view, int account, long dialog) {
        final AvatarDrawable letters = new AvatarDrawable();
        if (isSaved(account, dialog)) {
            letters.setAvatarType(AvatarDrawable.AVATAR_TYPE_SAVED);
            view.setImage(null, null, letters);
            return;
        }
        final TLObject peer = MessagesController.getInstance(account).getUserOrChat(peer(account, dialog));
        letters.setInfo(account, peer);
        view.setForUserOrChat(peer, letters);
    }
}
