package org.nekograph.feature.lock;

/** Locks a chat without the pages around it. */
public final class ChatLockTest {

    private ChatLockTest() {
    }

    public static void lock(int account, long dialog, boolean on) {
        if (!Vault.LOCKS.isSet()) Vault.LOCKS.set("1234", 0);
        Vault.LOCKS.mark(account, dialog, on);
    }
}
