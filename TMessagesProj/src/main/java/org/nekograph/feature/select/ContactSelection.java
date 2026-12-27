package org.nekograph.feature.select;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.view.View;

import androidx.collection.LongSparseArray;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.people.Blocked;
import org.nekograph.feature.people.DevicePicture;
import org.nekograph.feature.people.WatchPage;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Adapters.SearchAdapter;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.ContactAddActivity;

import java.util.ArrayList;
import java.util.List;

/** The selection bar of the contacts: select all, edit, hide, block, (official: delete), three dots. */
public final class ContactSelection {

    private static final int EDIT = 9450, BLOCK = 9451, DOTS = 9452, SHARE = 9453, ADD = 9454, EDITORS = 9455, SPECIAL = 9456, SHORTCUT = 9457, PICTURE = 9458, HIDE = 9459;
    public static final int WIDTH = 45;

    private ContactSelection() {
    }

    private static void icon(SimpleActionBarMenu bar, int id, int icon, int text) {
        ListSelection.mark(bar.addItemWithWidth(id, icon, dp(WIDTH), getString(text)), id);
    }

    public static void before(SimpleActionBarMenu bar) {
        icon(bar, ListSelection.ALL, R.drawable.neko_select_all, R.string.NekoSelectAll);
        icon(bar, EDIT, R.drawable.msg_edit, R.string.Edit);
        icon(bar, HIDE, R.drawable.neko_hide, R.string.Hide);
        icon(bar, BLOCK, R.drawable.msg_block, R.string.BlockContact);
    }

    public static void after(SimpleActionBarMenu bar) {
        final ActionBarMenuItem dots = ListSelection.mark(bar.addItemWithWidth(DOTS, R.drawable.ic_ab_other, dp(WIDTH), getString(R.string.AccDescrMoreOptions)), DOTS);
        dots.addSubItem(SHARE, R.drawable.msg_shareout, getString(R.string.ShareContact));
        dots.addSubItem(ADD, R.drawable.msg_addcontact, getString(R.string.NekoAddToChat));
        dots.addSubItem(EDITORS, R.drawable.msg_admin_add, getString(R.string.NekoAddToEditors));
        dots.addSubItem(SPECIAL, R.drawable.neko_special_contact, getString(R.string.NekoSpAdd));
        dots.addSubItem(SHORTCUT, R.drawable.msg_home, getString(R.string.AddShortcut));
        dots.addSubItem(PICTURE, R.drawable.msg_photos, getString(R.string.NekoDevicePicture));
    }

    /** Not each icon fits everybody, and two of them say what they would do now. */
    public static void changed(BaseFragment page, SimpleActionBarMenu bar, LongSparseArray<TLRPC.User> selected) {
        final View edit = ListSelection.find(bar, EDIT), hide = ListSelection.find(bar, HIDE), block = ListSelection.find(bar, BLOCK), dots = ListSelection.find(bar, DOTS);
        final boolean one = selected.size() == 1;
        if (one) Blocked.load(page.getCurrentAccount());
        if (edit != null) edit.setVisibility(one ? View.VISIBLE : View.GONE);
        if (hide != null) PeopleActions.showHide((ActionBarMenuItem) hide, page.getCurrentAccount(), ids(selected));
        if (block != null) block.setContentDescription(getString(PeopleActions.allBlocked(page, users(selected)) ? R.string.Unblock : R.string.BlockContact));
        if (dots == null) return;
        ((ActionBarMenuItem) dots).setSubItemShown(EDITORS, one);
        ((ActionBarMenuItem) dots).setSubItemShown(SPECIAL, one);
    }

    private static ArrayList<TLRPC.User> users(LongSparseArray<TLRPC.User> selected) {
        final ArrayList<TLRPC.User> users = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) users.add(selected.valueAt(i));
        return users;
    }

    private static List<Long> ids(LongSparseArray<TLRPC.User> selected) {
        final List<Long> ids = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) ids.add(selected.keyAt(i));
        return ids;
    }

    /** True when the click was one of ours. */
    public static boolean click(BaseFragment page, int id, RecyclerView.Adapter<?> list, LongSparseArray<TLRPC.User> selected, Runnable changed, Runnable close) {
        if (id == ListSelection.ALL) {
            (all(list, selected) ? changed : close).run();
            return true;
        }
        if (id < EDIT || id > HIDE) return false;
        final ArrayList<TLRPC.User> users = users(selected);
        if (id == EDIT && users.size() == 1) {
            final Bundle args = new Bundle();
            args.putLong("user_id", users.get(0).id);
            page.presentFragment(new ContactAddActivity(args));
            close.run();
        } else if (id == BLOCK) {
            PeopleActions.block(page, users, close);
        } else if (id == SHARE) {
            PeopleActions.share(page, users, close);
        } else if (id == ADD) {
            PeopleActions.addToChat(page, users, close);
        } else if (id == HIDE) {
            LockSettings.toggleHiddenPeople(page, ids(selected), close);
        } else if (id == EDITORS && users.size() == 1) {
            PeopleActions.addToEditors(page, users.get(0));
            close.run();
        } else if (id == SPECIAL && users.size() == 1) {
            WatchPage.askKinds(page, users.get(0).id);
            close.run();
        } else if (id == SHORTCUT) {
            for (TLRPC.User user : users) page.getMediaDataController().installShortcut(user.id, MediaDataController.SHORTCUT_TYPE_USER_OR_CHAT);
            close.run();
        } else if (id == PICTURE) {
            DevicePicture.ask(page, users, close);
        }
        return true;
    }

    /** Every contact the list shows now; people from the global search are not contacts. False when all of them were selected before. */
    private static boolean all(RecyclerView.Adapter<?> list, LongSparseArray<TLRPC.User> selected) {
        final int before = selected.size();
        for (int i = 0, n = list.getItemCount(); i < n; i++) {
            Object row = null;
            if (list instanceof SearchAdapter) {
                row = ((SearchAdapter) list).getItem(i);
            } else if (list instanceof RecyclerListView.SectionsAdapter) {
                final RecyclerListView.SectionsAdapter sections = (RecyclerListView.SectionsAdapter) list;
                final int section = sections.getSectionForPosition(i), place = sections.getPositionInSectionForPosition(i);
                if (section >= 0 && place >= 0) row = sections.getItem(section, place);
            }
            if (row instanceof TLRPC.User && ((TLRPC.User) row).contact) selected.put(((TLRPC.User) row).id, (TLRPC.User) row);
        }
        if (selected.size() == before) return false;
        list.notifyDataSetChanged();
        return true;
    }
}
