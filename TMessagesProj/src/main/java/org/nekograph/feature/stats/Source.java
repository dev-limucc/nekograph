package org.nekograph.feature.stats;

import org.nekograph.core.ServerMessages;
import org.nekograph.core.StoredMessages;
import org.telegram.tgnet.TLObject;

/** One chat or one topic of it: where this phone has its messages, and how Telegram is asked for them. */
final class Source {

    static final int PAGE = 100;

    final int account;
    final long dialog, topic;

    /** topic 0 is the whole chat. */
    Source(int account, long dialog, long topic) {
        this.account = account;
        this.dialog = dialog;
        this.topic = topic;
    }

    /** For a query: the table and what its rows have to meet. */
    String messages() {
        return StoredMessages.messages(dialog, topic);
    }

    String holes() {
        return StoredMessages.holes(dialog, topic);
    }

    /** What was written before a message; 0 starts at the newest. */
    TLObject before(int message) {
        return topic == 0 ? ServerMessages.all(account, dialog, message, PAGE) : ServerMessages.ofTopic(account, dialog, topic, message, PAGE);
    }
}
