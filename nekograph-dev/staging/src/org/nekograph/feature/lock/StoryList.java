package org.nekograph.feature.lock;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.Stories.StoriesViewPager;

import java.util.ArrayList;

/** The stories of one row of circles. Telegram works on all of them and shows only {@link #shown}. UI thread. */
public final class StoryList extends ArrayList<TL_stories.PeerStories> {

    private ArrayList<TL_stories.PeerStories> shown;
    private int changes, marks;

    /** Without those of hidden chats, unless their section is open. It is asked while frames are drawn, so it is made anew only after a change. */
    public ArrayList<TL_stories.PeerStories> shown(int account) {
        if (LockLists.isComplete(account)) return this;
        if (shown == null || changes != modCount || marks != Vault.HIDDEN.changes) {
            changes = modCount;
            marks = Vault.HIDDEN.changes;
            // "Saved Messages" may be hidden, the user's own stories stay
            final long self = UserConfig.getInstance(account).getClientUserId();
            shown = Locks.without(this, s -> DialogObject.getPeerDialogId(s.peer), id -> id != self && Locks.sealed(account, id));
        }
        return shown;
    }

    public int unseen(int account) {
        return size() - shown(account).size();
    }

    /** Before Android 8 sorting a list of an own class sets the elements one by one, which modCount does not count. */
    @Override
    public TL_stories.PeerStories set(int index, TL_stories.PeerStories one) {
        shown = null;
        return super.set(index, one);
    }

    /** An open story, or one next to it, is of a hidden chat, and the user is neither in the hidden section nor in that chat. */
    public static boolean mustClose(int account, StoriesViewPager pages) {
        final ArrayList<Long> dialogs = new ArrayList<>(pages.getDialogIds());
        dialogs.add(pages.getCurrentDialogId());
        for (long dialog : dialogs) if (LockLists.isUnseen(account, dialog)) return true;
        return false;
    }
}
