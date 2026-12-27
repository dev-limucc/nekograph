package org.nekograph.feature.favorite;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.widget.FrameLayout;

import org.nekograph.core.Peers;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.ChatFace;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.feature.multichat.SavedPage;
import org.nekograph.feature.select.MessageActions;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.Components.ChatActivityTopPanelLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** The favorite messages of one chat, or of all chats (dialog 0). */
public final class FavoritesPage extends SavedPage {

    private static final int DOTS = 1001, DELETE_ALL = 1002, SETTINGS = 1003;

    public static final Setting unseenFirst = Setting.toggle("favorite_unseen_first", R.string.NekoFavUnseenFirst, true).info(R.string.NekoFavUnseenFirstInfo);
    public static final Setting sort = Setting.pick("favorite_sort", R.string.NekoFavSort, 0, R.string.NekoFavSortOriginal, R.string.NekoFavSortAdded).info(R.string.NekoFavSortInfo);

    private final long dialog;
    private long older;
    /** What the page has read. */
    private String rows;
    private final IntConsumer listener = account -> {
        if (account == currentAccount) removeUnmarked();
    };

    public FavoritesPage(long dialog) {
        this.dialog = dialog;
    }

    @Override
    public boolean onFragmentCreate() {
        FavoriteMessages.MARKED.listen(listener);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        FavoriteMessages.MARKED.unlisten(listener);
        super.onFragmentDestroy();
    }

    @Override
    protected String query() {
        final String date = sort.get() == 1 ? "added" : "date";
        older = Peers.older(currentAccount, dialog);
        rows = FavoriteMessages.where(currentAccount, dialog, older);
        return "SELECT dialog_id, data, " + date + ", msg_id FROM favorite_message WHERE " + rows + " ORDER BY " + date + ", msg_id";
    }

    @Override
    protected void afterReading(SQLiteDatabase db) {
        db.execSQL("UPDATE favorite_message SET seen=1 WHERE " + rows);
    }

    private void removeUnmarked() {
        final List<MessageObject> gone = new ArrayList<>();
        for (MessageObject m : shown()) if (!FavoriteMessages.has(m)) gone.add(m);
        removeShown(gone);
    }

    @Override
    protected MultiChatPage again() {
        return new FavoritesPage(dialog);
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoFavMessages);
    }

    @Override
    public CharSequence pageNote() {
        return dialog == 0 ? getString(R.string.NekoFavAllChats) : ChatFace.name(currentAccount, dialog);
    }

    @Override
    protected void onPageCreated(Context context, ChatActivityTopPanelLayout top) {
        setAvatar(R.drawable.msg_fave);
        final ActionBarMenu menu = actionBar.createMenu();
        final ActionBarMenuItem dots = menu.addItem(DOTS, R.drawable.ic_ab_other);
        dots.setContentDescription(getString(R.string.AccDescrMoreOptions));
        dots.addSubItem(DELETE_ALL, R.drawable.neko_delete_all, getString(R.string.NekoFavDeleteAll));
        dots.addSubItem(SETTINGS, R.drawable.msg_settings, getString(R.string.Settings));
    }

    @Override
    protected void onEmptyViewCreated(FrameLayout container) {
        addEmptyText(container, R.string.NekoFavEmpty);
    }

    @Override
    protected boolean onIconClick(int id) {
        switch (id) {
            case DOTS:
                return true;
            case DELETE_ALL:
                FavoriteMessages.askDeleteAll(this, dialog, older);
                return true;
            case SETTINGS:
                NekoSettingsActivity.open(this, unseenFirst);
                return true;
        }
        return super.onIconClick(id);
    }

    @Override
    public boolean hasSideButton(String key) {
        return !"save".equals(key) && super.hasSideButton(key);
    }

    @Override
    protected void delete(List<MessageObject> shown) {
        final boolean files = MessageActions.hasLoaded(shown);
        Ask.choose(this, getString(R.string.NekoFavDelete), getString(R.string.NekoDmSure), box -> {
            clearSelectionMode();
            if (box == 0) MessageActions.clearFiles(this, shown);
            FavoriteMessages.set(currentAccount, shown, false);
        }, files ? new int[]{R.string.NekoDmDeleteFile} : new int[0]);
    }
}
