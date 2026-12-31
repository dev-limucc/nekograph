package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;

/** Deletes everything the owner of the account wrote in a group. */
final class DeleteMine {

    private static final int PAGE = 100;

    private final ChatActivity chat;
    private final AccountInstance account;
    /** The group, and what it was before it became a supergroup: that part stands above in the same chat. */
    private final ArrayDeque<Long> parts = new ArrayDeque<>();
    private AlertDialog progress;
    private boolean stopped;
    private int deleted;

    private DeleteMine(ChatActivity chat) {
        this.chat = chat;
        account = chat.getAccountInstance();
    }

    static boolean fits(ChatActivity chat) {
        final TLGen_Chat group = chat.getCurrentChat();
        return group != null && !ChatObject.isChannelAndNotMegaGroup(group);
    }

    static void ask(ChatActivity chat) {
        Ask.confirm(chat, getString(R.string.NekoMine), getString(R.string.NekoMineInfo), getString(R.string.Delete), true, () -> new DeleteMine(chat).start());
    }

    private void start() {
        final TLGen_Chat group = chat.getCurrentChat();
        final long before = chat.getMergeDialogId();
        if (before == 0 && ChatObject.isChannel(group) && ChatObject.canUserDoAdminAction(group, ChatObject.ACTION_DELETE_MESSAGES)) {
            account.getMessagesController().deleteUserChannelHistory(group, account.getUserConfig().getCurrentUser(), null, 0);
            return;
        }
        parts.add(chat.getDialogId());
        if (before != 0) parts.add(before);
        progress = new AlertDialog(chat.getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER, chat.getResourceProvider());
        progress.setOnCancelListener(d -> stopped = true);
        progress.show();
        next(0);
    }

    /** Asks for the page of my messages older than the given one. */
    private void next(int before) {
        final long dialog = parts.element();
        final TLMethod_messages_search search = new TLMethod_messages_search();
        search.peer = account.getMessagesController().getInputPeer(dialog);
        search.from_id = new TLGen_InputPeer_inputPeerSelf();
        search.q = "";
        search.filter = new TLGen_MessagesFilter_inputMessagesFilterEmpty();
        search.offset_id = before;
        search.limit = PAGE;
        account.getConnectionsManager().sendRequest(search, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (stopped) return;
            final ArrayList<Integer> ids = new ArrayList<>();
            int oldest = 0;
            if (response instanceof TLGen_messages_Messages) {
                for (TLRPC.Message m : ((TLGen_messages_Messages) response).messages) {
                    oldest = m.id;
                    // the note that I joined may not be deleted: with it among them the server refuses them all
                    if (m.out && !(m instanceof TLRPC.TL_messageService)) ids.add(m.id);
                }
            }
            if (!ids.isEmpty()) {
                deleted += ids.size();
                account.getMessagesController().deleteMessages(ids, null, null, dialog, 0, true, ChatActivity.MODE_DEFAULT);
            }
            if (oldest > 1) {
                next(oldest);
            } else if (error == null && parts.size() > 1) {
                parts.remove();
                next(0);
            } else {
                // who came later may not read what was before
                end(error != null && (before != 0 || dialog == chat.getDialogId()));
            }
        }));
    }

    private void end(boolean failed) {
        progress.dismiss();
        if (failed) BulletinFactory.of(chat).createErrorBulletin(getString(R.string.ErrorOccurred)).show();
        else BulletinFactory.of(chat).createSimpleBulletin(R.raw.ic_delete, LocaleController.formatString(R.string.NekoMineDone, deleted)).show();
    }
}
