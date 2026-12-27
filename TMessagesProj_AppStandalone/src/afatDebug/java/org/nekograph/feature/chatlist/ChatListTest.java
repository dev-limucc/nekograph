package org.nekograph.feature.chatlist;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.ChatFlags;
import org.nekograph.feature.bubble.SideButtons;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategoriesActivity;
import org.nekograph.feature.categories.CategoriesTest;
import org.nekograph.feature.categories.CategorySheet;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.hashtag.HashtagsActivity;
import org.nekograph.feature.links.QuickLinksTest;
import org.nekograph.feature.lock.ManyLocksTest;
import org.nekograph.feature.message.MessageMenuTest;
import org.nekograph.feature.tabs.TabsTest;
import org.nekograph.feature.timeline.TimelineTest;
import org.nekograph.items.ItemSet;
import org.nekograph.items.ItemSetTest;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionIntroActivity;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Collections;

/** The chat list with its menus, their editors and its lists. The made-up list of 24 chats is in front and its channels 4 and 8 have posts. */
public final class ChatListTest {

    private static final long PERSON = 880_000_001L, GROUP = -990_003L, LAST = -990_024L;

    /** The icons above the chat list in front. */
    private static ViewGroup bar;

    private ChatListTest() {
    }

    /** part: logic, tabs, pages or list */
    public static String run(int account, String part) {
        if ("tabs".equals(part)) return TabsTest.run(account);
        final Proof proof = new Proof("chatlist " + part);
        switch (part) {
            case "logic":
                proof.then(0, () -> {
                    ItemSetTest.orders(account);
                    QuickLinksTest.logic();
                    CategoriesTest.icons();
                    topics(account);
                    summary(account);
                });
                break;
            case "pages":
                ItemSetTest.editors(proof, account);
                QuickLinksTest.page(proof);
                sorted(proof, account);
                TimelineTest.add(proof, account);
                break;
            case "list":
                icons(proof, account);
                preview(proof, account);
                proof.then(200, () -> {
                    selection(account);
                    CategorySheet.pick(page(), Categories.ALL, id -> { });
                }).then(400, () -> {
                    row("the picker of categories begins with a new one", Proof.dialog(), getString(R.string.Add), Categories.title(Categories.ALL), Categories.title(Categories.NONE));
                    page().getVisibleDialog().dismiss();
                    final Bundle args = new Bundle();
                    args.putLong("chat_id", -GROUP);
                    open(new ChatActivity(args));
                }).then(700, () -> {
                    MessageMenuTest.hidden(account, Proof.chat());
                    close();
                });
                break;
        }
        return proof.run();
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

    private static String[] names(int... names) {
        final String[] all = new String[names.length];
        for (int i = 0; i < names.length; i++) all[i] = getString(names[i]);
        return all;
    }

    /** These names stand there one behind the other. */
    private static void row(String claim, CharSequence seen, String... names) {
        Check.shows(claim, ("|" + seen).replaceAll("\\|+", "|"), "|" + String.join("|", names) + "|", true);
    }

    private static void topics(int account) {
        final ArrayList<TLRPC.TL_forumTopic> topics = new ArrayList<>();
        // number, unread messages, made at; the first one is hidden, the second one pinned
        for (int[] one : new int[][]{{1, 0, 50}, {2, 1, 10}, {3, 5, 20}, {4, 9, 30}, {5, 0, 40}}) {
            final TLRPC.TL_forumTopic topic = new TLRPC.TL_forumTopic();
            topic.id = one[0];
            topic.unread_count = one[1];
            topic.date = one[2];
            topic.hidden = topic.id == 1;
            topic.pinned = topic.id == 2;
            topics.add(topic);
        }
        ChatFlags.set(account, Collections.singletonList(GROUP), ChatFlags.FAVORITE, true);
        final StringBuilder orders = new StringBuilder();
        for (int order : new int[]{0, 1, 2}) {
            ChatFlags.put(account, Collections.singleton(GROUP), ChatFlags.TOPICS, order << ChatFlags.TOPICS_SHIFT);
            for (TLRPC.TL_forumTopic topic : TopicOrder.sort(account, GROUP, topics)) orders.append(topic.id);
            orders.append(' ');
        }
        Check.same("topics by their last message, by unread messages and by their age; hidden and pinned ones stay in front", "12345 12435 12543 ", orders);
        Check.same("the order of one group is its own, and the group stays a favorite", "true true", (TopicOrder.sort(account, LAST, topics) == topics) + " " + ChatFlags.has(account, GROUP, ChatFlags.FAVORITE));
        ChatFlags.put(account, Collections.singleton(GROUP), ChatFlags.TOPICS, 0);
        ChatFlags.set(account, Collections.singletonList(GROUP), ChatFlags.FAVORITE, false);
    }

    private static void summary(int account) {
        final MessageObject m = TestReceiver.message(account, 1);
        final StringBuilder shown = new StringBuilder().append(SideButtons.showsSummary(m)).append(' ');
        SideButtons.summary.set(0);
        shown.append(SideButtons.showsSummary(m)).append(' ');
        m.messageOwner.summarizedOpen = true;
        shown.append(SideButtons.showsSummary(m));
        SideButtons.summary.set(1);
        Check.same("the switch takes away the button for a summary, but not where one is open", "true false true", shown);
    }

    /** A list that is sorted by itself says so when somebody wants to move a row. */
    private static void sorted(Proof proof, int account) {
        proof.then(0, () -> {
            CategoriesTest.fill(account, new String[]{"Work", "Home"}, 3);
            Categories.sort.set(1);
            HashtagsActivity.sort.set(1);
            HashtagsActivity.saved.setText(account, "two,one");
            open(new CategoriesActivity());
        }).then(600, () -> {
            Check.shows("a hold in sorted categories says how to move them", hold(), getString(R.string.NekoSortByHand), true);
            close();
            Bulletin.hideVisible();
            open(new HashtagsActivity());
        }).then(600, () -> {
            Check.shows("in sorted hashtags too", hold(), getString(R.string.NekoSortByHand), true);
            Bulletin.hideVisible();
            HashtagsActivity.sort.set(0);
            Check.same("a list that is sorted by hand says nothing", "", hold());
            close();
            HashtagsActivity.saved.setText(account, "");
            Categories.sort.set(0);
            CategoriesTest.fill(account, new String[0], 0);
        });
    }

    /** Holds every row. */
    private static String hold() throws Exception {
        final RecyclerListView list = (RecyclerListView) SaveTest.field(page(), "list");
        for (int i = 0; i < list.getAdapter().getItemCount(); i++) list.longClickItem(list.getLayoutManager().findViewByPosition(i), i);
        return Check.note();
    }

    private static void icons(Proof proof, int account) {
        proof.then(0, () -> open(new DialogsActivity(null))).then(600, () -> {
            bar = (ViewGroup) ((DialogsActivity) page()).searchItem.getParent();
            Check.same("the first icons above the chat list are the search and Ghost mode", "search ghost", shown());
            ItemSetTest.bar(MainMenu.SET, MainMenu.DOWNLOADS, "night", MainMenu.SEARCH);
            Check.same("it can be moved", "downloads night search", shown());
            ItemSetTest.bar(MainMenu.SET, MainMenu.DOWNLOADS);
            Check.same("and leave the bar", "downloads", shown());
            ItemSetTest.bar(MainMenu.SET, MainMenu.NEW);
            Check.press(bar, getString(R.string.NekoNewChat));
        }).then(500, () -> {
            row("New Chat as an icon asks for the kind", Proof.screen(), names(R.string.NewGroup, R.string.NewChannel, R.string.NewSecretChat));
            Proof.tap(getString(R.string.NewSecretChat));
        }).then(600, () -> {
            Check.same("and opens it", ContactsActivity.class, page().getClass());
            if (page() instanceof ContactsActivity) close();
            MainMenu.SET.setting.setText(account, "search,categories,lock,|,new");
            ((View) SaveTest.field(page(), "optionsItem")).performClick();
        }).then(500, () -> Proof.tap(getString(R.string.NekoNewChat))).then(500, () -> {
            row("New Chat under the three dots has a page with the same", Proof.screen(), names(R.string.NewGroup, R.string.NewChannel, R.string.NewSecretChat));
            Proof.tap(getString(R.string.NewSecretChat));
        }).then(600, () -> {
            Check.same("that opens it too", ContactsActivity.class, page().getClass());
            if (page() instanceof ContactsActivity) close();
            MainMenu.SET.setting.setText(account, "");
            MainMenu.run(page(), MainMenu.LOCK, null);
        }).then(500, () -> {
            final boolean asks = page() instanceof ActionIntroActivity && ((ActionIntroActivity) page()).getType() == ActionIntroActivity.ACTION_TYPE_SET_PASSCODE;
            Proof.that(asks, "the lock leads to the code when there is none", page().getClass().getSimpleName());
            if (asks) close();
            close();
        });
    }

    /** From left to right. The search comes when its field is scrolled away, Telegram's own lock never. */
    private static String shown() {
        final StringBuilder all = new StringBuilder();
        for (int i = 0; i < bar.getChildCount(); i++) {
            final View icon = bar.getChildAt(i);
            if (icon.getVisibility() != View.VISIBLE && icon != ((DialogsActivity) page()).searchItem) continue;
            for (ItemSet.Item item : MainMenu.SET.all()) if (MainMenu.label(item).contentEquals("" + icon.getContentDescription())) all.append(item.key).append(' ');
        }
        return all.toString().trim();
    }

    private static void preview(Proof proof, int account) {
        proof.then(200, () -> open(new NekoSettingsActivity())).then(500, () -> ChatPreviewSheet.type.open.run(page())).then(400, () -> {
            row("chat preview: five choices in the order of Telegraph", Proof.dialog(), names(R.string.NekoPreviewOff, R.string.NekoPreviewTelegram, R.string.NekoPreviewMenu, R.string.NekoPreviewBoth, R.string.NekoPreviewSheet));
            Proof.tap(getString(R.string.NekoPreviewBoth));
            Check.same("the chosen one is saved", getString(R.string.NekoPreviewBoth), getString(ChatPreviewSheet.type.options[ChatPreviewSheet.type.get()]));
            close();
        }).then(300, () -> {
            final DialogCell cell = cell(page().getFragmentView(), PERSON);
            final StringBuilder held = new StringBuilder();
            // the order of the choices; with a value of an older version only 0, 1 and 2 are stored
            for (int type : new int[]{0, 1, 3, 4, 2}) {
                ChatPreviewSheet.type.set(type);
                held.append(Hook.peeks(account, cell, false)).append(' ').append(Hook.peeks(account, cell, true)).append(", ");
            }
            Check.same("a held picture opens a preview with Telegram's, with both and with ours; where Telegram has none only with ours", "false false, true false, false false, true false, true true, ", held);
            ManyLocksTest.guard(account, PERSON, false, true);
            Check.same("never of a locked chat", "false false", Hook.peeks(account, cell, false) + " " + ChatPreviewSheet.canShow(page(), PERSON));
            ManyLocksTest.guard(account, PERSON, false, false);
            ChatPreviewSheet.type.set(0);
            ChatPreviewSheet.open(page(), LAST, () -> { }, action -> { });
        }).then(900, () -> {
            final Dialog sheet = page().getVisibleDialog();
            row("the entry of the menu shows a chat that is not on the screen, with nine icons", sheet == null ? "" : Check.texts(sheet.getWindow().getDecorView()), names(R.string.Open, R.string.PinToTop, R.string.MarkAsRead,
                    R.string.ClearHistoryCache, R.string.LeaveChannelMenu, R.string.ChatsMute, R.string.NekoFavoriteAdd, R.string.NekoCatAddDialog, R.string.Hide));
            if (sheet != null) sheet.dismiss();
            ChatPreviewSheet.type.set(2);
        });
    }

    private static DialogCell cell(View view, long chat) {
        if (view instanceof DialogCell && ((DialogCell) view).getDialogId() == chat) return (DialogCell) view;
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            final DialogCell found = cell(((ViewGroup) view).getChildAt(i), chat);
            if (found != null) return found;
        }
        return null;
    }

    /** More icons for a selected chat than there is room for. */
    private static void selection(int account) {
        ItemSetTest.bar(ChatActions.SET, "favorite", "pin", "mute", "delete", "clear", "archive");
        final ActionBarMenu icons = new ActionBarMenu(page().getParentActivity(), page().getActionBar());
        ChatActions.build(icons, new ArrayList<>(), page().getActionBar(), () -> { });
        final StringBuilder names = new StringBuilder();
        for (int i = 0; i < icons.getChildCount(); i++) names.append(icons.getChildAt(i).getContentDescription()).append('|');
        Check.same("six icons for a selected chat: four find room", String.join("|", names(R.string.NekoFavoriteAdd, R.string.DialogPin, R.string.ChatsMute, R.string.Delete, R.string.AccDescrMoreOptions)) + "|", names);
        final String rows = Check.texts(((ActionBarMenuItem) icons.getChildAt(icons.getChildCount() - 1)).getPopupLayout());
        Check.same("the others are the first ones under the three dots", true, rows.startsWith("|" + String.join("|", names(R.string.ClearHistory, R.string.Archive)) + "|"));
        ChatActions.SET.setting.setText(account, "");
    }
}
