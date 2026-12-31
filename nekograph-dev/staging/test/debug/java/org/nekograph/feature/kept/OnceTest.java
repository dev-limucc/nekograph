package org.nekograph.feature.kept;

import static org.telegram.messenger.LocaleController.getString;

import android.database.Cursor;
import android.provider.MediaStore;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.SecretMediaViewer;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** The button that saves what is seen once, on the open media. In the chat of "kinds" with n = 2: 0 a photo, 1 a video with a timer, 2 a round video, 3 a voice message. */
public final class OnceTest {

    private static final String[] NAMES = {"photo", "video", "round video", "voice message"};
    /** What the other side would hear of. */
    private static final List<Class<? extends TLObject>> SIGNS = Arrays.asList(TLMethod_messages_readMessageContents.class, TLMethod_channels_readMessageContents.class,
            TLMethod_messages_sendScreenshotNotification.class, TLRPC.TL_messages_sendMessage.class, TLRPC.TL_messages_sendMedia.class, TLMethod_messages_sendEncryptedService.class);

    private OnceTest() {
    }

    public static String run(int account, int kind) {
        final OnceSave[] button = {null};
        final int[] before = {0};
        final String[] signs = {""};
        final String name = NAMES[kind] + ": ";
        return new Proof("oncesave").then(300, () -> {
            before[0] = copies();
            inSecret(account, name, SaveTest.message(kind));
            SaveTest.touch(kind);
        }).until(3000, () -> (button[0] = shown()) != null).then(0, () -> {
            Check.same(name + "the open one has the button", getString(kind == 3 ? R.string.SaveToDownloads : R.string.SaveToGallery), button[0].getContentDescription());
            signs[0] = signs(account);
            button[0].performClick();
            button[0].performClick();
        }).until(5000, () -> isTicked(button[0])).then(0, () -> {
            Check.same(name + "one tap saves it, and there is a tick", true, isTicked(button[0]));
            button[0].performClick();
        }).then(1500, () -> {
            Check.same(name + "one copy after three taps", 1, copies() - before[0]);
            Check.same(name + "the other side hears nothing of it", signs[0], signs(account));
            if (SecretMediaViewer.hasInstance() && SecretMediaViewer.getInstance().isVisible()) SecretMediaViewer.getInstance().closePhoto(false, false);
        }).run();
    }

    /** The same in a secret chat has no way to be saved. */
    private static void inSecret(int account, String name, MessageObject m) {
        final long dialog = m.messageOwner.dialog_id;
        Check.same(name + "may be saved while it is open", true, FileSave.can(m));
        m.messageOwner.dialog_id = DialogObject.makeEncryptedDialogId(5);
        final TLRPC.Message secret = m.messageOwner;
        Check.same(name + "not in a secret chat", false, FileSave.can(new MessageObject(account, secret, false, false)));
        m.messageOwner.dialog_id = dialog;
    }

    /** The newest request of each kind that waits for the server. */
    private static String signs(int account) throws Exception {
        final StringBuilder all = new StringBuilder();
        for (Class<? extends TLObject> kind : SIGNS) {
            final Map.Entry<Integer, ? extends TLObject> newest = Proof.asked(account, kind);
            all.append(newest == null ? 0 : newest.getKey()).append(' ');
        }
        return all.toString();
    }

    private static OnceSave shown() {
        for (OnceSave one : OnceSave.SHOWN) if (one.isShown() && one.getAlpha() == 1 && one.getX() > 0) return one;
        return null;
    }

    private static boolean isTicked(OnceSave button) {
        return getString(R.string.NekoOnceSaved).contentEquals(button.getContentDescription());
    }

    /** All files that the app has saved for other apps. */
    private static int copies() {
        try (Cursor c = ApplicationLoader.applicationContext.getContentResolver().query(MediaStore.Files.getContentUri("external"), new String[]{"_id"}, "relative_path LIKE '%/Telegram/'", null, null)) {
            return c.getCount();
        }
    }
}
