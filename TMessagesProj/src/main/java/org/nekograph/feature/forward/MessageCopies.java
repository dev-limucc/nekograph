package org.nekograph.feature.forward;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;

import org.nekograph.Hook;
import org.nekograph.design.Notes;
import org.nekograph.feature.download.FileWait;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.kept.Protection;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SendMessagesHelper.SendMessageParams;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.poll.PollSendParams;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Sends messages again as new ones, without the name of the author. The server gives nothing out of protected chats:
 * what is in them is loaded and sent from this phone.
 */
public final class MessageCopies {

    /** A message that is changed before it is sent keeps its album under this name. */
    static final String ALBUM = "neko_album";
    /** The text of this copy is no longer that of its message. */
    static final String CHANGED = "neko_changed";
    /** Messages with this mark leave in their order, however long the files of the ones before them take. */
    private static final String IN_ORDER = "neko_order";
    private static final int ALBUM_MAX = 10, VOICE_DENIED = 7, ROUND_DENIED = 8, NOTE_LENGTH = 3000;
    private static long loadingNoted;

    /** Neighbours of one kind become an album; otherwise only what was one. */
    public boolean album;
    /** Keeps the author where the server allows it. */
    public boolean quote;
    public boolean caption = true, preview = true, notify = true;
    public int date, repeat;
    public MessageObject topic;
    public long stars, monoForum;
    /** After {@link #send}: 0 or why the chat did not take all of them, as SendMessagesHelper.sendMessage says it. */
    public int result;
    /** When files had to be loaded first: whether anything was sent in the end. */
    public Utilities.Callback<Boolean> sent;

    private static final class Copy {
        final MessageObject message;
        /** null: the server has it and gives it; the second is the video of a live photo */
        final MediaFile file, moving;
        final boolean official;
        String path;
        TLRPC.TL_photo photo;
        TLRPC.TL_document document;
        boolean big;

        Copy(MessageObject message, boolean official) {
            this.message = message;
            this.official = official;
            file = !official && isFile(message) && uploads(message) ? MediaFile.onPhone(message) : null;
            moving = file == null ? null : MediaFile.moving(message);
        }
    }

    public static MessageCopies of(boolean noName, boolean noCaption, boolean notify, int date, int repeat, MessageObject topic, long stars, long monoForum) {
        final MessageCopies copies = new MessageCopies();
        copies.quote = !noName;
        copies.caption = !noCaption;
        copies.notify = notify;
        copies.date = date;
        copies.repeat = repeat;
        copies.topic = topic;
        copies.stars = stars;
        copies.monoForum = monoForum;
        return copies;
    }

    /** @return whether some are protected; then all of them are sent here, see {@link #result} */
    public boolean resend(int account, List<MessageObject> messages, long chat) {
        if (!Protection.any(messages)) return false;
        send(account, messages, chat);
        return true;
    }

    /**
     * The server says that the chat is protected and this phone did not know it. Not on the UI thread.
     *
     * @param sent what the forwarding has put into the chat, {@code rows} the same as the server knows it
     * @return whether the messages are sent as new ones instead
     */
    public boolean refused(int account, TLRPC.TL_error error, TLMethod_messages_forwardMessages request, List<MessageObject> messages, ArrayList<MessageObject> sent, List<TLRPC.Message> rows, long chat) {
        if (!Protection.saving.on() || !"CHAT_FORWARDS_RESTRICTED".equals(error.text)) return false;
        final long channel = request.from_peer.channel_id;
        final List<MessageObject> again = new ArrayList<>();
        for (MessageObject m : messages) {
            final TLGen_Peer from = m.messageOwner.peer_id;
            if (!request.id.contains(m.getRealId()) || (from instanceof TLGen_Peer_peerChannel ? from.channel_id : 0) != channel) continue;
            m.wasProtected = true;
            again.add(m);
        }
        rows.clear();
        AndroidUtilities.runOnUIThread(() -> {
            SendMessagesHelper.getInstance(account).cancelSendingMessage(sent);
            send(account, again, chat);
        });
        return true;
    }

