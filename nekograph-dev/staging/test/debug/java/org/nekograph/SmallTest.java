package org.nekograph;

import static org.telegram.messenger.LocaleController.getString;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.core.TextsTest;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.feature.ghost.Ghost;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.profile.AgeTest;
import org.nekograph.feature.tabs.TabMenu;
import org.nekograph.feature.tabs.Tabs;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.FragmentContextView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.SettingsActivity;
import org.telegram.ui.UserInfoActivity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** The small additions: estimates, whole signs, the speed button, the icon of Ghost, offers above the chats, the copied ID, the own number. */
public final class SmallTest {

    private static final String PHONE = "12025550123";

    private SmallTest() {
    }

    public static String run(int account, String step) throws Exception {
        switch (step) {
            case "logic":
                AgeTest.run();
                TextsTest.run(account);
                listeners(account);
                speed();
                break;
            // the chat list is in front
            case "bar":
                ghost(account);
                offers(account);
                break;
            case "tab":
                tab();
                break;
            // a chat is in front
            case "id":
                id(account);
                break;
            // this phone looks logged in, only without a network
            case "number":
                if (ApplicationLoader.isNetworkOnline()) return "FAIL number: network is on";
                number(account);
                break;
            default:
                return "unknown " + step;
        }
        return step;
    }

    private static void later(int delay, Runnable step) {
        AndroidUtilities.runOnUIThread(step, delay);
    }

    /** Two parts may want to know of the same change. */
    private static void listeners(int account) {
        final StringBuilder told = new StringBuilder();
        final Setting made = Setting.toggle("test_listeners", R.string.NekoGhost, false).onChange(() -> told.append('a')).onChange(() -> told.append('b'));
        made.set(true);
        Check.same("a second listener of a setting does not replace the first", "ab", told);
        made.reset(account);
    }

