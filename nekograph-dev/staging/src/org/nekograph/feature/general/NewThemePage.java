package org.nekograph.feature.general;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.SharedPreferences;
import android.util.SparseIntArray;
import android.view.View;
import android.widget.Toast;

import org.nekograph.design.Ask;
import org.nekograph.design.ColorChoice;
import org.nekograph.design.Pages;
import org.nekograph.design.RowPage;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.account.AccountTheme;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ThemeEditorView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** A new theme: its name, the theme it starts from and two colors of its own. Telegram's editor for each single color opens after it, and a pro theme has pages for them. */
public final class NewThemePage extends RowPage {

    private static final int DONE = 1;
    private static final int NAME = 1, BASE = 2, CUSTOM = 3, COLOR = 4, SECOND = 5, PLACES = 6, PRO = 7;
    private static final int BUTTONS = 1, SEND = 2;
    private static final int[] PLACE_NAMES = {R.string.NekoThemeButtons, R.string.NekoThemeSend};

    /** null: the theme in use */
    private final List<Theme.ThemeInfo> bases = new ArrayList<>();
    private String name = "";
    private int base, color = 0xFF4CAF50, second = 0xFFFF5252, places = BUTTONS | SEND;
    private boolean custom, pro;

    public NewThemePage() {
        bases.add(null);
        for (Theme.ThemeInfo theme : Theme.themes) if (theme.pathToFile == null) bases.add(theme);
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.CreateNewThemeMenu);
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(DONE, R.drawable.ic_ab_done).setContentDescription(getString(R.string.Done));
    }

    @Override
    protected void onMenu(int id) {
        if (name.isEmpty()) askName(this::create);
        else create();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asButton(NAME, getString(R.string.NekoThemeName), name.isEmpty() ? getString(R.string.EnterThemeName) : name));
        items.add(UItem.asShadow(null));
        items.add(UItem.asButtonCheck(PRO, getString(R.string.NekoThemePro), getString(R.string.NekoThemeProInfo)).setChecked(pro));
        items.add(UItem.asButton(BASE, getString(R.string.NekoThemeBase), baseName(base)));
        items.add(UItem.asShadow(getString(pro ? R.string.NekoThemeProBase : R.string.NekoThemeBaseInfo)));
        items.add(UItem.asCheck(CUSTOM, getString(R.string.NekoThemeCustom)).setChecked(custom));
        if (custom) {
            items.add(UItem.asButton(COLOR, getString(R.string.NekoThemeColor), NekoSettingsActivity.colorName(color)));
            items.add(UItem.asButton(SECOND, getString(R.string.NekoThemeSecond), NekoSettingsActivity.colorName(second)));
            items.add(UItem.asButton(PLACES, getString(R.string.NekoThemePlaces), Ask.names(places, PLACE_NAMES)));
        }
        items.add(UItem.asShadow(getString(R.string.NekoThemeCustomInfo)));
    }

    private String baseName(int i) {
        return bases.get(i) == null ? getString(R.string.NekoThemeCurrent) : bases.get(i).getName();
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == NAME) {
            askName(() -> { });
        } else if (item.id == BASE) {
            final CharSequence[] names = new CharSequence[bases.size()];
            for (int i = 0; i < names.length; i++) names[i] = baseName(i);
            Ask.pick(this, getString(R.string.NekoThemeBase), names, base, i -> {
                base = i;
                listView.adapter.update(false);
            });
        } else if (item.id == PRO) {
            pro = !pro;
            listView.adapter.update(true);
        } else if (item.id == CUSTOM) {
            custom = !custom;
            listView.adapter.update(true);
        } else if (item.id == COLOR || item.id == SECOND) {
            pickColor(item.id == SECOND);
        } else if (item.id == PLACES) {
            Ask.tick(this, getString(R.string.NekoThemePlaces), places, PLACE_NAMES, bits -> {
                places = bits;
                listView.adapter.update(false);
            });
        }
    }

    /** Themes are kept by their names, so a name is used once. */
    private void askName(Runnable then) {
        TextPrompt.show(this, getString(R.string.NekoThemeName), name, R.string.OK, TextPrompt.NAME, typed -> {
            if (typed.isEmpty() || Theme.getTheme(typed) != null) return false;
            name = typed;
            listView.adapter.update(false);
            AndroidUtilities.runOnUIThread(then);
            return true;
        });
    }

    private void pickColor(boolean other) {
        ColorChoice.any(this, other ? second : color, false, picked -> {
            if (other) second = picked;
            else color = picked;
            listView.adapter.update(false);
        });
    }

    private void create() {
        final Activity activity = getParentActivity();
        if (activity == null) return;
        final Theme.ThemeInfo theme = make();
        ThemeFile.remember(theme);
        Pages.rebuild();
        final BaseFragment below = getParentLayout().getBackgroundFragment();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.themeListUpdated);
        finishFragment();
        // as after a tap in the list of themes: the night would take it away again
        Theme.turnOffAutoNight(below);
        if (pro) {
            AccountTheme.installed(below, theme);
            Toast.makeText(activity, getString(R.string.NekoThemeProHelp), Toast.LENGTH_LONG).show();
            return;
        }
        new ThemeEditorView().show(activity, theme);
        final SharedPreferences told = MessagesController.getGlobalMainSettings();
        if (told.getBoolean("themehint", false)) return;
        told.edit().putBoolean("themehint", true).apply();
        Toast.makeText(activity, getString(R.string.CreateNewThemeHelp), Toast.LENGTH_LONG).show();
    }

    private Theme.ThemeInfo make() {
        if (base != 0) Theme.applyTheme(bases.get(base), false, false);
        final Theme.ThemeAccent accent = Theme.getActiveTheme().getAccent(false);
        final int main = accent != null && accent.accentColor != 0 ? accent.accentColor : Theme.getColor(Theme.key_featuredStickers_addButton);
        // a pro theme stays on the phone until it is shared
        final Theme.ThemeInfo theme = Theme.createNewTheme(name, !pro);
        if (pro) ProTheme.make(theme).paint(custom ? color : 0, second, custom && (places & BUTTONS) != 0, custom && (places & SEND) != 0);
        else if (custom) paint(theme, main);
        return theme;
    }

    /** main: the color around which its base was made. */
    private void paint(Theme.ThemeInfo theme, int main) {
        final SparseIntArray old = Theme.getThemeFileValues(new File(theme.pathToFile), null, null), now = ThemeTint.of(old, main, color, theme);
        if ((places & BUTTONS) != 0) ThemeTint.buttons(now, second);
        if ((places & SEND) != 0) ThemeTint.send(now, second);
        for (int i = 0; i < now.size(); i++) if (old.get(now.keyAt(i)) != now.valueAt(i)) Theme.setColor(now.keyAt(i), now.valueAt(i), false);
        Theme.saveCurrentTheme(theme, true, false, false);
        Theme.applyTheme(theme);
    }
}
