package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.core.Setting;
import org.nekograph.design.ChatFace;
import org.nekograph.design.Clip;
import org.nekograph.design.ListPage;
import org.nekograph.design.ManageCell;
import org.nekograph.design.PhotoPlace;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.AvatarPreviewer;
import org.telegram.ui.AvatarPreviewer.MenuItem;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.Cells.ManageChatUserCell;
import org.telegram.ui.Cells.ProfileSearchCell;
import org.telegram.ui.Cells.UserCell;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stories.StoriesListPlaceProvider;
import org.telegram.ui.ViewPagerActivity;

import java.util.ArrayList;
import java.util.List;

/** What a tap on the picture of a person or a chat does in the lists. */
public final class PictureTouch {

    private static final int PICTURES = 1, PROFILE = 2, MENU = 3;
    private static final int[] CHOICES = {R.string.Disable, R.string.NekoTouchPictures, R.string.NekoTouchProfile, R.string.NekoTouchMenu};

    public static final Setting user = Setting.pick("touch_user_picture", R.string.NekoTouchUser, MENU, CHOICES).keywords("avatar photo tap");
    public static final Setting group = Setting.pick("touch_group_picture", R.string.NekoTouchGroup, MENU, CHOICES).keywords("avatar photo tap");

    private PictureTouch() {
    }

    /** True when the tap was on a picture and is done. */
    public static boolean tap(RecyclerListView list, View cell, float x, float y) {
        final View holder;
        final ImageReceiver image;
        final long id;
        if (cell instanceof DialogCell) {
            holder = cell;
            image = ((DialogCell) cell).avatarImage;
            id = ((DialogCell) cell).isForumCell() ? 0 : ((DialogCell) cell).getDialogId();
        } else if (cell instanceof ProfileSearchCell) {
            holder = cell;
            image = ((ProfileSearchCell) cell).avatarImage;
            id = ((ProfileSearchCell) cell).getDialogId();
        } else if (cell instanceof UserCell || cell instanceof ManageChatUserCell) {
            final BackupImageView view = cell instanceof UserCell ? ((UserCell) cell).avatarImageView : ((ManageChatUserCell) cell).getAvatarImageView();
            holder = view;
            image = view.getImageReceiver();
            id = cell instanceof UserCell ? ((UserCell) cell).getDialogId() : ((ManageChatUserCell) cell).getUserId();
        } else if (cell instanceof ManageCell && ((ManageCell) cell).avatar != null) {
            holder = ((ManageCell) cell).avatar;
            image = ((ManageCell) cell).avatar.getImageReceiver();
            id = ((ManageCell) cell).dialog;
        } else {
            return false;
        }
        final TLGen_User past = cell instanceof ManageCell ? ((ManageCell) cell).past : null;
        final int does = past != null ? PICTURES : (id > 0 ? user : group).get();
        if (id == 0 || does == 0 || !hits(cell, holder, image, x, y)) return false;
        final BaseFragment page = page(list);
        return page != null && (past != null ? showPast(page, list, holder, image, past) : open(page, list, holder, image, id, does));
    }

    private static boolean hits(View cell, View holder, ImageReceiver image, float x, float y) {
        final float left = holder == cell ? 0 : holder.getX(), top = holder == cell ? 0 : holder.getY();
        return x >= left + image.getImageX() && x <= left + image.getImageX2() && y >= top + image.getImageY() && y <= top + image.getImageY2();
    }

