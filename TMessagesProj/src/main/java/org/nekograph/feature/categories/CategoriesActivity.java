package org.nekograph.feature.categories;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.nekograph.feature.select.ChatPickActivity;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AppGlobalConfig;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.Premium.LimitReachedBottomSheet;
import org.telegram.ui.FilterCreateActivity;

import java.util.ArrayList;
import java.util.List;

/** "Categories": make, change, sort and fill them. A tap shows the chats of one in the chat list. */
public final class CategoriesActivity extends ManagePage<Category> {

    private static final int SETTINGS = 1;

    private final Runnable changed = this::refresh;
    private List<Category> shown = new ArrayList<>();

    @Override
    public boolean onFragmentCreate() {
        Categories.listen(changed);
        shown = Categories.sorted(currentAccount);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        Categories.unlisten(changed);
        super.onFragmentDestroy();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoCategories);
    }

    @Override
    protected int infoText() {
        return R.string.NekoCatInfo;
    }

    @Override
    protected int emptyText() {
        return R.string.NekoCatEmpty;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        super.fillMenu(menu);
        menu.addItem(SETTINGS, R.drawable.msg_settings).setContentDescription(getString(R.string.Settings));
    }

    @Override
    protected void onMenu(int id) {
        if (id == SETTINGS) NekoSettingsActivity.open(this, Categories.sort);
        else super.onMenu(id);
    }

    @Override
    protected List<Category> rows() {
        return shown;
    }

    @Override
    protected boolean canSort() {
        return Categories.sort.get() == 0;
    }

    @Override
    protected int cannotSortText() {
        return R.string.NekoSortByHand;
    }

    @Override
    protected void move(int from, int to) {
        super.move(from, to);
        Categories.manual().add(to, Categories.manual().remove(from));
    }

    @Override
    protected void saveOrder() {
        Categories.saveOrder();
    }

    @Override
    protected void refresh() {
        if (isMoving()) return;
        shown = Categories.sorted(currentAccount);
        super.refresh();
    }

    @Override
    protected void bind(ManageCell cell, Category c, boolean divider) {
        final boolean active = Categories.active(currentAccount) == c.id;
        cell.set(c.drawable(), c.name, LocaleController.formatPluralString("Chats", Categories.shown(currentAccount, c.id).size()),
                active ? R.drawable.msg_text_check : 0, getString(R.string.NekoCatActive), true, divider);
    }

    @Override
    protected void onTap(Category c) {
        if (Categories.shown(currentAccount, c.id).isEmpty()) {
            fill(this, c);
            return;
        }
        Categories.activate(currentAccount, c.id);
        finishFragment();
    }

    @Override
    protected void onBin(Category c) {
        Ask.confirm(this, c.name, getString(R.string.NekoCatDeleteAsk), getString(R.string.Delete), true, () -> Categories.delete(c));
    }

    @Override
    protected void onAdd(View anchor) {
        CategoryEditor.show(this, null, c -> fill(this, c));
    }

    @Override
    protected void onGear(Category c, View anchor) {
        final Choices choices = new Choices()
                .add(R.drawable.msg_edit, getString(R.string.Edit), () -> CategoryEditor.show(this, c, x -> { }))
                .add(R.drawable.msg_addfolder, getString(R.string.NekoCatAddChats), () -> fill(this, c));
        if (!Categories.shown(currentAccount, c.id).isEmpty()) {
            choices.add(R.drawable.msg_removefolder, getString(R.string.NekoCatRemoveChats), () -> presentFragment(new ChatPickActivity(getString(R.string.NekoCatRemoveChats),
                    Categories.shown(currentAccount, c.id), picked -> Categories.remove(currentAccount, c.id, picked))));
            choices.add(R.drawable.msg_folders, getString(R.string.NekoCatFolder), () -> toFolder(c));
        }
        choices.show(this, c.name);
    }

    /** Telegram's page for a new folder with these chats in it. An account can have only so many of them. */
    private void toFolder(Category c) {
        final ArrayList<Long> chats = new ArrayList<>(Categories.shown(currentAccount, c.id));
        final int count = getMessagesController().dialogFilters.size();
        final AppGlobalConfig limits = getMessagesController().config;
        if (count >= limits.dialogFiltersLimitPremium.get() || !getUserConfig().isPremium() && count - 1 >= limits.dialogFiltersLimitDefault.get()) {
            showDialog(new LimitReachedBottomSheet(this, getContext(), LimitReachedBottomSheet.TYPE_FOLDERS, currentAccount, getResourceProvider()));
        } else if (chats.size() > limits.dialogFiltersChatsLimitPremium.get() || !getUserConfig().isPremium() && chats.size() > limits.dialogFiltersChatsLimitDefault.get()) {
            showDialog(new LimitReachedBottomSheet(this, getContext(), LimitReachedBottomSheet.TYPE_CHATS_IN_FOLDER, currentAccount, getResourceProvider()));
        } else {
            presentFragment(new FilterCreateActivity(null, chats));
        }
    }

    /** Which chats belong to it: all that are not in it yet, or only those that are in no category. */
    static void fill(BaseFragment f, Category c) {
        final int account = f.getCurrentAccount();
        final List<Long> free = new ArrayList<>(), rest = new ArrayList<>();
        for (TLRPC.Dialog d : f.getMessagesController().getAllDialogs()) {
            if (d == null || d.id == 0 || DialogObject.isFolderDialogId(d.id) || Categories.chats(account, c.id).contains(d.id)) continue;
            rest.add(d.id);
            if (!Categories.isCategorized(account, d.id)) free.add(d.id);
        }
        if (rest.isEmpty()) {
            BulletinFactory.of(f).createErrorBulletin(getString(R.string.NekoCatNoChats)).show();
            return;
        }
        if (free.isEmpty() || free.size() == rest.size()) {
            open(f, c, rest);
            return;
        }
        new Choices()
                .add(getString(R.string.NekoCatWhichAll), () -> open(f, c, rest))
                .add(getString(R.string.NekoCatWhichFree), () -> open(f, c, free))
                .show(f, getString(R.string.NekoCatWhich));
    }

    private static void open(BaseFragment f, Category c, List<Long> chats) {
        f.presentFragment(new ChatPickActivity(LocaleController.formatString(R.string.NekoCatAddTo, c.name), chats, picked -> Categories.add(f.getCurrentAccount(), c.id, picked)));
    }
}
