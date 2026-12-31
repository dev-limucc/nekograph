package org.nekograph.feature.lock;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SavedMessagesController;
import org.telegram.tlgen.*;

import java.util.ArrayList;
import java.util.Comparator;

/** Pinned chats while a list leaves some of them out, and the list of the hidden section. UI thread. */
public final class LockPins {

    private LockPins() {
    }

    /** The list of a folder with the pinned chats that it does not show now at their places: an order that is sent without them unpins them on every device. */
    public static ArrayList<TLGen_Dialog> complete(int account, int folder, ArrayList<TLGen_Dialog> shown) {
        if (Vault.HIDDEN.isEmpty(account)) return shown;
        final ArrayList<TLGen_Dialog> all = new ArrayList<>(shown);
        for (TLGen_Dialog d : MessagesController.getInstance(account).nekoAllDialogs()) {
            if (d.pinned && d.folder_id == folder && !(d instanceof TLGen_Dialog_dialogFolder) && Locks.excludes(account, d.id)) all.add(d);
        }
        all.sort((a, b) -> Integer.compare(place(b), place(a)));
        return all;
    }

    private static int place(TLGen_Dialog d) {
        return d instanceof TLGen_Dialog_dialogFolder ? Integer.MAX_VALUE : d.pinned ? d.pinnedNum : -1;
    }

    /** The same for the chats in "Saved Messages": the pinned ones in the order of the page. */
    public static ArrayList<Long> complete(int account, ArrayList<Long> shown) {
        final ArrayList<SavedMessagesController.SavedDialog> before = new ArrayList<>(MessagesController.getInstance(account).getSavedMessagesController().allDialogs);
        before.removeIf(one -> !one.pinned);
        return LockLists.withUnseen(account, shown, before, one -> one.dialogId);
    }

    /** The place of the first pinned chat that the list does not show now; 0 without one. */
    public static int first(int account, int folder) {
        final ArrayList<TLGen_Dialog> pins = complete(account, folder, new ArrayList<>());
        return pins.isEmpty() ? 0 : pins.get(0).pinnedNum;
    }

    /** For pinDialog: 0 lets the server know at once, -1 leaves it to the order that the page sends then. That one is of the page's folder, and the open section shows the archive too. */
    public static long task(int account, long dialog, int folder) {
        final TLGen_Dialog d = MessagesController.getInstance(account).dialogs_dict.get(dialog);
        return Locks.isOpen(account) && d != null && d.folder_id != folder ? 0 : -1;
    }

    /** The open section is one list of every hidden chat, those of the archive too. The lists of the folders stay as they are: pins, the archive and marking as read work on them. */
    public static boolean listHidden(int account, ArrayList<TLGen_Dialog> all, ArrayList<TLGen_Dialog> list) {
        if (!Locks.isOpen(account)) return false;
        for (TLGen_Dialog d : all) if (Locks.isHidden(account, d.id)) list.add(d);
        // a pinned chat changes places only with those of its folder, so they stand together
        list.sort(Comparator.comparingInt(d -> d.pinned ? d.folder_id : Integer.MAX_VALUE));
        return true;
    }
}
