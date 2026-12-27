package org.nekograph.feature.lock;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The code of one feature and the chats it guards. It is no setting, so nothing of it gets into a backup file,
 * and it is read without the database, so a message that wakes the app already knows what must not be shown.
 */
final class Vault {

    static final Vault
            LOCKS = new Vault("lock", LockSettings.LOCKS, R.string.NekoLockChats, R.string.NekoLockedChat, R.string.NekoLockEnable, R.string.NekoLockDisable, R.string.NekoLockDisableText, R.string.NekoLockOff, R.string.NekoLockNewPin, R.string.NekoLockNewPassword),
            HIDDEN = new Vault("hidden", LockSettings.HIDDEN, R.string.NekoHiddenSection, R.string.NekoHiddenSection, R.string.NekoHiddenEnable, R.string.NekoHiddenDisable, R.string.NekoHiddenDisableText, R.string.NekoHiddenOff, R.string.NekoHiddenNewPin, R.string.NekoHiddenNewPassword),
            ACCOUNTS = new Vault("accounts", LockSettings.ACCOUNTS, R.string.NekoHiddenAccounts, R.string.NekoHiddenAccounts, R.string.NekoHiddenAccountsEnable, R.string.NekoHiddenAccountsDisable, R.string.NekoHiddenAccountsDisableText, R.string.NekoHiddenAccountsOff, R.string.NekoHiddenAccountsNewPin, R.string.NekoHiddenAccountsNewPassword);

    private final String name;
    private final Map<Long, Set<Long>> marks = new ConcurrentHashMap<>();
    private volatile String hash;
    /** Grows with every change of the marks, for lists that are kept without the marked chats. */
    volatile int changes;

    /** Id and texts of its settings; asks: the title of the code screen; missing: said when it has no code yet. */
    final String section;
    final int title, asks, enable, disable, disableText, missing, newPin, newPassword;

    private Vault(String name, String section, int title, int asks, int enable, int disable, int disableText, int missing, int newPin, int newPassword) {
        this.name = name;
        this.section = section;
        this.title = title;
        this.asks = asks;
        this.enable = enable;
        this.disable = disable;
        this.disableText = disableText;
        this.missing = missing;
        this.newPin = newPin;
        this.newPassword = newPassword;
        hash = prefs().getString(name + "_hash", "");
    }

    boolean isSet() {
        return !hash.isEmpty();
    }

    /** SharedConfig.PASSCODE_TYPE_PIN or PASSCODE_TYPE_PASSWORD */
    int type() {
        return prefs().getInt(name + "_type", 0);
    }

    void set(String code, int type) {
        final byte[] salt = new byte[16];
        Utilities.random.nextBytes(salt);
        hash = Utilities.bytesToHex(slow(code, salt));
        prefs().edit().putString(name + "_hash", hash).putString(name + "_salt", Utilities.bytesToHex(salt)).putInt(name + "_type", type).apply();
    }

    boolean check(String code) {
        return isSet() && MessageDigest.isEqual(slow(code, Utilities.hexToBytes(prefs().getString(name + "_salt", ""))), Utilities.hexToBytes(hash));
    }

    /** Each vault counts its own wrong codes, or the right code of another one would start the counting anew. The waiting time is Telegram's and holds for all of them. */
    void failed() {
        final int tries = prefs().getInt(name + "_tries", 0) + 1;
        prefs().edit().putInt(name + "_tries", tries).apply();
        if (tries < 3) return;
        SharedConfig.passcodeRetryInMs = Math.min(tries - 2, 6) * 5000L;
        SharedConfig.lastUptimeMillis = SystemClock.elapsedRealtime();
        SharedConfig.saveConfig();
    }

    void passed() {
        prefs().edit().remove(name + "_tries").apply();
    }

    /** The marks stay: a new code guards the same chats again. */
    void clear() {
        hash = "";
        prefs().edit().remove(name + "_hash").remove(name + "_salt").remove(name + "_type").apply();
    }

    boolean has(int account, long dialog) {
        return isSet() && marks(account).contains(dialog);
    }

    boolean isEmpty(int account) {
        return !isSet() || marks(account).isEmpty();
    }

    Set<Long> all(int account) {
        return isSet() ? marks(account) : Collections.emptySet();
    }

    /** A supergroup and the group that it once was are marked together. */
    synchronized void mark(int account, long dialog, boolean on) {
        final Set<Long> ids = marks(account);
        final long group = prefs().getLong(pair(account, dialog), dialog);
        if (!(on ? ids.add(dialog) | ids.add(group) : ids.remove(dialog) | ids.remove(group))) return;
        changes++;
        final Set<String> text = new HashSet<>();
        for (long id : ids) text.add(String.valueOf(id));
        prefs().edit().putStringSet(key(account), text).apply();
    }

    /** The group became a supergroup, and if one of them is marked, both are now. False when nothing is to be done, always from the second time on: the mark may be taken off again. */
    synchronized boolean join(int account, long group, long supergroup) {
        final Set<Long> ids = marks(account);
        final String pair = pair(account, supergroup);
        if (!ids.contains(group) && !ids.contains(supergroup) || prefs().contains(pair)) return false;
        prefs().edit().putLong(pair, group).apply();
        mark(account, supergroup, true);
        return true;
    }

    /** A choice that would weaken the code, so a backup file must not be able to set it. */
    boolean flag(String key) {
        return prefs().getBoolean(name + "_" + key, false);
    }

    void flip(String key) {
        prefs().edit().putBoolean(name + "_" + key, !flag(key)).apply();
    }

    private Set<Long> marks(int account) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        final Set<Long> known = marks.get(user);
        if (known != null) return known;
        final Set<Long> ids = Collections.newSetFromMap(new ConcurrentHashMap<>());
        for (String id : prefs().getStringSet(key(account), Collections.emptySet())) ids.add(Long.parseLong(id));
        final Set<Long> first = marks.putIfAbsent(user, ids);
        return first != null ? first : ids;
    }

    private String key(int account) {
        return name + "_chats_" + UserConfig.getInstance(account).getClientUserId();
    }

    private String pair(int account, long supergroup) {
        return name + "_group_" + UserConfig.getInstance(account).getClientUserId() + "_" + supergroup;
    }

    private static byte[] slow(String code, byte[] salt) {
        return Utilities.computePBKDF2(code.getBytes(StandardCharsets.UTF_8), salt);
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("neko_locks", Context.MODE_PRIVATE);
    }
}
