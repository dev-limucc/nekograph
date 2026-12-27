package org.nekograph.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.util.SparseIntArray;

import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;
import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.design.BuiltInThemes;
import org.nekograph.feature.account.AccountTheme;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.general.NewThemePage;
import org.nekograph.feature.general.ThemeFile;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;
import org.telegram.ui.Cells.ThemesHorizontalListCell;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ThemeActivity;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/** Telegraph's themes among the official ones: order, names, every color of each, the night, an exported file, the backup, a new start. */
public final class ThemesTest {

    /** By Telegraph's numbers. */
    private static final String[] KEYS = {"Telegraph", "Blue", "Day", "Dark Blue", "Night", "Arctic Blue", "Graphite", "Telegraph_Light", "Telegraph_Red", "Telegraph_Pink", "Telegraph_Purple", "Telegraph_DeepPurple",
            "Telegraph_Indigo", "Telegraph_Blue", "Telegraph_Cyan", "Telegraph_Teal", "Telegraph_Green", "Telegraph_Lime", "Telegraph_Yellow", "Telegraph_Amber", "Telegraph_Orange", "Telegraph_DeepOrange",
            "Telegraph_Brown", "Telegraph_Grey", "Telegraph_BlueGrey", "Telegraph_Ios", "Telegraph_WhatsApp"};
    private static final String NAMES = "Telegraph, Classic, Day, Dark, Night, Arctic, Graphite, Light, Red, Pink, Purple, Deep Purple, Indigo, Blue, Cyan, Teal, Green, Lime, Yellow, Amber, Orange, "
            + "Deep Orange, Brown, Grey, Blue Grey, iOS, WhatsApp, Material, Material Dark";
    private static final String RED = "Telegraph_Red", GRAPHITE = "Graphite";

    private static Theme.ThemeInfo dayBefore, nightBefore;
    private static int typeBefore, fromBefore, toBefore;
    private static boolean placeBefore;
    private static final List<int[]> official = new ArrayList<>();
    private static JSONObject saved;

    private ThemesTest() {
    }

    /** From 100 on: puts the theme with this number on, the way its card does, for the pictures. */
    public static String run(int part) {
        final Proof proof = new Proof("themes");
        if (part >= 100) {
            final Theme.ThemeInfo theme = Theme.getTheme(KEYS[part - 100]);
            proof.then(0, () -> {
                Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
                Theme.switchThemeWithReveal(theme, false, -1, null);
            }).then(1200, () -> Check.same("in use", theme.getKey(), Theme.getActiveTheme().getKey()));
        } else if (part == 0) {
            remember(proof);
            order(proof);
            colors(proof);
            own(proof);
            night(proof);
            backup(proof);
            looks(proof);
            taken(proof);
            proof.then(0, ThemesTest::back);
        } else if (part == 1) {
            lists(proof);
        } else if (part == 2) {
            proof.then(0, () -> cell().smoothScrollToPosition(Arrays.asList(NAMES.split(", ")).indexOf("Red")));
        } else if (part == 3) {
            proof.then(300, () -> Check.same("who goes back from the look has the theme from before", dayBefore.getKey() + " " + dayBefore.getKey(), Theme.getActiveTheme().getKey() + " " + Theme.getCurrentTheme().getKey()));
        } else if (part == 4) {
            proof.then(300, () -> Check.same("who takes it has it, and the next day too", RED + " " + RED + " " + RED, Theme.getActiveTheme().getKey() + " " + Theme.getCurrentTheme().getKey() + " " + prefs().getString("lastDayTheme", null)));
            proof.then(0, () -> {
                Theme.setCurrentNightTheme(Theme.getTheme(GRAPHITE));
                Theme.saveAutoNightThemeConfig();
            });
        } else {
            proof.then(0, () -> {
                Check.same("the chosen themes are there again", RED + " " + GRAPHITE, Theme.getCurrentTheme().getKey() + " " + Theme.getCurrentNightTheme().getKey());
                Check.same("with their colors", Theme.getThemeFileValues(null, Theme.getTheme(RED).assetName, null).get(Theme.key_chat_messagePanelSend), Theme.getColor(Theme.key_chat_messagePanelSend));
            });
        }
        return proof.run();
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
    }

    private static void remember(Proof proof) {
        proof.then(0, () -> {
            dayBefore = Theme.getCurrentTheme();
            nightBefore = Theme.getCurrentNightTheme();
            typeBefore = Theme.selectedAutoNightType;
            placeBefore = Theme.autoNightScheduleByLocation;
            fromBefore = Theme.autoNightDayStartTime;
            toBefore = Theme.autoNightDayEndTime;
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            official.clear();
        });
    }

