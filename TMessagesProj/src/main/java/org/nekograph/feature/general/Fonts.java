package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.text.SpannableString;
import android.text.TextPaint;

import org.nekograph.core.Restart;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.feature.download.MediaFile;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.TypefaceSpan;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The four fonts of the app and the one of the photo editor. */
public final class Fonts {

    /** What a setting can hold besides the name of a file that the user gave: this, or the path of a font of the phone. */
    static final String TELEGRAM = "", FROM_NORMAL = "=", DEVICE = "*", PHONE = "/system/fonts/";

    public static final Setting normal = font("font_normal", R.string.NekoFontNormal, TELEGRAM);
    public static final Setting bold = font("font_bold", R.string.NekoFontBold, FROM_NORMAL);
    public static final Setting italic = font("font_italic", R.string.NekoFontItalic, FROM_NORMAL);
    public static final Setting mono = font("font_mono", R.string.NekoFontMono, TELEGRAM);
    public static final Setting painting = font("font_painting", R.string.NekoFontPainting, TELEGRAM);
    public static final Setting emoji = font("font_emoji", R.string.NekoFontEmoji, TELEGRAM).info(R.string.NekoFontEmojiInfo);

    private static final int EMOJI_SIZE = 72, FROM_NORMAL_BIT = 2;
    private static TextPaint emojiPaint;

    private static Typeface plain;

    private Fonts() {
    }

    private static Setting font(String key, int title, String def) {
        final Setting font = Setting.text(key, title, def).named(Fonts::name).restart().keywords("font typeface letters");
        return font.page(page -> page.presentFragment(new FontsPage(font)));
    }

    static String name(String value) {
        if (value.equals(TELEGRAM)) return getString(R.string.Default);
        if (value.equals(DEVICE)) return getString(R.string.NekoFontPhone);
        return value.equals(FROM_NORMAL) ? getString(R.string.NekoFontFromNormal) : new File(value).getName().replaceFirst("\\.[^.]*$", "");
    }

    /** Null keeps Telegram's font. asset is the name of the font in the app. */
    public static Typeface replacing(String asset) {
        switch (asset) {
            case AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM:
            case AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD:
                return styled(bold, Typeface.BOLD);
            case "fonts/ritalic.ttf":
                return styled(italic, Typeface.ITALIC);
            case AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC:
                return styled(italic, Typeface.BOLD_ITALIC);
            case AndroidUtilities.TYPEFACE_ROBOTO_MONO:
                return load(mono);
            default:
                return null;
        }
    }

