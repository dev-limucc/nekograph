package org.nekograph.feature.profile;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.core.ChatFlags;
import org.nekograph.design.ChatFace;
import org.nekograph.design.Clip;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.chatlist.ChatActions;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.people.OnlineTimes;
import org.nekograph.feature.people.PersonEvents;
import org.nekograph.feature.people.PersonEventsPage;
import org.nekograph.feature.people.RemoveMembers;
import org.nekograph.feature.people.Watch;
import org.nekograph.feature.people.WatchPage;
import org.nekograph.feature.select.PeopleActions;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.ProfileGalleryView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** "Special items", the cache and the ID in the menu of a profile. */
public final class ProfileMenu {

    private static final int ID = 9480, CACHE = 9481;

    private ProfileMenu() {
    }

    /** save: the number of Telegram's entry that saves the open picture; pictures: they are there later than the menu. */
    public static void add(BaseFragment page, ActionBarMenuItem menu, long dialog, int save, Supplier<ProfileGalleryView> pictures) {
        menu.addColoredGap();
        final int account = page.getCurrentAccount();
        // of a secret chat it is the person who is watched, tracked and mentioned
        final long person = ChatFace.peer(account, dialog);
        final TLRPC.User user = page.getMessagesController().getUser(person);
        final ItemOptions more = side(page, menu);
        final List<Runnable> changing = new ArrayList<>();
        menu.setTag(R.id.neko_changing_rows, changing);
        if (user != null) {
            row(more, menu, R.drawable.neko_special_contact, R.string.NekoSpAdd, () -> WatchPage.askKinds(page, person));
            follow(more, changing, row -> show(row, Watch.of(account, person).kinds == 0));
            row(more, menu, R.drawable.msg_addcontact, R.string.NekoAddToChat, () -> PeopleActions.addToChat(page, new ArrayList<>(Collections.singleton(user)), () -> { }));
            row(more, menu, R.drawable.msg_admins, R.string.NekoAddToEditors, () -> PeopleActions.addToEditors(page, user));
        }
        if (user == null && RemoveMembers.allowed(page.getMessagesController().getChat(-dialog))) row(more, menu, R.drawable.msg_delete, R.string.NekoRemoveMembers, () -> RemoveMembers.ask(page, -dialog));
        row(more, menu, R.drawable.msg_addfolder, R.string.FilterAddTo, () -> Folders.pick(page, dialog));
        row(more, menu, R.drawable.neko_category_add, R.string.NekoCatAddDialog, () -> action(page, ChatActions.TO_CATEGORY, dialog));
        row(more, menu, R.drawable.neko_categories_off, R.string.NekoCatRemoveDialog, () -> action(page, ChatActions.FROM_CATEGORY, dialog));
        follow(more, changing, row -> show(row, Categories.isCategorized(account, dialog)));
        row(more, menu, R.drawable.msg_fave, R.string.NekoFavoriteAdd, () -> action(page, ChatActions.FAVORITE, dialog));
        follow(more, changing, row -> {
            final boolean favorite = ChatFlags.has(account, dialog, ChatFlags.FAVORITE);
            row.setTextAndIcon(getString(favorite ? R.string.NekoFavoriteRemove : R.string.NekoFavoriteAdd), favorite ? R.drawable.msg_unfave : R.drawable.msg_fave);
        });
        if (user != null) {
            row(more, menu, R.drawable.msg_shareout, R.string.NekoShareMention, () -> PeopleActions.shareMention(page, user));
            row(more, menu, R.drawable.msg_copy, R.string.NekoCopyMention, () -> Clip.text(page, PeopleActions.mentionId(user)));
            if (!PersonEvents.isIgnored(user) || OnlineTimes.isKnown(account, person)) {
                row(more, menu, R.drawable.msg_stats, R.string.NekoTrTrack, () -> {
                    if (OnlineTimes.isKnown(account, person)) page.presentFragment(new PersonEventsPage(person, PersonEvents.PRESENCE));
                    else WatchPage.track(page, person);
                });
                follow(more, changing, row -> row.setText(getString(OnlineTimes.isKnown(account, person) ? R.string.NekoTrHistory : R.string.NekoTrTrack)));
            }
        }
        row(more, menu, R.drawable.neko_hide, R.string.Hide, () -> action(page, ChatActions.HIDE, dialog));
        follow(more, changing, row -> {
            final boolean hide = LockSettings.hides(account, Collections.singletonList(dialog));
            row.setTextAndIcon(getString(hide ? R.string.Hide : R.string.Unhide), hide ? R.drawable.neko_hide : R.drawable.neko_eye);
        });
        menu.addSwipeBackItem(R.drawable.neko_special_items, null, getString(R.string.NekoSpecialItems), more.getLinearLayout());
        if (!Locks.isLocked(account, dialog)) menu.addSubItem(CACHE, R.drawable.msg_clearcache, getString(R.string.ClearCache));
        PictureMenu.add(page, menu, user, save, pictures);
    }

