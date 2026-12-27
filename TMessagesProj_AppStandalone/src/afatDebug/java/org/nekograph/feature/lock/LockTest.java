package org.nekograph.feature.lock;

import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.Utilities;

/** A code and a lock for a chat without the pages around them. */
public final class LockTest {

    private LockTest() {
    }

    public static String setCode(String code) {
        Vault.LOCKS.set(code, SharedConfig.PASSCODE_TYPE_PIN);
        return "code set " + Vault.LOCKS.isSet();
    }

    /** The code of the whole app. */
    public static String setAppCode(String code) {
        SharedConfig.passcodeSalt = new byte[16];
        final byte[] all = new byte[32 + code.length()];
        for (int i = 0; i < code.length(); i++) all[16 + i] = (byte) code.charAt(i);
        SharedConfig.passcodeHash = Utilities.bytesToHex(Utilities.computeSHA256(all, 0, all.length));
        SharedConfig.passcodeType = SharedConfig.PASSCODE_TYPE_PIN;
        SharedConfig.appLocked = true; // as after a tap on the lock; else the code is asked only after an hour
        SharedConfig.saveConfig();
        return "code of the app: " + SharedConfig.checkPasscode(code);
    }

    public static void lock(int account, long dialog, boolean on) {
        if (!Vault.LOCKS.isSet()) setCode("1234");
        Vault.LOCKS.mark(account, dialog, on);
    }
}
