package org.nekograph.feature.chatlist;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.ChatFlags;
import org.nekograph.design.Ask;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.TopicsFragment;

import java.util.ArrayList;
import java.util.Collections;

/** In which order the topics of a group stand. Each group has its own. */
public final class TopicOrder {

    /** Telegram's order, by the last message. */
    private static final int LAST = 0;
    private static final int UNREAD = 1;
    private static final int[] NAMES = {R.string.NekoTabSortDate, R.string.NekoTabSortUnread, R.string.NekoTopicsSortCreated};

    private TopicOrder() {
    }

    private static int get(int account, long group) {
        return (ChatFlags.get(account, group) & ChatFlags.TOPICS) >> ChatFlags.TOPICS_SHIFT;
    }

    /** The list of Telegram, or a sorted copy. The hidden and the pinned ones stay in front. */
    public static ArrayList<TLRPC.TL_forumTopic> sort(int account, long group, ArrayList<TLRPC.TL_forumTopic> topics) {
        final int order = topics == null ? LAST : get(account, group);
        if (order == LAST) return topics;
        final ArrayList<TLRPC.TL_forumTopic> sorted = new ArrayList<>(topics);
        Collections.sort(sorted, (a, b) -> {
            if (isInFront(a) || isInFront(b)) return Boolean.compare(isInFront(b), isInFront(a));
            return order == UNREAD ? Integer.compare(b.unread_count, a.unread_count) : Integer.compare(b.date, a.date);
        });
        return sorted;
    }

    private static boolean isInFront(TLRPC.TL_forumTopic topic) {
        return topic.hidden || topic.pinned;
    }

    /** The entry in the menu of the topics page. */
    public static void addTo(ActionBarMenuItem menu, TopicsFragment page, Runnable changed) {
        final int account = page.getCurrentAccount();
        final long group = page.getDialogId();
        menu.addSubItem(0, R.drawable.neko_filter, getString(R.string.NekoTopicsSort)).setOnClickListener(v -> {
            menu.toggleSubMenu();
            final CharSequence[] names = new CharSequence[NAMES.length];
            for (int i = 0; i < names.length; i++) names[i] = getString(NAMES[i]);
            Ask.pick(page, getString(R.string.NekoTopicsSort), names, get(account, group), order -> {
                ChatFlags.put(account, Collections.singleton(group), ChatFlags.TOPICS, order << ChatFlags.TOPICS_SHIFT);
                changed.run();
            });
        });
    }
}
