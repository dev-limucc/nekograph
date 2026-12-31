package org.nekograph.feature.tabs;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.NekoDb;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.FilterCreateActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The tabs above the archive and the icons of folders. The made-up chat list of 24 is there; two people, a group and a channel of it go to the archive. */
public final class TabsTest {

    private static final long ONE = 880_000_001L, SIX = 880_000_006L, GROUP = -990_003L, CHANNEL = -990_012L;
    private static final int WORK = 2;

    private static ItemOptions menu;
    private static int read;

    private TabsTest() {
    }

    public static String run(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        TestReceiver.knowsArchive();
        return new Proof("chatlist tabs")
                .then(0, () -> archive(account, 1))
                .then(300, () -> open(new DialogsActivity(null)))
                .then(1500, () -> {
                    Check.same("the chat list counts what is not archived", "all=87 unread=87 favorite=0 user=39 group=15 channel=24 robot=9 f2=3", numbers());
                    hold(mc.getDialogFilters().get(0));
                })
                .then(400, () -> {
                    final String entries = Check.texts(menu.getLayout());
                    Check.shows("a held tab of the chat list: it can be moved", entries, name(R.string.FilterReorder), true);
                    Check.shows("and sorted by unread", entries, name(R.string.NekoTabSortUnread), true);
                    menu.dismiss();
                    final Bundle args = new Bundle();
                    args.putInt("folderId", 1);
                    open(new DialogsActivity(args));
                })
                .then(1500, () -> {
                    Check.same("the tabs above the archive count what is in it", "all=21 unread=21 favorite=0 user=6 group=3 channel=12 robot=0 f2=3", numbers());
                    Check.same("they show the chats in it", "[880000001, 880000006]", ids(Tabs.chats(account, tab(mc, "user"), true)));
                    hold(mc.getDialogFilters().get(0));
                })
                .then(400, () -> {
                    final String entries = Check.texts(menu.getLayout());
                    for (int no : new int[]{R.string.FilterReorder, R.string.NekoTabSortUnread, R.string.FilterShowUnread}) Check.shows("a held tab above the archive has no \"" + getString(no) + "\"", entries, name(no), false);
                    read = 0;
                    Check.press(menu.getLayout(), getString(R.string.MarkAllAsRead));
                })
                .then(400, () -> {
                    Check.same("it marks what is in the archive as read, nothing else", 4, read);
                    menu.dismiss();
                    pins(account);
                    close();
                    close();
                    archive(account, 0);
                    turns();
                    icons(account);
                    open(new FilterCreateActivity(folder(mc)));
                })
                .then(700, () -> Check.same("the page of a folder has a button for its icon", true, Check.press(page().getFragmentView(), getString(R.string.NekoFolderIcon))))
                .then(600, () -> {
                    final Dialog sheet = page().getVisibleDialog();
                    final View cell = sheet == null ? null : Check.find(sheet.getWindow().getDecorView(), "🎵");
                    Check.same("it opens the icons", true, cell != null);
                    if (cell != null) ((RecyclerListView) cell.getParent()).clickItem(cell, ((RecyclerView) cell.getParent()).getChildAdapterPosition(cell));
                })
                .then(400, () -> {
                    Check.same("a chosen one can be saved", true, ((FolderIconButton) SaveTest.field(page(), "icon")).isChanged());
                    Check.same("until then the folder keeps the old one", "🎮", FolderIcons.of(account, WORK));
                    close();
                    FolderIcons.removed(account, WORK);
                    Check.same("a deleted folder takes its icon with it", "", FolderIcons.of(account, WORK));
                    Tabs.changed();
                })
                .run();
    }

    private static BaseFragment page() {
        return LaunchActivity.getLastFragment();
    }

    private static void open(BaseFragment page) {
        page().presentFragment(page, false, true);
    }

    private static void close() {
        page().finishFragment(false);
    }

    private static String name(int text) {
        return "|" + getString(text) + "|";
    }

