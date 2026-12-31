package org.nekograph.feature.chatlist;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.os.Bundle;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Neko;
import org.nekograph.Proof;
import org.nekograph.feature.categories.CategoriesTest;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.lock.ManyLocksTest;
import org.nekograph.feature.tabs.Tabs;
import org.nekograph.items.ItemSetTest;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.Premium.LimitReachedBottomSheet;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;

import java.util.List;

/** The title of the chat list, its icons and categories, the preview of a chat, pictures and pins. The made-up list of 24 chats is in front. */
public final class ListRestTest {

    private static final long PERSON = 880_000_001L, CHANNEL = -990_004L;

    private static Dialog sheet;
    private static ViewGroup icons;
    private static boolean dark;

    private ListRestTest() {
    }

    public static String run(int account, int part) {
        final Proof proof = new Proof("list3");
        if (part == 0) title(proof, account);
        else if (part == 1) bar(proof, account);
        else if (part == 2) preview(proof, account);
        else rows(proof, account);
        return proof.run();
    }

    private static BaseFragment page() {
        return LaunchActivity.getLastFragment();
    }

    /** What the title says, and how much of it can be seen. */
    private static String title() {
        final ActionBar bar = page().getActionBar();
        return bar.getTitle() + " " + bar.getTitleTextView().getAlpha();
    }

    private static void title(Proof proof, int account) {
        final String user = getString(R.string.NekoTabUser), waiting = getString(R.string.WaitingForNetwork) + " 1.0";
        proof.then(0, () -> Proof.show(new DialogsActivity(null)))
                .then(1500, () -> {
                    page().getActionBar().setTitleOverlayText(null, 0, null); // whatever this phone's own connection says
                    final RecyclerListView tabs = ((FilterTabsView) SaveTest.field(page(), "filterTabsView")).getTabsContainer();
                    final List<DialogFilter> all = MessagesController.getInstance(account).getDialogFilters();
                    for (int i = 0; i < all.size(); i++) if (user.equals(all.get(i).name)) tabs.clickItem(tabs.getLayoutManager().findViewByPosition(i), i);
                })
                .then(1000, () -> {
                    Check.same("the title is the name of the open tab", user + " 1.0", title());
                    Tabs.show.set(false);
                })
                .then(1000, () -> {
                    Check.same("without tabs it is the one of the list again", ListTitle.of(account, -1) + " 1.0", title());
                    Tabs.show.set(true);
                })
                .then(1000, () -> {
                    // another tab in the moment in which the connection is lost
                    page().getActionBar().setTitle("-");
                    ListTitle.update(page().getActionBar(), null, null, account, 1);
                    page().getActionBar().setTitleOverlayText("WaitingForNetwork", R.string.WaitingForNetwork, null);
                })
                .then(700, () -> {
                    Check.same("the note of the connection can be seen when it comes together with another tab", waiting, title());
                    page().getActionBar().setTitleAnimated("1 Recipient", false, 100);
                })
                .then(500, () -> {
                    Check.same("a title that comes with a movement waits under the note", waiting, title());
                    page().getActionBar().setTitleOverlayText(null, 0, null);
                })
                .then(700, () -> {
                    Check.same("and is there when the note goes", "1 Recipient 1.0", title());
                    page().finishFragment(false);
                    Proof.show(new MainTabsActivity());
                })
                .then(1500, () -> {
                    Proof.put(MessagesController.getInstance(account).config.newsFeed, "value", "enabled"); // by itself only with Premium
                    Neko.newsTab.set(true);
                })
                .then(700, () -> {
                    Check.same("the tab of the news comes with its switch", true, SaveTest.field(page(), "newsTabShown"));
                    Neko.newsTab.set(false);
                })
                .then(700, () -> {
                    Check.same("and goes with it", false, SaveTest.field(page(), "newsTabShown"));
                    Proof.put(MessagesController.getInstance(account).config.newsFeed, "value", "premium");
                    page().finishFragment(false);
                });
    }

    /** What the button in the bar has to say now. */
    private static String night() {
        return getString(Theme.isCurrentThemeDark() ? R.string.SwitchThemeToDay : R.string.SwitchThemeToNight);
    }

    private static void bar(Proof proof, int account) {
        proof.then(0, () -> {
                    CategoriesTest.changes(account);
                    Proof.show(new DialogsActivity(null));
                })
                .then(1000, () -> {
                    icons = (ViewGroup) ((DialogsActivity) page()).searchItem.getParent();
                    ItemSetTest.bar(MainMenu.SET, "night", MainMenu.SEARCH);
                    dark = Theme.isCurrentThemeDark();
                    Check.press(icons, night());
                })
                .then(2500, () -> {
                    Check.same("the moon in the bar becomes a sun when the theme does", !dark + " true", Theme.isCurrentThemeDark() + " " + (Check.find(icons, night()) != null));
                    Check.press(icons, night());
                })
                .then(2500, () -> {
                    Check.same("and a moon again", dark + " true", Theme.isCurrentThemeDark() + " " + (Check.find(icons, night()) != null));
                    MainMenu.SET.setting.setText(account, "");
                    page().finishFragment(false);
                });
    }

    /** Presses an icon of the preview that is open. */
    private static void press(int name) {
        Check.press(sheet.getWindow().getDecorView(), getString(name));
    }

    private static void show(long chat) {
        ChatPreviewSheet.open(page(), chat, () -> { }, action -> { });
        sheet = page().getVisibleDialog();
    }