    /** @return whether files have to be loaded or prepared first, then {@link #sent} is told */
    public boolean send(int account, List<MessageObject> messages, long chat) {
        result = 0;
        if (Hook.isReadOnly(account, chat)) return false;
        final boolean secret = DialogObject.isEncryptedDialog(chat);
        final List<Copy> copies = new ArrayList<>();
        final List<MediaFile> files = new ArrayList<>();
        boolean unknown = false;
        for (MessageObject m : messages) {
            final int denied = denied(account, m, chat);
            final boolean closed = Protection.isProtected(m), known = isFile(m) || isText(m, secret) || isPlace(m) || isContact(m) || closed && (m.isDice() || PollCopy.can(account, m.messageOwner.media, chat));
            unknown |= closed && !known;
            if (denied != 0) result = denied;
            if (denied != 0 || closed && !known) continue;
            // what is forwarded does not wait for the files before it, and into a secret chat it takes its caption along
            final Copy copy = new Copy(m, !closed && (quote && files.isEmpty() || !known || m.isLivePhoto() && !isChanged(m) && (caption || !secret)));
            copies.add(copy);
            if (copy.file != null) files.add(copy.file);
            if (copy.moving != null) files.add(copy.moving);
        }
        final boolean left = unknown;
        if (files.isEmpty()) {
            sendAll(account, copies, chat);
            if (left) tell(() -> Notes.HERE.bad(getString(R.string.NekoProtectedKind)));
            return false;
        }
        for (MediaFile file : files) {
            if (file.file() != null) continue;
            noteLoading();
            break;
        }
        final long me = UserConfig.getInstance(account).getClientUserId();
        FileWait.start(account, files, FileLoader.PRIORITY_HIGH, () -> MediaFile.disk.postRunnable(() -> {
            boolean stopped = false;
            for (Copy copy : copies) {
                if (copy.file != null) prepare(account, copy, copies);
                stopped |= copy.moving != null && copy.document == null;
            }
            final boolean still = stopped;
            AndroidUtilities.runOnUIThread(() -> {
                final int all = copies.size();
                copies.removeIf(copy -> copy.file != null && copy.path == null);
                final int lost = all - copies.size();
                // someone else can have logged in here meanwhile
                if (UserConfig.getInstance(account).getClientUserId() == me) sendAll(account, copies, chat);
                if (sent != null) sent.run(!copies.isEmpty());
                if (lost > 0) tell(() -> Notes.HERE.bad(copies.isEmpty() ? getString(R.string.NekoProtectedFailed) : formatString(R.string.NekoProtectedSome, lost, all)));
                else if (left || still) tell(() -> Notes.HERE.bad(getString(left ? R.string.NekoProtectedKind : R.string.NekoProtectedStill)));
            });
        }));
        return true;
    }

    /** Once for several chats. */
    private static void noteLoading() {
        final long now = System.currentTimeMillis();
        if (Math.abs(now - loadingNoted) < NOTE_LENGTH) return;
        loadingNoted = now;
        tell(() -> Notes.HERE.loading(R.string.NekoProtectedLoading));
    }

    /** The sheet shows its own note first. */
    private static void tell(Runnable note) {
        AndroidUtilities.runOnUIThread(note, 300);
    }

    // region what can be copied

    /** Of a long article there can be only the beginning here, and its pictures belong to its chat. */
    private static boolean isText(MessageObject m, boolean secret) {
        final TLGen_RichMessage rich = m.messageOwner.rich_message;
        if (rich != null) return !secret && !rich.part && rich.photos.isEmpty() && rich.documents.isEmpty();
        final TLRPC.MessageMedia media = m.messageOwner.media;
        return !TextUtils.isEmpty(m.messageOwner.message) && (media == null || media instanceof TLRPC.TL_messageMediaEmpty || media instanceof TLRPC.TL_messageMediaWebPage);
    }

