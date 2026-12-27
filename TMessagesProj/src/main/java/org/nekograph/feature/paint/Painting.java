package org.nekograph.feature.paint;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.nekograph.core.Setting;
import org.nekograph.design.Press;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.select.ChatPickActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Paint.ColorPickerBottomSheet;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.Stories.DarkThemeResourceProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** An empty picture or one of colours in Telegram's own editor; it goes out as a photo or a sticker. */
public final class Painting extends PhotoViewer.EmptyPhotoViewerProvider {

    public static final Setting button = Setting.toggle("painting", R.string.NekoPaint, true).info(R.string.NekoPaintInfo);
    public static final Setting several = Setting.toggle("painting_several", R.string.NekoPaintSeveralRow, true).info(R.string.NekoPaintSeveralInfo).when(button::on);

    static final int[][] SHAPES = {{1280, 1280}, {960, 1280}, {1280, 960}};

    /** How the viewer shows one new picture, as from the camera: with its tools and without a tick. */
    static final int ONE_PICTURE = 2;

    private static Painting open;

    private final ChatActivity chat;
    /** Opens as soon as this one is closed. */
    private Painting next;
    private final MediaController.PhotoEntry entry;
    /** Place in SHAPES. */
    private final int shape;
    private final int width, height;
    private int color;
    private Gradient gradient;
    /** Made in the gallery of the panel: a photo like one of the camera, that can be painted on. */
    private final boolean made;
    private boolean sent;

    private Painting(ChatActivity chat, int shape, int color, boolean sticker, boolean made) {
        this.chat = chat;
        this.shape = shape;
        this.color = color;
        this.made = made;
        width = SHAPES[shape][0];
        height = SHAPES[shape][1];
        final File file = AndroidUtilities.generatePicturePath(!made || chat.isSecretChat(), "png");
        entry = new MediaController.PhotoEntry(0, 0, 0, file.getAbsolutePath(), 0, false, width, height, file.length());
        entry.sticker = sticker;
    }

    /** sticker: starts with a see-through picture that goes out as a sticker. */
    public static void start(ChatActivity chat, boolean sticker) {
        show(new Painting(chat, 0, sticker ? Color.TRANSPARENT : Color.WHITE, sticker, false), true);
    }

    static void start(ChatActivity chat, Gradient gradient) {
        final Painting painting = new Painting(chat, gradient.shape, Color.WHITE, false, true);
        painting.gradient = gradient;
        show(painting, false);
    }

    private static void show(Painting painting, boolean brush) {
        Utilities.globalQueue.postRunnable(() -> {
            final Bitmap ground = painting.ground();
            if (save(ground, painting.entry.path)) AndroidUtilities.runOnUIThread(() -> painting.enter(ground, brush));
        });
    }

    private void enter(Bitmap ground, boolean brush) {
        if (chat.getParentActivity() == null) return;
        final PhotoViewer viewer = PhotoViewer.getInstance();
        viewer.setParentActivity(chat, chat.getResourceProvider());
        final ArrayList<Object> pictures = new ArrayList<>(Collections.singletonList(entry));
        if (!viewer.openPhotoForSelect(pictures, 0, brush ? PhotoViewer.SELECT_TYPE_NO_SELECT : ONE_PICTURE, false, this, chat)) return;
        open = this;
        viewer.setPaintingGround(ground);
        if (brush) AndroidUtilities.runOnUIThread(() -> viewer.switchToEditMode(PhotoViewer.EDIT_MODE_PAINT), 250);
    }

    private Bitmap ground() {
        return withGround(null);
    }

    private Bitmap withGround(Bitmap drawn) {
        final Bitmap picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(picture);
        canvas.drawColor(color);
        if (gradient != null) gradient.draw(canvas, width, height);
        if (drawn != null) canvas.drawBitmap(drawn, null, new RectF(0, 0, width, height), new Paint(Paint.FILTER_BITMAP_FLAG));
        return picture;
    }

