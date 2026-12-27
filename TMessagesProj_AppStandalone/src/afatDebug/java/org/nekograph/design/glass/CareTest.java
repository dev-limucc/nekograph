package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.Layout;
import android.util.SparseIntArray;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import org.nekograph.Finger;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.Setting;
import org.nekograph.design.BarColors;
import org.nekograph.design.MaterialTheme;
import org.nekograph.design.Readable;
import org.nekograph.feature.account.AccountTheme;
import org.nekograph.feature.download.DownloadQueue;
import org.nekograph.feature.download.QueuePage;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EmojiView;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.FragmentFloatingButton;
import org.telegram.ui.Components.PasscodeView;
import org.telegram.ui.Components.PasscodeViewDialog;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;
import org.telegram.ui.ProfileActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The themes of Telegram with three accents each, and four made-up ones: a strong title bar, pure black, five colours only, a strong window. What is
 * ours takes its colours from each of them, can be read on it, and keeps nothing of the one before. The pages are measured in pictures of the screen.
 */
public final class CareTest {

    private static final int CHANGE = 600, SHUT = 350, SETTLES = 800, MOMENT = 300, LONGEST = 4000, PAGES = 3, END = 99, KIND = 100, CELL = 40, APART = 28;
    /** As {@link Readable#SEEN}, with a little for the edges of letters. */
    private static final double SEEN = 1.8;
    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000;
    private static final long PERSON = 880_000_001L, GROUP = 990_003L;
    private static final String[] OFFICIAL = {"Blue", "Dark Blue", "Arctic Blue", "Day", "Night"};
    private static final String STRONG = "tc-strong", DEEP = "tc-black", FIVE = "tc-five", WINDOW = "tc-window", SENT = "tc-sent";
    private static final String[] MADE = {STRONG, DEEP, FIVE, WINDOW};

    private static Theme.ThemeInfo before;
    private static int automatic;
    private static Bitmap picture, earlier;
    private static Bitmap[] live;
    private static AlertDialog dialog;
    private static final Map<Theme.ThemeInfo, Integer> ACCENTS = new HashMap<>();

    private CareTest() {
    }

    /** part: 0 the files, 1 the colours of glass, 2 the ways of a theme, from 3 on one page each, 99 puts everything back. A page + 100 is shown in the themes of Telegram, + 200 with another accent, + 300 in all others that come with the app */
    public static String run(int account, int part) {
        final Proof proof = new Proof("care");
        if (before == null) {
            before = Theme.getActiveTheme();
            automatic = Theme.selectedAutoNightType;
            // a dark theme that is chosen by day would not stay
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
        }
        if (part == END) end(proof);
        else if (part == 0) files(proof);
        else if (part == 1) tones(proof);
        else if (part == 2) ways(proof);
        else page(proof, Page.of(account, part % KIND - PAGES), part / KIND);
        return proof.run();
    }

    private static void end(Proof proof) {
        proof.then(0, () -> {
            for (Map.Entry<Theme.ThemeInfo, Integer> own : ACCENTS.entrySet()) accent(own.getKey(), own.getValue());
            ACCENTS.clear();
            change(before, -1);
        }).then(CHANGE, () -> {
            for (String name : MADE) if (Theme.getTheme(name + ".attheme") != null) Theme.deleteTheme(Theme.getTheme(name + ".attheme"));
            Theme.selectedAutoNightType = automatic;
            Theme.saveAutoNightThemeConfig();
            Proof.that(Theme.getActiveTheme() == before, "the theme from before is on again", Theme.getActiveTheme().getName());
            before = null;
        });
    }

    // region themes

