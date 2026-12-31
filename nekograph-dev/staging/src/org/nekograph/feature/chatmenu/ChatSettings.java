package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.ChatFlags;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Notes;
import org.nekograph.feature.files.AppCheck;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessageChatArguments;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;

import java.util.Collections;

/** What is set for one chat only: no writing, and files that always download by themselves. */
public final class ChatSettings {

    static final int[] KINDS = {R.string.LocalPhotoCache, R.string.LocalAudioCache, R.string.SendMediaPermissionRound, R.string.LocalVideoCache, R.string.FilesDataUsage, R.string.AttachMusic, R.string.AttachGif};
    private static final int PHOTO = 0, VOICE = 1, ROUND = 2, VIDEO = 3, FILE = 4, MUSIC = 5, GIF = 6;

    /** For every favourite chat, beside what a chat has of its own. */
    public static final Setting favorites = Setting.flags("favorite_downloads", R.string.NekoFavoriteDownloads, 0, KINDS);

    private static long changed;

    private ChatSettings() {
    }

    static void changed(long dialogId) {
        changed = dialogId;
    }

    /** True once after a change, for the chat that is shown again. */
    public static boolean takeChange(long dialogId) {
        if (changed != dialogId) return false;
        changed = 0;
        return true;
    }

    public static boolean isReadOnly(int account, long dialogId) {
        return ChatFlags.has(account, dialogId, ChatFlags.READ_ONLY);
    }

    /** Only where the user could write otherwise: a channel, a blocked user or a secret chat that waits keeps its own bar. */
    public static boolean isReadOnly(ChatActivity page) {
        final int mode = page.getChatMode();
        final boolean notes = mode == ChatActivity.MODE_SAVED && page.getSavedDialogId() == UserConfig.getInstance(page.getCurrentAccount()).getClientUserId();
        if (mode != ChatActivity.MODE_DEFAULT && mode != ChatActivity.MODE_SUGGESTIONS && !notes || page.isReport() || !isReadOnly(page.getCurrentAccount(), page.getDialogId())) return false;
        final TLGen_Chat chat = page.getCurrentChat();
        if (chat != null) {
            // as in ChatActivity.updateBottomOverlay: who asks a channel and who comments need not be in it
            if (ChatObject.isMonoForum(chat) && page.isSubscriberSuggestions || page.isThreadChat() && !chat.join_to_send && !ChatObject.isForum(chat)) return true;
            return !ChatObject.isNotInChat(chat) && ChatObject.canWriteToChat(chat);
        }
        final TLRPC.EncryptedChat secret = page.getCurrentEncryptedChat();
        if (secret != null && !(secret instanceof TLRPC.TL_encryptedChat)) return false;
        final TLGen_User user = page.getCurrentUser();
        return user != null && !UserObject.isDeleted(user) && !UserObject.isReplyUser(user) && page.getMessagesController().blockePeers.indexOfKey(user.id) < 0;
    }

    /** A story of a chat where writing is blocked has no field for an answer. */
    public static boolean blocksAnswer(int account, long dialogId) {
        return dialogId != UserConfig.getInstance(account).getClientUserId() && isReadOnly(account, dialogId);
    }

    /** Every new message passes here, wherever it was written. One that waited since before the block may still go, and a template is no message. */
    public static boolean refuses(int account, SendMessagesHelper.SendMessageParams message) {
        if (message.retryMessageObject != null || !isReadOnly(account, message.peer)) return false;
        final SendMessageChatArguments place = message.sendMessageChatArguments;
        if (message.quick_reply_shortcut != null || place != null && (place.quickReplyShortcut != null || place.welcomeMessageChatId != 0)) return false;
        AndroidUtilities.runOnUIThread(() -> Notes.HERE.bad(getString(R.string.NekoNoWritingBar)));
        return true;
    }

    static void setReadOnly(int account, long dialogId, boolean on) {
        ChatFlags.set(account, Collections.singleton(dialogId), ChatFlags.READ_ONLY, on);
        changed(dialogId);
    }

    /** The bar that stands where the text field was has been tapped. */
    public static boolean askToWrite(ChatActivity chat) {
        if (!isReadOnly(chat)) return false;
        Ask.confirm(chat, getString(R.string.NekoNoWriting), getString(R.string.NekoNoWritingEnd), getString(R.string.OK), false, () -> {
            setReadOnly(chat.getCurrentAccount(), chat.getDialogId(), false);
            takeChange(chat.getDialogId());
            chat.updateBottomOverlay();
        });
        return true;
    }

    static int downloads(int account, long dialogId) {
        return (ChatFlags.get(account, dialogId) & ChatFlags.DOWNLOADS) >> ChatFlags.DOWNLOADS_SHIFT;
    }

    static void setDownloads(int account, long dialogId, int kinds) {
        ChatFlags.put(account, Collections.singleton(dialogId), ChatFlags.DOWNLOADS, kinds << ChatFlags.DOWNLOADS_SHIFT);
        changed(dialogId);
    }

    public static boolean downloads(int account, MessageObject m) {
        // what was written before a group became a supergroup is shown in that one, and its marks are there
        final TLGen_Chat before = m.messageOwner.peer_id instanceof TLGen_Peer_peerChat ? MessagesController.getInstance(account).getChat(m.messageOwner.peer_id.chat_id) : null;
        final long dialog = before == null || before.migrated_to == null ? m.getDialogId() : -before.migrated_to.channel_id;
        int kinds = downloads(account, dialog);
        if (ChatFlags.has(account, dialog, ChatFlags.FAVORITE)) kinds |= favorites.get();
        return kinds != 0 && (kinds & 1 << kind(m)) != 0 && !AppCheck.waits(m.getDocument());
    }

    private static int kind(MessageObject m) {
        return m.isPhoto() || m.isAnyKindOfSticker() ? PHOTO : m.isVoice() ? VOICE : m.isRoundVideo() ? ROUND : m.isVideo() ? VIDEO : m.isMusic() ? MUSIC : m.isGif() ? GIF : FILE;
    }
}