    private static void back() {
        Theme.setCurrentNightTheme(nightBefore);
        Theme.selectedAutoNightType = typeBefore;
        Theme.autoNightScheduleByLocation = placeBefore;
        Theme.autoNightDayStartTime = fromBefore;
        Theme.autoNightDayEndTime = toBefore;
        Theme.saveAutoNightThemeConfig();
        Theme.applyTheme(dayBefore);
    }

    private static void order(Proof proof) {
        proof.then(0, () -> {
            final StringBuilder names = new StringBuilder(), themes = new StringBuilder();
            for (Theme.ThemeInfo theme : Theme.themes) {
                names.append(names.length() == 0 ? "" : ", ").append(theme.getName().replace(".attheme", ""));
                if (theme.pathToFile == null) themes.append(theme.sortIndex).append(theme.isDark() ? "n " : " ");
            }
            Check.same("Telegraph's themes with its names and in its order, then Material", NAMES, names.toString());
            Check.same("a new app begins with those of Telegraph", "Telegraph Dark Blue", dayBefore.getKey() + " " + nightBefore.getKey());
            Check.same("the dark ones are dark", "0 1 2 3n 4n 5 6n 7 8 9 10 11 12 13 14 15 16 17 18 19 20 21 22 23 24 25 26 ", themes.toString());
        });
    }

    /** The five official ones first and last, ours between them. */
    private static void colors(Proof proof) {
        for (int i = 1; i <= 5; i++) {
            final String key = KEYS[i];
            proof.then(60, () -> {
                final Theme.ThemeInfo theme = Theme.getTheme(key);
                Theme.applyTheme(theme);
                official.add(shown());
                Check.same(key + " has what the file of Telegram says", "", differs(theme.assetName));
            });
        }
        for (String key : KEYS) if (!isOfficial(key)) proof.then(60, () -> theme(key));
        for (int i = 1; i <= 5; i++) {
            final int n = i;
            proof.then(60, () -> {
                Theme.applyTheme(Theme.getTheme(KEYS[n]));
                Check.same("nothing of them stays in " + KEYS[n], true, Arrays.equals(official.get(n - 1), shown()));
            });
        }
    }

    /** What is another color in the file that lies in the app, read without the app's own ways. Telegram leaves out a last line without an end. */
    private static String differs(String asset) throws Exception {
        final SparseIntArray colors = Theme.getThemeFileValues(null, asset, null), file = new SparseIntArray();
        try (BufferedReader lines = new BufferedReader(new InputStreamReader(ApplicationLoader.applicationContext.getAssets().open(asset)))) {
            for (String line; (line = lines.readLine()) != null; ) {
                final int at = line.indexOf('='), key = at < 0 ? -1 : ThemeColors.stringKeyToInt(line.substring(0, at));
                if (key < 0) continue;
                final String value = line.substring(at + 1).trim();
                file.put(key, value.startsWith("#") ? Color.parseColor(value) : Integer.parseInt(value));
            }
        }
        final StringBuilder other = new StringBuilder();
        int missing = 0;
        for (int i = 0; i < file.size(); i++) {
            if (colors.indexOfKey(file.keyAt(i)) < 0) missing++;
            else if (colors.get(file.keyAt(i)) != file.valueAt(i)) other.append(' ').append(ThemeColors.getStringName(file.keyAt(i)));
        }
        return other + (missing > 1 || file.size() < 40 ? " " + missing + " of " + file.size() + " missing" : "");
    }

    private static boolean isOfficial(String key) {
        return Arrays.asList(KEYS).indexOf(key) >= 1 && Arrays.asList(KEYS).indexOf(key) <= 5;
    }

    /** What Telegram takes from the picture behind a chat comes later, when that is loaded. */
    private static int[] shown() {
        final int[] all = new int[Theme.getDefaultColors().length];
        for (int key = 0; key < all.length; key++) if (key != Theme.key_chat_serviceBackground && key != Theme.key_chat_serviceBackgroundSelected) all[key] = Theme.getColor(key);
        return all;
    }

