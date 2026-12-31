package org.nekograph.feature.timeline;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.StoredMessages;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategoriesTest;
import org.nekograph.feature.lock.ManyLocksTest;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.LaunchActivity;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Whose posts Timeline shows. The channels of the made-up chat list have some. */
public final class TimelineTest {

    private static final long FOUR = -990_004L;
    private static final int POSTS = 60;
    private static final String ALL = "-990024, -990020, -990016, -990012, -990008";

    private TimelineTest() {
    }

    public static void add(Proof proof, int account) {
        proof.then(0, () -> open(Categories.ALL)).then(900, () -> {
            Check.same("Timeline shows the posts of all channels", "[" + ALL + ", " + FOUR + "]", channels());
            close();
            ManyLocksTest.guard(account, FOUR, false, true);
            open(Categories.ALL);
        }).then(900, () -> {
            Check.same("but not of a locked one", "[" + ALL + "]", channels());
            close();
            ManyLocksTest.guard(account, FOUR, false, false);
            // the first four chats of the list, one of them is that channel
            CategoriesTest.fill(account, new String[]{"Work"}, 4);
            open(Categories.NONE);
        }).then(900, () -> {
            Check.same("'Not categorized' leaves out the channels of a category", "[" + ALL + "]", channels());
            close();
            CategoriesTest.fill(account, new String[0], 0);
        });
    }

    /** The posts of three channels, many of the same moment, read in parts; then the page itself, scrolled to its beginning. The made-up chat list is open. */
    public static String far(int account) {
        final long[] channels = {FOUR, -990_008L, -990_012L};
        for (long channel : channels) TestReceiver.fill(account, channel, POSTS);
        final String where = "uid IN(" + channels[0] + ", " + channels[1] + ", " + channels[2] + ") AND mid > 0 AND mid <= " + POSTS;
        final List<String> whole = new ArrayList<>(), parts = new ArrayList<>();
        final StoredMessages.Place place = new StoredMessages.Place();
        return new Proof("timeline")
                .then(2500, () -> {
                    MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> {
                        for (TLRPC.Message m : StoredMessages.list(account, "SELECT data, mid, uid, date FROM messages_v2 WHERE " + where + " ORDER BY date DESC, mid DESC, uid DESC", 1000, (m, row) -> true)) whole.add(m.dialog_id + "/" + m.id);
                    });
                    part(account, where, place, parts);
                })
                .until(10_000, () -> !place.more)
                .then(500, () -> {
                    Proof.that(whole.size() == channels.length * POSTS && parts.equals(whole), "a list read in parts is the same as read at once, also where posts have the same moment", parts.size() + " and " + whole.size() + ": " + parts);
                    open(Categories.ALL);
                })
                .until(20_000, () -> {
                    if (Proof.chat().getChatListView() != null) Proof.chat().getChatListView().scrollBy(0, -40_000);
                    return posts().size() >= channels.length * POSTS;
                })
                .then(1500, () -> {
                    final List<String> posts = posts();
                    int last = Integer.MAX_VALUE;
                    boolean ordered = true;
                    for (MessageObject m : Proof.chat().messages) {
                        if (m.contentType != ChatItemType.MESSAGE) continue;
                        ordered &= m.messageOwner.date <= last;
                        last = m.messageOwner.date;
                    }
                    Proof.that(posts.size() >= channels.length * POSTS && new HashSet<>(posts).size() == posts.size() && ordered, "Timeline goes on to the oldest post, each once and in their order", posts.size() + ", different " + new HashSet<>(posts).size() + ", ordered " + ordered);
                    close();
                })
                .run();
    }

    private static void part(int account, String where, StoredMessages.Place place, List<String> parts) {
        StoredMessages.part(account, "data, mid, uid, date", "messages_v2", where, place, 7, (m, row) -> true, found -> {
            for (TLRPC.Message m : found) parts.add(m.dialog_id + "/" + m.id);
            if (place.more) part(account, where, place, parts);
        });
    }

    private static List<String> posts() {
        final List<String> all = new ArrayList<>();
        for (MessageObject m : Proof.chat().messages) if (m.contentType == ChatItemType.MESSAGE) all.add(m.getDialogId() + "/" + m.messageOwner.date);
        return all;
    }

    private static void open(int category) throws Exception {
        final Constructor<TimelinePage> page = TimelinePage.class.getDeclaredConstructor(int.class, int.class);
        page.setAccessible(true);
        top().presentFragment(page.newInstance(0, category), false, true);
    }

    private static void close() {
        top().finishFragment(false);
    }

    private static BaseFragment top() {
        return LaunchActivity.getLastFragment();
    }

    private static Set<Long> channels() {
        final Set<Long> all = new TreeSet<>();
        for (MessageObject m : Proof.chat().messages) if (m.contentType == ChatItemType.MESSAGE) all.add(m.getDialogId());
        return all;
    }
}
