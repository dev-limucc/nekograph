package org.nekograph.feature.chatlist;

import android.text.TextUtils;
import android.view.View;

import org.nekograph.design.BarColors;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.ghost.Ghost;
import org.nekograph.feature.lock.Gate;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.nekograph.items.ItemSet;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.FragmentFloatingButton;
import org.telegram.ui.DialogsActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/** The icons of the first zone of {@link MainMenu#SET} in the bar above the chat list. */
public final class MainBar {

    private static final int FIRST_ID = 9470;
    private static final Set<MainBar> live = Collections.newSetFromMap(new WeakHashMap<>());

    private final DialogsActivity fragment;
    private final ActionBarMenu menu;
    /** A page where a chat is chosen has only the search and the button of the categories. */
    private final boolean chooser;
    private final List<ActionBarMenuItem> views = new ArrayList<>();
    private String shown;
    private CharSequence subtitle;
    private final int start;
    private float visibility = 1f;

    private MainBar(DialogsActivity fragment, ActionBarMenu menu, boolean chooser) {
        this.fragment = fragment;
        this.menu = menu;
        this.chooser = chooser;
        start = menu.getChildCount() - 1; // the button of the search is one of the icons
        if (!chooser) fragment.searchItem.setOnLongClickListener(v -> Gate.gesture(fragment, LockSettings.SEARCH));
    }

    /** The menu keeps its bar, so both live as long as the page. */
    public static void create(DialogsActivity fragment, ActionBarMenu menu, boolean chooser) {
        final MainBar bar = new MainBar(fragment, menu, chooser);
        menu.setTag(bar);
        // the page is built anew, its search has moved to the new bar
        live.removeIf(old -> old.fragment == fragment);
        live.add(bar);
        bar.refresh();
        NotificationCenter.getInstance(fragment.getCurrentAccount()).listen(menu, NotificationCenter.attachMenuBotsDidLoad, args -> bar.refresh());
        NotificationCenter.getGlobalInstance().listen(menu, NotificationCenter.didSetNewTheme, args -> bar.refresh()); // sun or moon
    }

    static void refreshAll() {
        for (MainBar bar : new ArrayList<>(live)) bar.refresh();
    }

    /** The icons leave with the search, the side chat and the like, together with the three dots. */
    public static void setVisibility(ActionBarMenu menu, float value) {
        if (menu == null || !(menu.getTag() instanceof MainBar)) return;
        final MainBar bar = (MainBar) menu.getTag();
        if (value == 1f && bar.visibility != 1f) bar.refresh();
        bar.visibility = value;
        for (View v : bar.views) FragmentFloatingButton.setAnimatedVisibility(v, value);
    }

    /** The page is in front again: the passcode may have been set or removed. */
    public static void onResume(ActionBarMenu menu) {
        if (menu != null && menu.getTag() instanceof MainBar) ((MainBar) menu.getTag()).refresh();
    }

    /** The name of the category stands under the title while the list shows only its chats. */
    private void subtitle() {
        final int account = fragment.getCurrentAccount(), id = Categories.active(account);
        final CharSequence text = Locks.isOpen(account) ? chooser ? null : LocaleController.getString(R.string.NekoHidden) : id == Categories.ALL ? null : Categories.title(id);
        if (fragment.getActionBar() == null || TextUtils.equals(text, subtitle)) return;
        subtitle = text;
        fragment.getActionBar().setSubtitle(text);
    }

    private List<ItemSet.Item> items() {
        final int account = fragment.getCurrentAccount();
        final List<ItemSet.Item> items = MainMenu.SET.resolve().get(0);
        if (chooser) {
            items.clear();
            items.add(MainMenu.SET.get(MainMenu.SEARCH));
            if (Categories.any(account) && !Locks.isOpen(account)) items.add(MainMenu.SET.get(MainMenu.CATEGORIES));
        }
        items.removeIf(i -> i.isGap() || i.key.equals(MainMenu.BOTS) && MainMenu.bots(account).isEmpty());
        return items;
    }

    private void refresh() {
        subtitle();
        final List<ItemSet.Item> items = items();
        final StringBuilder now = new StringBuilder();
        for (ItemSet.Item item : items) now.append(item.key).append(MainMenu.icon(item)).append(',');
        if (now.toString().equals(shown)) return;
        shown = now.toString();
        for (View v : views) menu.removeView(v);
        views.clear();
        menu.removeView(fragment.searchItem);
        int id = FIRST_ID, at = Math.min(start, menu.getChildCount());
        for (ItemSet.Item item : items) {
            if (item.key.equals(MainMenu.SEARCH)) { // Telegram's own: it comes when the search field is scrolled away
                menu.addView(fragment.searchItem, at++);
                // outside the bar it has missed a change of the colours
                if (fragment.getActionBar() != null) fragment.searchItem.setIconColor(BarColors.of(fragment.getActionBar(), fragment.getResourceProvider()).getColor(Theme.key_actionBarDefaultIcon));
                continue;
            }
            final ActionBarMenuItem view = menu.addItem(id++, MainMenu.icon(item));
            view.setContentDescription(MainMenu.label(item));
            view.setOnClickListener(v -> MainMenu.run(fragment, item.key, v));
            if (item.key.equals(MainMenu.LOCK)) view.setOnLongClickListener(v -> Gate.gesture(fragment, LockSettings.LOCK));
            if (item.key.equals(MainMenu.GHOST)) view.setOnLongClickListener(v -> {
                NekoSettingsActivity.open(fragment, Ghost.on);
                return true;
            });
            menu.removeView(view);
            menu.addView(view, at++);
            FragmentFloatingButton.setAnimatedVisibility(view, visibility);
            views.add(view);
        }
    }
}
