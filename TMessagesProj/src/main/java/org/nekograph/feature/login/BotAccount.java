package org.nekograph.feature.login;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

/** Keeps an account that is a bot alive: what only bots receive cannot be read by this app, and some requests are forbidden to them. */
public final class BotAccount {

    private BotAccount() {
    }

    public static boolean isBot(int account) {
        final TLRPC.User self = UserConfig.getInstance(account).getCurrentUser();
        return self != null && self.bot;
    }

    /** What was missed cannot be asked for. The bot goes on from now; else nothing would arrive until the next start. */
    public static void goOn(int account) {
        if (!isBot(account)) return;
        Utilities.stageQueue.postRunnable(() -> {
            final MessagesController messages = MessagesController.getInstance(account);
            messages.gettingDifference = false;
            ConnectionsManager.getInstance(account).setIsUpdating(false);
            messages.loadCurrentState();
        });
    }

    /** An answer that cannot be read is never given to who asked for it. */
    public static void unreadable(int account, TLObject request) {
        if (request instanceof TLRPC.TL_updates_getDifference) goOn(account);
    }

    /** Chats of a bot are deleted on this phone only: the server would refuse. task: what is left of such a question from an earlier start, or 0. */
    public static boolean deletesHere(int account, long task) {
        if (!isBot(account)) return false;
        if (task != 0) MessagesStorage.getInstance(account).removePendingTask(task);
        return true;
    }

    /** Too much was missed: people load their chat list again, a bot may not ask for one. */
    public static boolean skipsReset(int account) {
        if (!isBot(account)) return false;
        goOn(account);
        return true;
    }
}
