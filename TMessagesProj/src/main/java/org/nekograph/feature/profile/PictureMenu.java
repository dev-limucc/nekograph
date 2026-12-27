package org.nekograph.feature.profile;

import static org.telegram.messenger.LocaleController.getString;

import android.net.Uri;
import android.text.TextUtils;

import androidx.core.content.FileProvider;

import org.nekograph.feature.people.DevicePicture;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.ProfileGalleryView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Supplier;

/** "Profile picture" in the menu of a profile while its picture is open: into the contacts of the phone, to other apps, into the gallery. */
final class PictureMenu {

    private PictureMenu() {
    }

    static void add(BaseFragment page, ActionBarMenuItem menu, TLRPC.User user, int save, Supplier<ProfileGalleryView> pictures) {
        // on my own page Telegram has more entries for the picture, all of them stay as they are
        if (menu.getSubItem(save) != null) return;
        final ItemOptions more = ProfileMenu.side(page, menu);
        if (user != null && !TextUtils.isEmpty(user.phone)) {
            ProfileMenu.row(more, menu, R.drawable.msg_addphoto, R.string.NekoDevicePicture, () -> DevicePicture.askOne(page, user, still(page, user, pictures.get()), null));
        }
        ProfileMenu.row(more, menu, R.drawable.msg_shareout, R.string.ShareFile, () -> share(page, pictures.get()));
        ProfileMenu.row(more, menu, R.drawable.msg_gallery, R.string.SaveToGallery, () -> page.getActionBar().getActionBarMenuOnItemClick().onItemClick(save));
        // with the number of its own entry Telegram shows this one when the picture opens and hides it when it closes
        menu.addSwipeBackItem(R.drawable.msg_photos, null, getString(R.string.NekoPictureItems), more.getLinearLayout()).setTag(save);
    }

    /** A moving picture has a still one too. The newest may be here only small. */
    private static Supplier<File> still(BaseFragment page, TLRPC.User user, ProfileGalleryView pictures) {
        final int place = pictures.getRealPosition();
        final ImageLocation picture = pictures.getRealImageLocation(place);
        return () -> {
            final File open = file(page, picture, null);
            return place == 0 && (open == null || !open.exists()) ? DevicePicture.picture(page.getCurrentAccount(), user) : open;
        };
    }

    private static File file(BaseFragment page, ImageLocation picture, String type) {
        return picture == null || picture.location == null ? null : FileLoader.getInstance(page.getCurrentAccount()).getPathToAttach(picture.location, type, true);
    }

    private static void share(BaseFragment page, ProfileGalleryView pictures) {
        final ImageLocation open = pictures.getImageLocation(pictures.getRealPosition());
        final boolean moving = open != null && open.imageType == FileLoader.IMAGE_TYPE_ANIMATION;
        final File file = file(page, open, moving ? "mp4" : null);
        if (file == null || !file.exists()) BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoDevicePictureNone)).show();
        else if (page.getParentActivity() != null) {
            final Uri address = FileProvider.getUriForFile(page.getParentActivity(), ApplicationLoader.getApplicationId() + ".provider", file);
            MessageActions.send(page.getParentActivity(), new ArrayList<>(Collections.singleton(address)), moving ? "video/mp4" : "image/jpeg");
        }
    }
}
