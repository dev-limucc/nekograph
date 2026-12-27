package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.SparseIntArray;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.LinearLayout;

import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Neko;
import org.nekograph.Proof;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Holiday;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.files.AutoSave;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.voice.Voice;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.CalendarActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.NumberPicker;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SharedMediaLayout;
import org.telegram.ui.Components.ThemeEditorView;
import org.telegram.ui.DataSettingsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.ThemePreviewActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Set;

/** The general page: calendar, rates of voice messages, upload, fonts, a new theme, the movement of pages, and stories that save themselves. */
public final class GeneralTest {

    private static final long PERSON = 880_000_003L, GROUP = -990_003L;
    private static final String FONT = "CutiveMono", THEME = "Made by a test";

    private static float left, right;
    private static int jump;
    private static TL_account.TL_birthday saved;

    private GeneralTest() {
    }

    public static String run(int account, int part) {
        final Proof proof = new Proof("general");
        if (part == 0) values(proof, account);
        else if (part == 1) pages(proof, account);
        else if (part == 2) theme(proof);
        else motion(proof, account);
        return proof.run();
    }

    private static void values(Proof proof, int account) {
        final long spring = new GregorianCalendar(2025, Calendar.MARCH, 21, 12, 0).getTimeInMillis();
        proof.then(0, () -> PersianCalendar.on.set(true))
                .then(1200, () -> {
                    Check.same("the first day of the Persian year 1404", "01.01.1404 Farvardin 1404", dates(spring));
                    final TL_account.TL_birthday shown = PersianCalendar.shown(birthday(21, 3, 1990));
                    Check.same("a birthday goes over to it and back, also without a year", "1.1.1369 21.3.1990 1.9.0",
                            text(shown) + " " + text(PersianCalendar.chosen(shown, null)) + " " + text(PersianCalendar.chosen(PersianCalendar.shown(birthday(1, 9, 0)), null)));
                    PersianCalendar.on.set(false);
                })
                .then(1200, () -> Check.same("the same day when the switch is off", "21.03.2025 March 2025", dates(spring)))
                .then(0, () -> {
                    final StringBuilder rates = new StringBuilder();
                    for (int i = 0; i < 3; i++) {
                        Voice.quality.set(i);
                        rates.append(Hook.voiceRate()).append(' ').append(Hook.newRecorder(true)).append(' ').append(Hook.newRecorder(false)).append(' ');
                    }
                    Voice.quality.reset(account);
                    Check.same("each quality of a voice message has its rate, the new recorder only the best one", "48000 true false 16000 false false 8000 false false ", rates);
                    General.boostUpload.set(false);
                    final String off = Hook.fastUpload(false) + " " + Hook.fastUpload(true);
                    General.boostUpload.set(true);
                    Check.same("a file goes out over more connections with Premium or with the switch", "false true true", off + " " + Hook.fastUpload(false));
                    General.boostUpload.reset(account);
                    final StringBuilder effects = new StringBuilder();
                    for (int old = 0; old < 4; old++) {
                        Setting.prefs().edit().putInt("test_old", old).apply();
                        effects.append(Setting.pick("test_new" + old, 0, 0, 0, 0, 0, 0).was("test_old", i -> (i + 1) % 4).get());
                    }
                    Setting.prefs().edit().remove("test_old").apply();
                    Check.same("what was chosen before the order changed is still the same choice", "1230", effects);
                    Check.same("by date snow falls on the first day of the year, fireworks on that of the Persian one", "2 3 0",
                            Holiday.of(new GregorianCalendar(2027, Calendar.JANUARY, 1, 12, 0).getTimeInMillis()) + " " + Holiday.of(spring) + " " + Holiday.of(spring + 86_400_000));
                })
                .then(0, () -> Check.same("the recorder makes a voice message of the right length at each rate", "1 1200, 1 1200, 1 1200", recorded(48_000) + ", " + recorded(16_000) + ", " + recorded(8_000)))
                .then(0, () -> {
                    final String rest = rest(48_000) + " " + rest(16_000) + " " + rest(8_000);
                    SettingsRegistry.find("voice").setting.reset(account);
                    Check.same("and no changed voice runs over into the break after a word", "0 0 0", rest);
                });
    }