    /** The last row. */
    public static void addId(BaseFragment page, ActionBarMenuItem menu, long opened) {
        final long dialog = ChatFace.peer(page.getCurrentAccount(), opened);
        final TLRPC.User user = page.getMessagesController().getUser(dialog);
        menu.addColoredGap();
        final String about = about(page, user, dialog);
        final ActionBarMenuSubItem id = menu.addSubItem(ID, R.drawable.neko_id, String.valueOf(Math.abs(dialog)));
        if (!about.isEmpty()) id.setSubtext(about);
    }

    /** Whether both have each other's number, and since when the account exists, if that is known. */
    private static String about(BaseFragment page, TLRPC.User user, long dialog) {
        if (user == null) return "";
        final String age = AccountAge.of(user, page.getMessagesController().getPeerSettings(dialog));
        final String since = age.isEmpty() ? "" : getString(R.string.ContactInfoRegistration) + ": " + age;
        if (!user.mutual_contact || user.self) return since;
        return getString(R.string.NekoMutual) + (since.isEmpty() ? "" : " · " + since);
    }

    /** @return whether the entry is one of these */
    public static boolean click(BaseFragment page, int id, long dialog) {
        if (id == ID) Clip.text(page, String.valueOf(Math.abs(ChatFace.peer(page.getCurrentAccount(), dialog))));
        if (id == CACHE) Storage.cleanChats(page, Collections.singletonList(dialog));
        return id == ID || id == CACHE;
    }

    private static void action(BaseFragment page, int action, long dialog) {
        ChatActions.click(page, action, Collections.singletonList(dialog), () -> { }, null);
    }

    /** The page stays open while what its rows say becomes wrong, so they are set again each time the menu opens. */
    public static void opens(ActionBarMenuItem menu) {
        final Object changing = menu.getTag(R.id.neko_changing_rows);
        if (changing != null) for (Object row : (List<?>) changing) ((Runnable) row).run();
    }

    private static void follow(ItemOptions list, List<Runnable> changing, Consumer<ActionBarMenuSubItem> look) {
        final ActionBarMenuSubItem row = list.getLast();
        look.accept(row);
        changing.add(() -> look.accept(row));
    }

    private static void show(View row, boolean on) {
        row.setVisibility(on ? View.VISIBLE : View.GONE);
    }

    /** A second list that slides in over the menu. */
    static ItemOptions side(BaseFragment page, ActionBarMenuItem menu) {
        return ItemOptions.swipeback(menu.getPopupLayout(), page.getResourceProvider()).add(R.drawable.ic_ab_back, getString(R.string.Back), () -> menu.getPopupLayout().getSwipeBack().closeForeground()).addGap();
    }

    static void row(ItemOptions list, ActionBarMenuItem menu, int icon, int title, Runnable run) {
        list.add(icon, getString(title), () -> {
            menu.closeSubMenu();
            run.run();
        });
    }
}
