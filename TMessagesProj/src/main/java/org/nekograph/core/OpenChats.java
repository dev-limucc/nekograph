package org.nekograph.core;

import android.view.View;
import android.view.ViewGroup;

import org.telegram.messenger.MessageObject;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.SharedDocumentCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** The messages of the chats that are open: finds them and draws those again whose marks have changed. */
public final class OpenChats {

    private OpenChats() {
    }

    public static void redraw(int account, Predicate<MessageObject> changed) {
        for (ChatActivity page : pages(account)) redraw(page, changed);
    }

    public static void redraw(ChatActivity chat, Predicate<MessageObject> changed) {
        for (MessageObject m : new ArrayList<>(chat.messages)) {
            if (!changed.test(m)) continue;
            m.forceUpdate = true;
            chat.updateMessageAnimated(m, false);
        }
    }

    /** The server does not have these messages any more: their marks are drawn, and what was begun with them ends. */
    public static void gone(int account, Predicate<MessageObject> gone) {
        for (ChatActivity page : pages(account)) {
            redraw(page, gone);
            page.nekoGone(gone);
        }
    }

    public static List<MessageObject> find(int account, Predicate<MessageObject> fits) {
        final List<MessageObject> found = new ArrayList<>();
        for (ChatActivity page : pages(account)) {
            for (MessageObject m : page.messages) if (fits.test(m)) found.add(m);
        }
        return found;
    }

    private static List<ChatActivity> pages(int account) {
        final List<ChatActivity> pages = new ArrayList<>();
        final BaseFragment last = LaunchActivity.getSafeLastFragment();
        if (last == null || last.getParentLayout() == null) return pages;
        for (BaseFragment page : last.getParentLayout().getFragmentStack()) {
            if (page instanceof ChatActivity && page.getCurrentAccount() == account) pages.add((ChatActivity) page);
        }
        return pages;
    }

    /** The file of this message has left the phone or has come: every place that shows the message shows that too. */
    public static void fileChanged(MessageObject message) {
        redraw(message.currentAccount, m -> {
            if (m.getId() != message.getId() || m.getDialogId() != message.getDialogId()) return false;
            m.attachPathExists = message.attachPathExists;
            m.mediaExists = message.mediaExists;
            return true;
        });
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page != null) redrawRows(page.getFragmentView(), message);
    }

    /** The rows of shared media, search and downloads. */
    private static void redrawRows(View view, MessageObject message) {
        if (view instanceof SharedDocumentCell && ((SharedDocumentCell) view).getMessage() == message) ((SharedDocumentCell) view).updateFileExistIcon(true);
        else if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) redrawRows(((ViewGroup) view).getChildAt(i), message);
    }
}