    /** Only lists that are looked at, not the ones to choose from. */
    private static BaseFragment page(RecyclerListView list) {
        BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page instanceof ViewPagerActivity) page = ((ViewPagerActivity) page).getCurrentVisibleFragment();
        if (page == null || page.getFragmentView() == null || page.getFragmentView().getRootView() != list.getRootView()) return null;
        if (page.getActionBar() != null && page.getActionBar().isActionModeShowed() || page.getSimpleActionBar() != null && page.getSimpleActionBar().isActionModeShowed()) return null;
        final Bundle args = page.getArguments();
        if (page instanceof DialogsActivity) return args != null && args.getBoolean("onlySelect") ? null : page;
        if (page instanceof ContactsActivity) return args != null && args.getBoolean("returnAsResult") ? null : page;
        return page instanceof ProfileActivity || page instanceof ChatUsersActivity || page instanceof ListPage ? page : null;
    }

    private static boolean open(BaseFragment page, RecyclerListView list, View holder, ImageReceiver image, long dialog, int does) {
        final long id = ChatFace.peer(page.getCurrentAccount(), dialog);
        final TLGen_User person = id > 0 ? page.getMessagesController().getUser(id) : null;
        final TLGen_Chat chat = id < 0 ? page.getMessagesController().getChat(-id) : null;
        if (person == null && chat == null) return false;
        final TLRPC.FileLocation picture = picture(person == null ? chat : person);
        final Runnable profile = () -> {
            // for a bot the other one opens the chat
            if (person != null) page.presentFragment(ProfileActivity.of(id));
            else page.getMessagesController().openChatOrProfileWith(null, chat, page, 0, false);
        };
        final Runnable pictures = () -> showPictures(page, list, holder, image, person == null ? chat : person);
        if (does == PROFILE) {
            profile.run();
            return true;
        }
        if (does == PICTURES) {
            if (picture != null) pictures.run();
            return picture != null;
        }
        final String name = person != null ? UserObject.getPublicUsername(person) : ChatObject.getPublicUsername(chat);
        final Runnable stories = () -> page.getOrCreateStoryViewer().open(page.getParentActivity(), id, StoriesListPlaceProvider.of(list));
        final Runnable copy = () -> Clip.text(page, "@" + name);
        final boolean hasStories = page.getMessagesController().getStoriesController().hasStories(id);
        final List<MenuItem> items = new ArrayList<>();
        items.add(MenuItem.OPEN_PROFILE);
        if (picture != null) items.add(MenuItem.AVATAR);
        if (hasStories) items.add(MenuItem.STORIES);
        if (!TextUtils.isEmpty(name)) items.add(MenuItem.USERNAME);
        final MenuItem[] menu = items.toArray(new MenuItem[0]);
        final AvatarPreviewer.Data data = person != null ? AvatarPreviewer.Data.of(person, page.getClassGuid(), menu) : AvatarPreviewer.Data.of(chat, page.getClassGuid(), menu);
        if (AvatarPreviewer.canPreview(data)) {
            AvatarPreviewer.getInstance().show((ViewGroup) page.getFragmentView(), page.getResourceProvider(), data, item -> (item == MenuItem.AVATAR ? pictures : item == MenuItem.STORIES ? stories : item == MenuItem.USERNAME ? copy : profile).run());
        } else {
            ItemOptions.makeOptions(page, holder)
                    .add(R.drawable.msg_openprofile, getString(R.string.OpenProfile), profile)
                    .addIf(hasStories, R.drawable.msg_menu_stories, getString(R.string.NekoShowStories), stories)
                    .addIf(!TextUtils.isEmpty(name), R.drawable.msg_copy, getString(R.string.NekoCopyUsername), copy)
                    .setGravity(Gravity.LEFT).setDrawScrim(false).show();
        }
        return true;
    }

    /** The big picture of a person or a chat, or null. */
    public static TLRPC.FileLocation picture(TLObject owner) {
        if (owner instanceof TLGen_User) return ((TLGen_User) owner).photo == null ? null : ((TLGen_User) owner).photo.photo_big;
        return ((TLGen_Chat) owner).photo == null ? null : ((TLGen_Chat) owner).photo.photo_big;
    }

    /** All its pictures; the first one opens out of the one in the list. */
    public static void showPictures(BaseFragment page, RecyclerListView list, View holder, ImageReceiver image, TLObject owner) {
        final boolean person = owner instanceof TLGen_User;
        final TLRPC.FileLocation picture = picture(owner);
        final int dc = person ? ((TLGen_User) owner).photo.dc_id : ((TLGen_Chat) owner).photo.dc_id;
        if (dc != 0) picture.dc_id = dc;
        view(page, list, holder, image, person ? ((TLGen_User) owner).id : -((TLGen_Chat) owner).id, picture, null);
    }

    /** The picture of that time alone: with the person the viewer would show the one of today. */
    private static boolean showPast(BaseFragment page, RecyclerListView list, View holder, ImageReceiver image, TLGen_User past) {
        final ImageLocation picture = ImageLocation.getForUser(page.getCurrentAccount(), past, ImageLocation.TYPE_BIG);
        if (picture != null) view(page, list, holder, image, 0, past.photo.photo_big, picture);
        return picture != null;
    }

    private static void view(BaseFragment page, RecyclerListView list, View holder, ImageReceiver image, long id, TLRPC.FileLocation picture, ImageLocation past) {
        PhotoViewer.getInstance().setParentActivity(page);
        PhotoViewer.getInstance().openPhoto(picture, past, new PhotoViewer.EmptyPhotoViewerProvider() {
            @Override
            public PhotoViewer.PlaceProviderObject getPlaceForPhoto(MessageObject message, TLRPC.FileLocation location, int index, boolean needPreview, boolean closing) {
                if (location == null || location.local_id != picture.local_id || location.volume_id != picture.volume_id) return null;
                final PhotoViewer.PlaceProviderObject place = PhotoPlace.of(list, holder, image);
                place.dialogId = id;
                place.isEvent = past != null;
                place.size = -1;
                return place;
            }
        });
    }
}
