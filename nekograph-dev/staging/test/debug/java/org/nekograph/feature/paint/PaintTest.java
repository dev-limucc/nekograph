package org.nekograph.feature.paint;

import static org.telegram.messenger.LocaleController.getString;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.LinearLayout;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.VideoEditedInfo;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatAttachAlert;
import org.telegram.ui.Components.ChatAttachAlertPhotoLayout;
import org.telegram.ui.Components.Paint.Brush;
import org.telegram.ui.Components.Paint.RenderView;
import org.telegram.ui.Components.Paint.Views.LPhotoPaintView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.Size;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Shapes, photos as stickers and grounds of colours, down to the pixels that come out. A group that the user may write to is open. */
public final class PaintTest {

    private static final int RED = 0xffe02020, GREEN = 0xff20b040, BLUE = 0xff2050e0, NOTHING = 0;
    private static final int LINE = 5, CURVE = 6, OVAL = 7;
    private static final int OPENED_MS = 700, CLOSED_MS = 1200;

    private static String inGallery;

    private PaintTest() {
    }

    public static String run(int part) throws Exception {
        switch (part) {
            case 0:
                return rules();
            case 1:
                return shapes();
            case 2:
                return stickers();
            case 3:
                return colors();
            case 4:
                return panel();
            case 5:
                return sheet();
            default:
                return making();
        }
    }

    private static String rules() throws Exception {
        final List<Brush.Shape> all = Brush.Shape.SHAPES_LIST;
        final StringBuilder names = new StringBuilder();
        boolean inPlace = true;
        for (int i = 0; i < all.size(); i++) {
            inPlace &= all.get(i).getShapeShaderType() == i;
            if (i >= LINE) names.append(all.get(i).getShapeName()).append('|');
        }
        Check.same("eight shapes, the number of each is its place", "8 true", all.size() + " " + inPlace);
        Check.same("line, curve and oval are the last ones", getString(R.string.NekoPaintLine) + "|" + getString(R.string.NekoPaintCurve) + "|" + getString(R.string.NekoPaintOval) + "|", names);

        place("not turned", 0, 4, 0, 0);
        place("turned twice", 2, 4, 0, .25f);
        place("the slowest whole speed, a full round of 12 seconds", 0, 1, 12, 0);
        place("the usual speed after 1.5 seconds", 0, 4, 1.5f, .5f);
        place("turned six times, over the end of the round", 6, 4, 1.5f, .25f);
        points("[7, 7, 7, 7]", 7, 0, 0, 0);
        points("[7, 7, 8, 8]", 7, 8, 0, 0);
        points("[7, 8, 9, 10]", 7, 8, 9, 10);

        part("black", Color.BLACK, 16, 128, 128);
        part("white", Color.WHITE, 235, 128, 128);
        part("red", Color.RED, 82, 90, 240);
        part("green", Color.GREEN, 144, 54, 34);
        part("blue", Color.BLUE, 41, 240, 110);

        final MediaController.PhotoEntry photo = entry(1, new File("made_up.png"));
        becomes("a photo that is not marked", false, photo, null, false);
        photo.sticker = true;
        becomes("a marked photo", true, photo, null, false);
        becomes("sent as a file", false, photo, null, true);
        becomes("with something that moves on it", false, photo, new VideoEditedInfo(), false);
        photo.caption = "made up";
        becomes("with a text", false, photo, null, false);
        photo.caption = null;
        photo.ttl = 10;
        becomes("that deletes itself", false, photo, null, false);
        photo.ttl = 0;
        photo.isVideo = true;
        becomes("a video", false, photo, null, false);

        final File wide = picture("made_up_wide.png", 1000, 500, RED);
        made("marked", wide, null, 0, false, "true 512 x 256");
        made("with a text", wide, "made up", 0, false, "false 1000 x 500");
        made("that deletes itself", wide, null, 10, false, "false 1000 x 500");
        made("as a file", wide, null, 0, true, "false 1000 x 500");
        return new Proof("paint").run();
    }

