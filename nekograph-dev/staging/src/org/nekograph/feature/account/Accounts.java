package org.nekograph.feature.account;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.PersistableBundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import org.nekograph.core.Setting;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.lock.HiddenAccounts;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.notify.AutoAnswer;
import org.nekograph.feature.people.SpecialNotice;
import org.nekograph.feature.tabs.Tabs;
import org.nekograph.settings.CleanStart;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.LoginActivity;
import org.telegram.ui.Wallet.GramWalletStorage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** The accounts of this phone: their order and names, which one opens first, and which of them rest. */
public final class Accounts {

    static final int FOREVER = Integer.MAX_VALUE;
    private static final String EXTRA = "neko_account", PHOTO = "neko_photo";
    /** The account, in the shortcut that a notification brings along for its sender. */
    public static final String OWNER = "neko_owner";
    /** Marks a shortcut that stands on the home screen without its name. */
    private static final String COVERED = "neko_covered";

    public static final Setting inTitle = Setting.toggle("accounts_name_in_title", R.string.NekoAcInTitle, false).info(R.string.NekoAcInTitleInfo).onChange(Accounts::renamed);
    public static final Setting manual = Setting.toggle("accounts_sort_manually", R.string.NekoAcManual, true).info(R.string.NekoAcManualInfo);
    public static final Setting numbers = Setting.toggle("accounts_numbers", R.string.NekoAcNumbers, false).info(R.string.NekoAcNumbersInfo);
    public static final Setting manage = Setting.open("accounts_manage", R.string.NekoAcManage, f -> f.presentFragment(new AccountsPage())).icon(R.drawable.msg_contacts).keywords("order name default pause turn off shortcut");

    /** So many accounts stay connected; the ones the user keeps awake are not counted. */
    public static final Setting most = Setting.slider("accounts_active_max", R.string.NekoAcMost, 10, 1, 10).info(R.string.NekoAcMostInfo).onChange(() -> makeRoom(most(), UserConfig.selectedAccount));
    public static final Setting atStart = Setting.slider("accounts_active_start", R.string.NekoAcAtStart, 10, 1, 10).info(R.string.NekoAcAtStartInfo);

    // Not options but what the user did to an account, so they are in no section. Users are kept by id, since places are used again.
    private static final Setting order = Setting.text("accounts_order", R.string.NekoAcManage, "");
    private static final Setting first = Setting.text("accounts_default", R.string.NekoAcManage, "");
    private static final Setting name = Setting.text("account_name", R.string.NekoAcManage, "").perAccount().onChange(Accounts::renamed);
    private static final Setting off = Setting.toggle("account_off", R.string.NekoAcManage, false).perAccount();
    private static final Setting always = Setting.toggle("account_always_active", R.string.NekoAcManage, false).perAccount();
    /** When it was open last; seconds, as below. */
    private static final Setting opened = Setting.flags("account_opened", R.string.NekoAcManage, 0).perAccount();
    /** Accounts over the chosen number: they rest until they are opened. */
    private static final Set<Integer> resting = ConcurrentHashMap.newKeySet();
    /** Seconds; flags take any number. */
    private static final Setting quietUntil = Setting.flags("account_quiet_until", R.string.NekoAcManage, 0).perAccount();

    private Accounts() {
    }

    private static String user(int account) {
        return "" + UserConfig.getInstance(account).getClientUserId();
    }

    // region order and names

    /** The one list all pages use. */
    static List<Integer> list() {
        final List<Integer> all = new ArrayList<>();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (UserConfig.getInstance(a).isClientActivated()) all.add(a);
        all.sort(Comparator.comparingLong(a -> UserConfig.getInstance(a).loginTime));
        sort(all);
        return all;
    }

    /** How many the lists show now: whatever exists only with several accounts asks this. Free places for a login are counted with all of them. */
    public static int count() {
        return list().size();
    }

    /** all is sorted by login; new accounts stay last. Hidden ones are taken out. */
    public static void sort(List<Integer> all) {
        all.removeIf(a -> !HiddenAccounts.isShown(a));
        if (!manual.on()) return;
        final List<String> users = Arrays.asList(order.getText(0).split(","));
        all.sort(Comparator.comparingInt(a -> users.contains(user(a)) ? users.indexOf(user(a)) : Integer.MAX_VALUE));
    }

