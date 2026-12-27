package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.core.Section;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.feature.lock.Locks;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/** The user's own menu behind a long press on the Chats tab. The list is one setting, so backup and reset include it. */
public final class QuickLinks {

    /** What a long press on Chats opens. */
    public static final int MENU = 0, FOLDERS = 1;
    public static final Setting hold = Setting.pick("quick_links_hold", R.string.NekoLinksHold, MENU, R.string.NekoLinks, R.string.Filters);
    /** Links to hidden chats do not go into a backup file, as nothing of them does, and a file that is used leaves them here. */
    public static final Setting store = Setting.text("quick_links_list", R.string.NekoLinks, "").when(() -> false).keep().file(text -> {
        final List<QuickLink> list = read(text);
        list.removeIf(l -> is(l, Locks::isHidden));
        return stored(list);
    }, text -> stored(withHidden(read(text), Locks::isHidden)));

    /** Addresses of chats as Telegram reads them: by a username, by the number of a group or channel, by that of a person. */
    private static final Pattern
            NAME = Pattern.compile("(?i)(?:https?://(?:(?:www\\.)?(?:t|telegram)\\.(?:me|dog)/(?:s/)?)?|tg://resolve/?\\?(?:.*&)?domain=)([a-z]\\w{3,31})(?:\\.t\\.me)?(?:[/?&#].*)?"),
            CHAT = Pattern.compile("(?i)(?:https?://(?:t|telegram)\\.(?:me|dog)/c/|tg://privatepost/?\\?(?:.*&)?channel=|tg://openmessage/?\\?(?:.*&)?chat_id=)(\\d{1,15})(?:[/?&#].*)?"),
            PERSON = Pattern.compile("(?i)tg://openmessage/?\\?(?:.*&)?user_id=(\\d{1,15})(?:&.*)?");

    /** Entries of the main menu that need the bar of the chat list. */
    private static final List<String> BAR_ONLY = List.of(MainMenu.SEARCH, MainMenu.NEW, MainMenu.BOTS);

    private QuickLinks() {
    }

    /** A fresh copy in the user's order; children of a folder are anywhere in it. */
    static List<QuickLink> load() {
        return read(store.getText(UserConfig.selectedAccount));
    }

    private static List<QuickLink> read(String text) {
        if (text.isEmpty()) return defaults();
        final List<QuickLink> list = new ArrayList<>();
        try {
            final JSONArray all = new JSONArray(text);
            for (int i = 0; i < all.length(); i++) {
                final JSONObject o = all.getJSONObject(i);
                final QuickLink l = new QuickLink(o.getInt("id"), o.getInt("type"), o.optString("name"), o.optString("data"));
                l.parent = o.optInt("parent");
                l.shown = o.optBoolean("show", true);
                l.dialog = o.optLong("dialog");
                list.add(l);
            }
        } catch (JSONException e) {
            FileLog.e(e);
            return defaults();
        }
        // a folder that is gone, or is itself in a folder, must not hide what is in it
        for (QuickLink l : list) {
            if (l.parent != 0 && (l.type == QuickLink.FOLDER || folder(list, l.parent) == null)) l.parent = 0;
        }
        return list;
    }

    static void save(List<QuickLink> list) {
        for (QuickLink l : list) accounts().forEach(a -> l.dialog = dialog(a, l));
        store.setText(UserConfig.selectedAccount, stored(list));
    }

    /** Nothing for the list as it was at first. */
    private static String stored(List<QuickLink> list) {
        final String text = write(list);
        return text.equals(write(defaults())) ? "" : text;
    }

    /** Hidden chats are in memory now, or one more is hidden: the entries write down which they open. */
    public static void remember() {
        if (!store.getText(UserConfig.selectedAccount).isEmpty()) save(load());
    }

    /** The list as it was at first. Links that the page does not show stay. */
    static void reset() {
        save(withHidden(defaults(), Locks::sealed));
    }

