package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.util.SparseIntArray;
import android.view.View;
import android.view.inspector.WindowInspector;

import androidx.core.graphics.ColorUtils;

import org.json.JSONObject;
import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.design.ColorChoice;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Paint.ColorPickerBottomSheet;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.ThemeEditorView;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.SettingsActivity;
import org.telegram.ui.ThemeActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** A pro theme from its making to its end: its pages, a color at once and in the file, what takes it back, a restart, and the file on its way out and in. */
public final class ProThemeTest {

    private static final String NAME = "Proof pro", USUAL = "Proof usual", COPY = "Proof copy.attheme", OTHER = "Proof other";
    /** The own color of the new theme and the second one, as the page offers them. */
    private static final int GREEN = 0xFF4CAF50, RED = 0xFFFF5252, BLUE = 0xFF1565C0;
    /** On each page one row that is no other's, and its color. */
    private static final int[] ROWS = {R.string.NekoTpHeader, R.string.NekoTpHeader, R.string.NekoTpRow, R.string.NekoTpList, R.string.NekoTpName, R.string.NekoTpBack};
    private static final int[] KEYS = {Theme.key_glass_targetMainTopPanel, Theme.key_chat_topPanelBackground, Theme.key_windowBackgroundWhite, Theme.key_actionBarDefaultSubmenuBackground, Theme.key_profile_title, Theme.key_windowBackgroundGray};
    private static final int[] COLORS = {0xFFE3F2FD, 0xFFE8F5E9, 0xFFFFF8E1, 0xFFFCE4EC, 0xFF4527A0, 0xFFEDE7F6};
    private static final String PICTURE = "WPS\npicture\nWPE\n";

    private ProThemeTest() {
    }

