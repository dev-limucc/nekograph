package org.nekograph.core;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Messages of one chat asked from Telegram, newest first. */
public final class ServerMessages {

    private ServerMessages() {
    }

    /** Everything in a chat. before 0 starts at the newest. */
    public static TLMethod_messages_getHistory all(int account, long dialog, int before, int limit) {
        final TLMethod_messages_getHistory history = new TLMethod_messages_getHistory();
        history.peer = MessagesController.getInstance(account).getInputPeer(dialog);
        history.offset_id = before;
        history.limit = limit;
        return history;
    }

    /** Everything in one topic of a forum, or in the talk of a channel with one person. before 0 starts at the newest. */
    public static org.telegram.tgnet.TLMethod<?> ofTopic(int account, long dialog, long topic, int before, int limit) {
        final MessagesController controller = MessagesController.getInstance(account);
        if (ChatObject.isMonoForum(account, dialog)) {
            final TLMethod_messages_getSavedHistory talk = new TLMethod_messages_getSavedHistory();
            talk.parent_peer = controller.getInputPeer(dialog);
            talk.peer = controller.getInputPeer(topic);
            talk.offset_id = before;
            talk.limit = limit;
            return talk;
        }
        final TLMethod_messages_getReplies replies = new TLMethod_messages_getReplies();
        replies.peer = controller.getInputPeer(dialog);
        replies.msg_id = (int) topic;
        replies.offset_id = before;
        replies.limit = limit;
        return replies;
    }

    /** What one member wrote, or everybody for member 0. before 0 starts at the newest. */
    public static TLMethod_messages_search ofMember(int account, long dialog, long member, TLGen_MessagesFilter filter, int before, int limit) {
        final MessagesController controller = MessagesController.getInstance(account);
        final TLMethod_messages_search search = new TLMethod_messages_search();
        search.peer = controller.getInputPeer(dialog);
        if (member != 0) search.from_id = controller.getInputPeer(member);
        search.q = "";
        search.filter = filter;
        search.offset_id = before;
        search.limit = limit;
        return search;
    }

    /** Runs on the main thread, with everybody named in them known. Nothing found or no connection gives an empty list. */
    public static void load(int account, long dialog, org.telegram.tgnet.TLMethod<?> request, Consumer<List<TLRPC.Message>> then) {
        load(account, dialog, request, 0, got -> then.accept(got.messages), error -> then.accept(Collections.emptyList()));
    }

    /** Tells an error from an empty answer. flags are those of ConnectionsManager. @return what cancels the request */
    public static int load(int account, long dialog, org.telegram.tgnet.TLMethod<?> request, int flags, Consumer<TLGen_messages_Messages> then, Consumer<String> failed) {
        return ConnectionsManager.getInstance(account).sendRequest(request, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLGen_messages_Messages)) {
                failed.accept(error == null || error.text == null ? "" : error.text);
                return;
            }
            final TLGen_messages_Messages got = (TLGen_messages_Messages) response;
            MessagesController.getInstance(account).putUsers(got.users, false);
            MessagesController.getInstance(account).putChats(got.chats, false);
            for (TLRPC.Message m : got.messages) m.dialog_id = dialog;
            then.accept(got);
        }), flags);
    }
}
