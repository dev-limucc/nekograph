package org.nekograph.settings;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.core.Section;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.bubble.SideButtons;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.feature.chatmenu.ChatMenu;
import org.nekograph.feature.general.General;
import org.nekograph.feature.ghost.Ghost;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.select.ChatSelection;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The settings as somebody uses them: the order of the pages, the search, and the screens of backup and restore. */
public final class BaseTest {

    private static final String PAGES = "general dialogs chat forward contacts links storage draft_texts notifications toast timeline favorite_messages contact_changes special_contacts accounts auto_answer "
            + "profile app_lock lock_chats hidden hidden_accounts join_links privacy app_pattern ghost";
    private static final String NAME = "nekograph-2026-12-26.json", SECONDS = "{\"nekograph\":2,\"kind\":\"app\",\"parts\":{\"settings\":{\"settings\":{\"time_seconds\":1}}}}";

    private BaseTest() {
    }

    public static String run(int part) {
        final Proof proof = new Proof("base");
        if (part == 0) lists(proof);
        else if (part == 1) search(proof);
        else if (part == 2) menus(proof);
        else restore(proof);
        return proof.run();
    }

    private static void lists(Proof proof) {
        proof.then(0, () -> {
            final StringBuilder pages = new StringBuilder(), wrong = new StringBuilder();
            for (Section s : SettingsRegistry.sections()) if (s.parent == null) pages.append(s.id).append(' ');
            Check.same("the pages stand in Telegraph's order, ours behind them", PAGES, pages.toString().trim());
            for (SettingsRegistry.Hit hit : SettingsRegistry.hits()) if (hit.title().isEmpty() || hit.place().isEmpty() || hit.setting != null && hit.setting.row() == null) wrong.append(hit.key()).append(' ');
            Check.same("all that can be found has a name, a page and a row to go to", "", wrong);
            final StringBuilder lost = new StringBuilder(), twins = new StringBuilder();
            for (ItemSet set : new ItemSet[]{MainMenu.SET, ChatMenu.ITEMS, MessageMenu.ITEMS, ChatSelection.ITEMS, SideButtons.IN}) {
                for (ItemSet.Item item : set.all()) if (SettingsRegistry.search(getString(item.title)).stream().noneMatch(hit -> hit.setting == set.setting)) lost.append(item.key).append(' ');
            }
            Check.same("every entry of a menu is found, and leads to the editor of this menu", "", lost);
            for (SettingsRegistry.Hit hit : SettingsRegistry.hits()) if (hit.setting != null && hit.setting.view != null && hit.title().equals(hit.place())) twins.append(hit.key()).append(' ');
            Check.same("no page is found twice", "", twins);
            final ProfileActivity.SearchAdapter.SearchResult[] all = Hook.settingsSearch(new ProfileActivity.SearchAdapter.SearchResult[0], LaunchActivity.getLastFragment());
            final Set<Integer> numbers = new HashSet<>();
            for (ProfileActivity.SearchAdapter.SearchResult one : all) numbers.add(one.guid);
            Check.same("Telegram's own search tells all of them apart", all.length, numbers.size());
        }).then(0, () -> {
            Ghost.on.set(false);
            final List<SettingsRegistry.Hit> found = SettingsRegistry.search(getString(Ghost.what.title));
            Check.same("a row that waits for a switch is found and leads to the switch", "true ghost", found.stream().anyMatch(hit -> hit.setting == Ghost.what) + " " + Ghost.what.row().key);
            final SettingsRegistry.Hit page = SettingsRegistry.search(getString(R.string.NekoTimelineTags)).get(0);
            Check.same("a page is found by its name", "timeline null", page.key() + " " + page.setting);
            Check.same("the voice for calls belongs to the settings, so a backup has it, but has no row there", null, SettingsRegistry.find("voice_call_echo_delay").setting.row());
        });
    }