    public static String run(int account, int part) {
        final Proof proof = new Proof("themes3");
        if (part == 0) make(proof, account);
        else if (part == 1) colors(proof);
        else if (part == 2) back(proof);
        else if (part == 3) restarted(proof);
        else if (part == 4) out(proof, account);
        else if (part == 5) usual(proof);
        else if (part == 6) end(proof);
        else if (part == 20) painted(proof);
        else if (part == 21) seen(proof, new ContactsActivity(null));
        else if (part == 22) seen(proof, new SettingsActivity());
        else if (part == 23) seen(proof, new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
        else picture(proof, part - 10);
        return proof.run();
    }

    private static void make(Proof proof, int account) {
        final BaseFragment below = LaunchActivity.getLastFragment();
        final View old = below.getFragmentView();
        final boolean named = Theme.hasThemeKey(Theme.key_chat_serviceBackground);
        proof.then(0, () -> {
                    remember();
                    Hook.newTheme(below);
                })
                .then(1000, () -> {
                    Check.shows("a new theme is a usual one", Proof.page(), getString(R.string.NekoThemeBaseInfo), true);
                    Proof.row(getString(R.string.NekoThemePro));
                })
                .then(700, () -> {
                    Check.shows("and a pro one with the switch", Proof.page(), getString(R.string.NekoThemeProBase), true);
                    Proof.row(getString(R.string.NekoThemeCustom));
                })
                .then(700, () -> Check.press(LaunchActivity.instance.getWindow().getDecorView(), getString(R.string.Done)))
                .then(700, () -> {
                    Proof.write(NAME);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(2500, () -> {
                    final Theme.ThemeInfo made = Theme.getTheme(NAME);
                    Check.same("it is in use at once, with both colors of its own", "true ff4caf50 ff5252", (Theme.getActiveTheme() == made) + " " + hex(Theme.getColor(Theme.key_switchTrackChecked)) + " " + hex(Theme.getColor(Theme.key_chats_actionBackground) & 0xFFFFFF));
                    Check.same("they are in its file", "ff4caf50 ffff5252", hex(inFile(made, Theme.key_switchTrackChecked)) + " " + hex(inFile(made, Theme.key_chats_actionBackground)));
                    Check.same("and so is the mark", true, ProTheme.lines(made.pathToFile).startsWith("neko_pro=1\n"));
                    Check.same("a color that its base leaves to the background is left to it here too", named, Theme.getThemeFileValues(new File(made.pathToFile), null, null).indexOfKey(Theme.key_chat_serviceBackground) >= 0);
                    Check.same("the page below was built anew for it", "true false", (LaunchActivity.getLastFragment() == below) + " " + (below.getFragmentView() == old));
                    Check.same("Telegram's editor stays away", true, ThemeEditorView.getInstance() == null);
                    Check.same("and nobody else gets the theme", false, ((Map<?, ?>) SaveTest.field(MessagesController.getInstance(account), "uploadingThemes")).containsKey(made.pathToFile));
                    Proof.show(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
                })
                .then(1200, () -> menu(NAME))
                .then(600, () -> Proof.tap(getString(R.string.Edit)))
                .then(1500, () -> {
                    final String seen = Proof.page();
                    Check.same("Edit in its menu opens the pages", ThemePage.class, LaunchActivity.getLastFragment().getClass());
                    Check.shows("with the name of the theme", seen, "|" + NAME + "|", true);
                    for (ThemeRows.Page page : ThemeRows.SCREENS) Check.shows("a page for: " + getString(page.name), seen, "|" + getString(page.name) + "|", true);
                });
    }

    private static void colors(Proof proof) {
        final int[] looked = {0};
        proof.then(0, () -> Proof.row(getString(R.string.NekoThemeColor)))
                .then(700, () -> {
                    Check.same("Telegram's picker starts with the color in use", hex(GREEN), hex((int) SaveTest.field(picker(), "mColor")));
                    choose(BLUE);
                })
                .then(1000, () -> {
                    Check.same("the theme color changes what is made from it, and leaves what has a color of its own", hex(BLUE) + " " + hex(RED), hex(Theme.getColor(Theme.key_switchTrackChecked)) + " " + hex(Theme.getColor(Theme.key_chats_actionBackground)));
                    Check.same("in the file too", hex(BLUE) + " " + hex(RED), hex(inFile(Theme.getTheme(NAME), Theme.key_switchTrackChecked)) + " " + hex(inFile(Theme.getTheme(NAME), Theme.key_chats_actionBackground)));
                    table("with a theme color a table in a dark bubble", 0xFF1F5F3F, Color.WHITE);
                    read();
                    hold(getString(R.string.NekoThemeColor));
                })
                .then(1000, () -> {
                    Check.same("holding it brings back the one of the base", hex(before(Theme.key_switchTrackChecked)) + " " + hex(before(Theme.key_switchTrackChecked)), hex(Theme.getColor(Theme.key_switchTrackChecked)) + " " + hex(inFile(Theme.getTheme(NAME), Theme.key_switchTrackChecked)));
                    table("a table in a light bubble", 0xFFFFF3E0, Color.BLACK);
                    ColorChoice.any(LaunchActivity.getLastFragment(), 0x80112233, false, color -> looked[0] = color);
                })
                .then(700, () -> ((View) SaveTest.field(picker(), "doneView")).performClick())
                .then(700, () -> Check.same("a look at a color that shines through does not change it", 0, looked[0]));
        for (int i = 0; i < ROWS.length; i++) page(proof, i);
        final ThemeRows.Page settings = ThemeRows.SCREENS.get(5);
        proof.then(0, () -> Proof.row(getString(settings.name)))
                .then(800, () -> Proof.row(getString(R.string.NekoTpTitle)))
                .then(700, () -> choose(BLUE))
                .then(1000, () -> LaunchActivity.getLastFragment().finishFragment(false))
                .then(600, () -> {
                    final SimpleTextView text = (SimpleTextView) Proof.find(LaunchActivity.getLastFragment().getFragmentView(), v -> v instanceof SimpleTextView && getString(settings.name).equals(String.valueOf(((SimpleTextView) v).getText())));
                    Check.same("a page that was away has the new color when it comes back", hex(BLUE), hex(text.getTextColor()));
                    ask(Theme.getTheme(NAME), pro -> pro.reset(settings.rows().stream().filter(row -> row.name == R.string.NekoTpTitle).collect(Collectors.toList())));
                })
                .then(700, () -> {
                });
    }

    /** A right bubble and its text in these colors: a table in it follows them. */
    private static void table(String what, int bubble, int text) {
        final List<ThemeRows.Row> rows = ThemeRows.SCREENS.get(1).rows().stream().filter(row -> Arrays.asList(R.string.NekoTpRightBubble, R.string.NekoTpRightText).contains(row.name)).collect(Collectors.toList());
        ask(Theme.getTheme(NAME), pro -> {
            for (ThemeRows.Row row : rows) pro.set(row, row.name == R.string.NekoTpRightText ? text : bubble);
            Check.same(what + " can be read", true, contrast(text, Theme.getColor(Theme.key_chat_outTableBackground)) >= 3);
            pro.reset(rows);
        });
    }

    /** Theme colors that are very light or very dark. */
    private static void read() {
        ask(Theme.getTheme(NAME), pro -> {
            final StringBuilder faint = new StringBuilder();
            for (int color : new int[]{GREEN, 0xFFFF9800, 0xFFFFEB3B, 0xFF4A148C}) {
                pro.set(ThemeRows.THEME, color);
                final int page = Theme.getColor(Theme.key_windowBackgroundWhite);
                if (contrast(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader), page) < 3) faint.append(" header ").append(hex(color));
                if (contrast(Theme.getColor(Theme.key_glass_tabSelectedText), page) < 3) faint.append(" tab ").append(hex(color));
                if (contrast(Theme.getColor(Theme.key_chat_messageTextOut), Theme.getColor(Theme.key_chat_outBubble)) < 3) faint.append(" bubble ").append(hex(color));
                if (contrast(Theme.getColor(Theme.key_undo_cancelColor), Theme.getColor(Theme.key_undo_background)) < 3) faint.append(" undo ").append(hex(color));
            }
            Check.same("texts can be read with every theme color", "", faint.toString());
        });
    }

    private static double contrast(int text, int behind) {
        return ColorUtils.calculateContrast(text | 0xFF000000, behind | 0xFF000000);
    }

    private static void page(Proof proof, int i) {
        final ThemeRows.Page page = ThemeRows.SCREENS.get(i);
        final String name = getString(page.name);
        proof.then(0, () -> Proof.row(name))
                .then(800, () -> {
                    final String seen = Proof.page();
                    int missing = 0;
                    for (ThemeRows.Row row : page.rows()) if (!seen.contains("|" + getString(row.name) + "|")) missing++;
                    Check.same(name + " has all its " + page.rows().size() + " rows", 0, missing);
                    Proof.row(getString(ROWS[i]));
                })
                .then(700, () -> choose(COLORS[i]))
                .then(1000, () -> {
                    Check.same(name + ": a color is there at once and in the file", hex(COLORS[i]) + " " + hex(COLORS[i]), hex(Theme.getColor(KEYS[i])) + " " + hex(inFile(Theme.getTheme(NAME), KEYS[i])));
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(600, () -> {
                });
    }

    private static void back(Proof proof) {
        proof.then(0, () -> {
                    Check.same("each page keeps its own", colorsFrom(0), now(0));
                    Check.same("an old header has the color of the page", hex(COLORS[5]), hex(Theme.getColor(Theme.key_actionBarDefault)));
                })
                .then(0, () -> Proof.row(getString(ThemeRows.SCREENS.get(0).name)))
                .then(800, () -> hold(getString(ROWS[0])))
                .then(1000, () -> {
                    Check.same("holding a row resets this one alone", hex(before(KEYS[0])) + " " + colorsFrom(1), hex(Theme.getColor(KEYS[0])) + " " + now(1));
                    Check.same("in the file too", hex(before(KEYS[0])), hex(inFile(Theme.getTheme(NAME), KEYS[0])));
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(600, () -> Proof.row(getString(ThemeRows.SCREENS.get(1).name)))
                .then(800, () -> Proof.called(R.string.NekoTpResetPart).performClick())
                .then(600, () -> {
                    Check.shows("the reset of a section asks first", Proof.dialog(), formatString(R.string.NekoResetSectionText, getString(ThemeRows.SCREENS.get(1).name)), true);
                    Check.same("and does nothing before the answer", colorsFrom(1), now(1));
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(1000, () -> {
                    Check.same("it resets this section alone", hex(before(KEYS[1])) + " " + colorsFrom(2), hex(Theme.getColor(KEYS[1])) + " " + now(2));
                    LaunchActivity.getLastFragment().finishFragment(false);
                });
    }

    private static void restarted(Proof proof) {
        final Theme.ThemeInfo theme = Theme.getTheme(NAME);
        proof.then(0, () -> {
                    Check.same("after a restart the theme is in use with its colors", "true " + colorsFrom(2), (Theme.getCurrentTheme() == theme) + " " + now(2));
                    ProTheme.edit(LaunchActivity.getLastFragment(), theme, () -> Check.say("FAIL after a restart it is a usual theme"));
                })
                .then(1500, () -> {
                    Check.same("and still a pro one", ThemePage.class, LaunchActivity.getLastFragment().getClass());
                    Proof.called(R.string.NekoTpReset).performClick();
                })
                .then(600, () -> {
                    Check.shows("the reset of the whole theme asks first", Proof.dialog(), getString(R.string.NekoTpResetText), true);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(1200, () -> {
                    int other = 0;
                    for (int key : KEYS) if (Theme.getColor(key) != before(key) || inFile(theme, key) != before(key)) other++;
                    Check.same("it brings back all colors of the base, at once and in the file", 0, other);
                    Check.same("also of the button that got its color when the theme was made", hex(before(Theme.key_chats_actionBackground)), hex(Theme.getColor(Theme.key_chats_actionBackground)));
                    Check.same("and names no color as changed", "neko_pro=1\nneko_color=0\n", ProTheme.lines(theme.pathToFile));
                    LaunchActivity.getLastFragment().finishFragment(false);
                });
    }

    /** The file goes out and comes back as another theme, which then gets a new name by its link. The first one is no longer in use, and is changed all the same. A backup has it too. */
    private static void out(Proof proof, int account) {
        final Theme.ThemeInfo theme = Theme.getTheme(NAME);
        final ThemeRows.Row row = ThemeRows.SCREENS.get(2).rows().get(0);
        final Theme.ThemeInfo[] used = {null};
        proof.then(0, () -> ask(theme, pro -> pro.set(row, COLORS[2])))
                .then(1500, () -> {
                    final File sent = new File(AndroidUtilities.getCacheDir(), COPY);
                    AndroidUtilities.copyFile(new File(theme.pathToFile), sent);
                    Theme.applyThemeFile(sent, COPY, null, false);
                    ask(Theme.getTheme(COPY), pro -> {
                        Check.same("a file that comes back is a pro theme", true, pro != null);
                        Check.same("with its color", hex(COLORS[2]), hex(pro.color(row)));
                    });
                })
                .then(1000, () -> {
                    final TLRPC.TL_theme link = new TLRPC.TL_theme();
                    link.id = 42;
                    link.title = OTHER;
                    link.slug = "proof";
                    Theme.setThemeUploadInfo(Theme.getTheme(COPY), null, link, account, false);
                    final Theme.ThemeInfo other = Theme.getTheme("remote42");
                    Check.same("it can get another name", OTHER, other.getName());
                    ask(other, pro -> {
                        Check.same("and stays a pro theme", true, pro != null);
                        pro.reset(ThemeRows.SCREENS.get(2).rows());
                    });
                })
                .then(1500, () -> {
                    Check.same("a reset there knows the base", hex(before(KEYS[2])), hex(inFile(Theme.getTheme("remote42"), KEYS[2])));
                    ProTheme.edit(LaunchActivity.getLastFragment(), theme, () -> Check.say("FAIL a theme that is not in use is a usual one"));
                })
                .then(1200, () -> Proof.row(getString(ThemeRows.SCREENS.get(2).name)))
                .then(800, () -> Proof.row(getString(ROWS[2])))
                .then(700, () -> choose(BLUE))
                .then(1200, () -> {
                    Check.same("a theme that is not in use gets its color in the file", hex(BLUE), hex(inFile(theme, KEYS[2])));
                    Check.same("and what is seen stays", hex(before(KEYS[2])), hex(Theme.getColor(KEYS[2])));
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .then(300, () -> LaunchActivity.getLastFragment().finishFragment(false))
                .then(300, () -> {
                    Theme.deleteTheme(Theme.getTheme("remote42"));
                    used[0] = Theme.getActiveTheme();
                    final JSONObject saved = new ThemeBackup().save(account);
                    Theme.deleteTheme(theme);
                    new ThemeBackup().load(account, saved);
                })
                .then(1500, () -> {
                    final Theme.ThemeInfo again = Theme.getTheme(NAME);
                    Check.same("a backup brings a deleted theme back with its mark and its color", "true " + hex(BLUE), (again != theme && ProTheme.lines(again.pathToFile).startsWith("neko_pro=1\n")) + " " + hex(inFile(again, KEYS[2])));
                    Check.same("and what is in use stays", used[0], Theme.getActiveTheme());
                });
    }

    /** What Telegram does with its own kind of theme stays. */
    private static void usual(Proof proof) {
        proof.then(0, () -> {
                    Theme.createNewTheme(USUAL);
                    Check.same("a usual theme has no lines of ours", "", ProTheme.lines(Theme.getTheme(USUAL).pathToFile));
                    Proof.show(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC));
                })
                .then(1200, () -> menu(USUAL))
                .then(600, () -> Proof.tap(getString(R.string.Edit)))
                .then(1500, () -> {
                    Check.same("Edit opens Telegram's editor for it", "true ThemeActivity", (ThemeEditorView.getInstance() != null) + " " + LaunchActivity.getLastFragment().getClass().getSimpleName());
                    if (ThemeEditorView.getInstance() != null) ThemeEditorView.getInstance().destroy();
                })
                .then(500, () -> {
                    final Theme.ThemeInfo pro = Theme.getTheme(NAME);
                    final String lines = ProTheme.lines(pro.pathToFile);
                    Theme.applyTheme(pro);
                    Theme.setColor(KEYS[4], RED, false);
                    Theme.saveCurrentTheme(pro, false, false, false);
                    Check.same("a pro theme that Telegram writes itself keeps our lines", lines + " " + hex(RED), ProTheme.lines(pro.pathToFile) + " " + hex(inFile(pro, KEYS[4])));
                    Theme.deleteTheme(Theme.getTheme(USUAL));
                    LaunchActivity.getLastFragment().finishFragment(false);
                });
    }

    /** A picture in the file, a disk without room, and a theme that is deleted while its page is open and its file is being written. */
    private static void end(Proof proof) {
        final Theme.ThemeInfo theme = Theme.getTheme(NAME);
        final File file = new File(theme.pathToFile), blocked = new File(file.getPath() + ".new");
        final ThemeRows.Row row = ThemeRows.SCREENS.get(2).rows().get(0);
        final long[] at = {0};
        final String[] full = {null};
        proof.then(0, () -> {
                    try (FileOutputStream add = new FileOutputStream(file, true)) {
                        add.write(PICTURE.getBytes());
                    }
                    Theme.applyTheme(theme);
                    ask(theme, pro -> pro.set(row, COLORS[1]));
                })
                .then(1500, () -> {
                    at[0] = picture(file);
                    Check.same("the picture of a theme stays in its file", PICTURE.substring(4), rest(file, at[0]));
                    ask(theme, pro -> pro.set(ThemeRows.SCREENS.get(5).rows().get(0), COLORS[5]));
                })
                .then(1500, () -> {
                    Check.same("and at its place when more colors come", at[0] + " " + PICTURE.substring(4), picture(file) + " " + rest(file, picture(file)));
                    Check.same("Telegram looks for it there", at[0], (long) (int) SaveTest.field(Theme.class, "themedWallpaperFileOffset"));
                    full[0] = rest(file, 0);
                    Check.same("no place for the new file", true, blocked.mkdir());
                    ask(theme, pro -> pro.set(row, COLORS[2]));
                })
                .then(1000, () -> {
                    Check.same("on a full disk the file stays as it was", true, full[0].equals(rest(file, 0)));
                    Check.shows("and the user is told", Proof.note(), getString(R.string.NekoTpFull), true);
                    ProTheme.edit(LaunchActivity.getLastFragment(), theme, () -> Check.say("FAIL it is a usual theme"));
                })
                .then(1200, () -> Proof.row(getString(ThemeRows.SCREENS.get(2).name)))
                .then(800, () -> Proof.row(getString(ROWS[2])))
                .then(700, () -> {
                    choose(COLORS[4]);
                    Theme.deleteTheme(theme);
                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.themeListUpdated);
                })
                .then(1500, () -> {
                    Check.same("the pages of a deleted theme close", false, LaunchActivity.getLastFragment() instanceof ThemePage);
                    Check.same("another one is in use", false, Theme.getActiveTheme() == theme);
                    Check.same("and no file is left", "false false", file.exists() + " " + blocked.exists());
                });
    }

    /** The first page, each other one, and the page for a new theme with its switch on. */
    private static void picture(Proof proof, int i) {
        proof.then(0, () -> {
                    while (LaunchActivity.getLastFragment() instanceof ThemePage) LaunchActivity.getLastFragment().finishFragment(false);
                    if (Theme.getTheme(NAME) == null) ProTheme.make(Theme.createNewTheme(NAME, false)).paint(BLUE, RED, true, false);
                    if (i > ThemeRows.SCREENS.size()) Hook.newTheme(LaunchActivity.getLastFragment());
                    else ask(Theme.getTheme(NAME), pro -> Proof.show(i == 0 ? new ThemePage(pro) : new ThemePage(pro, ThemeRows.SCREENS.get(i - 1))));
                })
                .then(1200, () -> {
                    if (i > ThemeRows.SCREENS.size()) Proof.row(getString(R.string.NekoThemePro));
                })
                .then(700, () -> {
                });
    }

    private static void seen(Proof proof, BaseFragment page) {
        proof.then(0, () -> Proof.show(page)).then(1500, () -> {
        });
    }

    /** Every row in a color of its own: what a row does not reach is seen on the pictures of the app. */
    private static void painted(Proof proof) {
        proof.then(0, () -> {
            while (LaunchActivity.getLastFragment() instanceof ThemePage) LaunchActivity.getLastFragment().finishFragment(false);
            ask(Theme.getTheme(NAME), pro -> {
                for (ThemeRows.Page page : ThemeRows.SCREENS) {
                    final int all = page.rows().size();
                    for (int i = 0; i < all; i++) pro.set(page.rows().get(i), Color.HSVToColor(new float[]{360f * i / all, 0.7f, i % 2 == 0 ? 0.95f : 0.6f}));
                }
            });
        }).then(4000, () -> {
        });
    }

    /** The menu of a theme among Telegram's chat settings. */
    private static void menu(String theme) throws Exception {
        final Object adapter = SaveTest.field(LaunchActivity.getLastFragment(), "listAdapter");
        final Method open = adapter.getClass().getDeclaredMethod("showOptionsForTheme", Theme.ThemeInfo.class);
        open.setAccessible(true);
        open.invoke(adapter, Theme.getTheme(theme));
    }

    private static void ask(Theme.ThemeInfo theme, Consumer<ProTheme> then) {
        ProTheme.find(theme, then);
    }

    private static ColorPickerBottomSheet picker() throws Exception {
        for (View window : WindowInspector.getGlobalWindowViews()) {
            final View view = Proof.find(window, v -> v.getClass().getName().equals(ColorPickerBottomSheet.class.getName() + "$ColorPickerView"));
            if (view != null) return (ColorPickerBottomSheet) SaveTest.field(view, "this$0");
        }
        return null;
    }

    /** As the finger does it: a color, and the button that is ready. */
    private static void choose(int color) throws Exception {
        final ColorPickerBottomSheet picker = picker();
        picker.setColor(color);
        ((View) SaveTest.field(picker, "doneView")).performClick();
    }

    private static void hold(String text) {
        final RecyclerListView list = (RecyclerListView) Proof.find(LaunchActivity.getLastFragment().getFragmentView(), v -> v instanceof RecyclerListView);
        for (int i = 0; i < list.getChildCount(); i++) {
            final View row = list.getChildAt(i);
            if (Check.find(row, text) == null) continue;
            list.longClickItem(row, list.getChildAdapterPosition(row));
            return;
        }
    }

    /** The colors before the theme was made: those of its base. They are asked for after a restart too. */
    private static SharedPreferences before() {
        return ApplicationLoader.applicationContext.getSharedPreferences("proof_themes3", Activity.MODE_PRIVATE);
    }

    private static void remember() {
        final SharedPreferences.Editor all = before().edit();
        for (int key : KEYS) all.putInt("" + key, Theme.getColor(key));
        for (int key : new int[]{Theme.key_switchTrackChecked, Theme.key_chats_actionBackground}) all.putInt("" + key, Theme.getColor(key));
        all.apply();
    }

    private static int before(int key) {
        return before().getInt("" + key, 0);
    }

    /** What a phone gets that reads this file: a color that it does not name is that of another key, or the usual one. */
    private static int inFile(Theme.ThemeInfo theme, int key) {
        final SparseIntArray colors = Theme.getThemeFileValues(new File(theme.pathToFile), null, null);
        final int other = Theme.getFallbackKeys().get(key, key);
        return Theme.getPreviewColor(colors, colors.indexOfKey(key) < 0 && colors.indexOfKey(other) >= 0 ? other : key);
    }

    private static long picture(File file) {
        return Theme.getThemeFileValues(file, null, null).get(Theme.key_wallpaperFileOffset, -1);
    }

    /** What stands in a file from here on. */
    private static String rest(File file, long at) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            in.getChannel().position(at);
            final byte[] all = new byte[(int) (file.length() - at)];
            int read = 0;
            for (int n; read < all.length && (n = in.read(all, read, all.length - read)) > 0; ) read += n;
            return new String(all);
        }
    }

    private static String colorsFrom(int first) {
        final StringBuilder all = new StringBuilder();
        for (int i = first; i < COLORS.length; i++) all.append(hex(COLORS[i])).append(' ');
        return all.toString();
    }

    private static String now(int first) {
        final StringBuilder all = new StringBuilder();
        for (int i = first; i < KEYS.length; i++) all.append(hex(Theme.getColor(KEYS[i]))).append(' ');
        return all.toString();
    }

    private static String hex(int color) {
        return Integer.toHexString(color);
    }
}
