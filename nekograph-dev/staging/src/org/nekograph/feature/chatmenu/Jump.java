package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.nekograph.core.ServerMessages;
import org.nekograph.design.Press;
import org.nekograph.design.TextPrompt;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Ways through a long chat: first message, top and bottom of what is loaded, a message by its number. */
final class Jump {

    private final ChatActivity chat;
    private final LinearLayout box;
    private AlertDialog dialog;

    private Jump(ChatActivity chat, Context context) {
        this.chat = chat;
        box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
    }

    static void show(ChatActivity chat) {
        final Context context = chat.getParentActivity();
        if (context != null) new Jump(chat, context).build(context);
    }

    static void first(ChatActivity chat) {
        if (chat.isThreadChat()) chat.scrollToMessageId((int) chat.getThreadId(), 0, false, 0, true, 0);
        else if (chat.getMergeDialogId() != 0) firstBefore(chat, chat.getMergeDialogId());
        else if (numbered(chat)) chat.scrollToMessageId(1, 0, false, 0, true, 0);
        // a secret chat counts down from -1, and all of it is on the phone
        else if (chat.getCurrentEncryptedChat() != null) chat.getMessagesStorage().getDialogMaxMessageId(chat.getDialogId(), id -> chat.scrollToMessageId(id, 0, false, 0, true, 0));
        else chat.jumpToDate(1);
    }

    /** A supergroup that was a group before begins in that one, whose messages do not count from 1. */
    private static void firstBefore(ChatActivity chat, long before) {
        final int account = chat.getCurrentAccount();
        final TLMethod_messages_getHistory history = ServerMessages.all(account, before, 1, 1);
        history.add_offset = -1;
        final AlertDialog progress = new AlertDialog(chat.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER, chat.getResourceProvider());
        final Consumer<List<TLRPC.Message>> go = got -> {
            progress.dismiss();
            if (got.isEmpty()) chat.scrollToMessageId(1, 0, false, 0, true, 0);
            else chat.scrollToMessageId(got.get(0).id, 0, false, 1, true, 0);
        };
        final int asked = ServerMessages.load(account, before, history, 0, got -> go.accept(got.messages), error -> go.accept(Collections.emptyList()));
        progress.setOnCancelListener(d -> ConnectionsManager.getInstance(account).cancelRequest(asked, true));
        progress.showDelayed(400);
    }

    /** Only channels and large groups count their messages from 1. */
    private static boolean numbered(ChatActivity chat) {
        return ChatObject.isChannel(chat.getCurrentChat());
    }

    private void build(Context context) {
        add(R.string.NekoJumpFirst, () -> first(chat));
        add(R.string.NekoJumpUp, () -> chat.getChatListView().scrollToPosition(chat.getChatListView().getAdapter().getItemCount() - 1));
        add(R.string.NekoJumpDown, () -> chat.scrollToLastMessage(false, true));
        if (numbered(chat)) {
            final FrameLayout line = new FrameLayout(context);
            final EditTextBoldCursor field = TextPrompt.field(chat, line, getString(R.string.NekoJumpNumber), InputType.TYPE_CLASS_NUMBER);
            box.addView(line, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 0));
            add(R.string.NekoJumpGo, () -> {
                AndroidUtilities.hideKeyboard(field);
                final int id = Utilities.parseInt(field.getText());
                if (id > 0) chat.scrollToMessageId(id, 0, true, 0, true, 0);
            });
        }
        dialog = new AlertDialog.Builder(context, chat.getResourceProvider()).setTitle(getString(R.string.NekoJump)).setView(box).setNegativeButton(getString(R.string.Close), null).create();
        chat.showDialog(dialog);
    }

    private void add(int name, Runnable go) {
        final TextView button = new TextView(box.getContext());
        button.setText(getString(name));
        button.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        ThemeBind.textColor(button, Theme.key_dialogTextBlack, chat.getResourceProvider());
        button.setGravity(Gravity.CENTER);
        Press.round(button, 10, chat.getResourceProvider());
        button.setMinHeight(dp(46));
        button.setOnClickListener(v -> {
            dialog.dismiss();
            go.run();
        });
        box.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 0, 16, 0));
    }
}
