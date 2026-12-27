package org.nekograph.feature.links;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.drawable.ShapeDrawable;
import android.view.HapticFeedbackConstants;
import android.view.View;

import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Hint;
import org.nekograph.feature.categories.CategoriesActivity;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ItemOptions;

import java.util.List;

/** The popup above the Chats tab. */
public final class QuickLinksMenu {

    private QuickLinksMenu() {
    }

    /** The tabs have come. */
    public static void explain(BaseFragment page, View tab) {
        if (QuickLinks.hold.get() == QuickLinks.MENU) Hint.LINKS.point(page, tab, false);
    }

    /** False: the caller shows its folder list instead. */
    public static boolean open(BaseFragment f, View anchor) {
        if (QuickLinks.hold.get() != QuickLinks.MENU || f.getParentActivity() == null) return false;
        Hint.LINKS.done();
        anchor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        final ItemOptions menu = ItemOptions.makeOptions(f, anchor, true);
        menu.add(R.drawable.msg_settings, getString(R.string.NekoLinks), () -> f.presentFragment(new QuickLinksActivity()));
        menu.addGap();
        final List<QuickLink> all = QuickLinks.load();
        fill(f, anchor, menu, menu, all, 0);
        menu.setMaxHeight(AndroidUtilities.displaySize.y - dp(60));
        menu.setMinWidth(250);
        menu.translate(0, -dp(4));
        final ShapeDrawable tab = Theme.createRoundRectDrawable(dp(28), f.getThemedColor(Theme.key_windowBackgroundWhite));
        tab.getPaint().setShadowLayer(dp(6), 0, dp(1), Theme.multAlpha(0xFF000000, 0.15f));
        menu.setScrimViewBackground(tab);
        menu.show();
        return true;
    }

    private static void fill(BaseFragment f, View anchor, ItemOptions menu, ItemOptions to, List<QuickLink> all, int parent) {
        boolean gap = false, any = false;
        for (QuickLink l : QuickLinks.level(all, parent)) {
            if (l.type == QuickLink.GAP) {
                gap = any;
                continue;
            }
            if (gap) to.addGap();
            gap = false;
            any = true;
            if (l.type == QuickLink.BOTS) {
                MainMenu.addBots(f, to);
            } else if (l.type == QuickLink.FOLDER) {
                final ItemOptions inside = MainMenu.page(menu);
                fill(f, anchor, menu, inside, all, l.id);
                to.add(QuickLinks.icon(l), QuickLinks.title(l), () -> menu.openSwipeback(inside));
            } else {
                to.add(QuickLinks.icon(l), QuickLinks.title(l), () -> run(f, l, anchor));
            }
        }
    }

    private static void run(BaseFragment f, QuickLink l, View anchor) {
        switch (l.type) {
            case QuickLink.APP:
                if (l.data.equals(MainMenu.CATEGORIES)) f.presentFragment(new CategoriesActivity());
                else MainMenu.run(f, l.data, anchor);
                break;
            case QuickLink.SETTINGS:
                NekoSettingsActivity.open(f, SettingsRegistry.section(l.data));
                break;
            case QuickLink.LINK:
                Browser.openUrl(f.getParentActivity(), l.data);
                break;
            case QuickLink.CHAT:
                MessagesController.getInstance(f.getCurrentAccount()).openByUserName(l.data, f, 1);
                break;
        }
    }
}
