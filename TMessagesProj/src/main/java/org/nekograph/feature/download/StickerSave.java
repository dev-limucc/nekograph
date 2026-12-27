package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.text.TextUtils;

import org.nekograph.design.Choices;
import org.nekograph.design.Notes;
import org.nekograph.design.Progress;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory.FileType;
import org.telegram.ui.Components.RLottieNative;
import org.telegram.ui.LaunchActivity;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

/** Stickers and emojis as files in Download: a single one, or a whole set in a folder of its own. */
public final class StickerSave {

    /** OWN: as Telegram has sent it. */
    private enum Format { OWN, PNG, JPEG, GIF }

    /** In the menu of a set. */
    private static final int FILES = 10, GIFS = 11;
    /** How large a GIF is, and how many pictures it has in a second. */
    private static final int SIDE = 512, SPEED = 30;
    /** The answer of Telegram's drawing when it has no time. */
    private static final int BUSY = -5;

    private final BaseFragment page;
    private final int account;
    /** "" for a single sticker */
    private final String folder;
    private final Format format;
    /** By the name without the ending. */
    private final Map<String, MediaFile> files;
    private final List<MediaFile> missing = new ArrayList<>();
    /** null when it is done in a moment */
    private final Progress progress;
    private boolean loading;
    private volatile boolean stopped;

    private StickerSave(BaseFragment page, int account, String folder, Format format, Map<String, MediaFile> files) {
        this.page = page;
        this.account = account;
        this.folder = folder;
        this.format = format;
        this.files = files;
        progress = isSet() || format == Format.GIF ? new Progress(page, this::stop) : null;
    }

    private boolean isSet() {
        return !folder.isEmpty();
    }

    private static boolean isMoving(TLRPC.Document sticker) {
        return MessageObject.isAnimatedStickerDocument(sticker, true);
    }

    private static boolean isStill(TLRPC.Document sticker) {
        return !isMoving(sticker) && !MessageObject.isVideoStickerDocument(sticker);
    }

    public static boolean can(MessageObject m) {
        final TLRPC.MessageMedia media = m == null || m.messageOwner == null ? null : MessageObject.getMedia(m);
        return media != null && media.document instanceof TLRPC.TL_document && (m.isSticker() || m.isAnimatedSticker()) && !m.isDice();
    }

    public static void save(MessageObject m) {
        save(m.currentAccount, MessageObject.getMedia(m).document, m);
    }

