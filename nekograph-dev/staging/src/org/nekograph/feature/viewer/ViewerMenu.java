package org.nekograph.feature.viewer;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.nekograph.design.Ask;
import org.nekograph.feature.forward.ForwardMenu;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.people.DevicePicture;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import com.google.android.gms.vision.Frame;
import com.google.android.gms.vision.text.TextBlock;
import com.google.android.gms.vision.text.TextRecognizer;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Our entries in the media viewer: QR code and text of the picture, both read on the phone, the special forward, and a profile photo for the contacts of the phone. */
public final class ViewerMenu {

    private static final int QR = 135, TEXT = 136, CONTACT = 137, WHITE = 0xfffafafa;
    /** Longest side of the picture that is read. */
    private static final int SIDE = 2048;

    private ViewerMenu() {
    }

    public static void add(ActionBarMenuItem menu, Context context) {
        menu.addSubItem(QR, R.drawable.msg_qrcode, getString(R.string.NekoViewerQr)).setColors(WHITE, WHITE);
        if (reads(context)) menu.addSubItem(TEXT, R.drawable.msg_photo_text_framed3, getString(R.string.NekoViewerText)).setColors(WHITE, WHITE);
    }

    public static void addContact(ActionBarMenuItem menu) {
        menu.addSubItem(CONTACT, R.drawable.msg_addphoto, getString(R.string.NekoDevicePicture)).setColors(WHITE, WHITE);
    }

    /** The same two for a story with a picture. */
    public static void story(ViewGroup menu, TL_stories.StoryItem story, File file, FrameLayout box, Theme.ResourcesProvider colors, Runnable notLoaded, Consumer<Dialog> show, Runnable close) {
        if (story == null || story.noforwards && !Protection.saving.on() || story.media == null || story.media.photo == null) return;
        final Context context = menu.getContext();
        for (int id : reads(context) ? new int[]{QR, TEXT} : new int[]{QR}) {
            ActionBarMenuItem.addItem(menu, id == QR ? R.drawable.msg_qrcode : R.drawable.msg_photo_text_framed3, getString(id == QR ? R.string.NekoViewerQr : R.string.NekoViewerText), false, colors).setOnClickListener(v -> {
                close.run();
                click(id, context, box, colors, file, notLoaded, b -> show.accept(b.create()));
            });
        }
    }

    private static boolean reads(Context context) {
        final TextRecognizer reader = new TextRecognizer.Builder(context).build();
        final boolean ready = reader.isOperational();
        reader.release();
        return ready;
    }

    /** Under "Share"; the menu shows it for messages only. */
    public static void addForward(ActionBarMenuItem menu) {
        menu.addSubItem(ForwardMenu.SPECIAL, R.drawable.neko_forward_special, getString(R.string.NekoSf)).setColors(WHITE, WHITE);
        menu.hideSubItem(ForwardMenu.SPECIAL);
    }

    /** @param owner whose profile photo it is, 0 for other pictures. @param forward the button for the usual way is there, too */
    public static void show(ActionBarMenuItem menu, boolean picture, int account, long owner, boolean forward) {
        menu.setSubItemShown(QR, picture);
        menu.setSubItemShown(TEXT, picture);
        final TLRPC.User user = MessagesController.getInstance(account).getUser(owner);
        menu.setSubItemShown(CONTACT, picture && user != null && !TextUtils.isEmpty(user.phone));
        menu.setSubItemShown(ForwardMenu.SPECIAL, forward);
    }

    /** The photo goes into the contacts of the phone. @return whether the entry was that one */
    public static boolean contact(int id, int account, long owner, Supplier<File> file, FrameLayout box, Theme.ResourcesProvider colors) {
        if (id != CONTACT) return false;
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        final File picture = file.get();
        if (page != null) DevicePicture.askOne(page, MessagesController.getInstance(account).getUser(owner), () -> picture, BulletinFactory.of(box, colors));
        return true;
    }

    /** @return whether it was "Special forward": it opens under the viewer, in the account of the message */
    public static boolean forward(int id, Activity activity, MessageObject message, Runnable close) {
        if (id != ForwardMenu.SPECIAL) return false;
        if (message == null || !(activity instanceof LaunchActivity)) return true;
        ((LaunchActivity) activity).switchToAccount(message.currentAccount, true);
        close.run();
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page != null) ForwardMenu.click(page, id, new ArrayList<>(Collections.singletonList(message)), () -> {});
        return true;
    }

    /** @return whether the entry is one of these */
    public static boolean click(int id, Context context, FrameLayout box, Theme.ResourcesProvider colors, File file, Runnable notLoaded, Consumer<AlertDialog.Builder> dialog) {
        if (id != QR && id != TEXT) return false;
        if (file == null || !file.exists()) {
            notLoaded.run();
            return true;
        }
        Utilities.globalQueue.postRunnable(() -> {
            final Bitmap picture = read(file);
            final String found = picture == null ? null : id == QR ? qr(picture) : text(context, picture);
            if (picture != null) picture.recycle();
            AndroidUtilities.runOnUIThread(() -> {
                if (TextUtils.isEmpty(found)) BulletinFactory.of(box, colors).createErrorBulletin(getString(R.string.NekoViewerNothing)).show();
                else dialog.accept(Ask.piece(context, colors, getString(id == QR ? R.string.NekoViewerQrTitle : R.string.NekoViewerText), found,
                        text -> { if (AndroidUtilities.addToClipboard(text)) BulletinFactory.of(box, colors).createCopyBulletin(getString(R.string.TextCopied)).show(); }));
            });
        });
        return true;
    }

    private static Bitmap read(File file) {
        final BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), o);
        o.inJustDecodeBounds = false;
        o.inSampleSize = Math.max(1, Integer.highestOneBit(Math.max(1, Math.max(o.outWidth, o.outHeight) / SIDE)));
        return BitmapFactory.decodeFile(file.getPath(), o);
    }

    private static String qr(Bitmap picture) {
        final int w = picture.getWidth(), h = picture.getHeight();
        final int[] pixels = new int[w * h];
        picture.getPixels(pixels, 0, w, 0, 0, w, h);
        final LuminanceSource light = new RGBLuminanceSource(w, h, pixels);
        for (LuminanceSource source : new LuminanceSource[]{light, light.invert()}) {
            try {
                return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source)), Collections.singletonMap(DecodeHintType.TRY_HARDER, true)).getText();
            } catch (Exception ignore) {
            }
        }
        return null;
    }

    private static String text(Context context, Bitmap picture) {
        final TextRecognizer reader = new TextRecognizer.Builder(context).build();
        final StringBuilder all = new StringBuilder();
        try {
            final SparseArray<TextBlock> blocks = reader.detect(new Frame.Builder().setBitmap(picture).build());
            for (int i = 0; i < blocks.size(); i++) all.append(all.length() == 0 ? "" : "\n").append(blocks.valueAt(i).getValue());
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            reader.release();
        }
        return all.toString();
    }
}
