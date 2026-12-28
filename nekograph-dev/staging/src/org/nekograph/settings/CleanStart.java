package org.nekograph.settings;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;

import org.nekograph.Neko;
import org.nekograph.core.BackupPart;
import org.nekograph.core.NekoBackup;
import org.nekograph.core.Restart;
import org.nekograph.core.Section;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.account.AccountTheme;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.emoji.FavoriteEmojis;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.forward.ForwardSheet;
import org.nekograph.feature.general.General;
import org.nekograph.feature.hashtag.HashtagsActivity;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.kept.KeptFiles;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.links.VideoLinks;
import org.nekograph.feature.lock.Gate;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.message.BlockedPeople;
import org.nekograph.feature.message.ChatHabits;
import org.nekograph.feature.message.DoubleTap;
import org.nekograph.feature.message.MediaHabits;
import org.nekograph.feature.notify.AutoAnswer;
import org.nekograph.feature.notify.Notices;
import org.nekograph.feature.people.OnlineTimes;
import org.nekograph.feature.people.PersonEvents;
import org.nekograph.feature.people.Watch;
import org.nekograph.feature.proxy.ProxyTools;
import org.nekograph.feature.proxy.ServersPage;
import org.nekograph.feature.send.CleanLinks;
import org.nekograph.feature.send.SendConfirm;
import org.nekograph.feature.tabs.Tabs;
import org.nekograph.feature.voice.Voice;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * One time only, when an app from before version 15 has become this one: it begins with the settings of a new app. A backup of everything is written first,
 * and without it nothing changes. What the user has made stays, and so does each setting whose default could show, send or lose more than the user has allowed.
 */
public final class CleanStart {

    private static final String STATE = "clean_start";
    /** What comes next: the backup, the defaults, a word to the user. Then nothing, with an old app behind it or without one. */
    private static final int BACKUP = 1, DEFAULTS = 2, WORD = 3, DONE = 4, NEW_APP = 5;
    /** In the place of an account: what all of them share. */
    static final int APP = -1;
    /** Milliseconds: after the app has come to the screen, and between two looks whether the user can be told. */
    private static final int SETTLING = 1000, LOOK = 1000;

    /** Only these pages begin anew. All others stay as they are: whatever locks and hides, Ghost mode, the accounts, Claude, links and draft texts, and any page that is not named here. */
    private static final List<String> PAGES = Arrays.asList("general", "dialogs", "chat", "forward", "contacts", "storage", "notifications", "toast", "timeline", "favorite_messages",
            "contact_changes", "special_contacts", "auto_answer", "profile");

    private static boolean runs, restart;

    private CleanStart() {
    }

    /** What stays on those pages. */
    private static Set<Setting> staying() {
        final Set<Setting> all = new HashSet<>(Arrays.asList(
                // made or put in order by the user
                Tabs.order, Tabs.hidden, Tabs.hiddenInForward, Tabs.unreadFirst, Tabs.last, Tabs.pins, ForwardSheet.lastTab, ChatBars.pinned, Categories.last, FavoriteEmojis.saved, HashtagsActivity.saved, AutoAnswer.text,
                // where the files are and how the servers are reached
                Storage.folder, ServersPage.ipv6, ProxyTools.offWithVpn, ProxyTools.sorted,
                // off: opened media would go from the chats, and what nobody writes down cannot be made up for
                Protection.once, Watch.special, Watch.tracker, OnlineTimes.whose, PersonEvents.kinds, PersonEvents.whose,
                // what this phone shows, also while it is locked
                Neko.hideMyNumber, General.passcodeWallpaper, Notices.inlineReply, Notices.directReply, Notices.directRead, BlockedPeople.ignore,
                // what goes out, and what asks before
                SendConfirm.kinds, SendConfirm.silent, DoubleTap.in, DoubleTap.out, ForwardSheet.confirm, ForwardSheet.quote, ForwardSheet.caption, ForwardSheet.album, ForwardSheet.asList, MediaHabits.backCamera,
                ChatHabits.linkPreview, CleanLinks.on, VideoLinks.open, VideoLinks.send));
        Collections.addAll(all, Voice.MESSAGE.all());
        Collections.addAll(all, Voice.CALL.all());
        return all;
    }

    /** What goes back to its default. */
    static List<Setting> changed() {
        final Set<Setting> staying = staying();
        final List<Setting> all = new ArrayList<>();
        for (String page : PAGES) {
            for (Section.Group group : SettingsRegistry.section(page).groups) {
                for (Setting s : group.settings) if (s.hasValue() && !staying.contains(s) && s.takes(null)) all.add(s);
            }
        }
        return all;
    }

    // region steps

    /** Before anything of ours is written. */
    public static void first() {
        final SharedPreferences saved = Setting.prefs();
        if (saved.contains(STATE)) return;
        final boolean fresh = saved.getAll().isEmpty() && ApplicationLoader.applicationContext.getSharedPreferences("userconfing", Context.MODE_PRIVATE).getAll().isEmpty();
        go(fresh ? NEW_APP : BACKUP);
        // until the defaults come nothing changes, and the backup says how it was
        if (!fresh) for (Setting s : new Setting[]{Kept.deleted, KeptFiles.on, Kept.edits}) s.stayOff();
    }

