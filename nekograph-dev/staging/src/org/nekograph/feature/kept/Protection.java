package org.nekograph.feature.kept;

import org.nekograph.core.Setting;
import org.nekograph.core.StoredMessages;
import org.nekograph.design.Notes;
import org.nekograph.feature.download.FileSave;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/** Chats that do not allow saving, and media that can be seen once. */
public final class Protection {

    public static final Setting saving = Setting.toggle("protected_saving", R.string.NekoProtected, true).info(R.string.NekoProtectedInfo).keywords("restricted copy screenshot forward");
    public static final Setting once = Setting.toggle("keep_view_once", R.string.NekoViewOnce, false).info(R.string.NekoViewOnceInfo).keywords("self destruct timer photo voice");

    /** Written back with their mark, so that it is still known after a restart. */
    private static final Set<TLRPC.Message> LIFTED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<String> KEPT = new HashSet<>();

    private Protection() {
    }

    /** @return whether the message was protected and is not any more in this app */
    public static boolean lift(TLRPC.Message m) {
        if (m == null || !saving.on()) return false;
        if (m.noforwards) {
            m.noforwards = false;
            LIFTED.add(m);
        }
        return wasLifted(m);
    }

    public static boolean wasLifted(TLRPC.Message m) {
        return LIFTED.contains(m);
    }

    /** Nothing of it may be saved, copied or passed on. With {@link #saving} this is never so: {@link #isProtected} knows what was lifted. */
    public static boolean forbids(MessageObject m) {
        return m.messageOwner == null || m.messageOwner.noforwards || MessagesController.getInstance(m.currentAccount).isPeerNoForwards(m.getDialogId());
    }

    public static boolean isProtected(MessageObject m) {
        if (isLost(m)) return true;
        final MessagesController chats = MessagesController.getInstance(m.currentAccount);
        final TLRPC.Chat chat = chats.getChat(-m.getDialogId());
        if (chat != null) {
            final TLRPC.Chat now = chat.migrated_to == null ? null : chats.getChat(chat.migrated_to.channel_id);
            return chat.noforwards || now != null && now.noforwards;
        }
        final TLRPC.UserFull user = chats.getUserFull(m.getDialogId());
        return user != null && (user.noforwards_peer_enabled || user.noforwards_my_enabled);
    }

    /** The server does not forward it for sure: it was protected, somebody has deleted it, or it can be seen once. */
    private static boolean isLost(MessageObject m) {
        return m.wasProtected || Kept.isDeleted(m) || isOnce(m);
    }

    /** It can be seen once, or for a while. */
    private static boolean isOnce(MessageObject m) {
        return m.messageOwner != null && m.messageOwner.media != null && m.messageOwner.media.ttl_seconds != 0;
    }

    /** They are sent from here, as new ones without that limit. */
    public static boolean canSendOnce(MessageObject m) {
        return isOnce(m) && allowsOnce(m.getDialogId()) && hasFile(m.messageOwner.media);
    }

    /** The server refuses to forward such messages. */
    public static boolean any(List<MessageObject> messages) {
        if (messages != null) for (MessageObject m : messages) if (isLost(m) || saving.on() && isProtected(m)) return true;
        return false;
    }

    /** None of them can be forwarded with its author. */
    public static boolean all(List<MessageObject> messages) {
        for (MessageObject m : messages) if (!isProtected(m)) return false;
        return !messages.isEmpty();
    }

    /** Screenshots of what can be seen once. */
    public static boolean allowsPhotos(MessageObject m) {
        return saving.on() && m != null && !DialogObject.isEncryptedDialog(m.getDialogId());
    }

    /** Whether media that can be seen once may be saved and sent on by hand; whether they stay by themselves says {@link #keepsOpened}. */
    public static boolean allowsOnce(long dialog) {
        return (saving.on() || once.on()) && !DialogObject.isEncryptedDialog(dialog);
    }

    /** Whether media that can be seen once, or for a while, stay in this chat after they were opened. */
    public static boolean keepsOpened(long dialog) {
        return once.on() && !DialogObject.isEncryptedDialog(dialog);
    }

    /** The server gives such media only until they are opened: what this phone has is not replaced by nothing. On the thread of the storage. */
    public static void keepMedia(int account, List<TLRPC.Message> messages) {
        if (!once.on() || messages == null) return;
        for (TLRPC.Message m : messages) {
            if (m.media == null || m.media.ttl_seconds == 0 || hasFile(m.media)) continue;
            final TLRPC.Message old = StoredMessages.find(account, MessageObject.getDialogId(m), m.id);
            if (old == null || old.media == null || !hasFile(old.media)) continue;
            m.media = old.media;
            m.attachPath = old.attachPath;
        }
    }

    private static boolean hasFile(TLRPC.MessageMedia media) {
        return media.photo instanceof TLRPC.TL_photo || media.document instanceof TLRPC.TL_document;
    }

    /** A copy for the gallery (voice: Downloads) when the message is opened for the first time. */
    public static void opened(MessageObject m) {
        if (once.on() && !m.isOut() && FileSave.can(m) && KEPT.add(m.currentAccount + "_" + m.getDialogId() + "_" + m.getId())) FileSave.save(Collections.singletonList(m), FileSave.Place.FITTING, Notes.HERE);
    }
}
