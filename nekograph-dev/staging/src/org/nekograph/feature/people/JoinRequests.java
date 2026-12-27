package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

/** Answers all join requests of a group or channel at once. */
public final class JoinRequests {

    private static final int MORE = 9510, ACCEPT = 9511, DECLINE = 9512;

    private JoinRequests() {
    }

    public static void menu(ActionBarMenu bar) {
        final ActionBarMenuItem more = bar.addItem(MORE, R.drawable.ic_ab_other);
        more.setContentDescription(getString(R.string.AccDescrMoreOptions));
        more.addSubItem(ACCEPT, R.drawable.msg_requests, getString(R.string.NekoJoinAcceptAll));
        more.addSubItem(DECLINE, R.drawable.msg_cancel, getString(R.string.NekoJoinDeclineAll));
    }

    public static void click(BaseFragment page, long chatId, int id) {
        if (id != ACCEPT && id != DECLINE) return;
        final boolean accept = id == ACCEPT;
        Ask.confirm(page, getString(accept ? R.string.NekoJoinAcceptAll : R.string.NekoJoinDeclineAll), getString(accept ? R.string.NekoJoinAcceptAsk : R.string.NekoJoinDeclineAsk), getString(R.string.OK), !accept, () -> answer(page, chatId, accept));
    }

    private static void answer(BaseFragment page, long chatId, boolean accept) {
        final TLRPC.TL_messages_hideAllChatJoinRequests req = new TLRPC.TL_messages_hideAllChatJoinRequests();
        req.approved = accept;
        req.peer = page.getMessagesController().getInputPeer(-chatId);
        page.getConnectionsManager().sendRequest(req, (response, error) -> {
            if (response instanceof TLRPC.Updates) page.getMessagesController().processUpdates((TLRPC.Updates) response, false);
            AndroidUtilities.runOnUIThread(() -> {
                if (error == null) page.finishFragment();
                else BulletinFactory.of(page).showForError(error);
            });
        });
    }
}