    static void saveOrder(List<Integer> all) {
        final Set<String> users = new LinkedHashSet<>();
        for (int a : all) users.add(user(a));
        // the hidden ones keep their place behind them
        users.addAll(Arrays.asList(order.getText(0).split(",")));
        order.setText(0, String.join(",", users));
    }

    public static String name(int account) {
        final String own = name.getText(account);
        return own.isEmpty() ? UserObject.getUserName(UserConfig.getInstance(account).getCurrentUser()) : own;
    }

    /** As it stands in a list of accounts. */
    public static String title(int account) {
        return numbers.on() ? list().indexOf(account) + 1 + " " + name(account) : name(account);
    }

    /** Whether its own name may stand outside the app, to tell it from the others: a hidden one is never named there, and beside hidden ones it stands alone. Any thread. */
    public static boolean isNamed(int account) {
        if (HiddenAccounts.isHidden(account)) return false;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (a != account && UserConfig.getInstance(a).isClientActivated() && !HiddenAccounts.isHidden(a)) return true;
        }
        return false;
    }

    /** An empty name gives back the name in Telegram. */
    static void rename(int account, String text) {
        name.setText(account, text);
    }

    private static void renamed() {
        NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload);
    }

    // endregion
    // region a new one

    static void add(BaseFragment page) {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) continue;
            page.presentFragment(new LoginActivity(a));
            return;
        }
        BulletinFactory.of(page).createErrorBulletin(formatString(R.string.NekoAcFull, UserConfig.MAX_ACCOUNT_COUNT)).show();
    }

    // endregion
    // region the first account

    public static boolean isFirst(int account) {
        return first.getText(0).equals(user(account));
    }

    static void setFirst(int account, boolean on) {
        first.setText(0, on ? user(account) : "");
    }

    /** The app starts; every account is loaded. */
    public static void start() {
        final int last = UserConfig.selectedAccount;
        for (int a : list()) if (isFirst(a) && !isOff(a)) UserConfig.selectedAccount = a;
        UserConfig.selectedAccount = HiddenAccounts.visible(UserConfig.selectedAccount);
        if (UserConfig.selectedAccount != last) AccountTheme.wear(UserConfig.selectedAccount);
        makeRoom(Math.min(atStart.get(), most()), UserConfig.selectedAccount);
        AndroidUtilities.runOnUIThread(HiddenAccounts::dropChannels); // an older version left them there
    }

    /** Another account is about to be opened. */
    public static void switching(int to) {
        AccountTheme.wear(to);
        final int now = (int) (System.currentTimeMillis() / 1000);
        if (UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated()) opened.set(UserConfig.selectedAccount, now);
        opened.set(to, now);
        if (resting.remove(to)) wake(to);
        makeRoom(most(), to);
        updateShortcut(to); // its user may have come back
    }

    /** After a logout: the one that was open last, of those that are not turned off and not hidden. */
    public static int latest(int account) {
        int found = HiddenAccounts.visible(account);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated() || HiddenAccounts.isHidden(a) || off.on(a)) continue;
            if (off.on(found) || opened.get(a) > opened.get(found)) found = a;
        }
        return found;
    }

    // endregion
    // region rest

    /** No network: Telegram keeps what is to be sent and catches up later. */
    public static boolean isOff(int account) {
        return off.on(account) || resting.contains(account);
    }

    /** It is off only until it is opened. */
    static boolean isResting(int account) {
        return resting.contains(account);
    }

    private static int most() {
        return most.get();
    }

    static boolean isAlways(int account) {
        return always.on(account);
    }

    static void setAlways(int account, boolean on) {
        always.set(account, on ? 1 : 0);
        if (on && resting.contains(account)) turnOn(account);
    }

    /** The accounts not opened for the longest time rest, so that only so many are awake; these stay awake. */
    private static void makeRoom(int most, Integer... stay) {
        final Set<Integer> kept = new HashSet<>(Arrays.asList(stay));
        final List<Integer> awake = new ArrayList<>();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!kept.contains(a) && UserConfig.getInstance(a).isClientActivated() && !isOff(a) && !isAlways(a)) awake.add(a);
        }
        awake.sort(Comparator.comparingInt(opened::get));
        for (int i = 0; i < awake.size() - Math.max(0, most - kept.size()); i++) rest(awake.get(i));
    }

    /** Until it is opened again. */
    static void rest(int account) {
        resting.add(account);
        leave(account);
    }

    /** No notifications, no sound, not in the number on the icon. */
    public static boolean isQuiet(int account) {
        return isOff(account) || quietUntil(account) != 0 || HiddenAccounts.isSilent(account);
    }

    /** A quiet account rings only while it is on screen. */
    public static boolean ignoresCalls(int account) {
        return isQuiet(account) && (account != UserConfig.selectedAccount || ApplicationLoader.mainInterfacePaused);
    }

    /** 0 when it is not paused. */
    static int quietUntil(int account) {
        final int until = quietUntil.get(account);
        return until > System.currentTimeMillis() / 1000 ? until : 0;
    }

    /** seconds: 0 to go on, {@link #FOREVER} until the user goes on. */
    static void pause(int account, int seconds) {
        quietUntil.set(account, seconds == 0 || seconds == FOREVER ? seconds : (int) (System.currentTimeMillis() / 1000) + seconds);
        notices(account);
    }

    public static void noticesOfAll() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (UserConfig.getInstance(a).isClientActivated()) notices(a);
    }

    public static void notices(int account) {
        if (HiddenAccounts.isSilent(account)) SpecialNotice.hideAll(account);
        NotificationsController.getInstance(account).showNotifications();
        NotificationsController.getInstance(account).updateBadge();
    }

    static void turnOff(int account) {
        off.set(account, 1);
        leave(account);
    }

    private static void leave(int account) {
        changed(account);
        final TL_account.updateStatus gone = new TL_account.updateStatus();
        gone.offline = true;
        ConnectionsManager.getInstance(account).sendRequest(gone, (answer, error) -> AndroidUtilities.runOnUIThread(() -> connect(account)));
        AndroidUtilities.runOnUIThread(() -> connect(account), 3000);
    }

    static void turnOn(int account) {
        off.set(account, 0);
        resting.remove(account);
        makeRoom(most(), account, UserConfig.selectedAccount);
        wake(account);
    }

    private static void wake(int account) {
        connect(account);
        MessagesController.getInstance(account).getDifference();
        changed(account);
    }

    /** The titles and {@link OffStrip} listen to the connection. */
    private static void changed(int account) {
        notices(account);
        NotificationCenter.getInstance(account).postNotificationNameOnUIThread(NotificationCenter.didUpdateConnectionState);
    }

    /** The hooks in ConnectionsManager ask {@link #isOff}. */
    private static void connect(int account) {
        final ConnectionsManager c = ConnectionsManager.getInstance(account);
        c.setPushConnectionEnabled(c.isPushConnectionEnabled());
        c.checkConnection();
    }

    /** What the question before a logout has to say about {@link #clear}. */
    public static String losses(int account) {
        final boolean own = !name.getText(account).isEmpty() || !AccountTheme.own.getText(account).isEmpty() || AutoAnswer.enable.on(account);
        return (own ? "\n\n" + getString(R.string.NekoAcLogout) : "") + (HiddenAccounts.isHidden(account) ? "\n\n" + getString(R.string.NekoAcLogoutHidden) : "")
                + (isOff(account) && hasWallet(account) ? "\n\n" + getString(R.string.NekoAcLogoutWallet) : "");
    }

    /** On this phone; a logout deletes its keys. */
    private static boolean hasWallet(int account) {
        return !GramWalletStorage.getWallets(ApplicationLoader.applicationContext, UserConfig.getInstance(account).getClientUserId()).isEmpty();
    }

    /** At a logout: the next user of this place starts fresh. */
    public static void clear(int account) {
        if (Locks.isOpen(account)) Locks.close();
        AutoAnswer.clear(account);
        HiddenAccounts.forget(account);
        Categories.forget(account);
        ChatBars.pinned.reset(account);
        AccountTheme.clear(account);
        CleanStart.forget(account);
        name.reset(account);
        connectAgain(account);
        Setting.forget(account);
        Tabs.forget(account);
    }

    /** Telegram has to hear of a logout, and the next user of this place starts with a connection. */
    public static void connectAgain(int account) {
        if (!isOff(account)) return;
        off.reset(account);
        resting.remove(account);
        connect(account);
    }

    // endregion
    // region shortcut

    private static String shortcut(int account) {
        return "neko_account_" + user(account);
    }

    /** No app can take its shortcuts from the home screen. The one of a hidden account, those of its chats and of hidden chats are grey there, without name and picture, and open nothing. */
    public static void updateShortcut(int account) {
        if (Build.VERSION.SDK_INT < 25) return;
        // asked now: at a logout the mark and the user are gone before the queue comes to this
        final String own = shortcut(account);
        final boolean hidden = HiddenAccounts.isHidden(account);
        Utilities.globalQueue.postRunnable(() -> {
            try {
                if (hidden && Build.VERSION.SDK_INT >= 30) forgetPeople(account);
                for (ShortcutInfo one : shortcuts().getPinnedShortcuts()) {
                    final long dialog = dialog(account, one);
                    if (dialog == 0 && !one.getId().equals(own)) continue;
                    final boolean covered = one.getExtras() != null && one.getExtras().containsKey(COVERED);
                    if (hidden || dialog != 0 && Locks.isHidden(account, dialog)) {
                        if (!covered || one.isEnabled()) cover(one.getId(), dialog == 0 ? R.string.NekoAcGone : R.string.ChannelCantOpenNa);
                    } else if ((covered || !one.isEnabled()) && own.equals(shortcut(account))) {
                        uncover(account, one, dialog);
                    }
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    /** Android remembers who wrote: in its settings, and for a tile on the home screen. */
    @RequiresApi(30)
    private static void forgetPeople(int account) {
        final List<String> people = new ArrayList<>();
        for (ShortcutInfo one : shortcuts().getShortcuts(ShortcutManager.FLAG_MATCH_CACHED)) {
            if (one.getIntent() != null && one.getIntent().getIntExtra(OWNER, -1) == account) people.add(one.getId());
        }
        if (!people.isEmpty()) shortcuts().removeLongLivedShortcuts(people);
    }

    private static ShortcutManager shortcuts() {
        return ApplicationLoader.applicationContext.getSystemService(ShortcutManager.class);
    }

    /** The chat that an official shortcut opens in this account (its id is sdid_, did3_ or bdid_ and the one of the chat), else 0. */
    private static long dialog(int account, ShortcutInfo one) {
        final Intent intent = one.getIntent();
        return intent == null || intent.getIntExtra("currentAccount", -1) != account ? 0 : Long.parseLong(one.getId().substring(one.getId().indexOf('_') + 1));
    }

    private static void cover(String id, int text) {
        draw(id, getString(R.string.AppName), null, true);
        shortcuts().disableShortcuts(Collections.singletonList(id), getString(text));
    }

    private static void uncover(int account, ShortcutInfo one, long dialog) {
        shortcuts().enableShortcuts(Collections.singletonList(one.getId()));
        if (dialog == 0) draw(one.getId(), name(account), one.getIntent().getBooleanExtra(PHOTO, true) ? photo(account) : null, false);
        else drawChat(account, one.getId(), dialog);
    }

    /** Without a picture it has the icon of the app. */
    private static void draw(String id, String name, Bitmap picture, boolean covered) {
        final Context context = ApplicationLoader.applicationContext;
        final Icon icon = picture == null ? Icon.createWithResource(context, R.mipmap.ic_launcher) : Icon.createWithBitmap(picture);
        final PersistableBundle mark = new PersistableBundle();
        if (covered) mark.putInt(COVERED, 1);
        shortcuts().updateShortcuts(Collections.singletonList(new ShortcutInfo.Builder(context, id).setShortLabel(name).setLongLabel(name).setIcon(icon).setExtras(mark).build()));
    }

    /** The chat may be known to the database only. */
    private static void drawChat(int account, String id, long dialog) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final TLRPC.EncryptedChat secret = DialogObject.isEncryptedDialog(dialog) ? storage.getEncryptedChat(DialogObject.getEncryptedChatId(dialog)) : null;
            final TLObject who = DialogObject.isChatDialog(dialog) ? storage.getChat(-dialog) : storage.getUser(secret == null ? dialog : secret.user_id);
            Utilities.globalQueue.postRunnable(() -> {
                // hidden again in the meantime
                if (HiddenAccounts.isHidden(account) || Locks.isHidden(account, dialog)) return;
                try {
                    final AvatarDrawable letters = new AvatarDrawable();
                    final String name = DialogObject.setDialogPhotoTitle(null, letters, who);
                    // Saved Messages and Replies have a sign of their own
                    final boolean sign = letters.getAvatarType() != AvatarDrawable.AVATAR_TYPE_NORMAL;
                    if (!TextUtils.isEmpty(name)) draw(id, name, round(account, sign ? null : smallPhoto(who), letters), false);
                } catch (Exception e) {
                    FileLog.e(e);
                }
            });
        });
    }

    static void addShortcut(int account, boolean photo) {
        final Context context = ApplicationLoader.applicationContext;
        ShortcutManagerCompat.requestPinShortcut(context, new ShortcutInfoCompat.Builder(context, shortcut(account))
                .setShortLabel(name(account))
                .setIcon(photo ? IconCompat.createWithBitmap(photo(account)) : IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(new Intent(context, LaunchActivity.class).setAction("app.nekograph.ACCOUNT").putExtra(EXTRA, UserConfig.getInstance(account).getClientUserId()).putExtra(PHOTO, photo))
                .build(), null);
    }

    private static Bitmap photo(int account) {
        final TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
        return round(account, smallPhoto(user), new AvatarDrawable(user));
    }

    private static TLRPC.FileLocation smallPhoto(TLObject who) {
        if (who instanceof TLRPC.Chat) return ((TLRPC.Chat) who).photo == null ? null : ((TLRPC.Chat) who).photo.photo_small;
        return ((TLRPC.User) who).photo == null ? null : ((TLRPC.User) who).photo.photo_small;
    }

    /** The photo when it is on the phone, else the letters. */
    private static Bitmap round(int account, TLRPC.FileLocation photo, AvatarDrawable letters) {
        final int size = dp(58);
        final Bitmap result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(result);
        final Bitmap picture = photo == null ? null : BitmapFactory.decodeFile(FileLoader.getInstance(account).getPathToAttach(photo, true).getPath());
        if (picture == null) {
            letters.setBounds(0, 0, size, size);
            letters.draw(canvas);
        } else {
            final RoundedBitmapDrawable round = RoundedBitmapDrawableFactory.create(ApplicationLoader.applicationContext.getResources(), picture);
            round.setCircular(true);
            round.setBounds(0, 0, size, size);
            round.draw(canvas);
        }
        return result;
    }

    /** From a shortcut. */
    public static boolean open(LaunchActivity activity, Intent intent) {
        final long user = intent == null ? 0 : intent.getLongExtra(EXTRA, 0);
        if (user == 0) return false;
        intent.removeExtra(EXTRA);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).getClientUserId() != user || HiddenAccounts.isHidden(a)) continue;
            activity.switchToAccount(a, true);
            return true;
        }
        Toast.makeText(activity, getString(R.string.NekoAcGone), Toast.LENGTH_LONG).show();
        return true;
    }

    // endregion

    /** What is special about the account, for its row; empty for nothing. */
    static CharSequence state(int account) {
        final List<String> words = new ArrayList<>();
        if (account == UserConfig.selectedAccount) words.add(getString(R.string.NekoAcOpen));
        if (isFirst(account)) words.add(getString(R.string.NekoAcFirst));
        if (isResting(account)) words.add(getString(R.string.NekoAcResting));
        else if (isOff(account)) words.add(getString(R.string.NekoAcOff));
        else if (quietUntil(account) == FOREVER) words.add(getString(R.string.NekoAcQuiet));
        else if (quietUntil(account) != 0) words.add(formatString(R.string.NekoAcQuietUntil, LocaleController.getInstance().getFormatterDay().format(quietUntil(account) * 1000L)));
        return TextUtils.join(", ", words);
    }
}