    /** With the links of the list now that this test finds, on the first level at the end. */
    private static List<QuickLink> withHidden(List<QuickLink> list, OfChat test) {
        final Set<String> there = new HashSet<>();
        for (QuickLink l : list) there.add(l.type + l.data);
        for (QuickLink l : load()) {
            if (!is(l, test) || there.contains(l.type + l.data)) continue;
            final QuickLink kept = new QuickLink(nextId(list), l.type, l.name, l.data);
            kept.shown = l.shown;
            kept.dialog = l.dialog;
            list.add(kept);
        }
        return list;
    }

    /** The order of the page, and what it leaves out about where that was. */
    static List<QuickLink> ordered(List<QuickLink> shown, List<QuickLink> before) {
        final List<QuickLink> list = new ArrayList<>(shown);
        for (int i = 0; i < before.size(); i++) if (!list.contains(before.get(i))) list.add(Math.min(i, list.size()), before.get(i));
        return list;
    }

    /** Without the links to hidden chats while their section is closed. */
    static List<QuickLink> shown(List<QuickLink> list) {
        final List<QuickLink> shown = new ArrayList<>(list);
        shown.removeIf(QuickLinks::isSealed);
        return shown;
    }

    private static String write(List<QuickLink> list) {
        final JSONArray all = new JSONArray();
        try {
            for (QuickLink l : list) {
                final JSONObject o = new JSONObject().put("id", l.id).put("type", l.type).put("name", l.name).put("data", l.data).put("parent", l.parent).put("show", l.shown);
                all.put(l.dialog == 0 ? o : o.put("dialog", l.dialog));
            }
        } catch (JSONException e) {
            FileLog.e(e);
        }
        return all.toString();
    }

    private static List<QuickLink> defaults() {
        final List<QuickLink> list = new ArrayList<>();
        for (String key : new String[]{MainMenu.DOWNLOADS, "file_manager", "favorites", MainMenu.CATEGORIES, "contacts_changes", "id_finder", "special_contact", "contact_tracker", "ai_bot"}) list.add(new QuickLink(list.size() + 1, QuickLink.APP, "", key));
        list.add(new QuickLink(list.size() + 1, QuickLink.GAP, "", ""));
        list.add(new QuickLink(list.size() + 1, QuickLink.BOTS, "", ""));
        return list;
    }

    static int nextId(List<QuickLink> list) {
        int max = 0;
        for (QuickLink l : list) max = Math.max(max, l.id);
        return max + 1;
    }

    static QuickLink folder(List<QuickLink> list, int id) {
        for (QuickLink l : list) {
            if (l.id == id && l.type == QuickLink.FOLDER) return l;
        }
        return null;
    }

    /** Everything that was in a deleted folder goes back to the first level. */
    static void remove(List<QuickLink> list, QuickLink link) {
        list.remove(link);
        for (QuickLink l : list) {
            if (l.parent == link.id) l.parent = 0;
        }
    }

    /** Shown entries of one level: 0 for the menu itself, else a folder. */
    static List<QuickLink> level(List<QuickLink> list, int parent) {
        final List<QuickLink> level = new ArrayList<>();
        for (QuickLink l : list) {
            if (l.shown && l.parent == parent && exists(l) && !isSealed(l) && (l.type != QuickLink.FOLDER || !level(list, l.id).isEmpty())
                    && (l.type != QuickLink.BOTS || !MainMenu.bots(UserConfig.selectedAccount).isEmpty())) level.add(l);
        }
        return level;
    }

    /** A link to a hidden chat, while their section is closed. */
    private static boolean isSealed(QuickLink l) {
        return is(l, Locks::sealed);
    }

    private interface OfChat {
        boolean test(int account, long dialog);
    }

    /** In one of the accounts: they all have this list. */
    private static boolean is(QuickLink l, OfChat test) {
        return accounts().anyMatch(a -> test.test(a, dialog(a, l)));
    }

