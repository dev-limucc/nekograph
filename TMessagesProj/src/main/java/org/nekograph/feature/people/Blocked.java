package org.nekograph.feature.people;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;

/** The whole list of blocked people. Telegram reads it only for its own page, and in parts. */
public final class Blocked {

    private static final NotificationCenter.NotificationCenterDelegate NEXT = new NotificationCenter.NotificationCenterDelegate() {
        @Override
        public void didReceivedNotification(int id, int account, Object... args) {
            if (!ask(account)) NotificationCenter.getInstance(account).removeObserver(this, id);
        }
    };

    private Blocked() {
    }

    /** blockedUsersDidLoad tells of every part. */
    public static void load(int account) {
        if (ask(account)) NotificationCenter.getInstance(account).addObserver(NEXT, NotificationCenter.blockedUsersDidLoad);
    }

    /** @return false when everybody is known */
    private static boolean ask(int account) {
        final MessagesController controller = MessagesController.getInstance(account);
        if (controller.blockedEndReached) return false;
        controller.getBlockedPeers(controller.totalBlockedCount < 0);
        return true;
    }
}