    private static short tone(int at, int rate) {
        return (short) (8000 * Math.sin(2 * Math.PI * 400 * at / rate));
    }

    /** What Telegram's old recorder makes of 1.2 seconds of a tone, without a microphone: whether it is a voice message, and its length to a fifth of a second. */
    private static String recorded(int rate) throws Exception {
        final MediaController recorder = MediaController.getInstance();
        final Method start = MediaController.class.getDeclaredMethod("startRecord", String.class, int.class), write = MediaController.class.getDeclaredMethod("writeFrame", ByteBuffer.class, int.class), stop = MediaController.class.getDeclaredMethod("stopRecord");
        for (Method one : new Method[]{start, write, stop}) one.setAccessible(true);
        final ByteBuffer frame = ByteBuffer.allocateDirect(1920).order(ByteOrder.nativeOrder());
        for (int i = 0; i < 960; i++) frame.putShort(tone(i, rate));
        final File file = new File(ApplicationLoader.applicationContext.getCacheDir(), "rate.ogg");
        boolean taken = (int) start.invoke(recorder, file.getPath(), rate) != 0;
        for (int i = 0; i < rate / 800; i++) taken &= (int) write.invoke(recorder, frame, 1920) != 0;
        stop.invoke(recorder);
        if (!taken) return "refused";
        final MediaMetadataRetriever reader = new MediaMetadataRetriever();
        reader.setDataSource(file.getPath());
        final int length = Integer.parseInt(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
        reader.release();
        final int kind = MediaController.isOpusFile(file.getPath());
        file.delete();
        return kind + " " + Math.round(length / 200f) * 200;
    }

    /** The loudest that a voice without an echo still says a tenth of a second after the word. */
    private static int rest(int rate) {
        final Setting voice = SettingsRegistry.find("voice").setting;
        int loudest = 0;
        for (int kind : new int[]{2, 3, 4, 7, 8}) {
            voice.set(kind);
            final ByteBuffer sound = ByteBuffer.allocateDirect(rate).order(ByteOrder.nativeOrder());
            for (int i = 0; i < rate * 3 / 10; i++) sound.putShort(tone(i, rate));
            sound.rewind();
            Voice.MESSAGE.change(sound, rate, rate);
            for (int i = rate * 4 / 10; i < rate / 2; i++) loudest = Math.max(loudest, Math.abs(sound.getShort(i * 2)));
        }
        return loudest;
    }

    private static TL_account.TL_birthday birthday(int day, int month, int year) {
        final TL_account.TL_birthday birthday = new TL_account.TL_birthday();
        birthday.day = day;
        birthday.month = month;
        birthday.year = year;
        birthday.flags = year > 0 ? 1 : 0;
        return birthday;
    }

    private static String text(TL_account.TL_birthday birthday) {
        return birthday == null ? "none" : birthday.day + "." + birthday.month + "." + birthday.year;
    }

    /** Where the wheels of the newest window stand, after they were turned to these. */
    private static String wheels(int... turn) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        final List<NumberPicker> wheels = new ArrayList<>();
        wheels(windows.get(windows.size() - 1), wheels);
        final StringBuilder all = new StringBuilder();
        for (int i = 0; i < wheels.size(); i++) {
            if (i < turn.length) wheels.get(i).setValue(turn[i]);
            all.append(i == 0 ? "" : " ").append(wheels.get(i).getValue());
        }
        return all.toString();
    }