    private static IntStream accounts() {
        return IntStream.range(0, UserConfig.MAX_ACCOUNT_COUNT).filter(a -> a == UserConfig.selectedAccount || UserConfig.getInstance(a).isClientActivated());
    }

    /** The chat that an entry opens in this account; 0 for none or a stranger. */
    private static long dialog(int account, QuickLink l) {
        if (l.type != QuickLink.CHAT && l.type != QuickLink.LINK) return 0;
        final Matcher chat = CHAT.matcher(l.data), person = PERSON.matcher(l.data), name = NAME.matcher(l.data);
        if (chat.matches()) return -Long.parseLong(chat.group(1));
        if (person.matches()) return Long.parseLong(person.group(1));
        final TLObject met = MessagesController.getInstance(account).getUserOrChat(l.type == QuickLink.CHAT ? l.data : name.matches() ? name.group(1) : null);
        return met == null ? l.dialog : DialogObject.getDialogId(met);
    }

    /** False for a screen this version does not have, and for one that makes no sense now. */
    static boolean exists(QuickLink l) {
        return l.type == QuickLink.APP ? offers(MainMenu.SET.get(l.data)) : l.type != QuickLink.SETTINGS || SettingsRegistry.section(l.data) != null;
    }

    /** Can a link open this entry of the main menu? Categories open as a page here, and that one is there without any too. */
    static boolean offers(ItemSet.Item item) {
        return item != null && !BAR_ONLY.contains(item.key) && (item.exists() || item.key.equals(MainMenu.CATEGORIES));
    }

    static String title(QuickLink l) {
        if (!TextUtils.isEmpty(l.name)) return l.name;
        switch (l.type) {
            case QuickLink.FOLDER: return getString(R.string.NekoLinksFolder);
            case QuickLink.GAP: return getString(R.string.NekoItemGap);
            case QuickLink.BOTS: return getString(R.string.NekoMiniApps);
            case QuickLink.SETTINGS: {
                final Section s = SettingsRegistry.section(l.data);
                return s == null ? l.data : getString(s.title);
            }
            case QuickLink.APP: {
                final ItemSet.Item item = MainMenu.SET.get(l.data);
                return item == null ? l.data : MainMenu.label(item);
            }
            default: return l.data;
        }
    }

    static int icon(QuickLink l) {
        switch (l.type) {
            case QuickLink.FOLDER: return R.drawable.msg_folders;
            case QuickLink.GAP: return R.drawable.msg_list;
            case QuickLink.BOTS: return R.drawable.msg_bot;
            case QuickLink.LINK: return R.drawable.msg_link;
            case QuickLink.SETTINGS: {
                final Section s = SettingsRegistry.section(l.data);
                return s == null ? R.drawable.msg_settings : s.icon;
            }
            case QuickLink.APP: {
                final ItemSet.Item item = MainMenu.SET.get(l.data);
                return item == null ? R.drawable.msg_customize : MainMenu.icon(item);
            }
            default: return R.drawable.msg_discussion;
        }
    }

    /** "@name", "t.me/name" or "name" to "name"; null if it cannot be a username. */
    static String username(String text) {
        String s = text.trim();
        for (String start : new String[]{"https://", "http://", "t.me/", "telegram.me/", "@"}) {
            if (s.regionMatches(true, 0, start, 0, start.length())) s = s.substring(start.length());
        }
        return s.matches("[A-Za-z][A-Za-z0-9_]{3,31}") ? s : null;
    }

    /** A web address, with https:// added if missing, or one of Telegram's own; null if it is neither. */
    static String address(String text) {
        String s = text.trim();
        if (s.isEmpty() || s.matches("(?s).*\\s.*")) return null;
        if (s.toLowerCase(Locale.ROOT).startsWith("tg://")) return s.length() > 5 ? s : null;
        if (!s.contains("://")) s = "https://" + s;
        final Uri uri = Uri.parse(s);
        final boolean web = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
        return web && uri.getHost() != null && uri.getHost().matches("[^.]+(\\.[^.]+)+") ? s : null;
    }
}