    public static Typeface forPainting() {
        final Typeface own = load(painting);
        return own == null ? AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM) : own;
    }

    /** Drawn with the chosen emoji font; null when Telegram's picture stays. Runs on the queue that loads the pictures. */
    public static Bitmap emoji(String code) {
        if (emojiPaint == null) {
            emojiPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            emojiPaint.setTypeface(load(emoji));
        }
        if (emojiPaint.getTypeface() == null || !emojiPaint.hasGlyph(code)) return null;
        final Rect bounds = new Rect();
        emojiPaint.setTextSize(EMOJI_SIZE);
        emojiPaint.getTextBounds(code, 0, code.length(), bounds);
        if (bounds.isEmpty()) return null;
        emojiPaint.setTextSize(EMOJI_SIZE * (float) EMOJI_SIZE / Math.max(bounds.width(), bounds.height()));
        emojiPaint.getTextBounds(code, 0, code.length(), bounds);
        final Bitmap picture = Bitmap.createBitmap(EMOJI_SIZE, EMOJI_SIZE, Bitmap.Config.ARGB_8888);
        new Canvas(picture).drawText(code, EMOJI_SIZE / 2f - bounds.exactCenterX(), EMOJI_SIZE / 2f - bounds.exactCenterY(), emojiPaint);
        return picture;
    }

    private static Typeface styled(Setting font, int style) {
        final Typeface base = load(font.getText(UserConfig.selectedAccount).equals(FROM_NORMAL) ? normal : font);
        return base == null ? null : Typeface.create(base, style);
    }

    private static Typeface load(Setting font) {
        final String value = font.getText(UserConfig.selectedAccount);
        return isOwn(value) ? read(copy(font)) : of(font, value);
    }

    /** null for Telegram's */
    private static Typeface of(Setting font, String value) {
        if (value.equals(DEVICE)) return font == mono ? Typeface.MONOSPACE : Typeface.DEFAULT;
        return value.startsWith(PHONE) ? read(new File(value)) : null;
    }

    /** The name of a file that the user gave. */
    private static boolean isOwn(String value) {
        return !value.equals(TELEGRAM) && !value.equals(FROM_NORMAL) && !value.equals(DEVICE) && !value.startsWith(PHONE);
    }

    static Typeface read(File file) {
        try {
            if (Build.VERSION.SDK_INT >= 26) return new Typeface.Builder(file).build();
            return file.exists() ? Typeface.createFromFile(file) : null;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private static File copy(Setting font) {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), font.key);
    }

    /** Views without a font of their own take the one that Android calls sans-serif. What Telegram draws itself goes through paint(). */
    @SuppressLint("DiscouragedPrivateApi")
    public static void start() {
        plain = load(normal);
        if (plain == null) return;
        try {
            final Field families = Typeface.class.getDeclaredField("sSystemFontMap");
            families.setAccessible(true);
            ((Map<String, Typeface>) families.get(null)).put("sans-serif", plain);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static TextPaint paint(TextPaint paint) {
        if (plain != null && paint.getTypeface() == null) paint.setTypeface(plain);
        return paint;
    }

    /** For the paints that Theme has just made; probe is one of them that has no font of its own. */
    public static void theme(TextPaint probe) {
        if (plain == null || probe.getTypeface() != null) return;
        try {
            for (Field field : Theme.class.getFields()) {
                if (field.getType() == TextPaint.class) {
                    paintIfMade((TextPaint) field.get(null));
                } else if (field.getType() == TextPaint[].class && field.get(null) != null) {
                    for (TextPaint paint : (TextPaint[]) field.get(null)) paintIfMade(paint);
                }
            }
        } catch (IllegalAccessException e) {
            FileLog.e(e);
        }
    }

    private static void paintIfMade(TextPaint paint) {
        if (paint != null) paint(paint);
    }

    // region choosing

    /** The files that the user gave, by their names; those of the other fonts can be used here too. */
    static Map<String, File> own(Setting font) {
        final Map<String, File> own = new LinkedHashMap<>();
        for (Setting one : font == emoji ? new Setting[]{emoji} : new Setting[]{font, normal, bold, italic, mono, painting}) {
            final String name = one.getText(UserConfig.selectedAccount);
            if (isOwn(name) && copy(one).exists()) own.putIfAbsent(name, copy(one));
        }
        return own;
    }

    /** How this value looks in the place of this font; null when there is nothing to show. */
    static Typeface look(Setting font, String value) {
        final Typeface base = value.equals(FROM_NORMAL) ? load(normal) : of(font, value);
        if (base != null || font == emoji || value.startsWith(PHONE)) return inPlace(font, base);
        // Telegram's own, which the app does not hand out when another one stands in for it
        final String asset = font == italic ? "fonts/ritalic.ttf" : font == mono ? AndroidUtilities.TYPEFACE_ROBOTO_MONO : AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM;
        return font == normal ? Typeface.DEFAULT : Typeface.createFromAsset(ApplicationLoader.applicationContext.getAssets(), asset);
    }

    static Typeface inPlace(Setting font, Typeface base) {
        final int style = font == bold ? Typeface.BOLD : font == italic ? Typeface.ITALIC : 0;
        return base == null || style == 0 ? base : Typeface.create(base, style);
    }

    /** Copies a file to where this font is read from. Another one there may be in use and keeps its bytes. Not on the main thread. @return false when it is no font */
    static boolean take(Setting font, Uri from) {
        final File file = copy(font), fresh = new File(file.getPath() + ".new");
        try (InputStream in = ApplicationLoader.applicationContext.getContentResolver().openInputStream(from)) {
            if (in != null && AndroidUtilities.copyFile(in, fresh) && read(fresh) != null && fresh.renameTo(file)) return true;
        } catch (IOException | RuntimeException e) {
            FileLog.e(e);
        }
        fresh.delete();
        return false;
    }

    /** A font that came in a message; the user says which fonts it replaces. */
    public static void apply(BaseFragment page, File file, String fileName) {
        MediaFile.disk.postRunnable(() -> {
            final Typeface look = read(file);
            AndroidUtilities.runOnUIThread(() -> {
                if (look == null) BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoFontWrong)).show();
                else ask(page, file, fileName, look);
            });
        });
    }

    private static void ask(BaseFragment page, File file, String fileName, Typeface look) {
        final int[] names = {R.string.NekoFontNormal, R.string.NekoFontFromNormal, R.string.NekoFontBold, R.string.NekoFontItalic, R.string.NekoFontMono, R.string.NekoFontPainting};
        final Setting[] fonts = {normal, null, bold, italic, mono, painting};
        Ask.tick(page, written(name(fileName), look), written(FontsPage.SAMPLE, look), 1, names, R.string.OK, bits -> {
            if (bits != 0) MediaFile.disk.postRunnable(() -> {
                final List<Setting> taken = new ArrayList<>();
                for (int i = 0; i < fonts.length; i++) if ((bits & 1 << i) != 0 && fonts[i] != null && take(fonts[i], Uri.fromFile(file))) taken.add(fonts[i]);
                AndroidUtilities.runOnUIThread(() -> {
                    if ((bits & FROM_NORMAL_BIT) != 0) for (Setting one : new Setting[]{bold, italic}) one.setText(UserConfig.selectedAccount, FROM_NORMAL);
                    for (Setting one : taken) one.setText(UserConfig.selectedAccount, fileName);
                    Restart.offer(page);
                });
            });
        });
    }

    private static CharSequence written(String text, Typeface look) {
        final SpannableString written = new SpannableString(text);
        written.setSpan(new TypefaceSpan(look), 0, text.length(), 0);
        return written;
    }

    // endregion
}
