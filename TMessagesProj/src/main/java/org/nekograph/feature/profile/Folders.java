package org.nekograph.feature.profile;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.ChatFace;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.FiltersListBottomSheet;
import org.telegram.ui.Components.Premium.LimitReachedBottomSheet;
import org.telegram.ui.FilterCreateActivity;

import java.util.ArrayList;
import java.util.Collections;

/** Telegram's folder sheet for one chat, opened from any page. */
final class Folders {

    private Folders() {
    }

    /** For a secret chat it is the person who comes into the folder, as in the chat list. */
    static void pick(BaseFragment page, long opened) {
        final long dialog = ChatFace.peer(page.getCurrentAccount(), opened);
        final ArrayList<Long> chat = new ArrayList<>(Collections.singleton(dialog));
        final FiltersListBottomSheet sheet = new FiltersListBottomSheet(page, chat);
        sheet.setDelegate((folder, inside) -> {
            if (folder == null) {
                page.presentFragment(new FilterCreateActivity(null, chat));
                return;
            }
            final MessagesController mc = page.getMessagesController();
            if (!inside && folder.alwaysShow.size() >= (page.getUserConfig().isPremium() ? mc.config.dialogFiltersChatsLimitPremium : mc.config.dialogFiltersChatsLimitDefault).get()) {
                page.showDialog(new LimitReachedBottomSheet(page, page.getParentActivity(), LimitReachedBottomSheet.TYPE_CHATS_IN_FOLDER, page.getCurrentAccount(), null));
                return;
            }
            (inside ? folder.alwaysShow : folder.neverShow).remove(dialog);
            final ArrayList<Long> into = inside ? folder.neverShow : folder.alwaysShow;
            if (!into.contains(dialog)) into.add(dialog);
            FilterCreateActivity.saveFilterToServer(folder, folder.flags, folder.name, folder.entities, folder.title_noanimate, folder.color, folder.alwaysShow, folder.neverShow, folder.pinnedDialogs, false, false, true, true, false, page, null);
            BulletinFactory.of(page).createSimpleBulletin(inside ? R.raw.folder_out : R.raw.folder_in, getString(inside ? R.string.NekoFolderOut : R.string.NekoFolderIn)).show();
        });
        page.showDialog(sheet);
    }
}
