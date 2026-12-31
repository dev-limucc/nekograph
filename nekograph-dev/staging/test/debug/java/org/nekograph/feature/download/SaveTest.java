package org.nekograph.feature.download;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.provider.MediaStore;

import org.nekograph.Hook;
import org.nekograph.TestReceiver;
import org.nekograph.feature.forward.MessageCopies;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.secretmedia.EncryptedFileInputStream;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Every kind of file, each with a content of its own: saved by its menu entry, then compared byte by byte with what is in the folders of the phone. */
public final class SaveTest {

    static final String[] FILES = {"1.jpg", "2.mp4", "3.mp4", "4.ogg", "5.mp3", "6.mp4", "7.pdf", "8.jpg"};
    static final String[] NAMES = {"photo", "video", "round", "voice", "music", "gif", "file", "picture file"};
    private static final int FIRST = 21;
    /** gallery, 4 and 7; Downloads or music, 10; ours */
    private static final List<Integer> SAVES = java.util.Arrays.asList(ChatActivity.OPTION_SAVE_TO_GALLERY, ChatActivity.OPTION_SAVE_TO_GALLERY2, 9393, ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC, 9394);

    static File source(int i) {
        return new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), FILES[i]);
    }

    /** how: 0 all on the phone, 1 none of them, 2 seen once, 3 on the phone in a chat that allows everything; plus 4: with other ids */
    public static void fill(int account, long dialog, int how) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final TLGen_Chat chat = mc.getChat(-dialog);
        if (chat != null) chat.noforwards = how < 2;
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int i = 0; i < FILES.length; i++) {
            final TLRPC.Message m = message(account, dialog, i, how);
            if (how != 1) put(account, m, i, how == 2);
            list.messages.add(0, m);
        }
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
        final TLGen_Dialog d = mc.dialogs_dict.get(dialog);
        if (d != null) d.top_message = FIRST + FILES.length - 1;
    }

    private static TLRPC.Message message(int account, long dialog, int i, int how) {
        final TLRPC.Message m = TestReceiver.message(account, FIRST + i).messageOwner;
        m.date = 1766600000 + i * 60;
        m.dialog_id = dialog;
        m.peer_id = MessagesController.getInstance(account).getPeer(dialog);
        m.from_id = m.peer_id;
        m.noforwards = how == 2;
        final TLRPC.Document doc = m.media.document;
        doc.id = 760000 + how * 100 + i;
        doc.size = source(i).length();
        final TLRPC.DocumentAttribute name = doc.attributes.get(0);
        doc.attributes.clear();
        if (i == 0) {
            m.media = new TLRPC.TL_messageMediaPhoto();
            m.media.flags |= 1;
            m.media.photo = new TLRPC.TL_photo();
            m.media.photo.id = doc.id;
            m.media.photo.dc_id = 2;
            m.media.photo.file_reference = new byte[0];
            final TLRPC.TL_photoSize size = new TLRPC.TL_photoSize();
            size.type = "y";
            size.w = 1280;
            size.h = 960;
            size.size = (int) source(i).length();
            size.location = new TLRPC.TL_fileLocationToBeDeprecated();
            size.location.volume_id = -doc.id;
            size.location.local_id = 'y';
            m.media.photo.sizes.add(size);
        } else if (i == 1 || i == 2 || i == 5) {
            doc.mime_type = "video/mp4";
            final TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
            video.w = i == 1 ? 640 : 384;
            video.h = i == 1 ? 360 : 384;
            video.duration = 3;
            video.round_message = i == 2;
            doc.attributes.add(video);
            if (i == 5) doc.attributes.add(new TLRPC.TL_documentAttributeAnimated());
        } else if (i == 3 || i == 4) {
            doc.mime_type = i == 3 ? "audio/ogg" : "audio/mpeg";
            final TLRPC.TL_documentAttributeAudio audio = new TLRPC.TL_documentAttributeAudio();
            audio.voice = i == 3;
            audio.duration = 3;
            if (i == 4) {
                audio.flags |= 3;
                audio.title = "Test song";
                audio.performer = "Tester";
            }
            doc.attributes.add(audio);
        } else {
            doc.mime_type = i == 6 ? "application/pdf" : "image/jpeg";
            name.file_name = i == 6 ? "Contract.pdf" : "Scan.jpg";
            doc.attributes.add(name);
        }
        if (how == 2) {
            // the video has a timer, everything else is seen once
            m.media.ttl_seconds = i == 1 ? 5 : 0x7FFFFFFF;
            m.media_unread = true;
            m.media.flags |= 4;
        }
        return m;
    }

    /** The same file as if it had just been picked on this phone. */
    static TLRPC.TL_document local(int account, int i) {
        final TLRPC.TL_document d = (TLRPC.TL_document) message(account, 777000, i, 1).media.document;
        d.id = d.dc_id = 0;
        return d;
    }

    private static void put(int account, TLRPC.Message m, int i, boolean once) throws Exception {
        final TLObject file = m.media.photo != null ? m.media.photo.sizes.get(0) : m.media.document;
        final File to = FileLoader.getInstance(account).getPathToAttach(file, once);
        if (once) lock(to, Files.readAllBytes(source(i).toPath()));
        else AndroidUtilities.copyFile(source(i), to);
    }

    /** Written as Telegram keeps what can be seen once: encrypted, with its key beside it. */
    public static void lock(File to, byte[] bytes) throws Exception {
        final File closed = new File(to.getPath() + ".enc"), key = new File(FileLoader.getInternalCacheDir(), closed.getName() + ".key");
        final byte[] secret = new byte[48];
        Utilities.random.nextBytes(secret);
        Files.write(key.toPath(), secret);
        EncryptedFileInputStream.decryptBytesWithKeyFile(bytes, 0, bytes.length, key);
        Files.write(closed.toPath(), bytes);
    }

    private static ChatActivity chat() {
        return (ChatActivity) LaunchActivity.getLastFragment();
    }

    public static Object field(Object of, String name) throws Exception {
        for (Class<?> c = of instanceof Class ? (Class<?>) of : of.getClass(); c != null; c = c.getSuperclass()) {
            try {
                final Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(of instanceof Class ? null : of);
            } catch (NoSuchFieldException ignore) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    /** The menu of every message, and its save entry pressed as with a finger. n = 0: only what the menus say */
    public static String save(boolean press) throws Exception {
        final ChatActivity chat = chat();
        final StringBuilder said = new StringBuilder(press ? "pressed" : "menus");
        final Field selected = ChatActivity.class.getDeclaredField("selectedObject");
        selected.setAccessible(true);
        final Method choose = ChatActivity.class.getDeclaredMethod("processSelectedOption", int.class);
        choose.setAccessible(true);
        for (int i = 0; i < FILES.length; i++) {
            MessageObject m = null;
            for (MessageObject one : chat.messages) if (one.getId() == FIRST + i) m = one;
            said.append("\n").append(NAMES[i]).append(": ");
            if (m == null) {
                said.append("FAIL not in the chat");
                continue;
            }
            m.checkMediaExistance(false);
            final ArrayList<Integer> icons = new ArrayList<>(), options = new ArrayList<>();
            final ArrayList<CharSequence> names = new ArrayList<>();
            selected.set(chat, m);
            chat.fillMessageMenu(m, icons, names, options);
            Hook.messageMenu(chat, m, null, icons, names, options);
            int option = 0;
            for (int k = 0; k < options.size(); k++) {
                if (!SAVES.contains(options.get(k))) continue;
                said.append(names.get(k)).append(" (").append(options.get(k)).append(") ");
                if (option == 0) option = options.get(k);
            }
            if (option == 0) said.append("no entry");
            else if (press) choose.invoke(chat, option);
            selected.set(chat, null);
        }
        return said.toString();
    }

    /** The missing files come in, as after a download. */
    public static String arrive(int account, long dialog, int how) throws Exception {
        int count = 0;
        for (int i = 0; i < FILES.length; i++) {
            final TLRPC.Message m = message(account, dialog, i, how);
            final TLObject file = m.media.photo != null ? m.media.photo.sizes.get(0) : m.media.document;
            if (FileLoader.getInstance(account).isLoadingFile(FileLoader.getAttachFileName(file))) count++;
            put(account, m, i, false);
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.fileLoaded, FileLoader.getAttachFileName(file), FileLoader.getInstance(account).getPathToAttach(file));
        }
        return "arrived, still loading before: " + count + " of " + FILES.length;
    }

    /** Where each of them is now in the folders of the phone, compared byte by byte. */
    public static String saved() throws Exception {
        final ContentResolver resolver = ApplicationLoader.applicationContext.getContentResolver();
        final Map<String, String> found = new TreeMap<>();
        try (Cursor c = resolver.query(MediaStore.Files.getContentUri("external"), new String[]{"_id", "relative_path", "_display_name", "mime_type"}, "relative_path LIKE '%/Telegram/'", null, null)) {
            while (c.moveToNext()) {
                try (InputStream in = resolver.openInputStream(ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), c.getLong(0)))) {
                    final String sum = sum(in);
                    found.put(sum, (found.containsKey(sum) ? found.get(sum) + " AND " : "") + c.getString(1) + c.getString(2) + " " + c.getString(3));
                } catch (Exception e) {
                    found.put("?" + c.getLong(0), c.getString(1) + c.getString(2) + " UNREADABLE");
                }
            }
        }
        final StringBuilder said = new StringBuilder("saved");
        for (int i = 0; i < FILES.length; i++) {
            final String where = found.remove(sum(new FileInputStream(source(i))));
            said.append("\n").append(NAMES[i]).append(where == null ? ": FAIL not there" : ": ok " + where);
        }
        for (String other : found.values()) said.append("\nFAIL unknown file ").append(other);
        return said.toString();
    }

    static String sum(InputStream in) throws Exception {
        final MessageDigest digest = MessageDigest.getInstance("SHA-256");
        final byte[] part = new byte[1 << 16];
        for (int n; (n = in.read(part)) > 0; ) digest.update(part, 0, n);
        in.close();
        return Utilities.bytesToHex(digest.digest());
    }

    // region the order of what is sent

    /** All kinds of the open chat with a text behind each, or album: all of them together and then one text, sent as new messages. */
    public static String copies(int account, long to, boolean album) {
        final List<MessageObject> messages = new ArrayList<>();
        for (MessageObject m : chat().messages) if (m.getId() >= FIRST && m.getId() < FIRST + FILES.length) messages.add(0, m);
        final List<MessageObject> mixed = new ArrayList<>();
        for (MessageObject m : messages) {
            mixed.add(m);
            if (album && m != messages.get(messages.size() - 1)) continue;
            final TLRPC.TL_message text = new TLRPC.TL_message();
            text.id = 60 + m.getId();
            text.date = m.messageOwner.date;
            text.dialog_id = m.getDialogId();
            text.peer_id = m.messageOwner.peer_id;
            text.from_id = m.messageOwner.from_id;
            text.message = "after " + NAMES[m.getId() - FIRST];
            text.media = new TLRPC.TL_messageMediaEmpty();
            text.noforwards = true;
            mixed.add(new MessageObject(account, text, false, false));
        }
        final MessageCopies copies = MessageCopies.of(true, false, true, 0, 0, null, 0, 0);
        copies.album = album;
        copies.sent = any -> android.util.Log.i("NekoTest", "copies handed over: " + any);
        return "copies of " + mixed.size() + ", waits " + copies.send(account, mixed, to) + ", result " + copies.result;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, ArrayList<Object>> delayed(int account) throws Exception {
        return (Map<String, ArrayList<Object>>) field(SendMessagesHelper.getInstance(account), "delayedMessages");
    }

    private static String name(MessageObject m) {
        return m.isPhoto() ? "photo" : m.isRoundVideo() ? "round" : m.isVoice() ? "voice" : m.isMusic() ? "music" : m.isGif() ? "gif" : m.isVideo() ? "video" : m.getDocument() != null ? "file" : "\"" + m.messageOwner.message + "\"";
    }

    /** Of something that waits: its message, or those of its album. */
    @SuppressWarnings("unchecked")
    private static List<MessageObject> messages(Object of, String one, String many) throws Exception {
        final MessageObject m = (MessageObject) field(of, one);
        final List<MessageObject> all = (List<MessageObject>) field(of, many);
        return m != null ? java.util.Collections.singletonList(m) : all == null ? new ArrayList<>() : all;
    }

    @SuppressWarnings("unchecked")
    private static Collection<Object> waiting(Object delayed) throws Exception {
        final Collection<Object> all = (Collection<Object>) field(delayed, "requests");
        return all == null ? new ArrayList<>() : all;
    }

    private static String names(List<MessageObject> messages) {
        final StringBuilder said = new StringBuilder();
        for (MessageObject m : messages) said.append(said.length() == 0 ? "" : "+").append(m.getId()).append(' ').append(name(m));
        return said.toString();
    }

    /** What is uploaded now, and what waits behind each. */
    public static String queue(int account) throws Exception {
        final StringBuilder said = new StringBuilder("queue");
        for (Map.Entry<String, ArrayList<Object>> e : delayed(account).entrySet()) {
            for (Object d : e.getValue()) {
                said.append("\n").append(names(messages(d, "obj", "messageObjects"))).append(e.getKey().startsWith("neko_") ? " (asked)" : new File(e.getKey()).exists() ? "" : " NO FILE").append(" <-");
                for (Object r : waiting(d)) said.append(" ").append(names(messages(r, "msgObj", "msgObjs")));
            }
        }
        return said.toString();
    }

    /** Plays the server: the newest upload is done first, and what it says to the files of an album comes in when nothing is uploaded any more. n = 0 until nothing is left, else so many uploads. The requests are in the log of the app. */
    public static String uploaded(int account, int n) {
        step(account, new StringBuilder("uploaded"), n == 0 ? 200 : n, 0);
        return "playing the server";
    }

    private static void step(int account, StringBuilder said, int left, int idle) {
        try {
            final String key = left > 0 ? newest(account, said) : null;
            if (key != null) {
                final TLGen_InputFile_inputFile file = new TLGen_InputFile_inputFile();
                file.name = file.md5_checksum = "";
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.fileUploaded, key, file, null, null, null, 1L);
            }
            final boolean moved = key != null || answer(account);
            if (moved || idle < 8) {
                AndroidUtilities.runOnUIThread(() -> step(account, said, key == null ? left : left - 1, moved ? 0 : idle + 1), 50);
                return;
            }
            said.append(delayed(account).isEmpty() ? ", nothing left" : left > 100 ? ", FAIL left " + delayed(account).keySet() : ", some left");
        } catch (Exception e) {
            said.append(", FAIL ").append(e);
        }
        android.util.Log.i("NekoTest", said.toString());
    }

    private static String newest(int account, StringBuilder said) throws Exception {
        String key = null;
        int id = 1;
        for (Map.Entry<String, ArrayList<Object>> e : delayed(account).entrySet()) {
            if (e.getKey().startsWith("neko_") || e.getKey().startsWith("group_")) continue;
            for (Object d : e.getValue()) {
                final List<MessageObject> all = messages(d, "obj", "messageObjects");
                if (all.isEmpty() || all.get(all.size() - 1).getId() >= id) continue;
                id = all.get(all.size() - 1).getId();
                key = e.getKey();
            }
        }
        if (key != null) said.append(" ").append(id);
        return key;
    }

    /** The server has taken in the last file of an album that it was asked about. */
    @SuppressWarnings("unchecked")
    private static boolean answer(int account) throws Exception {
        final Map<Integer, Object> asked = (Map<Integer, Object>) field(ConnectionsManager.getInstance(account), "requestCallbacks");
        int last = 0;
        for (Map.Entry<Integer, Object> e : asked.entrySet()) if (e.getKey() > last && caught(e.getValue(), TLMethod_messages_uploadMedia.class) != null) last = e.getKey();
        if (last == 0) return false;
        final Object request = asked.remove(last);
        final TLRPC.MessageMedia media;
        if (caught(request, TLMethod_messages_uploadMedia.class).media instanceof TLRPC.TL_inputMediaUploadedPhoto) {
            media = new TLRPC.TL_messageMediaPhoto();
            media.photo = new TLRPC.TL_photo();
            media.photo.file_reference = new byte[0];
        } else {
            media = new TLRPC.TL_messageMediaDocument();
            media.document = new TLRPC.TL_document();
            media.document.file_reference = new byte[0];
        }
        caught(request, RequestDelegate.class).run(media, null);
        return true;
    }

    /** What the callback of a request has caught. */
    public static <T> T caught(Object callbacks, Class<T> type) throws Exception {
        final Object lambda = field(callbacks, "onComplete");
        if (lambda != null) for (Field f : lambda.getClass().getDeclaredFields()) {
            f.setAccessible(true);
            final Object o = f.get(java.lang.reflect.Modifier.isStatic(f.getModifiers()) ? null : lambda);
            if (type.isInstance(o)) return type.cast(o);
        }
        return null;
    }

    /** Takes back the n-th message, counted from the oldest, that waits in this chat, as its menu does. */
    public static String cancel(int account, long dialog, int n) throws Exception {
        final TreeMap<Integer, MessageObject> all = new TreeMap<>(java.util.Collections.reverseOrder());
        for (ArrayList<Object> list : delayed(account).values()) {
            for (Object d : list) {
                for (MessageObject m : messages(d, "obj", "messageObjects")) if (m.getDialogId() == dialog) all.put(m.getId(), m);
                for (Object r : waiting(d)) for (MessageObject m : messages(r, "msgObj", "msgObjs")) if (m.getDialogId() == dialog) all.put(m.getId(), m);
            }
        }
        final MessageObject m = new ArrayList<>(all.values()).get(n);
        SendMessagesHelper.getInstance(account).cancelSendingMessage(m);
        return "taken back " + m.getId() + " " + name(m) + " of " + all.size();
    }

    /** Something the user types while other things are still uploaded. */
    public static String typed(int account, long dialog) {
        SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of("typed", dialog));
        return "typed";
    }

    // endregion

    // region seen once

    /** Brings the n-th kind on the screen and says where a finger would open it. */
    public static String where(int n) {
        final ChatActivity chat = chat();
        chat.scrollToMessageId(FIRST + n, 0, false, 0, true, 0);
        AndroidUtilities.runOnUIThread(() -> {
            final int[] at = place(chat, n);
            android.util.Log.i("NekoTest", at == null ? "FAIL not on the screen" : "at " + at[0] + " " + at[1]);
        }, 900);
        return NAMES[n];
    }

    /** Where a finger opens it; null when it is not on the screen. */
    private static int[] place(ChatActivity chat, int n) {
        for (int i = 0; i < chat.getChatListView().getChildCount(); i++) {
            final android.view.View v = chat.getChatListView().getChildAt(i);
            if (!(v instanceof org.telegram.ui.Cells.ChatMessageCell) || ((org.telegram.ui.Cells.ChatMessageCell) v).getMessageObject().getId() != FIRST + n) continue;
            final org.telegram.ui.Cells.ChatMessageCell cell = (org.telegram.ui.Cells.ChatMessageCell) v;
            final android.graphics.RectF button = cell.getRadialProgress().getProgressRect();
            final int[] place = new int[2];
            cell.getLocationOnScreen(place);
            return new int[]{(int) (place[0] + (n == 3 ? button.centerX() : cell.getPhotoImage().getCenterX())), (int) (place[1] + (n == 3 ? button.centerY() : cell.getPhotoImage().getCenterY()))};
        }
        return null;
    }

    /** A finger on it, as fast as a script cannot be: what is seen once closes by itself. */
    public static void touch(int n) {
        final int[] at = place(chat(), n);
        final long now = android.os.SystemClock.uptimeMillis();
        for (int action : new int[]{android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_UP}) {
            final android.view.MotionEvent e = android.view.MotionEvent.obtain(now, now + 60 * action, action, at[0], at[1], 0);
            org.telegram.ui.LaunchActivity.instance.getWindow().getDecorView().dispatchTouchEvent(e);
            e.recycle();
        }
    }

    /** Its message in the open chat. */
    public static MessageObject message(int n) {
        for (MessageObject one : chat().messages) if (one.getId() == FIRST + n) return one;
        return null;
    }

    /** Whether the media of the first four are still there: in the open chat and in the database. */
    public static String once(int account, long dialog) {
        final StringBuilder said = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            MessageObject m = null;
            for (MessageObject one : chat().messages) if (one.getId() == FIRST + i) m = one;
            said.append(NAMES[i]).append(m == null ? " not in the chat, " : m.contentType == ChatItemType.ACTION || m.forceExpired ? " gone, " : MediaFile.of(m).file() == null ? " no file, " : " here, ");
        }
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
            for (int i = 0; i < 4; i++) {
                final TLRPC.Message m = org.nekograph.core.StoredMessages.find(account, dialog, FIRST + i);
                final TLRPC.MessageMedia media = m == null ? null : m.media;
                said.append(i == 0 ? "stored: " : ", ").append(NAMES[i]).append(media != null && (media.photo instanceof TLRPC.TL_photo || media.document instanceof TLRPC.TL_document) ? " here" : " gone");
            }
            android.util.Log.i("NekoTest", said.toString());
        });
        return "once";
    }

    /** The server sends them again, opened and without their media. n = 1: as an update, else as the history of the chat. */
    public static String emptied(int account, long dialog, boolean update) {
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int i = 0; i < 4; i++) {
            final TLRPC.Message m = message(account, dialog, i, 2);
            m.media_unread = false;
            m.media.photo = null;
            m.media.document = null;
            m.media.flags &= ~1;
            list.messages.add(0, m);
        }
        if (update) MessagesStorage.getInstance(account).putMessages(list.messages, true, true, false, 0, 0, 0);
        else MessagesStorage.getInstance(account).putMessages(list, dialog, 0, 0, false, 0, 0);
        return "emptied";
    }

    // endregion

    /** kinds of messages that the members of this group may not send; what: media, voices, all */
    public static String forbid(int account, long dialog, boolean on) {
        final TLGen_Chat chat = MessagesController.getInstance(account).getChat(-dialog);
        chat.creator = !on;
        chat.admin_rights = on ? null : new TLRPC.TL_chatAdminRights();
        chat.default_banned_rights = new TLRPC.TL_chatBannedRights();
        chat.default_banned_rights.send_media = chat.default_banned_rights.send_photos = chat.default_banned_rights.send_videos = chat.default_banned_rights.send_voices = chat.default_banned_rights.send_roundvideos = chat.default_banned_rights.send_docs = chat.default_banned_rights.send_audios = on;
        return "forbidden " + on;
    }
}