    private static boolean save(Bitmap picture, String path) {
        try (FileOutputStream out = new FileOutputStream(path)) {
            return picture.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    /** The button in front of the paper clip; holding it starts a sticker. */
    public static View addButton(LinearLayout bar, BaseFragment page, boolean story) {
        if (story || !button.on() || !(page instanceof ChatActivity)) return null;
        final ChatActivity chat = (ChatActivity) page;
        if (chat.getCurrentChat() != null && !ChatObject.canSendPhoto(chat.getCurrentChat())) return null;
        final ImageView view = new ImageView(bar.getContext());
        view.setImageResource(R.drawable.neko_paint);
        ThemeBind.colorFilter(view, Theme.key_glass_defaultIcon, chat.getResourceProvider(), PorterDuff.Mode.MULTIPLY);
        view.setScaleType(ImageView.ScaleType.CENTER);
        view.setContentDescription(getString(R.string.NekoPaint));
        Press.icon(view, chat.getResourceProvider());
        view.setOnClickListener(v -> start(chat, false));
        view.setOnLongClickListener(v -> {
            start(chat, StickerPhoto.isAllowed(chat));
            return true;
        });
        bar.addView(view, LayoutHelper.createLinear(44, 44));
        return view;
    }

    public static boolean isEmpty() {
        return open != null && !open.made && open.entry.paintPath == null;
    }

    /** The four buttons between "undo" and "clear all" in the editor. */
    public static View addTools(FrameLayout header, Supplier<Bitmap> drawn) {
        final Painting painting = open;
        if (painting == null) return null;
        final Context context = header.getContext();
        final LinearLayout row = new LinearLayout(context);
        final ViewGroup root = (ViewGroup) header.getParent();
        painting.tool(row, R.drawable.media_crop, R.string.NekoPaintShape, v -> ItemOptions.makeOptions(root, dark(), v)
                .add(0, nameOf(0), () -> painting.reshape(0))
                .add(0, nameOf(1), () -> painting.reshape(1))
                .add(0, nameOf(2), () -> painting.reshape(2)).setDrawScrim(false).show());
        painting.tool(row, R.drawable.msg_palette, R.string.NekoPaintGround, v -> ItemOptions.makeOptions(root, dark(), v)
                .add(0, getString(R.string.NekoPaintColor), () -> painting.pickColor(context))
                .add(0, getString(R.string.NekoPaintGradient), painting::pickGradient)
                .add(0, getString(R.string.NekoPaintClear), () -> painting.setGround(Color.TRANSPARENT, null)).setDrawScrim(false).show());
        if (StickerPhoto.isAllowed(painting.chat)) {
            final ImageView kind = painting.tool(row, R.drawable.msg_sticker, R.string.NekoPaintSticker, null);
            painting.markSticker(kind);
            kind.setOnClickListener(v -> {
                PhotoViewer.getInstance().stickerItem.turn();
                painting.markSticker(kind);
            });
        }
        painting.tool(row, R.drawable.msg_download, R.string.Save, v -> new AlertDialog.Builder(context, dark()).setTitle(getString(R.string.NekoPaint))
                .setMessage(getString(R.string.NekoPaintSaveAsk)).setPositiveButton(getString(R.string.Save), (d, w) -> painting.saveToGallery(context, drawn.get()))
                .setNegativeButton(getString(R.string.Cancel), null).show());
        header.addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 32, Gravity.CENTER_HORIZONTAL));
        return row;
    }

    /** The editor is dark in every theme. */
    private static Theme.ResourcesProvider dark() {
        return new DarkThemeResourceProvider();
    }

    static String nameOf(int shape) {
        return shape == 0 ? getString(R.string.NekoPaintSquare) : shape == 1 ? "3:4" : "4:3";
    }

    private ImageView tool(LinearLayout row, int icon, int name, View.OnClickListener click) {
        final ImageView view = new ImageView(row.getContext());
        view.setImageResource(icon);
        view.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
        view.setScaleType(ImageView.ScaleType.CENTER);
        view.setContentDescription(getString(name));
        view.setBackground(Theme.createSelectorDrawable(Theme.ACTION_BAR_WHITE_SELECTOR_COLOR));
        view.setOnClickListener(click);
        row.addView(view, LayoutHelper.createLinear(32, 32, 2.7f, 0, 2.7f, 0));
        return view;
    }

    private void markSticker(ImageView view) {
        view.setColorFilter(new PorterDuffColorFilter(entry.sticker ? Theme.getColor(Theme.key_chat_editMediaButton) : Color.WHITE, PorterDuff.Mode.SRC_IN));
    }

    private void reshape(int to) {
        next = new Painting(chat, to, color, entry.sticker, made);
        next.gradient = gradient;
        PhotoViewer.getInstance().closePhoto(false, true);
    }

    private void pickColor(Context context) {
        final int from = color;
        new ColorPickerBottomSheet(context, dark()).setColor(from).setColorListener(picked -> {
            // closing it without a choice tells the colour it was opened with
            if (gradient == null || picked != from) setGround(picked, null);
        }).show();
    }

    private void pickGradient() {
        final Gradient start = gradient != null ? gradient : new Gradient();
        start.shape = shape;
        new GradientSheet(chat, start, true, dark(), chosen -> setGround(Color.WHITE, chosen)).show();
    }

    private void setGround(int color, Gradient gradient) {
        this.color = color;
        this.gradient = gradient;
        final Bitmap ground = ground();
        PhotoViewer.getInstance().setPaintingGround(ground);
        Utilities.globalQueue.postRunnable(() -> save(ground, entry.path));
    }