    private static void place(String what, int turn, float speed, float seconds, float want) {
        final Gradient gradient = new Gradient();
        gradient.turn = turn;
        gradient.speed = speed;
        Check.same("where the colors are: " + what, want, gradient.after(seconds));
    }

    private static void points(String want, int... colors) {
        final Gradient gradient = new Gradient();
        System.arraycopy(colors, 0, gradient.colors, 0, colors.length);
        Check.same("the four points of " + Arrays.toString(colors), want, Arrays.toString(gradient.points()));
    }

    private static void part(String what, int color, int... want) {
        Check.same("a video frame: " + what, Arrays.toString(want), Arrays.toString(new int[]{VideoWriter.part(color, 0), VideoWriter.part(color, 1), VideoWriter.part(color, 2)}));
    }

    private static void becomes(String what, boolean want, MediaController.PhotoEntry photo, VideoEditedInfo moving, boolean asFile) {
        Check.same(what + (want ? " goes as a sticker" : " goes as it is"), want, StickerPhoto.becomes(Proof.chat(), photo, moving, asFile));
    }

    private static void made(String what, File picture, String text, int ttl, boolean asItIs, String want) {
        final SendMessagesHelper.SendingMediaInfo info = new SendMessagesHelper.SendingMediaInfo();
        info.path = picture.getPath();
        info.sticker = true;
        info.caption = text;
        info.ttl = ttl;
        StickerPhoto.make(new ArrayList<>(Collections.singletonList(info)), asItIs);
        final BitmapFactory.Options size = new BitmapFactory.Options();
        size.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(info.path, size);
        Check.same("the file of a photo, " + what, want, info.sticker + " " + size.outWidth + " x " + size.outHeight);
        if (info.sticker) new File(info.path).delete();
    }