    /** A dice has a made-up document that is only there to be drawn. */
    private static boolean isFile(MessageObject m) {
        final TLRPC.MessageMedia media = m.messageOwner.media;
        return media != null && !m.isDice() && !(media instanceof TLRPC.TL_messageMediaWebPage) && (media.ttl_seconds == 0 || Protection.canSendOnce(m)) && (media.photo instanceof TLRPC.TL_photo || media.document instanceof TLRPC.TL_document);
    }

    private static boolean isPlace(MessageObject m) {
        return m.messageOwner.media instanceof TLRPC.TL_messageMediaGeo || m.messageOwner.media instanceof TLRPC.TL_messageMediaVenue;
    }

    private static boolean isContact(MessageObject m) {
        return m.messageOwner.media instanceof TLRPC.TL_messageMediaContact;
    }

    /** Stickers belong to their set, not to the chat. The server gives a live photo only as it is, with its old text. */
    private static boolean uploads(MessageObject m) {
        return !m.isAnyKindOfSticker() && (Protection.isProtected(m) || m.isLivePhoto() && isChanged(m));
    }

    private static boolean isChanged(MessageObject m) {
        return m.messageOwner.params != null && m.messageOwner.params.containsKey(CHANGED);
    }

    /** 0 or why the chat does not take one of them. */
    static int denied(int account, List<MessageObject> messages, long chat) {
        for (MessageObject m : messages) {
            final int why = denied(account, m, chat);
            if (why != 0) return why;
        }
        return 0;
    }

    private static int denied(int account, MessageObject m, long chat) {
        final MessagesController chats = MessagesController.getInstance(account);
        if (DialogObject.isEncryptedDialog(chat)) return 0;
        if (chat < 0) return chats.getChat(-chat) == null ? 0 : SendMessagesHelper.canSendMessageToChat(chats.getChat(-chat), m);
        final TLGen_UserFull person = chats.getUserFull(chat);
        return person == null || !person.voice_messages_forbidden ? 0 : m.isVoice() ? VOICE_DENIED : m.isRoundVideo() ? ROUND_DENIED : 0;
    }

    /** Only the same kind can be in one album; 0 is never in one. */
    private static int kind(MessageObject m) {
        return !isFile(m) || m.isGif() ? 0 : m.isPhoto() || m.isVideo() ? 1 : m.isMusic() ? 2 : m.type == MessageObject.TYPE_FILE ? 3 : 0;
    }

    private static String albumOf(MessageObject m) {
        final HashMap<String, String> kept = m.messageOwner.params;
        if (kept != null && kept.containsKey(ALBUM)) return kept.get(ALBUM);
        return m.getGroupId() == 0 ? null : m.getDialogId() + "_" + m.getGroupId();
    }

    private boolean together(Copy a, Copy b) {
        if (b.official || kind(a.message) == 0 || kind(a.message) != kind(b.message)) return false;
        return album || albumOf(a.message) != null && albumOf(a.message).equals(albumOf(b.message));
    }

    // endregion
    // region files of this phone; not on the UI thread

    private static void prepare(int account, Copy copy, List<Copy> all) {
        final boolean locked = copy.file.isLocked();
        File from = locked ? opened(copy.file) : copy.file.file();
        if (from == null || !FileLoader.checkUploadFileSize(account, from.length())) return;
        if (copy.file.document != null) {
            if (!locked) from = own(from, all);
            if (from == null) return;
            copy.document = local(copy.file.document, from);
        } else {
            final boolean ready = preparePhoto(account, copy, from);
            if (locked) from.delete();
            if (!ready) return;
            final File video = copy.moving == null ? null : copy.moving.file(), own = video == null ? null : copy.moving.isLocked() ? opened(copy.moving) : own(video, all);
            if (own != null) {
                copy.document = local(copy.moving.document, own);
                from = own;
            }
        }
        copy.path = from.getPath();
    }

