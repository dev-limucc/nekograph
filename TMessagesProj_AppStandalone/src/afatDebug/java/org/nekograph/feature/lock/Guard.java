package org.nekograph.feature.lock;

import org.telegram.messenger.SharedConfig;

/** For tests of other packages: hides chats and opens the hidden section without typing a code. */
public final class Guard {

    private Guard() {
    }

    public static void hide(int account, long chat) {
        if (!Vault.HIDDEN.isSet()) Vault.HIDDEN.set("5678", SharedConfig.PASSCODE_TYPE_PIN);
        Vault.HIDDEN.mark(account, chat, true);
    }

    public static void show(int account, long chat) {
        Vault.HIDDEN.mark(account, chat, false);
    }

    public static void open(int account, boolean open) {
        if (open) Locks.open(account);
        else Locks.close();
    }
}
