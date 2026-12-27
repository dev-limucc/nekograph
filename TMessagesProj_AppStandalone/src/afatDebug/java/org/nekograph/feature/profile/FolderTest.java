package org.nekograph.feature.profile;

import android.app.Dialog;

import org.nekograph.Proof;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.FiltersListBottomSheet;

/** The folder sheet that the profile and the photo of a chat open. */
public final class FolderTest {

    private FolderTest() {
    }

    /** Puts the chat into a made-up folder. @return whom the folder has then */
    public static String into(BaseFragment page, long chat) throws Exception {
        final MessagesController.DialogFilter folder = new MessagesController.DialogFilter();
        folder.id = 90;
        folder.name = "Made up";
        Folders.pick(page, chat);
        final Dialog sheet = page.getVisibleDialog();
        ((FiltersListBottomSheet.FiltersListBottomSheetDelegate) SaveTest.field(sheet, "delegate")).didSelectFilter(folder, false);
        sheet.dismiss();
        MessagesStorage.getInstance(page.getCurrentAccount()).deleteDialogFilter(folder);
        Proof.forget(page.getCurrentAccount(), TLRPC.TL_messages_updateDialogFilter.class);
        return folder.alwaysShow.toString();
    }
}