    private static void archive(int account, int folder) {
        final MessagesController mc = MessagesController.getInstance(account);
        for (long id : new long[]{ONE, SIX, GROUP, CHANNEL}) {
            final TLGen_Dialog d = mc.dialogs_dict.get(id);
            d.folder_id = folder;
            d.pinned = false;
            d.pinnedNum = 0;
        }
        mc.sortDialogs(null);
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                storage.getDatabase().executeFast("UPDATE dialogs SET folder_id = " + folder + " WHERE did IN (" + ONE + "," + SIX + "," + GROUP + "," + CHANNEL + ")").stepThis().dispose();
            } catch (Exception e) {
                Log.e("NekoTest", "FAILED archive", e);
            }
        });
    }

    private static FilterTabsView bar() throws Exception {
        return (FilterTabsView) SaveTest.field(page(), "filterTabsView");
    }

    /** What the page in front answers to its bar. */
    private static String numbers() throws Exception {
        final FilterTabsView.FilterTabsViewDelegate asked = (FilterTabsView.FilterTabsViewDelegate) SaveTest.field(bar(), "delegate");
        final List<DialogFilter> tabs = page().getMessagesController().getDialogFilters();
        final StringBuilder all = new StringBuilder();
        for (int i = 0; i < tabs.size(); i++) all.append(i == 0 ? "" : " ").append(Tabs.key(tabs.get(i))).append('=').append(asked.getTabCounter(i));
        return all.toString();
    }

    private static void hold(DialogFilter tab) throws Exception {
        menu = TabMenu.show((DialogsActivity) page(), bar().getTabsContainer().getChildAt(0), tab, () -> { }, f -> { }, chats -> read = chats.size());
    }

    private static DialogFilter tab(MessagesController mc, String key) {
        for (DialogFilter f : mc.getDialogFilters()) if (Tabs.key(f).equals(key)) return f;
        return null;
    }

    private static DialogFilter folder(MessagesController mc) {
        return tab(mc, "f" + WORK);
    }

    private static String ids(List<TLGen_Dialog> chats) {
        final List<Long> ids = new ArrayList<>();
        for (TLGen_Dialog d : chats) ids.add(d.id);
        return ids.toString();
    }

    /** Two pinned chats of the archive change places in one of its tabs. */
    private static void pins(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final TLGen_Dialog one = mc.dialogs_dict.get(ONE), six = mc.dialogs_dict.get(SIX);
        one.pinned = six.pinned = true;
        one.pinnedNum = 2;
        six.pinnedNum = 1;
        mc.sortDialogs(null);
        final ArrayList<TLGen_Dialog> shown = Tabs.chats(account, tab(mc, "user"), true);
        final String before = ids(mc.getDialogs(1));
        Tabs.pinMoved(account, shown, DialogsActivity.DIALOGS_TYPE_FOLDER1, 1, one, six);
        Check.same("a pinned chat that is moved in a tab of the archive moves in the archive", "[880000001, 880000006, -990003, -990012] [880000006, 880000001, -990003, -990012]", before + " " + ids(mc.getDialogs(1)));
    }

    /** A language that is written from the right, and the switch: one of them turns the tabs, both together do not. */
    private static void turns() {
        final boolean rtl = LocaleController.isRTL;
        final StringBuilder now = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            LocaleController.isRTL = i % 2 == 1;
            TabLook.LIST.invert.set(i / 2);
            now.append(TabLook.LIST.isTurned()).append(' ');
        }
        LocaleController.isRTL = rtl;
        TabLook.LIST.invert.set(0);
        Check.same("the first tab stands on the right with one of the two", "false true true false ", now);
    }

    private static void icons(int account) throws Exception {
        final Set<Integer> pictures = new HashSet<>();
        for (String emoji : FolderIcons.EMOJI) for (int picture : FolderIcons.picture(emoji)) pictures.add(picture);
        Check.same("33 icons, each as an outline and filled", 66, pictures.size());
        Check.same("an emoji with a sign for its colour is the same", FolderIcons.indexOf("✈"), FolderIcons.indexOf("✈\uFE0F"));

        final DialogFilter work = folder(MessagesController.getInstance(account));
        final TLGen_DialogFilter_dialogFilter server = new TLGen_DialogFilter_dialogFilter();
        server.id = WORK;
        server.title = new TLRPC.TL_textWithEntities();
        server.title.text = "Work";
        server.emoticon = "🦄";
        FolderIcons.loaded(account, Collections.singletonList(server));
        final int plain = TabTitle.icons(account, work)[0];
        server.emoticon = "🎮";
        FolderIcons.loaded(account, Collections.singletonList(server));
        Check.same("the icon that a folder has on the server stands on its tab, an unknown one does not", "true false", (TabTitle.icons(account, work)[0] == R.drawable.neko_folder_game) + " " + (plain == R.drawable.neko_folder_game));

        final TLGen_DialogFilter_dialogFilter sent = new TLGen_DialogFilter_dialogFilter();
        sent.id = WORK;
        sent.title = server.title;
        FolderIcons.send(account, sent, false);
        final SerializedData out = new SerializedData();
        sent.serializeToStream(out);
        final SerializedData in = new SerializedData(out.toByteArray());
        final TLGen_DialogFilter arrived = TLGen_DialogFilter.TLdeserialize(in, in.readInt32(true), true);
        Check.same("a changed folder is sent with its icon", "🎮 true", ((TLGen_DialogFilter_dialogFilter) arrived).emoticon + " " + ((arrived.flags & TLObject.FLAG_25) != 0));
        NekoDb.queue.postRunnable(() -> {
            try (android.database.Cursor c = NekoDb.db().rawQuery("SELECT emoji FROM folder_icon WHERE folder_id=" + WORK, null)) {
                Check.same("the icon is there after a restart", "🎮", c.moveToNext() ? c.getString(0) : "");
            }
        });
    }
}
