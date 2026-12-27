package org.nekograph.feature.chatlist;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;

/** The people that Telegram suggests over the search of the chat list. */
public final class Suggestions {

    private Suggestions() {
    }

    public static void askClear(BaseFragment page) {
        Ask.confirm(page, getString(R.string.NekoHintsClear), getString(R.string.NekoHintsClearInfo), getString(R.string.ClearButton), true, () -> {
            final MediaDataController media = page.getMediaDataController();
            for (TLRPC.TL_topPeer person : new ArrayList<>(media.hints)) media.removePeer(person.peer.user_id);
        });
    }
}