    private static void wheels(View in, List<NumberPicker> all) {
        if (in instanceof NumberPicker) all.add((NumberPicker) in);
        for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) wheels(((ViewGroup) in).getChildAt(i), all);
    }

    private static String dates(long time) {
        return LocaleController.getInstance().getFormatterYearMax().format(time) + " " + LocaleController.formatYearMont(time / 1000, true);
    }

    private static void pages(Proof proof, int account) {
        final DataSettingsActivity data = new DataSettingsActivity();
        final boolean before = SharedConfig.streamAllVideo;
        proof.then(0, () -> PersianCalendar.on.set(true))
                .then(1200, () -> {
                    final Bundle args = new Bundle();
                    args.putLong("dialog_id", GROUP);
                    final Calendar now = new PersianCalendar();
                    final String month = PersianCalendar.months(null)[now.get(Calendar.MONTH)] + " " + now.get(Calendar.YEAR);
                    Check.visit(new CalendarActivity(args, SharedMediaLayout.FILTER_PHOTOS_AND_VIDEOS, 0), seen -> Check.shows("the calendar of a chat has the Persian month: " + month, seen, month, true));
                })
                .then(1000, () -> AlertsCreator.createCalendarPickerDialog(LaunchActivity.instance, 1_375_315_200_000L, time -> jump = time, null).show())
                .then(800, () -> {
                    final Calendar now = new PersianCalendar();
                    Check.same("the wheels of a date stand on the Persian day", now.get(Calendar.DAY_OF_MONTH) + " " + now.get(Calendar.MONTH) + " " + now.get(Calendar.YEAR), wheels());
                    wheels(1, 0, 1404);
                    Proof.tap(getString(R.string.JumpToDate));
                    Check.same("and lead to the day that they say", new GregorianCalendar(2025, Calendar.MARCH, 21).getTimeInMillis() / 1000, (long) jump);
                    AlertsCreator.createBirthdayPickerDialog(LaunchActivity.instance, "", getString(R.string.Save), birthday(21, 3, 1990), chosen -> saved = chosen, null, false, false, null).show();
                })
                .then(800, () -> {
                    Check.same("those of a birthday too", "1 0 1369", wheels());
                    wheels(2, 0, 1369);
                    Proof.tap(getString(R.string.Save));
                    Check.same("which is kept as Telegram has it", "22.3.1990", text(saved));
                })
                .then(1000, () -> PersianCalendar.on.set(false))
                .then(1000, () -> Proof.show(data))
                .then(700, () -> {
                    final int row = (int) SaveTest.field(data, "enableStreamRow");
                    Check.same("streaming has its two rows under Telegram's switch", "1 2", (int) SaveTest.field(data, "enableMkvRow") - row + " " + ((int) SaveTest.field(data, "enableAllStreamRow") - row));
                    ((RecyclerListView) SaveTest.field(data, "listView")).scrollToPosition(row + 3);
                })
                .then(400, () -> {
                    Check.shows("they are named", Proof.page(), getString(R.string.NekoStreamMkv), true);
                    Proof.row(getString(R.string.NekoStreamAll));
                    Check.same("and a tap turns one over", !before, SharedConfig.streamAllVideo);
                    Proof.row(getString(R.string.NekoStreamAll));
                    data.finishFragment(false);
                })
                .then(300, () -> {
                    final StringBuilder found = new StringBuilder();
                    for (ProfileActivity.SearchAdapter.SearchResult one : Hook.settingsSearch(new ProfileActivity.SearchAdapter.SearchResult[0], LaunchActivity.getLastFragment())) found.append('|').append(one.searchTitle);
                    Check.same("Telegram's own search has them, and the background of the list", "true true true",
                            found.indexOf(getString(R.string.NekoStreamMkv)) >= 0 ? (found.indexOf(getString(R.string.NekoStreamAll)) >= 0) + " true " + (found.indexOf(getString(R.string.NekoListBackgroundChange)) >= 0) : found);
                    final LinearLayout codes = new LinearLayout(LaunchActivity.instance);
                    codes.setOrientation(LinearLayout.VERTICAL);
                    Hook.loginCodeView(codes);
                    Check.shows("the page of the login code says where the code comes", Check.texts(codes), getString(R.string.NekoLoginTip), true);
                })
                .then(0, () -> Proof.show(new FontsPage(Fonts.normal)))
                .until(4000, () -> Proof.page().contains("|" + FONT + "|"))
                .then(0, () -> {
                    final String seen = Proof.page();
                    Check.same("a font can be a file, that of the phone, Telegram's", "true true true", seen.contains(getString(R.string.NekoFontFile)) + " " + seen.contains(getString(R.string.NekoFontPhone)) + " " + seen.contains(getString(R.string.Default)));
                    Check.shows("or one of those on the phone, each with a sample", seen, "|" + FONT + "|" + FontsPage.SAMPLE + "|", true);
                    Proof.row(FONT);
                })
                .then(700, () -> {
                    Check.same("the tapped one is taken", Fonts.PHONE + FONT + ".ttf", Fonts.normal.getText(account));
                    Check.shows("and a note offers the new start that it needs", Proof.note(), getString(R.string.NekoRestart), true);
                    Fonts.normal.reset(account);
                    LaunchActivity.getLastFragment().finishFragment(false);
                });
    }

    private static void theme(Proof proof) {
        final Theme.ThemeInfo before = Theme.getActiveTheme();
        proof.then(0, () -> Hook.newTheme(LaunchActivity.getLastFragment()))
                .then(1000, () -> {
                    final String seen = Proof.page();
                    Check.shows("a new theme has a name", seen, "|" + getString(R.string.NekoThemeName) + "|" + getString(R.string.EnterThemeName) + "|", true);
                    Check.shows("and starts from the one in use", seen, "|" + getString(R.string.NekoThemeBase) + "|" + getString(R.string.NekoThemeCurrent) + "|", true);
                    Check.shows("without colors of its own", seen, getString(R.string.NekoThemePlaces), false);
                    Proof.row(getString(R.string.NekoThemeCustom));
                })
                .then(700, () -> {
                    Check.shows("which come with their switch", Proof.page(), getString(R.string.NekoThemePlaces), true);
                    Check.press(LaunchActivity.instance.getWindow().getDecorView(), getString(R.string.Done));
                })
                .then(700, () -> {
                    Check.same("without a name Done asks for one", "", Proof.write(THEME));
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(2500, () -> {
                    final Theme.ThemeInfo made = Theme.getTheme(THEME);
                    final SparseIntArray colors = Theme.getThemeFileValues(new File(made.pathToFile), null, null);
                    Check.same("the theme is in use and has both colors", "true ffff5252 ff4caf50", (Theme.getActiveTheme() == made) + " " + Integer.toHexString(colors.get(Theme.key_chats_actionBackground)) + " " + Integer.toHexString(colors.get(Theme.key_switchTrackChecked)));
                    Check.same("and Telegram's editor is open", true, ThemeEditorView.getInstance() != null);
                    Check.same("the buttons for day and night know it", true, ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE).getAll().containsValue(THEME));
                })
                .then(0, () -> ThemeEditorView.getInstance().destroy())
                .then(300, () -> {
                    final File wrong = new File(AndroidUtilities.getCacheDir(), "wrong.attheme");
                    try (OutputStream out = new FileOutputStream(wrong)) {
                        out.write("no colors\n".getBytes());
                    }
                    ThemeFile.open(LaunchActivity.getLastFragment(), Uri.fromFile(wrong));
                })
                .then(700, () -> {
                    Check.shows("a file without colors is no theme", Proof.note(), getString(R.string.IncorrectTheme), true);
                    Theme.applyTheme(before);
                    ThemeFile.open(LaunchActivity.getLastFragment(), Uri.fromFile(new File(Theme.getTheme(THEME).pathToFile)));
                })
                .then(1500, () -> {
                    Check.same("a theme from a file is shown before it is used", ThemePreviewActivity.class, LaunchActivity.getLastFragment().getClass());
                    LaunchActivity.instance.onBackPressed();
                })
                .then(900, () -> {
                    Check.same("and going back leaves everything as it was", before, Theme.getActiveTheme());
                    final Theme.ThemeInfo made = Theme.getTheme(THEME);
                    Theme.applyTheme(made);
                    final TLRPC.TL_theme sent = new TLRPC.TL_theme();
                    sent.id = 4711;
                    sent.title = THEME;
                    Theme.setThemeUploadInfo(made, null, sent, UserConfig.selectedAccount, false);
                    Check.same("one that has got to the server is still there after the next start", made, Theme.getTheme(MessagesController.getGlobalMainSettings().getString("theme", "")));
                    Theme.deleteTheme(made);
                    Theme.applyTheme(before);
                });
    }

    private static void motion(Proof proof, int account) {
        final int before = Neko.pageMotion.get(), id = (int) (System.currentTimeMillis() / 1000);
        final String picture = "IMG_%_" + id + ".jpg";
        proof.then(0, () -> {
                    Neko.pageMotion.set(2);
                    follow();
                    LaunchActivity.getLastFragment().presentFragment(new NekoSettingsActivity());
                })
                .then(1400, () -> {
                    moved("a page of Telegram X comes over the whole width, and the one below it gives way");
                    follow();
                    LaunchActivity.getLastFragment().finishFragment();
                })
                .then(1400, () -> {
                    moved("it goes the same way");
                    Neko.pageMotion.set(before);
                    AutoSave.kinds.set(4);
                    final TL_stories.StoryItem story = story(id);
                    final Bitmap image = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888);
                    try (OutputStream out = new FileOutputStream(FileLoader.getInstance(account).getPathToAttach(story.media.photo.sizes.get(0), false))) {
                        image.compress(Bitmap.CompressFormat.JPEG, 90, out);
                    }
                    for (int frame = 0; frame < 3; frame++) AutoSave.seen(account, PERSON, story);
                })
                .then(2000, () -> {
                    Check.same("a story that is looked at saves itself", 1, count(picture));
                    ((Set<?>) SaveTest.field(AutoSave.class, "DONE")).clear();
                    AutoSave.seen(account, PERSON, story(id));
                })
                .then(2000, () -> {
                    Check.same("once, also when it is seen again after a new start", 1, count(picture));
                    AutoSave.kinds.set(0);
                    ((Set<?>) SaveTest.field(AutoSave.class, "DONE")).clear();
                    delete(picture);
                    AutoSave.seen(account, PERSON, story(id));
                })
                .then(1500, () -> Check.same("nothing is saved with the switch off", 0, count(picture)));
    }

    /** Remembers how far to each side the two pages go in the next second. */
    private static void follow() {
        final Object pages = LaunchActivity.getLastFragment().getParentLayout();
        final long end = SystemClock.uptimeMillis() + 1000;
        left = right = 0;
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            @Override
            public void doFrame(long time) {
                for (float x : places(pages)) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                }
                if (SystemClock.uptimeMillis() < end) Choreographer.getInstance().postFrameCallback(this);
            }
        });
    }

    private static float[] places(Object pages) {
        try {
            return new float[]{((View) SaveTest.field(pages, "containerView")).getTranslationX(), ((View) SaveTest.field(pages, "containerViewBack")).getTranslationX()};
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void moved(String claim) {
        final View page = LaunchActivity.getLastFragment().getFragmentView();
        final float[] rest = places(LaunchActivity.getLastFragment().getParentLayout());
        Proof.that(right > page.getWidth() / 2f && left < -page.getResources().getDisplayMetrics().density * 40 && rest[0] == 0 && rest[1] == 0, claim, left + " to " + right + ", then " + rest[0] + " " + rest[1]);
    }

    private static TL_stories.StoryItem story(int id) {
        final TL_stories.TL_storyItem story = new TL_stories.TL_storyItem();
        story.id = id;
        story.dialogId = PERSON;
        story.date = id;
        story.expire_date = id + 86_400;
        story.media = ProtectedTest.photo(id);
        return story;
    }

    private static final Uri PICTURES = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
    private static final String NAMED = MediaStore.MediaColumns.DISPLAY_NAME + " LIKE ?";

    private static int count(String name) {
        final ContentResolver phone = ApplicationLoader.applicationContext.getContentResolver();
        try (Cursor c = phone.query(PICTURES, new String[]{MediaStore.MediaColumns._ID}, NAMED, new String[]{name}, null)) {
            return c == null ? -1 : c.getCount();
        }
    }

    private static void delete(String name) {
        ApplicationLoader.applicationContext.getContentResolver().delete(PICTURES, NAMED, new String[]{name});
    }
}