    /** Everything as in its file. What lies on send and the microphone is as in Telegraph, also on yellow. */
    private static void theme(String key) throws Exception {
        final Theme.ThemeInfo theme = Theme.getTheme(key);
        Theme.applyTheme(theme);
        final SparseIntArray want = Theme.getThemeFileValues(null, theme.assetName, null);
        final StringBuilder other = new StringBuilder();
        for (int i = 0; i < want.size(); i++) {
            final int k = want.keyAt(i);
            if (k == Theme.key_wallpaperFileOffset || ThemeColors.getStringName(k).startsWith("chat_service")) continue;
            if ((Theme.getColor(k) ^ want.valueAt(i)) << 8 != 0) other.append(' ').append(ThemeColors.getStringName(k));
        }
        Check.same(key + " has what its file says", "", differs(theme.assetName));
        Check.same("and shows it", "", other.toString());
        final int mic = Theme.key_chat_messagePanelVoicePressed;
        Check.same("the sign of its microphone is the theme's, or Telegram's own", want.get(mic, Theme.getDefaultColor(mic)), Theme.getColor(mic));
        final ChatActivityEnterView.SendButton send = new ChatActivityEnterView.SendButton(LaunchActivity.instance, R.drawable.send_plane_24, null, true);
        send.updateColors();
        Check.same("the sign on send is Telegram's white", true, new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN).equals(((Drawable) SaveTest.field(send, "drawable")).getColorFilter()));
    }

    private static void own(Proof proof) {
        proof.then(0, () -> {
            final Theme.ThemeInfo red = Theme.getTheme(RED);
            Theme.applyTheme(red);
            Check.same("it cannot be deleted", "false true", Theme.deleteTheme(red) + " " + (Theme.getTheme(RED) == red && Theme.getActiveTheme() == red));
            Check.same("its file can be sent", Theme.getThemeFileValues(null, red.assetName, null).toString(), Theme.getThemeFileValues(Theme.getAssetFile(red.assetName), null, null).toString());
            final Theme.OverrideWallpaperInfo wallpaper = new Theme.OverrideWallpaperInfo();
            wallpaper.color = 0xFF112233;
            wallpaper.slug = Theme.COLOR_BACKGROUND_SLUG;
            red.setOverrideWallpaper(wallpaper);
            Check.same("it can have a wallpaper of its own", true, prefs().contains(RED + "_owp"));
            red.setOverrideWallpaper(null);
        });
    }

    /** The night begins an hour ago, or in an hour. */
    private static void clock(boolean night) {
        final Calendar now = Calendar.getInstance();
        final int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE), day = 24 * 60;
        Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_SCHEDULED;
        Theme.autoNightScheduleByLocation = false;
        Theme.autoNightDayStartTime = (minute + (night ? day - 60 : 60)) % day;
        Theme.autoNightDayEndTime = (minute + (night ? 60 : 120)) % day;
        Theme.checkAutoNightThemeConditions(true);
    }

    /** Red is a light theme: Telegram alone would not change to it. And it would put Classic on by day in the place of a dark one like Graphite. */
    private static void night(Proof proof) {
        for (String[] pair : new String[][]{{"Day", RED}, {"Day", GRAPHITE}, {GRAPHITE, "Night"}}) {
            final String day = pair[0], key = pair[1];
            proof.then(0, () -> {
                Theme.applyTheme(Theme.getTheme(day));
                Theme.setCurrentNightTheme(Theme.getTheme(key));
                clock(true);
            }).then(2000, () -> {
                Check.same(key + " comes in the evening after " + day, key + " " + day, Theme.getActiveTheme().getKey() + " " + Theme.getCurrentTheme().getKey());
                clock(false);
            }).then(2000, () -> Check.same("and goes in the morning", day, Theme.getActiveTheme().getKey()));
        }
        proof.then(0, () -> {
            Theme.applyTheme(Theme.getTheme("Day"));
            Theme.setCurrentNightTheme(Theme.getTheme("Night"));
            clock(true);
        }).then(2000, () -> Theme.setCurrentNightTheme(Theme.getTheme(GRAPHITE))).then(1000, () -> {
            has("who chooses it for the night while the night lasts", GRAPHITE);
            clock(false);
        }).then(2000, () -> has("the next day", "Day"));
    }

    private static void backup(Proof proof) {
        final ThemeChoice choice = new ThemeChoice();
        proof.then(0, () -> {
            Theme.applyTheme(Theme.getTheme("Telegraph_Teal"));
            Theme.setCurrentNightTheme(Theme.getTheme(GRAPHITE));
            prefs().edit().putString("lastDarkTheme", GRAPHITE).apply();
            saved = new JSONObject(choice.save(0).toString());
            prefs().edit().putString("lastDarkTheme", "Night").apply();
            Theme.setCurrentNightTheme(Theme.getTheme("Night"));
            Theme.applyTheme(Theme.getTheme("Day"));
            Theme.autoNightScheduleByLocation = true;
            choice.load(0, saved);
        }).then(2000, () -> {
            Check.same("the night begins at the times of the backup, not with the sunset", false, Theme.autoNightScheduleByLocation);
            Check.same("a backup brings both themes back", "Telegraph_Teal " + GRAPHITE, Theme.getCurrentTheme().getKey() + " " + Theme.getCurrentNightTheme().getKey());
            Check.same("also for the button between day and night", "Telegraph_Teal " + GRAPHITE, prefs().getString("lastDayTheme", null) + " " + prefs().getString("lastDarkTheme", null));
            choice.load(0, new JSONObject().put("day", "gone.attheme").put("night", "gone too.attheme"));
            choice.load(0, new JSONObject());
        }).then(1000, () -> Check.same("and one that this phone does not have changes nothing", "Telegraph_Teal " + GRAPHITE, Theme.getCurrentTheme().getKey() + " " + Theme.getCurrentNightTheme().getKey()));
    }

    /** From a light one to a light one with accents, and from a dark one that was chosen by hand while the night lasted. */
    private static void looks(Proof proof) {
        look(proof, RED, "Arctic Blue");
        proof.then(0, () -> LaunchActivity.instance.onBackPressed()).then(1200, () -> has("who goes back from it", RED));
        proof.then(0, () -> {
            Theme.setCurrentNightTheme(Theme.getTheme("Night"));
            clock(true);
        }).then(2000, () -> has("the night has come", "Night"));
        look(proof, "Dark Blue", RED);
        proof.then(0, () -> LaunchActivity.instance.onBackPressed()).then(1200, () -> has("who goes back from it", "Dark Blue"));
        look(proof, RED, GRAPHITE);
        proof.then(0, () -> LaunchActivity.getLastFragment().finishFragment()).then(1200, () -> has("who leaves the page in another way", RED));
    }

    private static void look(Proof proof, String from, String at) {
        proof.then(0, () -> {
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            Theme.applyTheme(Theme.getTheme(from));
            ThemeFile.preview(LaunchActivity.getLastFragment(), Theme.getTheme(at));
        }).then(1500, () -> has("a look", at));
    }

    private static void has(String who, String theme) {
        Check.same(who + " has " + theme, theme, Theme.getActiveTheme().getKey());
    }

    /** The way of a theme with accents is another one than that of ours, which the script goes by hand. */
    private static void taken(Proof proof) {
        proof.then(0, () -> {
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            ThemeFile.preview(LaunchActivity.getLastFragment(), Theme.getTheme("Arctic Blue"));
        }).then(1500, () -> Check.press(LaunchActivity.instance.getWindow().getDecorView(), getString(R.string.ApplyTheme)))
                .then(1500, () -> Check.same("an official theme that is taken after a look at it counts as chosen", "Arctic Blue Arctic Blue", Theme.getActiveTheme().getKey() + " " + prefs().getString("lastDayTheme", null)));
    }

    private static ThemesHorizontalListCell cell() {
        return (ThemesHorizontalListCell) Proof.find(LaunchActivity.getLastFragment().getFragmentView(), view -> view instanceof ThemesHorizontalListCell);
    }

    /** The list of the page to its end, where the cards of the themes are. */
    private static void down() {
        final RecyclerView list = (RecyclerView) Proof.find(LaunchActivity.getLastFragment().getFragmentView(), view -> view instanceof RecyclerView);
        list.scrollToPosition(list.getAdapter().getItemCount() - 1);
    }

    private static void lists(Proof proof) {
        proof.then(0, () -> {
            typeBefore = Theme.selectedAutoNightType;
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_SCHEDULED;
            Proof.show(new ThemeActivity(ThemeActivity.THEME_TYPE_NIGHT));
        }).then(1200, ThemesTest::down).then(600, () -> {
            Check.same("the dark themes can be chosen for the night, and every one from a file", (int) Theme.themes.stream().filter(theme -> theme.isDark() || theme.pathToFile != null && !BuiltInThemes.isMaterial(theme)).count(), cell().getAdapter().getItemCount());
            Theme.selectedAutoNightType = typeBefore;
            LaunchActivity.instance.onBackPressed();
        }).then(900, () -> Proof.show(new NewThemePage())).then(900, () -> Proof.row(getString(R.string.NekoThemeBase))).then(700, () -> {
            Check.shows("a new theme can start from each of them", Proof.dialog(), "|Telegraph|Classic|Day|", true);
            Proof.press(AlertDialog.BUTTON_NEGATIVE);
        }).then(700, () -> LaunchActivity.instance.onBackPressed()).then(900, () -> AccountTheme.pick(LaunchActivity.getLastFragment(), UserConfig.selectedAccount)).then(700, () -> {
            Check.shows("and an account can have one of its own", Proof.dialog(), "|Grey|Blue Grey|iOS|WhatsApp|", true);
            Proof.press(AlertDialog.BUTTON_NEGATIVE);
        }).then(700, () -> Proof.show(new ThemeActivity(ThemeActivity.THEME_TYPE_THEMES_BROWSER)))
                .then(1200, ThemesTest::down).then(600, () -> Check.same("the page of the themes has all of them", Theme.themes.size(), cell().getAdapter().getItemCount()));
    }
}
