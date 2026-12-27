package org.nekograph.feature.select;

import android.view.View;

import org.nekograph.Proof;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Cells.ProfileSearchCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Collections;

/** The page where a group is chosen for a person. The made-up chat list is open. */
public final class PickTest {

    private static final long PERSON = 880_000_002L;

    private PickTest() {
    }

    public static String run(int account) {
        final MessagesController chats = MessagesController.getInstance(account);
        final TLRPC.Chat first = chats.getChat(990_003L), second = chats.getChat(990_007L);
        // made-up groups allow nothing to a mere member
        first.creator = second.creator = true;
        chats.sortDialogs(null);
        PeopleActions.addToChat(LaunchActivity.getLastFragment(), new ArrayList<>(Collections.singletonList(chats.getUser(PERSON))), () -> { });
        return new Proof("pick")
                .then(1500, () -> tap(first))
                .then(800, () -> {
                    Proof.that(Proof.dialog().contains(first.title), "a tap on a group asks whether the person is added", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                })
                .then(800, () -> tap(second))
                .then(800, () -> {
                    Proof.that(LaunchActivity.getLastFragment() instanceof DialogsActivity && Proof.dialog().contains(second.title), "after Cancel the next group asks too", LaunchActivity.getLastFragment().getClass().getSimpleName() + " " + Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                })
                .then(600, () -> {
                    LaunchActivity.getLastFragment().finishFragment(false);
                    first.creator = second.creator = false;
                    chats.sortDialogs(null);
                })
                .run();
    }

    private static void tap(TLRPC.Chat chat) {
        final View row = Proof.find(LaunchActivity.getLastFragment().getFragmentView(), v -> v instanceof ProfileSearchCell && ((ProfileSearchCell) v).getDialogId() == -chat.id);
        final RecyclerListView list = (RecyclerListView) row.getParent();
        list.clickItem(row, list.getChildAdapterPosition(row));
    }
}