    /** Through the search to a row and back, then the same again from what was opened last. */
    private static void search(Proof proof) {
        final String row = getString(General.seconds.title);
        proof.then(0, () -> Proof.show(NekoSettingsActivity.search(row)))
                .then(900, () -> {
                    Check.shows("the search shows a row and the page it is on", Proof.page(), "|" + row + "|" + getString(R.string.NekoSectionGeneral) + "|", true);
                    Proof.row(row);
                })
                .then(900, () -> {
                    final BaseFragment page = LaunchActivity.getLastFragment();
                    Check.same("a tap opens that page", true, page instanceof NekoSettingsActivity && ((NekoSettingsActivity) page).shows("general"));
                    page.finishFragment(false);
                })
                .then(300, () -> LaunchActivity.getLastFragment().finishFragment(false))
                .then(300, () -> Proof.show(NekoSettingsActivity.search("")))
                .then(900, () -> {
                    Check.shows("without a word there is what was opened last", Proof.page(), "|" + getString(R.string.SettingsRecent) + "|" + row + "|", true);
                    Proof.row(getString(R.string.ClearSearchAlertTitle));
                })
                .then(500, () -> {
                    Check.shows("clearing it asks first", Proof.dialog(), getString(R.string.ClearSearchAlert), true);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(600, () -> {
                    Check.shows("then nothing is left", Proof.page(), "|" + getString(R.string.SettingsNoRecent) + "|", true);
                    LaunchActivity.getLastFragment().finishFragment(false);
                });
    }

    private static void menus(Proof proof) {
        final BaseFragment page = new NekoSettingsActivity();
        final String save = getString(R.string.NekoBackupApp);
        proof.then(0, () -> Proof.show(page)).then(700, () -> BackupFile.menu(page))
                .then(600, () -> {
                    final String seen = Proof.dialog();
                    Check.same("the app can be backed up and restored", "true true", seen.contains(save) + " " + seen.contains(getString(R.string.NekoBackupRestoreApp)));
                    Check.shows("an account only after a login", seen, getString(R.string.NekoBackupAccount), false);
                    Proof.tap(save);
                })
                .then(900, () -> {
                    final String seen = Proof.dialog();
                    Check.same("it asks which parts", "true true true", seen.contains(getString(R.string.NekoPartCategories)) + " " + seen.contains(getString(R.string.NekoPartQueues)) + " " + seen.contains(getString(R.string.NekoDrafts)));
                    Check.shows("and says that the file can be read", seen, getString(R.string.NekoBackupReadable), true);
                    page.getVisibleDialog().dismiss();
                })
                .then(600, () -> Check.same("a tapped file is taken only when it has the name of a backup", "false true", BackupFile.ask(file(SECONDS), "letter.json") + " " + BackupFile.ask(file(SECONDS), NAME)))
                .then(1200, () -> {
                    final String seen = Proof.dialog();
                    Check.same("then it asks for the parts that it has", "true true false", seen.contains(getString(R.string.NekoBackupUse)) + " " + seen.contains(getString(R.string.NekoSettings)) + " " + seen.contains(getString(R.string.NekoDrafts)));
                    pressRestore(page);
                })
                .then(700, () -> {
                    Check.shows("and once more, with what it replaces", Proof.dialog(), getString(R.string.NekoBackupUseInfo), true);
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                })
                .then(500, () -> BackupFile.ask(file("{\"a\":1}"), NAME))
                .then(900, () -> {
                    Check.shows("a file of something else is no backup", Proof.note(), getString(R.string.NekoBackupWrongFile), true);
                    page.finishFragment(false);
                });
    }

    /** Up to the last dialog; its button starts the app again, and the script does that. */
    private static void restore(Proof proof) {
        final BaseFragment page = new NekoSettingsActivity();
        proof.then(0, () -> Proof.show(page)).then(700, () -> BackupFile.ask(file(SECONDS), NAME))
                .then(1200, () -> pressRestore(page))
                .then(700, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .then(2000, () -> Check.shows("a restored backup needs a new start and says so", Proof.screen(), getString(R.string.NekoBackupRestored), true));
    }

    private static void pressRestore(BaseFragment page) {
        Check.press(page.getVisibleDialog().getWindow().getDecorView(), getString(R.string.Restore));
    }

    private static File file(String text) throws IOException {
        final File file = new File(ApplicationLoader.applicationContext.getCacheDir(), NAME);
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return file;
    }
}