    /** As choosing it in the list does. accent: -1 leaves the one it has */
    private static void change(Theme.ThemeInfo theme, int accent) {
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, false, null, accent);
    }

    private static void accent(Theme.ThemeInfo theme, int accent) {
        theme.setCurrentAccentId(accent);
        Theme.saveThemeAccents(theme, true, false, true, false);
    }

    /** What else comes with the app. */
    private static List<Theme.ThemeInfo> others() {
        final List<Theme.ThemeInfo> others = new ArrayList<>();
        for (Theme.ThemeInfo theme : Theme.themes) if (theme.pathToFile == null && !Arrays.asList(OFFICIAL).contains(theme.name)) others.add(theme);
        return others;
    }

    /** One of Telegram, or a made-up one, which is imported the first time. */
    private static Theme.ThemeInfo theme(String name) throws IOException {
        if (Theme.getTheme(name) != null) return Theme.getTheme(name);
        return Theme.getTheme(name + ".attheme") != null ? Theme.getTheme(name + ".attheme") : sent(name, text(name));
    }

    private static Theme.ThemeInfo sent(String name, String text) throws IOException {
        final File file = new File(ApplicationLoader.applicationContext.getCacheDir(), name);
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return Theme.applyThemeFile(file, name, null, false);
    }

    private static String text(String name) throws IOException {
        switch (name) {
            case STRONG:
                return "actionBarDefault=#ff2e7d32\nactionBarDefaultTitle=#ffffffff\nactionBarDefaultIcon=#ffffffff\nactionBarDefaultSubtitle=#ffc8e6c9\nactionBarDefaultSelector=#ff1b5e20\nactionBarDefaultSearch=#ffffffff\n"
                        + "actionBarDefaultSearchPlaceholder=#ffa5d6a7\nactionBarDefaultArchived=#ff455a64\nactionBarDefaultArchivedTitle=#ffffffff\nactionBarDefaultArchivedIcon=#ffffffff\nactionBarTabActiveText=#ffffffff\n"
                        + "actionBarTabUnactiveText=#ffa5d6a7\nactionBarTabLine=#ffffffff\nfeaturedStickers_addButton=#ff1b5e20\nchats_actionBackground=#ff1b5e20\ntelegram_color_dialogsLogo=#ffffffff\n"
                        + "actionBarActionModeDefault=#ff1b5e20\nactionBarActionModeDefaultIcon=#ffffffff\n";
            case DEEP:
                final StringBuilder night = new StringBuilder(new String(Files.readAllBytes(Theme.getAssetFile("night.attheme").toPath()), StandardCharsets.UTF_8));
                if (night.charAt(night.length() - 1) != '\n') night.append('\n');
                for (String key : new String[]{"windowBackgroundWhite", "windowBackgroundGray", "actionBarDefault", "actionBarDefaultArchived", "actionBarDefaultSubmenuBackground", "chat_topPanelBackground", "chat_messagePanelBackground", "dialogBackground"}) night.append(key).append("=#ff000000\n");
                return night.toString();
            case FIVE:
                return "actionBarDefault=#ffd32f2f\nactionBarDefaultTitle=#ffffffff\nactionBarDefaultIcon=#ffffffff\nactionBarDefaultSubtitle=#ffffcdd2\nfeaturedStickers_addButton=#ff8e24aa\n";
            default:
                return "windowBackgroundWhite=#ffff6600\nwindowBackgroundWhiteBlackText=#ffffffff\nactionBarDefault=#ffff6600\nactionBarDefaultTitle=#ffffffff\nactionBarDefaultIcon=#ffffffff\nfeaturedStickers_addButton=#ff229af0\n";
        }
    }

    // endregion
    // region files

    /** Read strictly: a line with a foreign end is enough to make a colour transparent. */
    private static void files(Proof proof) {
        for (Theme.ThemeInfo theme : Theme.themes) {
            if (theme.pathToFile != null || theme.assetName == null) continue;
            final String name = theme.getName();
            proof.then(0, () -> change(theme, -1)).then(CHANGE, () -> {
                final List<String> strange = new ArrayList<>();
                final SparseIntArray file = read(Theme.getAssetFile(theme.assetName), strange), memory = (SparseIntArray) SaveTest.field(Theme.class, "currentColorsNoAccent");
                Proof.that(strange.isEmpty(), name + ": every line of its file is a colour, and nothing else", strange.size() + " others, the first: " + strange);
                final StringBuilder wrong = new StringBuilder();
                for (int i = 0; i < file.size(); i++) if (memory.get(file.keyAt(i), ~file.valueAt(i)) != file.valueAt(i)) wrong.append(ThemeColors.getStringName(file.keyAt(i))).append(' ');
                Proof.that(file.size() > 90 && wrong.length() == 0, name + ": all " + file.size() + " colours are in memory as they are in the file", wrong);
            });
        }
    }

    private static SparseIntArray read(File file, List<String> strange) throws IOException {
        final SparseIntArray colors = new SparseIntArray();
        for (String line : new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).split("\n")) {
            if (line.isEmpty()) continue;
            if (!line.matches("\\w+=(-?\\d+|#\\p{XDigit}{6,8})")) {
                strange.add(line.replace("\r", "\\r"));
                continue;
            }
            final int at = line.indexOf('='), key = ThemeColors.stringKeyToInt(line.substring(0, at));
            final String value = line.substring(at + 1);
            if (key >= 0) colors.put(key, value.startsWith("#") ? Color.parseColor(value) : Integer.parseInt(value));
        }
        return colors;
    }

    // endregion
    // region colours of glass

    private static void tones(Proof proof) {
        for (String name : OFFICIAL) {
            final Theme.ThemeInfo theme = Theme.getTheme(name);
            final int own = theme.currentAccentId, all = theme.themeAccents.size();
            final Set<Integer> accents = new LinkedHashSet<>(Arrays.asList(own, theme.themeAccents.get(all / 3).id, theme.themeAccents.get(all * 2 / 3).id));
            for (int accent : accents) proof.then(0, () -> change(theme, accent)).then(CHANGE, () -> asBefore(name + ", accent " + accent));
            proof.then(0, () -> accent(theme, own));
        }
        for (String name : MADE) proof.then(0, () -> change(theme(name), -1)).then(CHANGE, () -> readable(name));
        for (Theme.ThemeInfo theme : others()) proof.then(0, () -> change(theme, -1)).then(CHANGE, () -> asBefore(theme.getName()));
    }

    /** What keeps themes from files readable changes nothing in those that come with the app. */
    private static void asBefore(String what) {
        final int accent = Theme.getColor(Theme.key_featuredStickers_addButton), title = Theme.getColor(Theme.key_actionBarDefaultTitle), icon = Theme.getColor(Theme.key_actionBarDefaultIcon);
        final int[] now = {GlassTint.accent(), GlassTint.onAccent(null), BarColors.onPage(Theme.key_actionBarDefaultTitle, null), BarColors.onPage(Theme.key_actionBarDefaultIcon, null), BarColors.inMenu(null), BarColors.PAGE.getColor(Theme.key_telegram_color_dialogsLogo)};
        final int[] wanted = {accent, Theme.getColor(Theme.key_featuredStickers_buttonText), title, icon, title, Theme.getColor(Theme.key_telegram_color_dialogsLogo)};
        Proof.that(Arrays.equals(now, wanted), what + ": glass and titles have the colours of the theme", names(now) + "instead of " + names(wanted));
        final int text = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), page = Theme.getColor(Theme.key_windowBackgroundWhite), key = GlassTint.quiet(text, Theme.key_windowBackgroundWhite, null);
        Proof.that(Readable.contrast(text, key) >= Readable.contrast(text, page) * .6, what + ": the glass of a key does not hide its number", names(text, key, page));
        titles(what, true);
    }

    private static void readable(String what) {
        final int window = Theme.getColor(Theme.key_windowBackgroundWhite), menu = Theme.getColor(Theme.key_actionBarDefaultSubmenuBackground);
        final double title = Readable.contrast(BarColors.onPage(Theme.key_actionBarDefaultTitle, null), window), row = Readable.contrast(BarColors.inMenu(null), menu), app = Readable.contrast(BarColors.PAGE.getColor(Theme.key_telegram_color_dialogsLogo), window);
        Proof.that(title >= least(window, Theme.key_actionBarDefault) && row >= Readable.READ && app >= least(window, Theme.key_actionBarDefault) - .3, what + ": so can a title on the page, the rows of the main menu and the name of the app", String.format(Locale.US, "%.2f %.2f %.2f", title, row, app));
        titles(what, false);
        late(what);
    }

    /** On the colour that a theme made its titles for, its taste counts. */
    private static double least(int ground, int home) {
        return ground == Theme.getColor(home) ? Readable.SEEN : Readable.READ;
    }

    /** In a bar of every colour that pages give theirs. same: it is the colour of the theme everywhere */
    private static void titles(String what, boolean same) {
        final StringBuilder bad = new StringBuilder();
        for (boolean blurred : new boolean[]{false, true}) {
            final ActionBar bar = new ActionBar(LaunchActivity.instance);
            bar.blurredBackground = blurred;
            for (int page : new int[]{Theme.key_actionBarDefault, Theme.key_windowBackgroundGray, Theme.key_dialogBackground, Theme.key_windowBackgroundWhite}) {
                final int ground = Theme.getColor(page);
                bar.setBackgroundColor(ground);
                for (int key : new int[]{Theme.key_actionBarDefaultTitle, Theme.key_actionBarDefaultIcon, Theme.key_actionBarDefaultSearch}) {
                    final int color = BarColors.of(bar, null).getColor(key);
                    if (same ? color != Theme.getColor(key) : Readable.contrast(color, ground) < least(ground, Theme.key_actionBarDefault)) bad.append(ThemeColors.getStringName(key)).append(" on ").append(ThemeColors.getStringName(page)).append(' ').append(names(color, ground)).append("; ");
                }
            }
            // the chat list selects in a bar of its own colour
            final int sign = BarColors.plain(bar, null).getColor(Theme.key_actionBarActionModeDefaultIcon), page = Theme.getColor(Theme.key_windowBackgroundWhite);
            if (same ? sign != Theme.getColor(Theme.key_actionBarActionModeDefaultIcon) : Readable.contrast(sign, page) < least(page, Theme.key_actionBarActionModeDefault)) bad.append("a selection ").append(names(sign));
        }
        Proof.that(bad.length() == 0, what + (same ? ": a title bar in any colour of a page has the signs of the theme" : ": a title bar can be read in every colour that a page gives it"), bad);
    }

    /** In a change of the theme some titles are asked for before their bar has its new colour. */
    private static void late(String what) {
        final ActionBar bar = new ActionBar(LaunchActivity.instance);
        final int title = Theme.getColor(Theme.key_actionBarDefaultTitle);
        bar.setBackgroundColor(title);
        bar.setTitle("Title");
        final int first = bar.getTitleTextView().getTextColor();
        bar.setBackgroundColor(Theme.getColor(Theme.key_actionBarDefault));
        BarColors.shown(bar);
        Proof.that(first != title && bar.getTitleTextView().getTextColor() == title, what + ": a title that had to be another one on the old bar is its own again on the new", names(first, bar.getTitleTextView().getTextColor(), title));
    }

    private static String names(int... colors) {
        final StringBuilder all = new StringBuilder();
        for (int color : colors) all.append(String.format("%08x ", color));
        return all.toString();
    }

    // endregion
    // region the ways of a theme

    private static void ways(Proof proof) {
        final Theme.ThemeInfo day = Theme.getTheme("Day"), night = Theme.getCurrentNightTheme();
        proof.then(0, () -> {
            for (String name : MADE) theme(name);
            change(day, -1);
        }).then(CHANGE, () -> {
            // and with blanks round a sign and no end behind the last line
            sent(SENT, "actionBarDefault=#ff2e7d32\r\nactionBarDefaultTitle=#ffffffff\r\nfeaturedStickers_addButton = -14983648\r\nwindowBackgroundWhite=#fffff8e1");
            Proof.that(Theme.getColor(Theme.key_actionBarDefault) == 0xFF2E7D32 && Theme.getColor(Theme.key_windowBackgroundWhite) == 0xFFFFF8E1 && Theme.getColor(Theme.key_featuredStickers_addButton) == -14983648,
                    "a theme that was written on Windows has its colours", names(Theme.getColor(Theme.key_actionBarDefault), Theme.getColor(Theme.key_windowBackgroundWhite), Theme.getColor(Theme.key_featuredStickers_addButton)));
            change(day, -1);
        });
        preview(proof, day);
        // deleted while it is the theme of the night that is on
        proof.then(0, () -> {
            Theme.setCurrentNightTheme(Theme.getTheme(SENT + ".attheme"));
            Theme.applyTheme(Theme.getCurrentNightTheme(), true);
        }).then(CHANGE, () -> {
            Proof.that(Theme.getActiveTheme().getName().startsWith(SENT) && Theme.getCurrentTheme() == day, "a made-up theme of the night is on, Day is that of the day", Theme.getActiveTheme().getName() + ", " + Theme.getCurrentTheme().getName());
            Theme.deleteTheme(Theme.getActiveTheme());
        }).then(CHANGE, () -> {
            Proof.that(Theme.getActiveTheme() == Theme.getTheme("Dark Blue") && Theme.getCurrentTheme() == day, "deleted, it leaves the night to another dark one and the day as it was", Theme.getActiveTheme().getName() + ", " + Theme.getCurrentTheme().getName());
            Theme.setCurrentNightTheme(night);
            // now the one of the day, while the night is on
            sent(SENT, text(FIVE));
            Theme.applyTheme(night, true);
        }).then(CHANGE, () -> {
            Theme.deleteTheme(Theme.getTheme(SENT + ".attheme"));
            Proof.that(Theme.getActiveTheme() == night && Theme.getCurrentTheme() == Theme.getTheme("Blue"), "a theme of the day that is deleted at night is not waited for in the morning", Theme.getActiveTheme().getName() + ", " + Theme.getCurrentTheme().getName());
            change(day, -1);
        }).then(CHANGE, () -> {
            // the theme of an account
            sent(SENT, text(FIVE));
            own().setText(UserConfig.selectedAccount, SENT + ".attheme");
        }).then(CHANGE, () -> {
            Theme.deleteTheme(Theme.getTheme(SENT + ".attheme"));
            Proof.that(own().getText(UserConfig.selectedAccount).isEmpty() && Theme.getTheme(SENT + ".attheme") == null, "an account whose own theme is deleted has the common one again", own().getText(UserConfig.selectedAccount));
            change(day, -1);
        });
        material(proof);
    }

    private static Setting own() throws Exception {
        return (Setting) SaveTest.field(AccountTheme.class, "own");
    }

    private static void preview(Proof proof, Theme.ThemeInfo day) {
        final int[] glass = new int[1];
        proof.then(CHANGE, () -> {
            glass[0] = GlassTint.accent();
            Theme.applyThemeTemporary(theme(FIVE), false);
        }).then(CHANGE, () -> {
            Proof.that(GlassTint.accent() == 0xFF8E24AA && glass[0] != 0xFF8E24AA, "a theme that is only looked at has its own glass", names(GlassTint.accent(), glass[0]));
            Theme.applyPreviousTheme();
        }).then(CHANGE, () -> Proof.that(Theme.getActiveTheme() == day && GlassTint.accent() == glass[0], "and leaves nothing behind when it is not taken", Theme.getActiveTheme().getName() + " " + names(GlassTint.accent(), glass[0])));
    }

    /** The two Material themes follow the phone, but only as long as they are what we made of them. */
    private static void material(Proof proof) {
        final SharedPreferences prefs = Setting.prefs();
        final String light = "Material.attheme", dark = "Material Dark.attheme";
        final int written = prefs.getInt("material_theme_written", 0);
        final File file = new File(ApplicationLoader.getFilesDirFixed(), light);
        final String edited = "wallpaperFileOffset=-1\nactionBarDefault=#ff2e7d32\n";
        proof.then(0, () -> change(theme(STRONG), -1)).then(CHANGE, () -> {
            final int accent = GlassTint.accent();
            Files.write(file.toPath(), edited.getBytes(StandardCharsets.UTF_8));
            prefs.edit().putInt("material_theme_written", 0).commit();
            MaterialTheme.refresh();
            Proof.that(Theme.getActiveTheme() == theme(STRONG) && GlassTint.accent() == accent, "other colours of the phone leave a theme alone that is not ours", Theme.getActiveTheme().getName());
            Proof.that(prefs.getInt("material_theme_written", 0) == written && edited.equals(contents(file)), "and a Material theme that was changed by hand stays so", contents(file).length() + " characters");
            Theme.deleteTheme(Theme.getTheme(dark));
            prefs.edit().putInt("material_theme_written", 0).commit();
            MaterialTheme.refresh();
            Proof.that(Theme.getTheme(dark) == null, "one that was deleted stays away", "it is back");
            Theme.deleteTheme(Theme.getTheme(light));
            MaterialTheme.chosen();
        }).then(CHANGE, () -> Proof.that(Theme.getTheme(light) != null && Theme.getTheme(dark) != null && contents(file).length() > edited.length(), "without both, a colour chosen in the settings brings them back", Theme.themes.size() + " themes"))
                .then(0, () -> before = Theme.getTheme(before.getKey()) != null ? Theme.getTheme(before.getKey()) : Theme.getTheme("Day"));
    }

    private static String contents(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    // endregion
    // region pages

    private static final class Page {

        final String name;
        final Proof.Step open, close;
        /** Where every text and every sign is ours or stands in a title bar. */
        final Supplier<View> ours;
        /** What it is opened from. */
        Page on;

        Page(String name, Proof.Step open, Proof.Step close, Supplier<View> ours) {
            this.name = name;
            this.open = open;
            this.close = close;
            this.ours = ours;
        }

        private Page on(Page on) {
            this.on = on;
            return this;
        }

        private static Page of(int account, int i) {
            final Page home = new Page("home", () -> Proof.show(new MainTabsActivity()), CareTest::finish, () -> LaunchActivity.getLastFragment().getFragmentView());
            final Page chat = new Page("chat", () -> TestReceiver.open(account, PERSON), CareTest::finish, () -> front().getActionBar());
            switch (i) {
                case 0:
                    return home;
                case 1:
                    return chat;
                case 2:
                    return new Page("menu", () -> Proof.called(R.string.AccDescrMoreOptions).performClick(), Proof::closePopup, CareTest::newest).on(home);
                case 3:
                    return new Page("chatmenu", () -> Proof.called(R.string.AccDescrMoreOptions).performClick(), () -> front().getActionBar().closeMenuOverlay(false), CareTest::newest).on(chat);
                case 4:
                    return new Page("attach", CareTest::attach, () -> Proof.chat().chatAttachAlert.dismissInternal(), CareTest::newest).on(chat);
                case 5:
                    return new Page("emoji", () -> ((View) SaveTest.field(Proof.chat().getChatActivityEnterView(), "emojiButton")).performClick(), () -> Proof.chat().getChatActivityEnterView().hidePopup(false), () -> Proof.chat().getChatActivityEnterView().getEmojiView()).on(chat);
                case 6:
                    return new Page("dialog", CareTest::ask, () -> dialog.dismiss(), CareTest::newest).on(home);
                case 7:
                    return new Page("settings", () -> Proof.show(new NekoSettingsActivity()), CareTest::finish, () -> front().getFragmentView());
                case 8:
                    return new Page("profile", () -> profile(), CareTest::finish, () -> front().getFragmentView());
                case 9:
                    return new Page("queue", () -> Proof.show(new QueuePage(DownloadQueue.MAIN)), CareTest::finish, () -> front().getFragmentView());
                default:
                    return new Page("passcode", CareTest::lock, CareTest::unlock, CareTest::newest);
            }
        }
    }

    private static BaseFragment front() {
        return LaunchActivity.getLastFragmentIncludeMainTabs();
    }

    private static View newest() {
        final List<View> windows = AndroidUtilities.allGlobalViews();
        return windows.get(windows.size() - 1);
    }

    private static void finish() {
        LaunchActivity.getLastFragment().finishFragment(false);
    }

    private static void profile() {
        final Bundle args = new Bundle();
        args.putLong("chat_id", GROUP);
        Proof.show(new ProfileActivity(args));
    }

    private static void ask() {
        dialog = new AlertDialog.Builder(front().getParentActivity(), front().getResourceProvider()).setTitle("Question").setMessage("What is written here can be read in every theme.").setPositiveButton("Delete", null).setNegativeButton("Cancel", null).create();
        front().showDialog(dialog);
    }

    private static void attach() throws Exception {
        // it would ask for its permission first
        SharedConfig.inappCamera = false;
        final Method open = ChatActivity.class.getDeclaredMethod("openAttachMenu");
        open.setAccessible(true);
        open.invoke(Proof.chat());
    }

    private static PasscodeViewDialog passcode() throws Exception {
        return (PasscodeViewDialog) SaveTest.field(LaunchActivity.instance, "passcodeDialog");
    }

    /** Android gives no picture of a page that is kept secret. */
    private static void lock() throws Exception {
        LaunchActivity.instance.showPasscodeActivity(false, false, 0, 0, null, null);
        seen();
    }

    /** No picture can be taken of the page as it is. */
    private static void seen() {
        try {
            passcode().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } catch (Exception e) {
            Proof.that(false, "the page of the code can be photographed", e.toString());
        }
    }

    private static void unlock() throws Exception {
        final PasscodeViewDialog lock = passcode();
        final PasscodeView view = lock.passcodeView;
        ((PasscodeView.PasscodeViewDelegate) SaveTest.field(view, "delegate")).didAcceptedPassword(view);
        view.setVisibility(View.GONE);
        // "dismiss" is the key Back here, and that leaves the app
        lock.close();
        SharedConfig.appLocked = false;
    }

    /** Open while the theme becomes another one, measured, then opened again: both pictures are the same. */
    private static void page(Proof proof, Page page, int kind) {
        proof.then(0, () -> change(Theme.getTheme("Day"), -1)).then(CHANGE, () -> {
            if (page.on != null) page.on.open.run();
        }).then(page.on == null ? 0 : SETTLES, page.open).then(SETTLES, () -> live = null);
        final List<String> themes = new ArrayList<>(Arrays.asList(kind == 0 ? new String[]{STRONG, DEEP, FIVE} : kind == 3 ? new String[0] : OFFICIAL));
        if (kind == 0 && "home".equals(page.name)) themes.add("Day");
        if (kind == 3) for (Theme.ThemeInfo theme : others()) themes.add(theme.getKey());
        for (String name : themes) {
            final String what = name + (kind == 2 ? " 2" : "") + ", " + page.name;
            twice(proof.then(0, () -> {
                final Theme.ThemeInfo theme = theme(name);
                if (kind == 2 && !ACCENTS.containsKey(theme)) ACCENTS.put(theme, theme.currentAccentId);
                change(theme, kind == 2 ? theme.themeAccents.get(theme.themeAccents.size() / 3).id : -1);
            }).then(CHANGE, CareTest::look)).then(0, () -> {
                live = new Bitmap[]{earlier, picture};
                measure(what, page.ours.get());
                if (page.on == null && !"passcode".equals(page.name)) bars(what);
                page.close.run();
            });
            twice(proof.then(SHUT, page.open).then(SETTLES, CareTest::look)).then(0, () -> {
                final String places = differs(live[0], live[1], earlier, picture), file = "tc-" + what.replace("tc-", "").replace(", ", "-").replace(" ", "");
                if (!places.isEmpty()) keep(live[1], file + "-live");
                // a menu that is open in this moment keeps its glass until it is closed
                if (!"menu".equals(page.name)) Proof.that(places.isEmpty(), what + ": open while the theme changed, it looks as when it is opened again", places);
                keep(picture, file);
            });
        }
        proof.then(0, page.close).then(SHUT, () -> {
            if (page.on != null) page.on.close.run();
        }).then(SHUT, () -> {
            picture = earlier = null;
            live = null;
        });
    }

    /** Waits for the picture and takes a second one: what moves by itself is not the same in both. */
    private static Proof twice(Proof proof) {
        return proof.until(LONGEST, () -> picture != null).then(MOMENT, () -> {
            earlier = picture;
            look();
        }).until(LONGEST, () -> picture != null);
    }

    private static void look() {
        picture = null;
        if (LaunchActivity.getLastFragment() instanceof ChatActivity && Proof.chat().getChatActivityEnterView().getEditField() != null) Proof.chat().getChatActivityEnterView().getEditField().setCursorVisible(false);
        final Runnable take = () -> Finger.screen(1, seen -> picture = seen);
        if (!SharedConfig.appLocked) {
            take.run();
            return;
        }
        // the page asks for secrecy once more whenever its window is laid out anew
        seen();
        AndroidUtilities.runOnUIThread(take, MOMENT);
    }

    private static void keep(Bitmap seen, String name) {
        Utilities.globalQueue.postRunnable(() -> {
            try (FileOutputStream out = new FileOutputStream(new File(ApplicationLoader.applicationContext.getExternalFilesDir("care"), name + ".png"))) {
                seen.compress(Bitmap.CompressFormat.PNG, 100, out);
            } catch (IOException e) {
                Proof.say("no picture: " + e);
            }
        });
    }

    // endregion
    // region measuring

    private static void measure(String what, View root) {
        final List<View> all = new ArrayList<>();
        collect(root, all);
        int measured = 0;
        final StringBuilder bad = new StringBuilder();
        for (View view : all) {
            final Rect place = place(view);
            if (place == null) continue;
            measured++;
            final double contrast = contrast(place);
            if (contrast < SEEN) bad.append(String.format(Locale.US, "%s %.2f at %d %d; ", name(view), contrast, place.left, place.top));
        }
        Proof.that(measured > 0 && bad.length() == 0, what + ": texts and signs can be seen on what is behind them", measured + " measured, not seen: " + bad);
    }

    private static String name(View view) {
        final String text = Proof.texts(view);
        return text.isEmpty() ? view.getClass().getSimpleName() + " " + view.getContentDescription() : text;
    }

    private static void collect(View view, List<View> to) {
        // emoji have their own colours
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() < .95f || view.getScaleX() < .9f || view instanceof EmojiView.ImageViewEmoji) return;
        // these two have the plain colours of the theme, as in Telegraph, also where these are pale
        if (view instanceof FragmentFloatingButton || view instanceof FilterTabsView) return;
        final boolean sign = view instanceof ImageView && ((ImageView) view).getDrawable() != null && view.getWidth() <= dp(60);
        if (view.isEnabled() && (sign || view instanceof TextView && ((TextView) view).length() > 0 || view instanceof SimpleTextView && !Proof.texts(view).isEmpty())) to.add(view);
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) collect(((ViewGroup) view).getChildAt(i), to);
    }

    /** Its letters on the screen, or the middle of a sign; null when they are not all there. */
    private static Rect place(View view) {
        final int[] at = new int[2], inWindow = new int[2];
        view.getLocationOnScreen(at);
        view.getLocationInWindow(inWindow);
        final Rect shown = new Rect(), place = new Rect(0, 0, view.getWidth(), view.getHeight());
        if (!view.getGlobalVisibleRect(shown)) return null;
        shown.offset(at[0] - inWindow[0], at[1] - inWindow[1]);
        final Layout text = view instanceof TextView ? ((TextView) view).getLayout() : null;
        if (text != null) {
            final int left = ((TextView) view).getTotalPaddingLeft(), top = ((TextView) view).getTotalPaddingTop();
            place.set(left + (int) text.getLineLeft(0), top + text.getLineTop(0), left + (int) text.getLineRight(0), top + text.getLineBottom(0));
        } else if (view instanceof SimpleTextView) {
            final SimpleTextView line = (SimpleTextView) view;
            final int left = line.getTextStartX() - (int) line.getX(), top = (line.getHeight() - line.getTextHeight()) / 2;
            place.set(left, top, left + line.getTextWidth(), top + line.getTextHeight());
        } else if (view instanceof ImageView) {
            place.inset(Math.max(0, (place.width() - dp(24)) / 2), Math.max(0, (place.height() - dp(24)) / 2));
        }
        place.offset(at[0], at[1]);
        final int whole = place.width() * place.height();
        final boolean there = place.intersect(shown) && place.intersect(0, 0, picture.getWidth(), picture.getHeight());
        return there && whole > 0 && place.width() * place.height() > whole * .8f ? place : null;
    }

    /** Between the colour that most of the place has and the one farthest from it. */
    private static double contrast(Rect place) {
        final int[] pixels = new int[place.width() * place.height()];
        picture.getPixels(pixels, 0, place.width(), place.left, place.top, place.width(), place.height());
        final SparseIntArray often = new SparseIntArray();
        for (int pixel : pixels) often.put(pixel & 0xF0F0F0, often.get(pixel & 0xF0F0F0) + 1);
        int ground = often.keyAt(0);
        for (int i = 0; i < often.size(); i++) if (often.valueAt(i) > often.get(ground)) ground = often.keyAt(i);
        double most = 1;
        for (int i = 0; i < often.size(); i++) if (often.valueAt(i) >= Math.max(3, pixels.length / 400)) most = Math.max(most, Readable.contrast(often.keyAt(i) | 0xFF080808, ground | 0xFF080808));
        return most;
    }

    /** The icons of the system are not in the picture, but it is known whether they are black or white. */
    private static void bars(String what) {
        final int flags = LaunchActivity.instance.getWindow().getDecorView().getSystemUiVisibility();
        final double top = icons((flags & View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) != 0, dp(4)), bottom = icons((flags & View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) != 0, picture.getHeight() - dp(4));
        Proof.that(top >= SEEN && bottom >= SEEN, what + ": the icons of the system can be seen above and below it", String.format(Locale.US, "%.2f %.2f", top, bottom));
    }

    private static double icons(boolean black, int y) {
        return Readable.contrast(black ? BLACK : WHITE, picture.getPixel(picture.getWidth() / 3, y));
    }

    /** The part of the screen with everything that rests in both pairs of pictures and is not the same, "" without any. The edge with the scroll bar does not count, nor do single cells: the edge of something that moves. */
    private static String differs(Bitmap a, Bitmap b, Bitmap c, Bitmap d) {
        final int w = a.getWidth(), h = a.getHeight();
        final int[] one = pixels(a), two = pixels(b), three = pixels(c), four = pixels(d);
        final Rect all = new Rect();
        int cells = 0;
        for (int y = 0; y + CELL <= h; y += CELL) {
            for (int x = 0; x + CELL < w; x += CELL) {
                if (!isApart(two, four, w, x, y) || isApart(one, two, w, x, y) || isApart(three, four, w, x, y)) continue;
                cells++;
                all.union(x, y, x + CELL, y + CELL);
            }
        }
        return cells < 4 ? "" : cells + " places in " + all.toShortString();
    }

    private static int[] pixels(Bitmap seen) {
        final int[] all = new int[seen.getWidth() * seen.getHeight()];
        seen.getPixels(all, 0, seen.getWidth(), 0, 0, seen.getWidth(), seen.getHeight());
        return all;
    }

    /** One cell of two pictures: more than a twentieth of it differs. */
    private static boolean isApart(int[] a, int[] b, int w, int x, int y) {
        int apart = 0;
        for (int i = 0; i < CELL * CELL; i++) if (isApart(a[(y + i / CELL) * w + x + i % CELL], b[(y + i / CELL) * w + x + i % CELL])) apart++;
        return apart > CELL * CELL / 20;
    }

    private static boolean isApart(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) > APART || Math.abs(Color.green(a) - Color.green(b)) > APART || Math.abs(Color.blue(a) - Color.blue(b)) > APART;
    }

    // endregion
}
