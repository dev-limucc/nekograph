package org.nekograph.feature.account;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.SharedPreferences;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.feature.chatmenu.OwnWallpaper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.List;

/** An account can have a theme of its own, put on when the account is opened. */
public final class AccountTheme {

    /** Keys of Telegram's themes; empty for none. */
    static final Setting own = Setting.text("account_theme", R.string.NekoAcTheme, "").perAccount();
    /** The theme of all accounts without one, kept while the theme of an account is worn. */
    private static final Setting common = Setting.text("accounts_common_theme", R.string.NekoAcTheme, "");
    private static final Setting worn = Setting.toggle("accounts_theme_worn", R.string.NekoAcTheme, false);
    /** What the button for day and night goes back to in the accounts without one. */
    private static final Setting light = Setting.text("accounts_common_day", R.string.NekoAcTheme, "");
    /** That button has brought the night: it stays in all accounts. A dark theme from the list is no night. */
    private static final Setting night = Setting.toggle("accounts_night", R.string.NekoAcTheme, false);

    private AccountTheme() {
    }

    public static void pick(BaseFragment page, int account) {
        final List<Theme.ThemeInfo> themes = new ArrayList<>(Theme.themes);
        final CharSequence[] names = new CharSequence[themes.size() + 1];
        names[0] = getString(R.string.NekoAcThemeCommon);
        for (int i = 0; i < themes.size(); i++) names[i + 1] = themes.get(i).getName();
        Ask.pick(page, getString(R.string.NekoAcTheme), names, themes.indexOf(of(account)) + 1, i -> {
            own.setText(account, i == 0 ? "" : themes.get(i - 1).getKey());
            if (account == UserConfig.selectedAccount) wear(account);
        });
    }

    static void clear(int account) {
        if (own.getText(account).isEmpty()) return;
        own.reset(account);
        if (account == UserConfig.selectedAccount) wear(account);
    }

    /** Its accounts have the common theme again, at once in the open one. */
    public static void deleted(Theme.ThemeInfo theme) {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (own.getText(a).equals(theme.getKey())) clear(a);
    }

    /** A theme that has got to Telegram's server has another key from then on: who knows it by the old one would not find it after the next start. */
    public static void renamed(String old, String now) {
        if (old.equals(now)) return;
        for (SharedPreferences kept : new SharedPreferences[]{MessagesController.getGlobalMainSettings(), last()}) {
            for (String place : new String[]{"theme", "nighttheme", "lastDayTheme", "lastDarkTheme", "lastDayCustomTheme", "lastDarkCustomTheme"}) if (old.equals(kept.getString(place, null))) kept.edit().putString(place, now).apply();
        }
        for (Setting one : new Setting[]{common, light}) if (old.equals(one.getText(0))) one.setText(0, now);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) if (old.equals(own.getText(a))) own.setText(a, now);
        OwnWallpaper.renamed(old, now);
    }

    private static Theme.ThemeInfo of(int account) {
        return Theme.getTheme(own.getText(account));
    }

    /** Not at night, and not after the user has changed to another one by hand. */
    public static boolean isWorn() {
        return isOwn(Theme.getActiveTheme());
    }

    /** Of the open account. */
    public static boolean isOwn(Theme.ThemeInfo theme) {
        return theme == of(UserConfig.selectedAccount);
    }

    /** A theme is chosen for the app, but the open account has one of its own: that one stays, and the accounts without get the chosen one. */
    public static boolean refuses(BaseFragment page, Theme.ThemeInfo chosen, int accent) {
        final Theme.ThemeInfo mine = of(UserConfig.selectedAccount);
        if (mine == null || chosen == null || mine == chosen) {
            night.set(false);
            return false;
        }
        if (accent >= 0) {
            chosen.setCurrentAccentId(accent);
            Theme.saveThemeAccents(chosen, true, false, true, false);
        }
        common.setText(0, chosen.getKey());
        if (!chosen.isDark()) light.setText(0, chosen.getKey());
        worn.set(true);
        wear(UserConfig.selectedAccount);
        if (page != null) BulletinFactory.of(page).createSimpleBulletin(R.raw.info, getString(R.string.NekoAcThemeSet)).show();
        return true;
    }

    /** The page of a new theme has put it on already. */
    public static void installed(BaseFragment page, Theme.ThemeInfo chosen) {
        if (refuses(page, chosen, -1)) put(of(UserConfig.selectedAccount));
    }

    /** The theme of the day in the accounts without one. */
    public static String ofAll() {
        return worn.on() ? common.getText(0) : day().getKey();
    }

    /** A backup has brought another one of these. */
    public static void restored(Theme.ThemeInfo chosen) {
        if (!refuses(null, chosen, -1)) put(chosen);
    }

    /** The day begins anew with this one. A theme of an account stays, and so does the night, also one that was chosen as the only theme. */
    public static void begin(Theme.ThemeInfo day) {
        if (of(UserConfig.selectedAccount) != null || Theme.selectedAutoNightType != Theme.AUTO_NIGHT_TYPE_NONE || !Theme.getActiveTheme().isDark()) {
            restored(day);
            return;
        }
        night.set(true);
        last().edit().putString("lastDayTheme", day.getKey()).apply();
    }

    /** At night the night theme stays, and the day brings this one. */
    static void wear(int account) {
        AndroidUtilities.runOnUIThread(() -> {
            final Theme.ThemeInfo mine = of(account);
            if (mine == null && !worn.on()) return;
            if (!worn.on()) {
                common.setText(0, day().getKey());
                light.setText(0, last().getString("lastDayTheme", "Blue"));
            }
            worn.set(mine != null);
            final Theme.ThemeInfo all = Theme.getTheme(common.getText(0));
            put(mine != null ? mine : all != null ? all : Theme.getTheme("Blue"));
        });
    }

    /** Where a button for day and night leads: the last theme of the other kind. */
    public static Theme.ThemeInfo other() {
        final boolean toDark = !Theme.isCurrentThemeDark();
        final Theme.ThemeInfo theme = Theme.getTheme(last().getString(toDark ? "lastDarkTheme" : "lastDayTheme", ""));
        return theme != null && theme.isDark() == toDark ? theme : Theme.getTheme(toDark ? "Dark Blue" : "Blue");
    }

    /** The button for day and night puts this one on. It turns the automatic change off, and goes back to the last theme of the day. */
    public static void pressed(Theme.ThemeInfo theme) {
        night.set(theme.isDark());
    }

    private static boolean isNightByHand() {
        return night.on() && Theme.selectedAutoNightType == Theme.AUTO_NIGHT_TYPE_NONE && Theme.getActiveTheme().isDark();
    }

    private static SharedPreferences last() {
        return ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
    }

    private static Theme.ThemeInfo day() {
        final Theme.ThemeInfo last = isNightByHand() ? Theme.getTheme(last().getString("lastDayTheme", "Blue")) : null;
        return last == null ? Theme.getCurrentTheme() : last;
    }

    private static void put(Theme.ThemeInfo theme) {
        final String day = theme.isDark() ? light.getText(0) : theme.getKey();
        if (!day.isEmpty()) last().edit().putString("lastDayTheme", day).apply();
        if (isNightByHand()) return;
        night.set(false);
        if (theme == Theme.getCurrentTheme()) return;
        if (Theme.isCurrentThemeNight() && Theme.selectedAutoNightType != Theme.AUTO_NIGHT_TYPE_NONE) {
            Theme.setCurrentTheme(theme);
            Theme.checkAutoNightThemeConditions();
        } else if (LaunchActivity.instance == null) Theme.applyTheme(theme, false);
        else NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, false, null, -1);
    }
}
