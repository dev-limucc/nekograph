package org.nekograph.feature.chatlist;

import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.feature.account.Accounts;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.Stories.DialogStoriesCell;

import java.util.List;

/** The title of the chat list: the app or the open tab. */
public final class ListTitle {

    private static final int TAB = 1;
    public static final Setting text = Setting.pick("list_title", R.string.NekoTitle, TAB, R.string.NekoTitleApp, R.string.NekoTitleTab);

    private ListTitle() {
    }

    public static String of(int account, int tab) {
        final List<DialogFilter> filters = MessagesController.getInstance(account).getDialogFilters();
        final DialogFilter filter = text.get() == TAB && tab >= 0 && tab < filters.size() ? filters.get(tab) : null;
        if (filter != null && !filter.isDefault() && !TextUtils.isEmpty(filter.name)) return filter.name;
        return Accounts.inTitle.on() ? Accounts.name(account) : LocaleController.getString(R.string.AppName);
    }

    /** Without a bar the list is about to be drawn anew, with the right title. The note of the connection stays over it. */
    public static void update(ActionBar bar, DialogStoriesCell stories, Drawable status, int account, int tab) {
        final String title = of(account, tab);
        if (stories != null && !title.equals(stories.getTag())) {
            stories.setTag(title);
            if (stories.isAttachedToWindow()) stories.updateItems(true, false);
        }
        if (bar != null && !TextUtils.equals(bar.getTitle(), title)) bar.setTitle(title, status);
    }

    /** What stands above the stories while nothing else has to be said there. */
    public static CharSequence overStories(View stories, int account, CharSequence official) {
        if (!TextUtils.isEmpty(official)) return official;
        return stories.getTag() instanceof String ? (String) stories.getTag() : of(account, -1);
    }
}