    /** What can be seen once lies here encrypted: a copy that can be sent. */
    private static File opened(MediaFile file) {
        final File from = file.file(), open = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "copy" + Utilities.random.nextInt() + "_" + file.name);
        if (from == null) return null;
        try (InputStream in = file.open(from)) {
            AndroidUtilities.copyFile(in, open);
            return open;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    /** What was sent out of the cache is moved to its new name there, and the first message would lose it; two uploads of one file are one. */
    private static File own(File from, List<Copy> all) {
        final File cache = FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE);
        boolean shared = from.getPath().startsWith(cache.getPath());
        for (Copy other : all) shared |= from.getPath().equals(other.path);
        if (!shared) return from;
        final File own = new File(cache, "copy" + Utilities.random.nextInt() + "_" + from.getName());
        return AndroidUtilities.copyFileSafe(from, own) ? own : null;
    }

    /** Every chat needs its own: the pictures get other names when they are sent. */
    private static boolean preparePhoto(int account, Copy copy, File from) {
        final BitmapFactory.Options is = new BitmapFactory.Options();
        is.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(from.getPath(), is);
        copy.big = Math.max(is.outWidth, is.outHeight) > AndroidUtilities.getPhotoSize();
        copy.photo = SendMessagesHelper.getInstance(account).generatePhotoSizes(null, from.getPath(), null, copy.big);
        if (copy.photo == null) return false;
        final TLRPC.PhotoSize full = copy.photo.sizes.get(copy.photo.sizes.size() - 1);
        // the picture itself instead of one that was compressed once more
        if (full.w == is.outWidth && full.h == is.outHeight && "image/jpeg".equals(is.outMimeType) && AndroidUtilities.copyFileSafe(from, FileLoader.getInstance(account).getPathToAttach(full, true))) full.size = (int) from.length();
        return true;
    }

    /** The same document as if it had just been picked on this phone. */
    private static TLRPC.TL_document local(TLRPC.Document from, File file) {
        final TLRPC.TL_document d = new TLRPC.TL_document();
        d.date = from.date;
        d.mime_type = from.mime_type;
        d.size = file.length();
        d.attributes = new ArrayList<>(from.attributes);
        d.file_reference = new byte[0];
        final TLRPC.PhotoSize thumb = thumb(from, file);
        if (thumb != null) {
            d.thumbs.add(thumb);
            d.flags |= 1;
        }
        return d;
    }