    private static int state() {
        return Setting.prefs().getInt(STATE, NEW_APP);
    }

    private static void go(int state) {
        Setting.prefs().edit().putInt(STATE, state).apply();
    }

    /** The app is on the screen. An app that was stopped in between goes on where it was. */
    public static void resumed() {
        if (runs || state() >= DONE) return;
        runs = true;
        AndroidUtilities.runOnUIThread(() -> {
            if (state() == BACKUP) save(APP);
            else if (state() == DEFAULTS) reset();
            else tell();
        }, SETTLING);
    }

    /** One file after the other. When one fails, nothing has changed yet, and the next start of the app tries it again. */
    private static void save(int account) {
        if (account == UserConfig.MAX_ACCOUNT_COUNT) {
            go(DEFAULTS);
            reset();
            return;
        }
        if (account != APP && !UserConfig.getInstance(account).isClientActivated()) {
            save(account + 1);
            return;
        }
        final int of = Math.max(account, 0);
        final List<BackupPart> parts = BackupParts.of(of, account != APP);
        parts.removeIf(BackupParts::isSecret);
        NekoBackup.write(of, account != APP, parts, chat -> Locks.isGuarded(of, chat), text -> MediaFile.disk.postRunnable(() -> {
            final boolean kept = text != null && BackupFile.keep(file(account), text);
            AndroidUtilities.runOnUIThread(() -> {
                if (kept) save(account + 1);
            });
        }));
    }

    private static void reset() {
        for (Setting s : changed()) {
            for (int a = 0; a < (s.perAccount ? UserConfig.MAX_ACCOUNT_COUNT : 1); a++) {
                if (!s.perAccount || UserConfig.getInstance(a).isClientActivated()) restart |= s.reset(a) && s.needsRestart;
            }
        }
        AccountTheme.begin(Theme.getTheme("Telegraph"));
        go(WORD);
        AndroidUtilities.runOnUIThread(CleanStart::tell, LOOK);
    }

    private static void tell() {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (!LaunchActivity.isResumed) {
            runs = false;
            return;
        }
        if (page == null || page.getParentActivity() == null || page.getVisibleDialog() != null || SharedConfig.isWaitingForPasscodeEnter || Gate.asks()) {
            AndroidUtilities.runOnUIThread(CleanStart::tell, LOOK);
            return;
        }
        final AlertDialog.Builder word = new AlertDialog.Builder(page.getParentActivity(), page.getResourceProvider()).setTitle(getString(R.string.NekoSettings))
                .setMessage(formatString(R.string.NekoStartText, getString(R.string.NekoSettings), getString(R.string.NekoBackup), getString(R.string.NekoBackupBefore)));
        if (restart) word.setPositiveButton(getString(R.string.NekoRestart), (d, w) -> Restart.now(page.getParentActivity()));
        else word.setPositiveButton(getString(R.string.OK), null);
        if (page.showDialog(word.create()) != null) go(DONE);
        else AndroidUtilities.runOnUIThread(CleanStart::tell, LOOK);
    }

    // endregion
    // region back

    static File file(int account) {
        return new File(ApplicationLoader.getFilesDirFixed(), "neko_before_15/" + (account == APP ? "app" : account) + ".json");
    }

    static boolean canUndo() {
        return state() == WORD || state() == DONE;
    }

    /** What has changed is as it was, in all accounts that are still here. done gets false when that could not be read. */
    static void undo(Consumer<Boolean> done) {
        MediaFile.disk.postRunnable(() -> {
            final Map<Integer, NekoBackup> files = new TreeMap<>();
            for (int a = APP; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                final NekoBackup file = BackupFile.open(file(a));
                if (file != null && (a == APP || file.belongsTo(a))) files.put(a, file);
            }
            AndroidUtilities.runOnUIThread(() -> {
                if (files.containsKey(APP)) load(files.entrySet().iterator(), done);
                else done.accept(false);
            });
        });
    }

    private static void load(Iterator<Map.Entry<Integer, NekoBackup>> files, Consumer<Boolean> done) {
        if (!files.hasNext()) {
            done.accept(true);
            return;
        }
        final Map.Entry<Integer, NekoBackup> file = files.next();
        final int account = Math.max(file.getKey(), 0);
        file.getValue().load(account, BackupParts.of(changed(), file.getKey() != APP), chat -> Locks.isGuarded(account, chat), chat -> Locks.isGuarded(account, chat), loaded -> {
            if (loaded) load(files, done);
            else done.accept(false);
        });
    }

    /** The user of this account logs out. */
    public static void forget(int account) {
        MediaFile.disk.postRunnable(() -> file(account).delete());
    }

    // endregion
}
