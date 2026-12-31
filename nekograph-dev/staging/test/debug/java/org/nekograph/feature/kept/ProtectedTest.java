package org.nekograph.feature.kept;

import org.nekograph.TestReceiver;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.tlgen.*;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** A chat that forbids saving and forwarding: some files are on the phone, some are not. */
public final class ProtectedTest {

    private static final List<TLObject> missing = new ArrayList<>();

    /** Text, photo here, photo missing, video here, file missing, place, contact. whole = the chat is protected, else only its messages. */
    public static void fill(int account, long dialog, boolean whole) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        final TLGen_Chat chat = mc.getChat(-dialog);
        if (chat != null) chat.noforwards = whole;
        missing.clear();
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int i = 9; i >= 1; i--) {
            final TLRPC.Message m = TestReceiver.message(account, i).messageOwner;
            m.id = i;
            m.date = 1766600000 - (9 - i) * 60;
            m.dialog_id = dialog;
            m.peer_id = mc.getPeer(dialog);
            m.from_id = m.peer_id;
            m.noforwards = !whole;
            final TLRPC.Document doc = m.media.document;
            doc.id = 770000 + i;
            if (i == 2 || i == 3) {
                m.media = photo(doc.id);
                m.message = "Photo " + i;
                if (i == 2) put(account, m, "qr.jpg");
                else missing.add(m.media.photo.sizes.get(0));
            } else if (i == 4) {
                doc.mime_type = "video/mp4";
                final TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
                video.w = 640;
                video.h = 360;
                video.duration = 5;
                doc.attributes.add(video);
                put(account, m, "clip.mp4");
            } else if (i == 5) {
                missing.add(doc);
            } else if (i == 6) {
                m.media = new TLRPC.TL_messageMediaGeo();
                m.media.geo = new TLGen_GeoPoint_geoPoint();
                m.media.geo.lat = 41.3;
                m.media.geo._long = 69.2;
            } else if (i == 7) {
                m.media = new TLRPC.TL_messageMediaContact();
                m.media.phone_number = "99900000000";
                m.media.first_name = "Card";
                m.media.last_name = "Test";
                m.media.vcard = "";
            } else {
                m.media = new TLRPC.TL_messageMediaEmpty();
                m.message = "Protected text " + i;
            }
            list.messages.add(m);
        }
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
        final TLGen_Dialog d = mc.dialogs_dict.get(dialog);
        if (d != null) d.top_message = 9;
    }

    public static TLRPC.MessageMedia photo(long id) {
        final TLRPC.TL_messageMediaPhoto media = new TLRPC.TL_messageMediaPhoto();
        media.flags |= 1;
        media.photo = new TLRPC.TL_photo();
        media.photo.id = id;
        media.photo.dc_id = 2;
        media.photo.file_reference = new byte[0];
        final TLRPC.TL_photoSize size = new TLRPC.TL_photoSize();
        size.type = "x";
        size.w = 800;
        size.h = 600;
        size.size = 90000;
        size.location = new TLRPC.TL_fileLocationToBeDeprecated();
        size.location.volume_id = -id;
        size.location.local_id = 'x';
        media.photo.sizes.add(size);
        return media;
    }

    private static File own(String name) {
        return new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), name);
    }

    private static void put(int account, TLRPC.Message m, String name) throws Exception {
        AndroidUtilities.copyFile(own(name), FileLoader.getInstance(account).getPathToMessage(m));
    }

    /** The missing files come in, as after a download. */
    public static String arrive(int account) throws Exception {
        for (TLObject file : missing) {
            final File to = FileLoader.getInstance(account).getPathToAttach(file, true);
            AndroidUtilities.copyFile(own("qr.jpg"), to);
            AndroidUtilities.copyFile(own("qr.jpg"), FileLoader.getInstance(account).getPathToAttach(file));
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.fileLoaded, FileLoader.getAttachFileName(file), to);
        }
        return "arrived " + missing.size();
    }

    /** What waits to be sent in this chat, oldest first. new = made on this phone, server = a file of the server, forward = an official forward. */
    public static String waiting(int account, long dialog) throws Exception {
        final StringBuilder said = new StringBuilder("waiting");
        final SQLiteCursor c = MessagesStorage.getInstance(account).getDatabase().queryFinalized("SELECT data FROM messages_v2 WHERE mid < 0 AND (uid = ? OR ? = 0) ORDER BY mid DESC", dialog, dialog);
        while (c.next()) {
            final NativeByteBuffer data = c.byteBufferValue(0);
            final TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
            m.readAttachPath(data, 0);
            data.reuse();
            final TLRPC.MessageMedia media = m.media;
            final TLRPC.Document doc = media == null ? null : media.document;
            final TLRPC.Photo photo = media == null ? null : media.photo;
            said.append(" [").append(photo != null ? "photo " + (photo.id == 0 ? "new" : "server") : doc != null ? doc.mime_type + (doc.id == 0 ? " new" : " server") : media instanceof TLRPC.TL_messageMediaGeo ? "place"
                    : media instanceof TLRPC.TL_messageMediaContact ? "contact " + media.first_name : "text " + m.message);
            if (m.fwd_from != null) said.append(" forward");
            if (m.grouped_id != 0) said.append(" album");
            if ((photo != null || doc != null) && (m.attachPath == null || !new File(m.attachPath).exists())) said.append(" NO FILE");
            said.append(']');
        }
        c.dispose();
        return said.toString();
    }

    /** A story of person that may not be saved. here = its picture is on the phone. */
    public static String story(int account, long person, boolean here) throws Exception {
        final TL_stories.TL_storyItem story = new TL_stories.TL_storyItem();
        story.id = here ? 1 : 2;
        story.dialogId = person;
        story.noforwards = true;
        story.date = ConnectionsManager.getInstance(account).getCurrentTime() - 600;
        story.expire_date = story.date + 86400;
        story.media = photo(780000 + story.id);
        missing.clear();
        final TLRPC.PhotoSize size = story.media.photo.sizes.get(0);
        if (here) AndroidUtilities.copyFile(own("qr.jpg"), FileLoader.getInstance(account).getPathToAttach(size, false));
        else missing.add(size);
        LaunchActivity.getLastFragment().getOrCreateStoryViewer().open(account, LaunchActivity.instance, story, null);
        return "story " + story.id;
    }
}