    /** Asks what kind of file it becomes; what is a video stays one. @param source what it belongs to, a message or a set */
    public static void save(int account, TLRPC.Document sticker, Object source) {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page == null) return;
        if (MessageObject.isVideoStickerDocument(sticker)) {
            saveOwn(account, sticker, source);
            return;
        }
        final Choices kinds = new Choices().add(isMoving(sticker) ? "TGS" : "WEBP", () -> saveOwn(account, sticker, source));
        if (isMoving(sticker)) kinds.add("GIF", () -> one(page, account, sticker, source, Format.GIF));
        else kinds.add("PNG", () -> one(page, account, sticker, source, Format.PNG)).add("JPEG", () -> one(page, account, sticker, source, Format.JPEG));
        kinds.over(page, getString(R.string.SaveToDownloads));
    }

    /** As Telegram has sent it, without a question. */
    public static void saveOwn(int account, TLRPC.Document sticker, Object source) {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page != null) one(page, account, sticker, source, Format.OWN);
    }

    private static void one(BaseFragment page, int account, TLRPC.Document sticker, Object source, Format format) {
        final Map<String, MediaFile> files = new LinkedHashMap<>();
        files.put((MessageObject.isAnimatedEmoji(sticker) ? "emoji_" : "sticker_") + sticker.id, MediaFile.of(account, sticker, source != null ? source : MessageObject.getInputStickerSet(sticker)));
        new StickerSave(page, account, "", format, files).start();
    }

    /** For the sheet of a set. */
    public static void addItems(ActionBarMenuItem menu) {
        menu.addSubItem(FILES, R.drawable.msg_download, getString(R.string.NekoStickersSave));
        menu.addSubItem(GIFS, R.drawable.msg_gif, getString(R.string.NekoStickersGif));
    }

    /** Before the menu opens: only what moves can be a GIF. */
    public static void showItems(ActionBarMenuItem menu, TLRPC.TL_messages_stickerSet set) {
        boolean moving = false;
        if (set != null) for (TLRPC.Document sticker : set.documents) moving |= isMoving(sticker);
        if (set == null || set.documents.isEmpty()) menu.hideSubItem(FILES);
        else menu.showSubItem(FILES);
        if (moving) menu.showSubItem(GIFS);
        else menu.hideSubItem(GIFS);
    }

    /** @return whether it was one of ours */
    public static boolean click(int id, int account, TLRPC.TL_messages_stickerSet set) {
        if (id != FILES && id != GIFS) return false;
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page == null || set == null || set.set == null) return true;
        final String folder = TextUtils.isEmpty(set.set.short_name) ? String.valueOf(set.set.id) : FileLoader.fixFileName(set.set.short_name);
        final Map<String, MediaFile> files = new LinkedHashMap<>();
        boolean still = false;
        for (int i = 0; i < set.documents.size(); i++) {
            final TLRPC.Document sticker = set.documents.get(i);
            if (!(sticker instanceof TLRPC.TL_document) || id == GIFS && !isMoving(sticker)) continue;
            still |= isStill(sticker);
            files.put(folder + String.format(Locale.US, "_%03d", i + 1), MediaFile.of(account, sticker, set));
        }
        if (id == GIFS) new StickerSave(page, account, folder, Format.GIF, files).start();
        else if (!still) new StickerSave(page, account, folder, Format.OWN, files).start();
        else new Choices().text(getString(R.string.NekoStickersFormat))
                .add("WEBP", () -> new StickerSave(page, account, folder, Format.OWN, files).start())
                .add("PNG", () -> new StickerSave(page, account, folder, Format.PNG, files).start())
                .add("JPEG", () -> new StickerSave(page, account, folder, Format.JPEG, files).start())
                .over(page, getString(R.string.NekoStickersSave));
        return true;
    }

    private void start() {
        FileSave.whenAllowed(() -> MediaFile.disk.postRunnable(() -> {
            for (MediaFile file : files.values()) if (file.file() == null) missing.add(file);
            AndroidUtilities.runOnUIThread(this::ask);
        }));
    }

    /** Of a set the user can save what is here already. */
    private void ask() {
        if (missing.isEmpty() || !isSet()) {
            load();
            return;
        }
        if (page.getParentActivity() == null) return;
        final int here = files.size() - missing.size();
        final AlertDialog.Builder question = new AlertDialog.Builder(page.getParentActivity(), page.getResourceProvider())
                .setTitle(getString(format == Format.GIF ? R.string.NekoStickersGif : R.string.NekoStickersSave))
                .setMessage(formatString(R.string.NekoStickersMissing, files.size(), here))
                .setNegativeButton(getString(R.string.Cancel), null);
        if (here == 0) {
            question.setPositiveButton(getString(R.string.NekoStickersLoadAll), (d, w) -> load());
        } else {
            question.setNeutralButton(getString(R.string.NekoStickersLoadAll), (d, w) -> load());
            question.setPositiveButton(getString(R.string.Save), (d, w) -> {
                files.values().removeAll(missing);
                missing.clear();
                load();
            });
        }
        question.show();
    }

    /** What is missing first, then everything is written. */
    private void load() {
        if (progress == null && !missing.isEmpty()) Notes.HERE.loading(R.string.NekoSaveLoading);
        loading = true;
        count();
        FileWait.load(account, missing, FileLoader.PRIORITY_HIGH, () -> {
            loading = false;
            if (!stopped) new Thread(this::write, "nekoStickers").start();
        });
    }

    private void count() {
        if (!loading || progress == null || missing.isEmpty()) return;
        int here = files.size() - missing.size();
        for (MediaFile file : missing) if (file.loaded != null) here++;
        progress.say(isSet() ? formatString(R.string.NekoStickersLoading, here, files.size()) : getString(R.string.Loading), here, files.size());
        AndroidUtilities.runOnUIThread(this::count, 300);
    }

    private void stop() {
        stopped = true;
        for (MediaFile file : missing) FileWait.stop(account, file.name);
    }

    private void write() {
        int number = 0, saved = 0;
        for (Map.Entry<String, MediaFile> file : files.entrySet()) {
            if (stopped) return;
            tell(number, 0);
            if (write(file.getKey(), file.getValue(), number++) != null) saved++;
        }
        final int count = saved;
        AndroidUtilities.runOnUIThread(() -> end(count));
    }

    /** @param part of this one, in percent */
    private void tell(int number, int part) {
        if (progress == null) return;
        AndroidUtilities.runOnUIThread(() -> progress.say(isSet() ? formatString(R.string.NekoStickersSaving, number + 1, files.size()) : getString(R.string.NekoSaveBig), number * 100 + part, files.size() * 100));
    }

    private void end(int saved) {
        if (progress != null) progress.hide();
        if (stopped) return;
        final int all = files.size();
        if (saved < all) Notes.HERE.bad(all == 1 ? getString(R.string.NekoSaveFailed) : formatString(R.string.NekoSaveSome, all - saved, all));
        else if (isSet()) Notes.HERE.good(formatString(R.string.NekoStickersSaved, saved, "Download/Telegram/" + folder));
        else Notes.HERE.saved(FileType.UNKNOWN, 1);
    }

    private Uri write(String name, MediaFile file, int number) {
        final File from = file.file();
        if (from == null) return null;
        if (format == Format.GIF) return FileSave.make(folder, name + ".gif", out -> draw(from, out, number));
        if (isMoving(file.document)) return FileSave.make(folder, name + ".tgs", out -> pack(from, out));
        if (format == Format.OWN || !isStill(file.document)) return FileSave.make(folder, name + "." + FileSave.extension(file, file.document.mime_type), out -> {
            try (InputStream in = new FileInputStream(from)) {
                FileSave.copy(in, out);
            }
        });
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inMutable = true;
        final Bitmap picture = BitmapFactory.decodeFile(from.getPath(), options);
        if (picture == null) return null;
        final boolean jpeg = format == Format.JPEG;
        // a JPEG has nothing to see through
        if (jpeg) new Canvas(picture).drawColor(Color.WHITE, PorterDuff.Mode.DST_OVER);
        final Uri saved = FileSave.make(folder, name + (jpeg ? ".jpg" : ".png"), out -> picture.compress(jpeg ? Bitmap.CompressFormat.JPEG : Bitmap.CompressFormat.PNG, 95, out));
        picture.recycle();
        return saved;
    }

    /** Telegram unpacks a moving sticker when it is loaded; other programs know only the packed one. */
    private static void pack(File from, OutputStream out) throws Exception {
        try (BufferedInputStream in = new BufferedInputStream(new FileInputStream(from))) {
            in.mark(2);
            final boolean packed = in.read() == 0x1F && in.read() == 0x8B;
            in.reset();
            if (packed) {
                FileSave.copy(in, out);
                return;
            }
            final GZIPOutputStream pack = new GZIPOutputStream(out);
            FileSave.copy(in, pack);
            pack.finish();
        }
    }

    /** Draws a moving sticker picture by picture. */
    private void draw(File from, OutputStream to, int number) throws Exception {
        final RLottieNative drawing = RLottieNative.createFromFile(from.getPath());
        if (drawing == null) throw new IOException("not a sticker");
        final Bitmap picture = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888);
        try {
            final OutputStream out = new BufferedOutputStream(to, 1 << 16);
            final GifWriter gif = new GifWriter(out, SIDE, SIDE);
            final int[] pixels = new int[SIDE * SIDE];
            final int all = drawing.getFrameCount(), step = Math.max(1, drawing.getFps() / SPEED);
            final float time = 100f * step / Math.max(1, drawing.getFps());
            for (int i = 0; i * step < all; i++) {
                if (stopped) throw new InterruptedIOException();
                if (!drawOne(drawing, i * step, picture)) throw new IOException("cannot be drawn");
                picture.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE);
                gif.add(pixels, Math.round((i + 1) * time) - Math.round(i * time));
                tell(number, i * step * 100 / all);
            }
            gif.end();
            out.flush();
        } finally {
            drawing.recycle();
            picture.recycle();
        }
    }

    private static boolean drawOne(RLottieNative drawing, int number, Bitmap picture) throws InterruptedException {
        int drawn = BUSY;
        for (int i = 0; i < 200 && (drawn = drawing.getFrame(number, picture, true)) == BUSY; i++) Thread.sleep(5);
        return drawn >= 0;
    }
}
