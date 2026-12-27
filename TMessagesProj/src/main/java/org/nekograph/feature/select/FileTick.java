package org.nekograph.feature.select;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import org.nekograph.design.Ask;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.message.MessageMenu;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SharedMediaLayout;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LaunchActivity;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/** The ticks about files in the questions with which Telegram deletes messages or a chat. They are there when a file is on this phone and never set by themselves. */
public final class FileTick {

    private static final int NONE = -1, FILE = 0;
    /** Telegram asks twice before it clears a long chat for both: the second question starts with the answer of the first. */
    private static final long AGAIN = 2_000;
    /** A chat goes later than the yes: that can be undone for some seconds, or the server has to answer first. */
    private static final long FORGOTTEN = 600_000;
    /** The chats whose files go with them, and when that was said. */
    private static final Map<String, Long> SAID = new ConcurrentHashMap<>();

    private FileTick() {
    }

    // region messages

    /** @param one null: the selected ones. @param done what the page does when they are deleted */
    public static void messages(BaseFragment page, AlertDialog.Builder question, Theme.ResourcesProvider colors, MessageObject one, MessageObject.GroupedMessages group, SparseArray<MessageObject>[] selected, Runnable done) {
        ask(page, page.getParentActivity(), question, colors, one != null ? MessageMenu.messages(one, group) : ChatSelection.all(selected), () -> {
            if (page instanceof ChatActivity) {
                ((ChatActivity) page).clearSelectionMode();
                return;
            }
            uncheck(page.getFragmentView());
            if (one == null) for (SparseArray<MessageObject> part : selected) part.clear();
            if (done != null) done.run();
        });
    }

    /** In the viewer of photos and videos. */
    public static void viewed(Activity activity, AlertDialog.Builder question, Theme.ResourcesProvider colors, MessageObject message, Runnable close) {
        if (message != null) ask(LaunchActivity.getSafeLastFragment(), activity, question, colors, Collections.singletonList(message), close);
    }

    private static void ask(BaseFragment page, Activity activity, AlertDialog.Builder question, Theme.ResourcesProvider colors, List<MessageObject> messages, Runnable onlyFiles) {
        if (activity == null || !hasFiles(messages)) return;
        final int[] ticked = {NONE};
        final View box = Ask.boxes(activity, colors, ticked, R.string.NekoDmDeleteFile, R.string.NekoDmDeleteOnlyFile);
        add(question, box, true, () -> {
            if (ticked[0] == NONE) return false;
            MessageActions.clearFiles(page, messages);
            if (ticked[0] == FILE) return false;
            onlyFiles.run();
            return true;
        });
        MessageActions.whenLoaded(messages, () -> box.setVisibility(View.VISIBLE));
    }

    private static boolean hasFiles(List<MessageObject> messages) {
        for (MessageObject m : messages) if (MessageActions.hasFile(m)) return true;
        return false;
    }

    /** Shared media does that itself only after the messages are gone. */
    private static void uncheck(View view) {
        if (view instanceof SharedMediaLayout) ((SharedMediaLayout) view).closeActionMode();
        else if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) uncheck(((ViewGroup) view).getChildAt(i));
    }

    /** The row in the sheet of a group, where the sender can be reported and banned too. */
    public static final class Row {
        private static final int ID = 9447;
        private boolean filled, shown, ticked;

        public void add(List<UItem> rows, List<MessageObject> messages, UniversalAdapter adapter) {
            if (!filled) MessageActions.whenLoaded(messages, () -> {
                shown = true;
                if (filled) adapter.update(true);
            });
            filled = true;
            if (shown) rows.add(UItem.asRoundCheckbox(ID, getString(R.string.NekoDmDeleteFile)).setChecked(ticked));
        }

        public boolean click(UItem row, UniversalAdapter adapter) {
            if (row.id != ID) return false;
            ticked = !ticked;
            adapter.update(true);
            return true;
        }

        public void done(BaseFragment page, List<MessageObject> messages) {
            if (ticked) MessageActions.clearFiles(page, messages);
        }
    }

    // endregion
    // region a whole chat

    public static void chat(BaseFragment page, AlertDialog.Builder question, Theme.ResourcesProvider colors, TLRPC.Chat chat, TLRPC.User user, boolean secret, boolean clear) {
        // clearing these is about the files on this phone anyway
        final boolean cache = clear && ChatObject.isChannel(chat) && (!chat.megagroup || ChatObject.isPublic(chat));
        if (secret || cache || ChatObject.isMonoForum(chat)) return;
        final int account = page.getCurrentAccount();
        final long dialog = chat != null ? -chat.id : user.id;
        final String key = key(account, dialog);
        final int[] ticked = {wasSaid(key, AGAIN) ? FILE : NONE};
        final View box = Ask.boxes(page.getParentActivity(), colors, ticked, R.string.NekoDeleteChatFiles);
        add(question, box, false, () -> {
            if (ticked[0] == FILE) SAID.put(key, SystemClock.elapsedRealtime());
            return false;
        });
        Storage.whenFiles(account, dialog, () -> box.setVisibility(View.VISIBLE));
    }

    /** The chat is really deleted or cleared now. */
    public static void gone(int account, long dialog) {
        if (wasSaid(key(account, dialog), FORGOTTEN)) Storage.deleteFiles(account, dialog);
    }

    private static String key(int account, long dialog) {
        return account + "_" + dialog;
    }

    private static boolean wasSaid(String key, long time) {
        final Long said = SAID.remove(key);
        return said != null && SystemClock.elapsedRealtime() - said < time;
    }

    // endregion

    /** The box stands above or below what the question shows already, not to be seen yet. @param first runs before the answer of Telegram and says whether that was all */
    private static void add(AlertDialog.Builder question, View box, boolean above, BooleanSupplier first) {
        box.setVisibility(View.GONE);
        question.nekoAdd(own -> {
            final LinearLayout both = new LinearLayout(box.getContext());
            both.setOrientation(LinearLayout.VERTICAL);
            if (own != null) both.addView(own, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            else question.setCustomViewOffset(0);
            both.addView(box, above ? 0 : -1, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, own == null ? 9 : 0, 0, 0));
            return both;
        }, then -> (dialog, which) -> {
            if (!first.getAsBoolean()) then.onClick(dialog, which);
        });
    }
}