    private static void preview(Proof proof, int account) {
        final int type = ChatPreviewSheet.type.get();
        proof.then(0, () -> show(CHANNEL))
                .then(1000, () -> sheet.dismiss())
                .then(1000, () -> {
                    final ChatActivity chat = (ChatActivity) SaveTest.field(sheet, "chat");
                    Check.same("a closed preview leaves no page of a chat behind", "true null", chat.isFinished + " " + chat.getParentLayout());
                    // what the search hands over for a message that was found
                    final Bundle args = new Bundle();
                    args.putLong("user_id", PERSON);
                    args.putInt("message_id", 1);
                    ChatPreviewSheet.type.set(2);
                    ChatPreviewSheet.hold(page(), PERSON, false, args, () -> { }, action -> { });
                    sheet = page().getVisibleDialog();
                })
                .then(1000, () -> press(R.string.Open))
                .then(1200, () -> {
                    final boolean opened = page() instanceof ChatActivity;
                    Check.same("Open leads to where the reading stopped, not to the message that was found", "true false", opened + " " + page().getArguments().containsKey("message_id"));
                    Check.same("and this chat makes no sound while it is on the screen", PERSON, SaveTest.field(NotificationsController.getInstance(account), "openedDialogId"));
                    if (opened) page().finishFragment(false);
                })
                .then(700, () -> show(PERSON))
                .then(1000, () -> press(R.string.ChatsMute))
                .then(1000, () -> {
                    Check.shows("the icon for muting asks for how long", Proof.dialog(), getString(R.string.MuteDisable), true);
                    Check.same("and mutes nothing before that", false, MessagesController.getInstance(account).isDialogMuted(PERSON, 0));
                    if (page().getVisibleDialog() != null) page().getVisibleDialog().dismiss();
                    final DialogCell row = new DialogCell(null, page().getParentActivity(), false, false);
                    Proof.put(row, "currentDialogId", DialogObject.makeEncryptedDialogId(5));
                    Check.same("a secret chat has no preview: a hold on its picture selects it", "false false", ChatPreviewSheet.peeks(account, row, false) + " " + ChatPreviewSheet.peeks(account, row, true));
                    ChatPreviewSheet.type.set(type);
                });
    }

    /** The switch goes through the accounts that are logged in, so this one gets an owner, in memory only. The list lies below the settings then. */
    private static void cleared(int account) {
        final TLGen_User me = new TLGen_User_user();
        me.id = 880_000_199L;
        me.first_name = "Me";
        me.self = true;
        UserConfig.getInstance(account).setCurrentUser(me);
        final MessageObject last = MessagesController.getInstance(account).dialogMessage.get(PERSON).get(0);
        MessagesController.getInstance(account).dialogMessage.put(CHANNEL, null); // a chat without a message
        last.messageOwner.action = new TLGen_MessageAction_messageActionHistoryClear();
        final BaseFragment list = page();
        Proof.show(new NekoSettingsActivity());
        final boolean shown = list.getFragmentView() != null;
        ListLook.cleared.set(false);
        final CharSequence off = last.messageText;
        ListLook.cleared.set(true);
        Check.same("the switch for \"History was cleared\" works at once", "|" + getString(R.string.HistoryCleared), off + "|" + last.messageText);
        Check.same("also in the rows that were on the screen: they are made again", "true null", shown + " " + list.getFragmentView());
        page().finishFragment(false);
    }

    private static void rows(Proof proof, int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final int size = ListLook.avatarSize.get(), most = mc.config.maxPinnedDialogsCountDefault.get();
        final TLGen_Dialog[] pinned = new TLGen_Dialog[most];
        proof.then(0, () -> {
                    final StringBuilder touched = new StringBuilder();
                    for (int now : new int[]{72, 52, 20, 0}) {
                        ListLook.avatarSize.set(now);
                        final DialogCell row = new DialogCell(null, page().getParentActivity(), false, false);
                        for (int x : new int[]{5, 50, 75}) touched.append(row.isPointInsideAvatar(dp(x), dp(20))).append(' ');
                    }
                    ListLook.avatarSize.set(size);
                    Check.same("the picture of a chat is touched where it stands, whatever its size", "true true true true true false true false false false false false ", touched);
                })
                .then(1000, () -> {
                    int n = 0;
                    for (int i = mc.getAllDialogs().size() - 1; n < most; i--) {
                        final TLGen_Dialog d = mc.getAllDialogs().get(i);
                        if (d.id == PERSON) continue;
                        d.pinned = true;
                        d.pinnedNum = most - n;
                        pinned[n++] = d;
                    }
                    ManyLocksTest.guard(account, pinned[0].id, true, true);
                    mc.sortDialogs(null);
                    show(PERSON);
                })
                .then(1000, () -> press(R.string.PinToTop))
                .then(1000, () -> {
                    Check.same("a hidden chat counts among the pinned ones: the server would refuse one more", "true false", (page().getVisibleDialog() instanceof LimitReachedBottomSheet) + " " + mc.dialogs_dict.get(PERSON).pinned);
                    if (page().getVisibleDialog() != null) page().getVisibleDialog().dismiss();
                    ManyLocksTest.guard(account, pinned[0].id, true, false);
                    for (TLGen_Dialog d : pinned) {
                        d.pinned = false;
                        d.pinnedNum = 0;
                    }
                    mc.dialogs_dict.get(PERSON).pinned = false;
                    mc.sortDialogs(null);
                    cleared(account);
                });
    }
}