    /** The button of the bar above a chat, without a voice message. */
    private static void speed() throws Exception {
        final BaseFragment page = LaunchActivity.getLastFragment();
        final FragmentContextView bar = new FragmentContextView(page.getParentActivity(), page, false);
        final Method create = FragmentContextView.class.getDeclaredMethod("checkCreateView");
        create.setAccessible(true);
        create.invoke(bar);
        final Field field = FragmentContextView.class.getDeclaredField("playbackSpeedButton");
        field.setAccessible(true);
        final View button = (View) field.get(bar);
        final MediaController player = MediaController.getInstance();
        final float before = player.getPlaybackSpeed(false);
        player.setPlaybackSpeed(false, 1);
        final StringBuilder got = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            button.performClick();
            got.append(player.getPlaybackSpeed(false)).append(' ');
        }
        player.setPlaybackSpeed(false, before);
        Check.same("a tap on the speed", "1.5 2.0 3.0 1.0 ", got);
    }

    private static void ghost(int account) {
        final BaseFragment page = LaunchActivity.getLastFragment();
        MainMenu.SET.setting.setText(account, "ghost");
        for (boolean on : new boolean[]{true, false}) {
            Ghost.toggle(page);
            Check.same("the icon of Ghost, on = " + on, on ? R.drawable.neko_ghost_on : R.drawable.neko_ghost, MainMenu.icon(MainMenu.SET.get("ghost")));
            Check.shows("the note says what is hidden, on = " + on, Check.note(), "that you are online", on);
            final String bar = Check.texts(page.getActionBar());
            Check.shows("the bar offers the other state, on = " + on, bar, "|" + getString(on ? R.string.NekoGhostTurnOff : R.string.NekoGhostTurnOn) + "|", true);
            Check.shows("and not this one, on = " + on, bar, "|" + getString(on ? R.string.NekoGhostTurnOn : R.string.NekoGhostTurnOff) + "|", false);
        }
        MainMenu.SET.setting.setText(account, "");
    }

    private static String page() {
        return Check.texts(LaunchActivity.getLastFragment().getFragmentView());
    }

    private static void offers(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final String offer = getString(R.string.BoostingPremiumChristmasSubTitle), grace = getString(R.string.GraceMessage);
        mc.pendingSuggestions.add("PREMIUM_CHRISTMAS");
        Neko.hidePromoRows.set(false);
        later(500, () -> {
            Check.shows("the offer of Telegram, not hidden", page(), offer, true);
            Neko.hidePromoRows.set(true);
        });
        later(1100, () -> {
            Check.shows("\"Hide Telegram's paid extras\" takes it away at once", page(), offer, false);
            mc.pendingSuggestions.add("PREMIUM_GRACE");
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.premiumPromoUpdated);
        });
        later(1600, () -> {
            Check.shows("a subscription that ends is still told", page(), grace, true);
            mc.pendingSuggestions.remove("PREMIUM_CHRISTMAS");
            mc.pendingSuggestions.remove("PREMIUM_GRACE");
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.premiumPromoUpdated);
        });
    }

    /** "Hide" in the menu of the tab "All Chats", and the way back. */
    private static void tab() throws Exception {
        final DialogsActivity page = (DialogsActivity) LaunchActivity.getLastFragment();
        final MessagesController mc = page.getMessagesController();
        final Field field = DialogsActivity.class.getDeclaredField("filterTabsView");
        field.setAccessible(true);
        final View tab = ((FilterTabsView) field.get(page)).getTabsContainer().getChildAt(0);
        final ItemOptions menu = TabMenu.show(page, tab, mc.getDialogFilters().get(0), () -> { }, f -> { }, d -> { });
        later(300, () -> Check.same("\"Hide\" is in the menu of the main tab", true, Check.press(menu.getLayout(), getString(R.string.Hide))));
        later(700, () -> {
            final View question = page.getVisibleDialog().getWindow().getDecorView();
            Check.shows("it asks first", Check.texts(question), "|" + getString(R.string.NekoTabHideMainAsk) + "|", true);
            Check.same("the tab stays until the answer", true, mc.getDialogFilters().get(0).isDefault());
            Check.press(question, getString(R.string.Hide));
        });
        later(1200, () -> {
            Check.same("the main tab is gone", false, mc.getDialogFilters().stream().anyMatch(MessagesController.DialogFilter::isDefault));
            Check.shows("a note tells the way back", Check.note(), "|" + getString(R.string.NekoTabMainHidden) + "|", true);
            Check.press(Bulletin.getVisibleBulletin().getLayout(), getString(R.string.Settings));
        });
        later(2200, () -> {
            final BaseFragment settings = LaunchActivity.getLastFragment();
            Check.shows("its button leads to the switch", settings == page ? "" : Check.texts(settings.getFragmentView()), "|" + getString(R.string.NekoTabsNoMain) + "|", true);
            if (settings != page) settings.finishFragment(false);
            Tabs.noMain.set(false);
            Check.same("the main tab is back", true, mc.getDialogFilters().get(0).isDefault());
        });
    }

    /** "Copy ID (#n)" in the menu of a message. */
    private static void id(int account) {
        final ChatActivity chat = (ChatActivity) LaunchActivity.getLastFragment();
        for (MessageObject message : chat.messages) {
            if (message.contentType != ChatItemType.MESSAGE || message.getRealId() <= 0) continue;
            final String name = getString(R.string.NekoCopyId) + " (#" + message.getRealId() + ")";
            final List<Integer> options = new ArrayList<>();
            Check.same("\"Copy ID\" is hidden at first", false, names(chat, message, options).contains(name));
            // what is not named keeps its place before its neighbours, so all are named
            final StringBuilder order = new StringBuilder("id");
            for (org.nekograph.items.ItemSet.Item item : MessageMenu.ITEMS.all()) if (!item.key.equals("id")) order.append(MessageMenu.ITEMS.isShown(item.key) ? "," : ",-").append(item.key);
            MessageMenu.ITEMS.setting.setText(account, order.toString());
            final int place = names(chat, message, options).indexOf(name);
            Check.same("it stands first when the user wants it", 0, place);
            MessageMenu.click(chat, options.get(place), message, null);
            final ClipData clip = ((ClipboardManager) ApplicationLoader.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE)).getPrimaryClip();
            Check.same("the ID is copied", message.getRealId(), clip == null ? "" : clip.getItemAt(0).getText());
            MessageMenu.ITEMS.setting.setText(account, "");
            return;
        }
        Check.say("FAIL Copy ID: no message in the chat");
    }

    private static List<CharSequence> names(ChatActivity chat, MessageObject message, List<Integer> options) {
        final List<CharSequence> names = new ArrayList<>();
        options.clear();
        MessageMenu.fill(chat, message, null, new ArrayList<>(), names, options);
        return names;
    }

    /** The own number on the pages that show it. The account lives in memory only. */
    private static void number(int account) {
        final TLGen_User me = new TLGen_User_user();
        me.id = 880_000_199L;
        me.first_name = "Me";
        me.phone = PHONE;
        me.self = true;
        me.flags = 2 | 16;
        UserConfig.getInstance(account).setCurrentUser(me);
        final MessagesController mc = MessagesController.getInstance(account);
        mc.putUser(me, false);
        mc.pendingSuggestions.add("VALIDATE_PHONE_NUMBER");
        Neko.hideMyNumber.set(false);
        numbers(true, () -> {
            Neko.hideMyNumber.set(true);
            numbers(false, () -> Check.say("number done"));
        });
    }

    private static void numbers(boolean shown, Runnable next) {
        final Bundle args = new Bundle();
        args.putLong("user_id", 880_000_199L);
        args.putBoolean("my_profile", true);
        final String how = shown ? "shown: " : "hidden: ";
        Check.visit(new SettingsActivity(), settings -> Check.visit(new UserInfoActivity(), info -> Check.visit(new ProfileActivity(args), profile -> {
            number(how + "settings with the question", settings, shown);
            if (!shown) Check.shows("the question comes without the number", settings, getString(R.string.NekoNumberCheck), true);
            number(how + "personal details", info, shown);
            number(how + "own profile", profile, shown);
            next.run();
        })));
    }

    private static void number(String what, String seen, boolean shown) {
        Check.same(what, shown, seen.replaceAll("[^0-9|]", "").contains(PHONE));
    }
}