    /** It is sent out of the cache; one that is not there would stop the whole message. */
    private static TLRPC.PhotoSize thumb(TLRPC.Document from, File file) {
        for (TLRPC.PhotoSize t : from.thumbs) {
            if (t.location != null && new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), t.location.volume_id + "_" + t.location.local_id + ".jpg").exists()) return t;
        }
        if (from.mime_type == null || !from.mime_type.startsWith("video/")) return null;
        final Bitmap frame = SendMessagesHelper.createVideoThumbnailAtTime(file.getPath(), 0);
        return frame == null ? null : ImageLoader.scaleAndSaveImage(frame, 320, 320, 80, false);
    }

    // endregion
    // region sending

    private void sendAll(int account, List<Copy> copies, long chat) {
        final SendMessagesHelper sender = SendMessagesHelper.getInstance(account);
        boolean waits = false;
        for (Copy copy : copies) waits |= copy.path != null;
        for (int from = 0, to; from < copies.size(); from = to) {
            to = from + 1;
            final Copy first = copies.get(from);
            if (first.official) {
                while (to < copies.size() && copies.get(to).official) to++;
                final ArrayList<MessageObject> messages = new ArrayList<>();
                for (Copy copy : copies.subList(from, to)) messages.add(copy.message);
                sender.sendMessage(messages, chat, !quote, !caption, notify, date, repeat, topic, -1, stars, monoForum, null);
                continue;
            }
            while (to < copies.size() && to - from < ALBUM_MAX && together(first, copies.get(to))) to++;
            final String group = to - from > 1 ? "" + Utilities.random.nextLong() : null;
            for (int i = from; i < to; i++) {
                final HashMap<String, String> params = params(waits);
                if (group != null) params.put("groupId", group);
                if (group != null && i == to - 1) params.put("final", "1");
                // it was sent as a file and stays one
                if (copies.get(i).path != null && copies.get(i).message.type == MessageObject.TYPE_FILE) params.put("forceDocument", "1");
                send(sender, params(account, copies.get(i), chat, params));
            }
            for (Copy copy : copies.subList(from, to)) {
                if (isLong(account, copy.message)) send(sender, text(account, copy.message, chat, params(waits)));
            }
        }
    }

    private static HashMap<String, String> params(boolean waits) {
        final HashMap<String, String> params = new HashMap<>();
        if (waits) params.put(IN_ORDER, "1");
        return params;
    }

    /** For the sender: whether this message waits for the ones before it. */
    public static boolean keepsOrder(MessageObject m) {
        return m != null && m.messageOwner != null && m.messageOwner.params != null && m.messageOwner.params.containsKey(IN_ORDER);
    }

    /** For the sender: a message is taken back that waits in the request of an album. @return whether nothing is left of it */
    public static boolean withdraw(int account, int id, List<MessageObject> album, List<?> paths, List<?> sources, TLObject request) {
        if (album == null || !(request instanceof TLMethod_messages_sendMultiMedia)) return false;
        int at = 0;
        while (at < album.size() && album.get(at).getId() != id) at++;
        if (at == album.size()) return false;
        album.remove(at);
        ((TLMethod_messages_sendMultiMedia) request).multi_media.remove(at);
        if (at < paths.size()) paths.remove(at);
        if (at < sources.size()) sources.remove(at);
        if (album.isEmpty() || at < album.size()) return album.isEmpty();
        // when the app starts again an album is sent as soon as its last one is known
        final MessageObject last = album.get(at - 1);
        final TLGen_messages_Messages_messages changed = new TLGen_messages_Messages_messages();
        last.messageOwner.params.put("final", "1");
        changed.messages.add(last.messageOwner);
        MessagesStorage.getInstance(account).putMessages(changed, last.getDialogId(), -2, 0, false, last.scheduled ? ChatActivity.MODE_SCHEDULED : ChatActivity.MODE_DEFAULT, 0);
        return false;
    }

    private void send(SendMessagesHelper sender, SendMessageParams p) {
        p.asIs = true;
        // what is written in that chat right now stays there
        p.keepDraft = true;
        p.payStars = stars;
        p.monoForumPeer = monoForum;
        sender.sendMessage(p);
    }

    /** Too long for a caption of this account: it follows as a message. */
    private boolean isLong(int account, MessageObject m) {
        return caption && isFile(m) && m.messageOwner.message != null && m.messageOwner.message.length() > MessagesController.getInstance(account).getCaptionMaxLengthLimit();
    }

    private SendMessageParams params(int account, Copy copy, long chat, HashMap<String, String> params) {
        final MessageObject m = copy.message;
        final TLRPC.Message message = m.messageOwner;
        final TLRPC.MessageMedia media = message.media;
        final SendMessageParams p;
        if (isFile(m)) {
            final boolean text = caption && !isLong(account, m);
            final String under = text ? message.message : "";
            final ArrayList<TLRPC.MessageEntity> styles = text ? styles(account, message) : null;
            final Object source = copy.path == null ? m : null;
            if (media.photo instanceof TLRPC.TL_photo && copy.document == null) {
                p = SendMessageParams.of(copy.photo != null ? copy.photo : (TLRPC.TL_photo) media.photo, copy.path, chat, topic, topic, under, styles, null, params, notify, date, repeat, 0, source, false, media.spoiler);
                p.sendingHighQuality = copy.big;
            } else {
                p = SendMessageParams.of(copy.document != null ? copy.document : (TLRPC.TL_document) media.document, null, copy.path != null ? copy.path : message.attachPath, chat, topic, topic, under, styles, null, params, notify, date, repeat, 0, source, null, false, media.spoiler);
                // a live photo is a video with the picture as its cover
                p.isLivePhoto = copy.photo != null;
                if (p.isLivePhoto) p.cover = copy.photo.sizes.get(copy.photo.sizes.size() - 1);
            }
            p.invert_media = message.invert_media;
        } else if (isPlace(m)) {
            p = SendMessageParams.of(media, chat, topic, topic, null, params, notify, date, repeat);
        } else if (isContact(m)) {
            p = SendMessageParams.of(person(media), chat, topic, topic, null, params, notify, date, repeat);
        } else if (m.isDice()) {
            // thrown once more: the server makes the number
            p = SendMessageParams.of(m.getDiceEmoji(), chat, topic, topic, null, true, null, null, params, notify, date, repeat, null, false);
        } else if (media instanceof TLRPC.TL_messageMediaPoll) {
            final TLRPC.TL_messageMediaPoll old = (TLRPC.TL_messageMediaPoll) media, poll = PollCopy.poll(old, ChatObject.isChannelAndNotMegaGroup(-chat, account));
            p = SendMessageParams.of(poll, chat, topic, topic, null, params, notify, date, repeat);
            p.caption = caption && message.message != null ? message.message : "";
            p.entities = caption ? styles(account, message) : null;
            p.invert_media = message.invert_media;
            p.pollSendParams = new PollSendParams(null, poll, 0, p.caption, p.entities, PollCopy.right(old));
        } else if (media instanceof TLRPC.TL_messageMediaToDo) {
            p = SendMessageParams.of((TLRPC.TL_messageMediaPoll) null, chat, topic, topic, null, params, notify, date, repeat);
            p.todo = PollCopy.list((TLRPC.TL_messageMediaToDo) media);
        } else {
            p = text(account, m, chat, params);
        }
        return p;
    }

    private SendMessageParams text(int account, MessageObject m, long chat, HashMap<String, String> params) {
        final TLRPC.Message message = m.messageOwner;
        if (message.rich_message != null) return SendMessageParams.ofRichMessage(message.rich_message, chat, topic, topic, null, params, notify, date, repeat);
        final TLRPC.TL_messageMediaWebPage link = preview && message.media instanceof TLRPC.TL_messageMediaWebPage && message.media.webpage instanceof TLGen_WebPage_webPage ? (TLRPC.TL_messageMediaWebPage) message.media : null;
        final SendMessageParams p = SendMessageParams.of(message.message, chat, topic, topic, link == null ? null : link.webpage, preview, styles(account, message), null, params, notify, date, repeat, null, false);
        p.mediaWebPage = link;
        p.invert_media = message.invert_media;
        return p;
    }

    /** A name in a text belongs to a person whom the server wants with the key of this account. */
    private static ArrayList<TLRPC.MessageEntity> styles(int account, TLRPC.Message message) {
        final ArrayList<TLRPC.MessageEntity> styles = new ArrayList<>();
        for (TLRPC.MessageEntity e : message.entities) {
            if (!(e instanceof TLRPC.TL_messageEntityMentionName)) {
                styles.add(e);
                continue;
            }
            final TLRPC.TL_inputMessageEntityMentionName name = new TLRPC.TL_inputMessageEntityMentionName();
            name.user_id = MessagesController.getInstance(account).getInputUser(((TLRPC.TL_messageEntityMentionName) e).user_id);
            name.offset = e.offset;
            name.length = e.length;
            if (name.user_id != null && !(name.user_id instanceof TLGen_InputUser_inputUserEmpty)) styles.add(name);
        }
        return styles;
    }

    private static TLGen_User person(TLRPC.MessageMedia media) {
        final TLGen_User user = new TLRPC.TL_userContact_old2();
        user.id = media.user_id;
        user.phone = media.phone_number;
        user.first_name = media.first_name;
        user.last_name = media.last_name;
        if (TextUtils.isEmpty(media.vcard)) return user;
        final TLGen_RestrictionReason card = new TLGen_RestrictionReason();
        card.platform = card.reason = "";
        card.text = media.vcard;
        user.restriction_reason.add(card);
        return user;
    }

    // endregion
}