    /** Draws the three shapes in the editor, on nothing, and sends that as an answer to a message. */
    private static String shapes() {
        final ChatActivity chat = Proof.chat();
        final MessageObject answered = chat.messages.get(0);
        final MessageObject[] sent = new MessageObject[1];
        final long[] before = new long[1];
        return new Proof("paint")
                .then(0, () -> {
                    chat.showFieldPanelForReply(answered);
                    Painting.start(chat, true);
                })
                .until(10_000, () -> render() != null && (boolean) SaveTest.field(render(), "firstDrawSent"))
                .then(300, () -> {
                    draw(LINE, RED);
                    draw(CURVE, GREEN);
                    draw(OVAL, BLUE);
                    final Size size = render().getPainting().getSize();
                    final float w = size.width, h = size.height, middle = w / 2, half = h / 2, side = Math.min(w, h);
                    final Bitmap drawn = render().getResultBitmap(false, false);
                    seen("the line goes down through the middle", drawn, RED, middle, half);
                    seen("it has no head as the arrow", drawn, NOTHING, middle - .03f * h, h / 3 + .06f * h);
                    seen("and ends after the third part", drawn, NOTHING, middle, .75f * h);
                    seen("the curve bends to the right", drawn, GREEN, middle + h / 12, half);
                    seen("the oval is round on the left and the right", drawn, BLUE, middle - side / 5, half, middle + side / 5, half);
                    seen("and flat above and below", drawn, BLUE, middle, half - .13f * side, middle, half + .13f * side);
                    seen("it has no corners", drawn, NOTHING, middle + .18f * side, half + .117f * side, middle - .18f * side, half - .117f * side);
                    before[0] = lastSaved();
                    final Method save = Painting.class.getDeclaredMethod("saveToGallery", Context.class, Bitmap.class);
                    save.setAccessible(true);
                    save.invoke(SaveTest.field(Painting.class, "open"), chat.getParentActivity(), drawn);
                })
                .until(6000, () -> lastSaved() > before[0])
                .then(0, () -> {
                    final long now = lastSaved();
                    Proof.that(now > before[0], "saved, it is in the gallery of the phone", "it is not");
                    if (now > before[0]) ApplicationLoader.applicationContext.getContentResolver().delete(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, now), null, null);
                })
                .until(8000, () -> SaveTest.field(PhotoViewer.getInstance(), "changeModeAnimation") == null)
                .then(300, () -> paint().doneButton.performClick())
                .until(8000, () -> (int) SaveTest.field(PhotoViewer.getInstance(), "currentEditMode") == PhotoViewer.EDIT_MODE_NONE)
                .then(800, () -> ((View) SaveTest.field(PhotoViewer.getInstance(), "pickerViewSendButton")).performClick())
                .until(6000, () -> Proof.screen().contains(getString(R.string.NekoPaintHere)))
                .then(200, () -> Proof.that(Proof.tap(getString(R.string.NekoPaintHere)), "after a drawing: here or into several chats", Proof.screen()))
                .until(10_000, () -> !waiting(chat).isEmpty())
                .then(300, () -> {
                    sent[0] = waiting(chat).isEmpty() ? null : waiting(chat).get(0);
                    Proof.that(sent[0] != null && sent[0].isSticker(), "it stands in the chat as a sticker", sent[0]);
                    if (sent[0] == null) return;
                    Proof.that(sent[0].messageOwner.reply_to != null && sent[0].messageOwner.reply_to.reply_to_msg_id == answered.getId(), "and answers the chosen message", sent[0].messageOwner.reply_to);
                    final Bitmap file = BitmapFactory.decodeFile(sent[0].messageOwner.attachPath);
                    Check.same("its longest side", 512, file == null ? "no file " + sent[0].messageOwner.attachPath : Math.max(file.getWidth(), file.getHeight()));
                    if (file == null) return;
                    seen("the ground of the file is see-through", file, NOTHING, 5, 5);
                    seen("the line is in it", file, RED, file.getWidth() / 2f, file.getHeight() / 2f);
                })
                .run();
    }

    /** The number of the newest picture in the folder that the gallery of the phone has of us, 0 without one. */
    private static long lastSaved() {
        try (Cursor c = ApplicationLoader.applicationContext.getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, new String[]{"_id"}, "relative_path LIKE '%/Telegram/'", null, "_id DESC")) {
            return c != null && c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    private static LPhotoPaintView paint() throws Exception {
        return (LPhotoPaintView) SaveTest.field(PhotoViewer.getInstance(), "photoPaintView");
    }

    private static RenderView render() throws Exception {
        return paint() == null ? null : (RenderView) SaveTest.field(paint(), "renderView");
    }

    /** The shape that was there before stays as it is. */
    private static void draw(int shape, int color) throws Exception {
        paint().onBrushSelected(Brush.Shape.SHAPES_LIST.get(shape));
        render().setColor(color);
    }

    /** places: x and y of each point that must have this colour. */
    private static void seen(String what, Bitmap in, int color, float... places) {
        final StringBuilder wrong = new StringBuilder();
        for (int i = 0; i < places.length; i += 2) {
            final int pixel = in.getPixel((int) places[i], (int) places[i + 1]);
            final boolean right = color == NOTHING ? Color.alpha(pixel) < 16 : Color.alpha(pixel) > 200 && apart(pixel, color) < 40;
            if (!right) wrong.append(Integer.toHexString(pixel)).append(" at ").append((int) places[i]).append(' ').append((int) places[i + 1]).append(' ');
        }
        Proof.that(wrong.length() == 0, what, wrong);
    }

    /** The mean difference of red, green and blue. */
    private static int apart(int a, int b) {
        return (Math.abs(Color.red(a) - Color.red(b)) + Math.abs(Color.green(a) - Color.green(b)) + Math.abs(Color.blue(a) - Color.blue(b))) / 3;
    }

    /** The button in the editor of a photo, and an album in which one photo is marked. */
    private static String stickers() throws Exception {
        final ChatActivity chat = Proof.chat();
        final PhotoViewer viewer = PhotoViewer.getInstance();
        final MediaController.PhotoEntry[] photos = new MediaController.PhotoEntry[4];
        final List<MessageObject> before = new ArrayList<>();
        for (int i = 0; i < photos.length; i++) photos[i] = entry(i + 1, picture("made_up_" + i + ".png", 1000, 500, i == 1 ? GREEN : RED));
        return new Proof("paint")
                .then(0, () -> {
                    viewer.setParentActivity(chat, chat.getResourceProvider());
                    viewer.openPhotoForSelect(new ArrayList<>(Collections.singletonList(photos[1])), 0, 0, false, new PhotoViewer.EmptyPhotoViewerProvider(), chat);
                })
                .then(OPENED_MS, () -> {
                    final LinearLayout tools = (LinearLayout) viewer.stickerItem.getParent();
                    Proof.that(viewer.stickerItem.isShown() && tools.indexOfChild(viewer.stickerItem) + 1 == tools.indexOfChild((View) SaveTest.field(viewer, "cropItem")), "a photo has the button in front of crop", viewer.stickerItem.getVisibility());
                    viewer.stickerItem.performClick();
                    Proof.that(photos[1].sticker && viewer.stickerItem.getColorFilter() != null, "a tap marks it", photos[1].sticker);
                    viewer.stickerItem.performClick();
                    Proof.that(!photos[1].sticker && viewer.stickerItem.getColorFilter() == null, "another one takes the mark away", photos[1].sticker);
                    viewer.stickerItem.performClick();
                    viewer.closePhoto(false, false);
                    open(chat);
                })
                .then(1500, () -> {
                    photos[2].sticker = true;
                    photos[2].caption = "made up words";
                    choose(chat, photos);
                    before.addAll(waiting(chat));
                    ((ChatAttachAlert.ChatAttachViewDelegate) SaveTest.field(chat.chatAttachAlert, "delegate")).didPressedButton(7, true, true, 0, 0, 0, false, false, 0);
                })
                .until(10_000, () -> waiting(chat).size() == before.size() + photos.length)
                .then(300, () -> {
                    final Set<Long> albums = new HashSet<>();
                    final StringBuilder words = new StringBuilder();
                    int stickers = 0;
                    for (MessageObject m : waiting(chat)) {
                        if (before.contains(m)) continue;
                        if (m.isSticker()) {
                            stickers++;
                            final Bitmap file = BitmapFactory.decodeFile(m.messageOwner.attachPath);
                            Check.same("the marked photo of the album goes on its own, as a small WebP", "0, 512 x 256, green", m.messageOwner.grouped_id + ", " + (file == null ? "no file" : file.getWidth() + " x " + file.getHeight() + ", " + (apart(file.getPixel(200, 100), GREEN) < 40 ? "green" : "another color")));
                        } else {
                            if (m.isPhoto()) albums.add(m.messageOwner.grouped_id);
                            words.append(m.messageOwner.message);
                        }
                    }
                    Proof.that(stickers == 1 && albums.size() == 1 && !albums.contains(0L), "the other three stay together", stickers + " stickers, albums " + albums);
                    Check.same("also the marked one with a text, because a sticker has none", "made up words", words);
                })
                .run();
    }

    /** A video and a picture of colours, and that nothing is left of them when they are not sent. */
    private static String colors() {
        final ChatActivity chat = Proof.chat();
        final PhotoViewer viewer = PhotoViewer.getInstance();
        final File file = new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), "made_up_colors.mp4");
        final Gradient gradient = new Gradient();
        System.arraycopy(Gradient.READY[1], 0, gradient.colors, 0, gradient.colors.length);
        gradient.shape = 2;
        gradient.seconds = 2;
        final VideoWriter writer = GradientVideo.writer(gradient);
        final Thread maker = new Thread(() -> writer.write(file, frame -> { }));
        final File[] left = new File[1];
        return new Proof("paint")
                .then(0, maker::start)
                .until(40_000, () -> !maker.isAlive())
                .then(0, () -> {
                    final MediaMetadataRetriever reader = new MediaMetadataRetriever();
                    reader.setDataSource(file.getPath());
                    final int length = Integer.parseInt(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
                    final Bitmap first = reader.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST), later = reader.getFrameAtTime(1_500_000, MediaMetadataRetriever.OPTION_CLOSEST);
                    reader.release();
                    file.delete();
                    final Bitmap still = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888);
                    gradient.draw(new Canvas(still), 640, 480);
                    Check.same("the video: 4:3", "640 x 480", first.getWidth() + " x " + first.getHeight());
                    Proof.that(Math.abs(length - 2000) < 150, "it lasts two seconds", length);
                    final int same = apart(first, still), moved = apart(later, still);
                    Proof.that(same < 20, "it begins with the colors that were chosen", same);
                    Proof.that(moved > same + 8, "then they move", moved + " after " + same);
                    GradientVideo.start(chat, gradient);
                })
                .until(40_000, viewer::isVisible)
                .then(OPENED_MS, () -> {
                    left[0] = shown();
                    Proof.that(left[0].length() > 0, "the video is shown before it is sent", left[0]);
                    Proof.that(canSend(), "the video can be sent", "no button");
                    Proof.that(!viewer.stickerItem.isShown(), "a video can not become a sticker", "the button is there");
                    viewer.closePhoto(false, false);
                })
                .then(CLOSED_MS, () -> {
                    Proof.that(!left[0].exists(), "not sent: its file is gone", left[0]);
                    gradient.seconds = 0;
                    gradient.shape = 1;
                    Painting.start(chat, gradient);
                })
                .until(10_000, viewer::isVisible)
                .then(OPENED_MS, () -> {
                    left[0] = shown();
                    final Bitmap picture = BitmapFactory.decodeFile(left[0].getPath());
                    final Bitmap still = Bitmap.createBitmap(960, 1280, Bitmap.Config.ARGB_8888);
                    gradient.draw(new Canvas(still), 960, 1280);
                    Check.same("the picture: 3:4 with these colors", "960 x 1280, 0 apart", picture == null ? "no picture" : picture.getWidth() + " x " + picture.getHeight() + ", " + apart(picture, still) + " apart");
                    Proof.that(canSend(), "the picture can be sent", "no button");
                    Proof.that(viewer.stickerItem.isShown(), "it can become a sticker", "no button");
                    viewer.closePhoto(false, false);
                })
                .then(CLOSED_MS, () -> Proof.that(!left[0].exists(), "not sent: its file is gone as well", left[0]))
                .run();
    }

    private static boolean canSend() throws Exception {
        return ((View) SaveTest.field(PhotoViewer.getInstance(), "pickerViewSendButton")).isShown();
    }

    /** What the viewer shows. */
    private static File shown() throws Exception {
        final List<?> all = (List<?>) SaveTest.field(PhotoViewer.getInstance(), "imagesArrLocals");
        return new File(((MediaController.PhotoEntry) all.get(0)).path);
    }

    /** The mean difference at 64 places. */
    private static int apart(Bitmap a, Bitmap b) {
        int sum = 0;
        for (int i = 0; i < 64; i++) sum += apart(at(a, i), at(b, i));
        return sum / 64;
    }

    private static int at(Bitmap in, int place) {
        return in.getPixel((2 * (place % 8) + 1) * in.getWidth() / 16, (2 * (place / 8) + 1) * in.getHeight() / 16);
    }

    /** The gallery of the panel; it stays open for a picture. */
    private static String panel() {
        final ChatActivity chat = Proof.chat();
        return new Proof("paint")
                .then(0, () -> {
                    // a phone without any picture has no gallery
                    final Bitmap picture = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888);
                    picture.eraseColor(GREEN);
                    inGallery = MediaStore.Images.Media.insertImage(ApplicationLoader.applicationContext.getContentResolver(), picture, "made_up", null);
                    open(chat);
                })
                .until(10_000, () -> cell(chat.chatAttachAlert.getPhotoLayout().gridView) != null)
                .then(800, () -> {
                    final RecyclerListView grid = chat.chatAttachAlert.getPhotoLayout().gridView;
                    final GradientCell cell = cell(grid);
                    Proof.that(cell != null && grid.getChildAdapterPosition(cell) == 1, "Select color is the second cell, behind the camera", cell == null ? "no cell" : grid.getChildAdapterPosition(cell));
                })
                .run();
    }

    /** The panel is open: a tap on the cell. The sheet stays open for a picture. */
    private static String sheet() {
        final ChatActivity chat = Proof.chat();
        return new Proof("paint")
                .then(0, () -> {
                    final RecyclerListView grid = chat.chatAttachAlert.getPhotoLayout().gridView;
                    final View cell = cell(grid);
                    grid.clickItem(cell, grid.getChildAdapterPosition(cell));
                })
                .until(3000, () -> !chat.chatAttachAlert.isShowing())
                .then(0, () -> {
                    Proof.that(!chat.chatAttachAlert.isShowing(), "a tap closes the panel", "it is open");
                    Proof.that(button(newest()) != null && Check.find(newest(), getString(R.string.NekoPaintTurn)) != null, "and opens the sheet of colors", Check.texts(newest()));
                })
                .run();
    }

    /** The sheet is open: its button. */
    private static String making() {
        final PhotoViewer viewer = PhotoViewer.getInstance();
        return new Proof("paint")
                .then(0, () -> button(newest()).performClick())
                .until(10_000, viewer::isVisible)
                .then(OPENED_MS, () -> {
                    final Bitmap picture = BitmapFactory.decodeFile(shown().getPath());
                    Check.same("the button makes a square picture and shows it", "1280 x 1280", picture == null ? "no picture" : picture.getWidth() + " x " + picture.getHeight());
                    viewer.closePhoto(false, false);
                    if (inGallery != null) ApplicationLoader.applicationContext.getContentResolver().delete(Uri.parse(inGallery), null, null);
                })
                .run();
    }

    private static void open(ChatActivity chat) throws Exception {
        ((View) SaveTest.field(chat.getChatActivityEnterView(), "attachButton")).performClick();
    }

    private static void choose(ChatActivity chat, MediaController.PhotoEntry... chosen) {
        ChatAttachAlertPhotoLayout.selectedPhotos.clear();
        ChatAttachAlertPhotoLayout.selectedPhotosOrder.clear();
        for (MediaController.PhotoEntry one : chosen) {
            ChatAttachAlertPhotoLayout.selectedPhotos.put(one.imageId, one);
            ChatAttachAlertPhotoLayout.selectedPhotosOrder.add(one.imageId);
        }
        chat.chatAttachAlert.getPhotoLayout().onSelectedItemsCountChanged(chosen.length);
    }

    /** What waits to be sent in this chat, the newest first. */
    private static List<MessageObject> waiting(ChatActivity chat) {
        final List<MessageObject> all = new ArrayList<>();
        for (MessageObject m : chat.messages) if (m.getId() < 0) all.add(m);
        return all;
    }

    private static GradientCell cell(RecyclerListView grid) {
        for (int i = 0; i < grid.getChildCount(); i++) if (grid.getChildAt(i) instanceof GradientCell) return (GradientCell) grid.getChildAt(i);
        return null;
    }

    private static View newest() {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        return windows.get(windows.size() - 1);
    }

    private static View button(View in) {
        if (in instanceof ButtonWithCounterView) return in;
        for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) {
            final View found = button(((ViewGroup) in).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    private static MediaController.PhotoEntry entry(int id, File file) {
        return new MediaController.PhotoEntry(0, id, 0, file.getPath(), 0, false, 1000, 500, file.length());
    }

    private static File picture(String name, int width, int height, int color) throws Exception {
        final File file = new File(ApplicationLoader.applicationContext.getExternalFilesDir(null), name);
        final Bitmap picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        picture.eraseColor(color);
        try (FileOutputStream out = new FileOutputStream(file)) {
            picture.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return file;
    }
}
