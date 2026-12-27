package org.nekograph.feature.lock;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.ToLongFunction;

/** Messages that are found by a search, without those of locked and hidden chats. */
public final class LockSearch {

    /** So many answers in a row may be passed over. */
    private static final int TRIES = 10;

    private LockSearch() {
    }

    /** For a page that asks for more by all that was found. */
    public static <T> ArrayList<T> found(int account, ArrayList<T> all, ToLongFunction<T> dialog) {
        return Vault.LOCKS.isEmpty(account) && Vault.HIDDEN.isEmpty(account) ? all : Locks.without(all, dialog, id -> Locks.covers(account, id));
    }

    public static void dropCovered(int account, ArrayList<MessageObject> messages) {
        messages.removeIf(m -> m != null && Locks.covers(account, m.getDialogId()));
    }

    /**
     * Sends a search of a page. When nothing of an answer may be shown, the page would say that nothing was found and have no message to ask for more by,
     * so it gets the next answer in the place of that one, as long as it is wanted.
     */
    public static int send(int account, TLObject request, int flags, BooleanSupplier wanted, Utilities.Callback2<TLRPC.messages_Messages, TLRPC.TL_error> done) {
        if (!(request instanceof TLRPC.TL_messages_searchGlobal)) {
            return ConnectionsManager.getInstance(account).sendRequest(request, (answer, error) -> done.run((TLRPC.messages_Messages) answer, error), flags);
        }
        final TLRPC.TL_messages_searchGlobal search = (TLRPC.TL_messages_searchGlobal) request;
        final int start = search.offset_id;
        return ask(account, search, flags, TRIES, wanted, (found, error) -> {
            // the page may look at its request again
            search.offset_id = start;
            done.run(found, error);
        });
    }

    private static int ask(int account, TLRPC.TL_messages_searchGlobal search, int flags, int tries, BooleanSupplier wanted, Utilities.Callback2<TLRPC.messages_Messages, TLRPC.TL_error> done) {
        return ConnectionsManager.getInstance(account).sendRequest(search, (answer, error) -> {
            final TLRPC.messages_Messages found = (TLRPC.messages_Messages) answer;
            if (tries == 0 || !(found instanceof TLRPC.TL_messages_messagesSlice) || !isCovered(account, found.messages)) {
                done.run(found, error);
                return;
            }
            AndroidUtilities.runOnUIThread(() -> {
                if (!wanted.getAsBoolean()) return;
                goOn(account, search, found);
                ask(account, search, flags, tries - 1, wanted, done);
            });
        }, flags);
    }

    static boolean isCovered(int account, ArrayList<TLRPC.Message> messages) {
        return !messages.isEmpty() && messages.stream().allMatch(m -> Locks.covers(account, MessageObject.getDialogId(m)));
    }

    static void goOn(int account, TLRPC.TL_messages_searchGlobal search, TLRPC.messages_Messages found) {
        final MessagesController controller = MessagesController.getInstance(account);
        controller.putUsers(found.users, false);
        controller.putChats(found.chats, false);
        final TLRPC.Message last = found.messages.get(found.messages.size() - 1);
        search.offset_rate = found.next_rate;
        search.offset_id = last.id;
        search.offset_peer = controller.getInputPeer(last.peer_id);
    }
}