    private void saveToGallery(Context context, Bitmap drawn) {
        final File file = AndroidUtilities.generatePicturePath(true, "png");
        if (file == null) return;
        FileSave.whenAllowed(() -> Utilities.globalQueue.postRunnable(() -> {
            final boolean saved = save(withGround(drawn), file.getAbsolutePath()) && FileSave.save(0, file, file.getName()) != null;
            file.delete();
            AndroidUtilities.runOnUIThread(() -> Toast.makeText(context, saved ? LocaleController.formatString(R.string.NekoPaintSaved, file.getName()) : getString(R.string.NekoSaveFailed), Toast.LENGTH_SHORT).show());
        }));
    }

    @Override
    public void sendButtonPressed(int index, VideoEditedInfo info, boolean notify, int date, int repeat, boolean asFile) {
        sent = true;
        if (made && !chat.isSecretChat()) AndroidUtilities.addMediaToGallery(entry.path);
        final boolean sticker = StickerPhoto.becomes(chat, entry, info, asFile), clear = gradient == null && Color.alpha(color) < 255;
        if (!sticker && !(asFile && clear)) {
            send(info, notify, date, repeat, asFile);
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            final String picture = clear ? clearPicture() : entry.imagePath != null ? entry.imagePath : entry.path;
            final String file = sticker && picture != null ? StickerPhoto.file(picture) : picture;
            AndroidUtilities.runOnUIThread(() -> {
                if (file != null) entry.imagePath = file;
                send(info, notify, date, repeat, asFile);
            });
        });
    }

    /** The editor saves a see-through ground as black, so the strokes are put on it once more, cut as they are. */
    private String clearPicture() {
        final String path = entry.croppedPaintPath != null ? entry.croppedPaintPath : entry.fullPaintPath;
        final Bitmap strokes = path == null ? null : BitmapFactory.decodeFile(path);
        if (strokes == null) return entry.path;
        final Bitmap picture = Bitmap.createBitmap(strokes.getWidth(), strokes.getHeight(), Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(picture);
        canvas.drawColor(color);
        canvas.drawBitmap(strokes, 0, 0, null);
        final String file = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), new File(entry.path).getName()).getAbsolutePath();
        return save(picture, file) ? file : null;
    }

    private void send(VideoEditedInfo info, boolean notify, int date, int repeat, boolean asFile) {
        if (made || !several.on() || chat.getParentActivity() == null) {
            chat.sendMedia(entry, info, notify, date, repeat, asFile, 0);
            return;
        }
        new AlertDialog.Builder(chat.getParentActivity(), chat.getResourceProvider())
                .setItems(new CharSequence[]{getString(R.string.NekoPaintHere), getString(R.string.NekoPaintSeveral)}, (d, which) -> {
                    if (which == 0) chat.sendMedia(entry, info, notify, date, repeat, asFile, 0);
                    else sendMany(info, notify, date, repeat, asFile);
                }).setOnCancelListener(d -> again()).show();
    }

    /** Nobody was chosen: the finished picture comes back. */
    private void again() {
        sent = false;
        enter(ground(), false);
    }

    private void sendMany(VideoEditedInfo info, boolean notify, int date, int repeat, boolean asFile) {
        final List<Long> chats = new ArrayList<>();
        for (TLRPC.Dialog d : MessagesController.getInstance(chat.getCurrentAccount()).dialogsForward) {
            // nothing can be planned for a secret chat: it would go at once
            if ((entry.ttl == 0 || takesTimer(d.id)) && (date == 0 || !DialogObject.isEncryptedDialog(d.id))) chats.add(d.id);
        }
        chat.presentFragment(new ChatPickActivity(getString(R.string.NekoPaintSeveral), chats, picked -> {
            for (long to : picked) {
                SendMessagesHelper.prepareSendingPhoto(chat.getAccountInstance(), entry.imagePath != null ? entry.imagePath : entry.path, entry.thumbPath, null, to, null, null, null, null, entry.entities, entry.stickers, null, entry.ttl, null, info, notify, date, repeat, 0, asFile, entry.caption, null, 0, 0, 0, null);
            }
        }).orElse(this::again));
    }

    /** A picture that disappears can only go to a person, as in the editor. */
    private boolean takesTimer(long to) {
        final TLRPC.User user = MessagesController.getInstance(chat.getCurrentAccount()).getUser(to);
        return user != null && !user.bot && !UserObject.isUserSelf(user);
    }

    @Override
    public void onClose() {
        if (open == this) open = null;
        if (!sent) Utilities.globalQueue.postRunnable(new File(entry.path)::delete);
        if (next != null) AndroidUtilities.runOnUIThread(() -> show(next, true));
    }

    @Override
    public boolean canCaptureMorePhotos() {
        return false;
    }
}
