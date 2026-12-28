package org.nekograph.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONObject;
import org.nekograph.Check;
import org.nekograph.core.AppVersion;
import org.nekograph.core.NekoBackup;
import org.nekograph.core.Section;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.account.AccountTheme;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * An app from before version 15 becomes this one: every setting has another value than its default, then the app starts. What went back, what stays, the way back.
 * The keys are written down here once more, apart from the code that is tested: a new setting has to be put into one of the lists.
 */
public final class StartTest {

    /** Page, and what goes back to its default. */
    private static final String[][] BACK = {
            {"general", "font_normal font_bold font_italic font_mono font_painting font_emoji screen_layout notify_icon downloads_boost boost_upload page_motion time_seconds " +
                    "persian_date no_calls tablet_mode status_dot touch_user_picture touch_group_picture hide_promo_rows uzbek_interface material_glass system_colors " +
                    "seed_color screen_light screen_light_color"},
            {"dialogs", "items_main_menu list_title title_effect list_downloads list_stories news_tab quick_links_hold tabs_show tabs_archive tabs_local tabs_start " +
                    "tabs_place tabs_style tabs_width tabs_margin tabs_infinite tabs_invert tabs_height tabs_counter tabs_counter_type tabs_count_chats tabs_filled " +
                    "items_tab_menu tabs_no_main categories_sort categories_start items_chat_actions chat_preview chat_preview_vibrate list_cleared tabs_swipe list_swipe " +
                    "list_archive_in_tabs list_no_contacts topics_as_messages topics_beside_chats open_last_chat tabs_counter_size list_avatar_radius list_avatar_size " +
                    "list_avatar_margin"},
            {"chat", "items_chat_header items_chat_menu chat_extra_icon chat_short_count chat_title_scroll chat_bars_group chat_bars_recent chat_bars_default_open " +
                    "chat_bars_recent_cloud chat_bars_close_when_scroll chat_bars_count chat_bars_group_count chat_bars_dialog_types chat_bars_dialog_status " +
                    "chat_bars_height short_messages_in short_messages_out short_messages_lines short_messages_button short_messages_kinds favorite_downloads " +
                    "media_next_photo media_own_player video_window_button media_wide music_keep_next music_stop_next media_gif_bar round_auto_load menu_reactions " +
                    "items_message items_selection background_effect bubble_style tick_style items_side_in side_summary items_side_out side_share_kinds side_save_kinds " +
                    "side_floating chat_floating_date edited_mark chat_username reply_swipe reply_swipe_vibrate chat_close_shared copy_name chat_contact_avatar " +
                    "chat_no_greeting chat_next_channel chat_no_user_themes chat_pinch_text chat_no_ticks translate_chats chat_ask_join chat_no_mute_bar chat_hide_keyboard " +
                    "text_link_markdown painting chat_bot_button attach_camera chat_send_as voice_quality photo_quality photo_side beautifier uzbek_typed round_ask_camera " +
                    "attach_round_video chat_fast_send emoji_favorites emoji_bigger emoji_no_packs recent_stickers chat_avatar_radius chat_avatar_size chat_avatar_margin " +
                    "chat_input_size chat_sticker_size chat_sticker_time chat_post_bot send_link_previews instant_view_links link_check keep_deleted keep_deleted_files " +
                    "keep_edits"},
            {"forward", "painting_several forward_many forward_tabs forward_tabs_local forward_start_tab forward_tabs_style forward_tabs_width forward_tabs_margin " +
                    "forward_tabs_swipe forward_tabs_infinite forward_tabs_invert forward_category_button forward_contact_tab special_link_kinds"},
            {"contacts", "separate_mutual"},
            {"storage", "storage_names app_check protected_saving save_stories autosave"},
            {"notifications", "notifications_invert notifications_popup_read notice_theme_color"},
            {"toast", "toast_types toast_no_group_typing toast_only_favorites toast_not_in_games toast_bottom toast_text_color toast_back_color toast_opacity toast_side " +
                    "toast_size toast_margin"},
            {"timeline", "timeline_in_list timeline_direction timeline_owner hashtags_in_list hashtags_direction hashtags_sort"},
            {"favorite_messages", "favorite_unseen_first favorite_sort side_favorite_kinds"},
            {"contact_changes", "changes_unseen_first changes_view"},
            {"special_contacts", "special_vibrate"},
            {"auto_answer", "auto_answer"},
            {"profile", "items_shared_media account_age"},
    };
    /** What stays on the same pages. */
    private static final String[][] STAYS = {
            {"general", "passcode_wallpaper hide_my_number prefer_ipv6 proxy_off_with_vpn proxy_sort_by_ping"},
            {"dialogs", "tabs_order tabs_hidden forward_tabs_hidden tabs_unread_first tabs_last tabs_pins categories_last"},
            {"chat", "chat_bars_pinned double_tap_in double_tap_out ignore_blocked send_confirm send_link_preview round_back_camera send_silent voice voice_speed " +
                    "voice_half_tones voice_echo_volume voice_echo_delay voice_noise_volume voice_call voice_call_speed voice_call_half_tones voice_call_echo_volume " +
                    "voice_call_echo_delay voice_call_noise_volume favorite_emojis video_links_open video_links_send clean_links"},
            {"forward", "forward_confirm forward_quote forward_caption forward_album forward_list forward_last_tab"},
            {"storage", "storage_folder keep_view_once"},
            {"notifications", "notifications_inline_reply notifications_direct_reply notifications_direct_read"},
            {"timeline", "hashtags"},
            {"contact_changes", "changes_kinds changes_whose"},
            {"special_contacts", "special_contacts contact_tracker tracker_whose"},
            {"auto_answer", "auto_answer_text"},
    };
    /** Pages that nothing touches: privacy, the accounts, Claude, contents. */
    private static final String[][] WHOLE = {
            {"ai_tools", "ai_key ai_model ai_language ai_language_name ai_official ai_send_menu"},
            {"links", "quick_links_list"},
            {"draft_texts", "draft_texts"},
            {"accounts", "accounts_name_in_title accounts_sort_manually accounts_numbers accounts_active_max accounts_active_start"},
            {"lock_chats", "lock_finger lock_quote lock_pattern_vibrate lock_pattern_unseen lock_pattern_no_error lock_pattern_size"},
            {"hidden", "hidden_finger hidden_access hidden_name hidden_full_page hidden_pattern_vibrate hidden_pattern_unseen hidden_pattern_no_error hidden_pattern_size " +
                    "hidden_notify hidden_vibrate"},
            {"hidden_accounts", "accounts_finger accounts_notify accounts_hide_on_leave accounts_pattern_vibrate accounts_pattern_unseen accounts_pattern_no_error " +
                    "accounts_pattern_size"},
            {"join_links", "invite_guard invite_notify invite_type invite_blocked invite_trusted"},
            {"privacy", "hide_sponsored no_secret_chats search_suggestions song_covers translate_google hide_in_recents"},
            {"app_pattern", "app_pattern_vibrate app_pattern_unseen app_pattern_no_error app_pattern_size"},
            {"ghost", "ghost ghost_what ghost_read_on_answer ghost_marks always_online"},
    };
    /** Where the user was last: the app itself writes these while it runs. */
    private static final Set<String> PLACES = new HashSet<>(Arrays.asList("tabs_last", "forward_last_tab", "categories_last"));
    /** What belongs to the start and to the theme of the day. */
    private static final Set<String> ITS_OWN = new HashSet<>(Arrays.asList("clean_start", "accounts_night", "accounts_common_theme", "accounts_common_day", "accounts_theme_worn",
            "material_theme_written")); // our Material theme is written anew when its colour goes back
    private static final String STATE = "clean_start", CHAT = "-990005", LINKS = "[{\"id\":1,\"type\":2,\"name\":\"Mine\",\"data\":\"general\",\"parent\":0,\"show\":true}]";
    private static final int ACCOUNTS = 2;

    private StartTest() {
    }

    /** n: 0 the old app, 1 after its start as version 15, 2 after the way back, 3 the old app where no backup can be written and the night is worn, 4 after that start, 5 after the next one with room for a backup. */
    public static String run(int account, int n) {
        new Thread(() -> {
            try {
                if (n == 0) lists();
                if (n == 0 || n == 3) old(n == 3);
                else if (n == 4) blocked();
                else after(n);
            } catch (Throwable e) {
                Check.say("FAIL start " + n + ": " + Log.getStackTraceString(e));
            }
            Check.say("start finished");
        }).start();
        return "start " + n;
    }

    /** Every setting stands in exactly one list, and the code has the same ones as these. */
    private static void lists() {
        Check.same("a new app has nothing to begin anew", "5 false", Setting.prefs().getInt(STATE, 0) + " " + CleanStart.file(CleanStart.APP).exists());
        final Map<String, Set<String>> listed = new TreeMap<>();
        final Set<String> back = new TreeSet<>();
        int count = 0;
        for (String[][] list : new String[][][]{BACK, STAYS, WHOLE}) {
            for (String[] page : list) {
                for (String key : page[1].split(" ")) {
                    count++;
                    if (list == BACK) back.add(key);
                    listed.computeIfAbsent(page[0], p -> new TreeSet<>()).add(key);
                }
            }
        }
        int different = 0;
        for (Section page : SettingsRegistry.sections()) {
            final Set<String> there = new TreeSet<>();
            for (Section.Group group : page.groups) for (Setting s : group.settings) if (s.hasValue()) there.add(s.key);
            different += there.size();
            final Set<String> known = listed.containsKey(page.id) ? listed.get(page.id) : new TreeSet<>();
            if (!known.equals(there)) Check.same("the lists of this test know the page " + page.id, there, known);
        }
        Check.same("each setting of the app is in one list of this test", different, count);
        final Set<String> code = new TreeSet<>();
        for (Setting s : CleanStart.changed()) code.add(s.key);
        Check.same("the app gives back these and no others", back, code);
        version();
    }

    /** What Telegram's server hears, and what our rows show. */
    private static void version() {
        Check.same("for the server it is Telegram's number", "13.4.6 74219 74219", AppVersion.telegram("13.4.6-15") + " " + AppVersion.telegram(7_421_015) + " " + AppVersion.telegram(74_219));
        Check.same("our build does not count when versions are compared", "true false", SharedConfig.versionBiggerOrEqual("13.4.6-15", "13.4.6") + " " + SharedConfig.versionBiggerOrEqual("13.4.6-15", "13.5"));
        final String row = AndroidUtilities.getBuildVersionInfo(), ours = "v" + AppVersion.own() + " (" + AppVersion.telegram(SharedConfig.buildVersion()) / 10 + ") direct";
        Check.shows("the row of the settings: " + ours, row, ours, true);
    }

    /** Straight into the files, as an older app has left them. Then the script stops the app. */
    private static void old(boolean blocked) throws Exception {
        for (String[][] list : new String[][][]{BACK, STAYS, WHOLE}) {
            for (String[] page : list) {
                for (String key : page[1].split(" ")) {
                    final Setting s = setting(key);
                    for (int a = 0; a < (s.perAccount ? ACCOUNTS : 1); a++) {
                        final SharedPreferences.Editor edit = file(s, a).edit();
                        if (value(s) instanceof Integer) edit.putInt(key, (Integer) value(s)).commit();
                        else edit.putString(key, (String) value(s)).commit();
                    }
                }
            }
        }
        file("nekograph_0").edit().putString("account_name", "Mine").putInt("account_always_active", 1).putInt("account_quiet_until", 2_000_000_000).commit();
        file("nekograph_1").edit().putString("account_theme", "Arctic Blue").commit();
        file("nekograph").edit().putString("accounts_order", "1,0").remove(STATE).commit();
        final long me = UserConfig.getInstance(0).getClientUserId();
        BackupTest.inDb(db -> {
            db.execSQL("INSERT OR REPLACE INTO category VALUES(2, 'Work', 3, 0)");
            db.execSQL("INSERT OR REPLACE INTO category_chat VALUES(?, 2, " + CHAT + ")", new Object[]{me});
            db.execSQL("INSERT OR REPLACE INTO chat_flags VALUES(?, " + CHAT + ", 5)", new Object[]{me});
            db.execSQL("INSERT OR REPLACE INTO favorite_message VALUES(?, " + CHAT + ", 8, 1700000000, 1700000001, x'00ff10', 1)", new Object[]{me});
        });
        BackupTest.onScreen(() -> {
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            Theme.saveAutoNightThemeConfig();
            AccountTheme.restored(Theme.getTheme("Blue"));
        });
        Thread.sleep(1500);
        if (blocked) BackupTest.onScreen(() -> Theme.applyTheme(Theme.getTheme("Dark Blue")));
        final File folder = CleanStart.file(CleanStart.APP).getParentFile();
        for (int a = CleanStart.APP; a < ACCOUNTS; a++) CleanStart.file(a).delete();
        folder.delete();
        // a file in the place of the folder: nothing can be written there
        if (blocked && !folder.createNewFile()) Check.say("FAIL the way of the backup is not blocked");
        Thread.sleep(500);
        MessagesController.getGlobalMainSettings().edit().commit();
        file("themeconfig").edit().commit();
        final JSONObject files = new JSONObject();
        for (String name : names()) files.put(name, new JSONObject(all(name)));
        try (FileOutputStream out = new FileOutputStream(notes())) {
            out.write(new JSONObject().put("rows", BackupTest.dump(me)).put("files", files).toString().getBytes(StandardCharsets.UTF_8));
        }
        Check.same("an old app has another value than the default everywhere", "", unlike(BACK, false) + unlike(STAYS, false) + unlike(WHOLE, false));
        // off, for nobody has ever turned them on: what is on by default now
        if (blocked) file("nekograph").edit().remove("keep_deleted").remove("keep_deleted_files").remove("keep_edits").commit();
    }

    private static void after(int n) throws Exception {
        final boolean undone = n == 2;
        for (String[] page : BACK) {
            final String[][] one = {page};
            Check.same(page[0] + ": " + page[1].split(" ").length + (undone ? " are as they were" : " went back to the default"), "", unlike(one, !undone));
        }
        for (String[] page : STAYS) Check.same(page[0] + ": these stay: " + page[1], "", unlike(new String[][]{page}, false));
        for (String[] page : WHOLE) Check.same(page[0] + " stays: " + page[1], "", unlike(new String[][]{page}, false));
        rest();
        Check.same("the user was told", 4, Setting.prefs().getInt(STATE, 0));
        final NekoBackup app = BackupFile.open(CleanStart.file(CleanStart.APP));
        Check.same("the backup of the app is there and can be read", true, app != null && app.isFor(false));
        for (int a = 0; a < ACCOUNTS; a++) {
            final NekoBackup of = BackupFile.open(CleanStart.file(a));
            Check.same("and that of account " + (a + 1), true, of != null && of.isFor(true) && of.belongsTo(a));
        }
        final String text = AndroidUtilities.readRes(CleanStart.file(CleanStart.APP)) + AndroidUtilities.readRes(CleanStart.file(0));
        Check.same("the backup has the drafts and the favourites, and says nothing of the hidden section", "true true false", text.contains("the drafts") + " " + text.contains("AP8Q") + " " + text.contains("hidden_name"));
        final String day = file("themeconfig").getString("lastDayTheme", "");
        if (n == 5) Check.same("the night that was worn stays, and its day is the green one", "Dark Blue Telegraph", Theme.getCurrentTheme().getKey() + " " + day);
        else Check.same("the theme of the day", undone ? "Blue" : "Telegraph", Theme.getCurrentTheme().getKey());
        Check.same("the theme of the night and when it comes stay", "Dark Blue " + Theme.AUTO_NIGHT_TYPE_NONE, Theme.getCurrentNightTheme().getKey() + " " + Theme.selectedAutoNightType);
    }

    private static void blocked() throws Exception {
        Check.same("without a backup nothing goes back, and what is on by default from now on is still off", "", unlike(BACK, false) + unlike(STAYS, false) + unlike(WHOLE, false));
        rest();
        Check.same("the next start tries it again", 1, Setting.prefs().getInt(STATE, 0));
        final File folder = CleanStart.file(CleanStart.APP).getParentFile();
        Check.same("now there is room for it", true, folder.isFile() && folder.delete());
    }

    /** The files of the app beside the settings with a row, those of the locks and the key among them, and what stands in the database. */
    private static void rest() throws Exception {
        final JSONObject was = new JSONObject(AndroidUtilities.readRes(notes()));
        final Set<String> listed = new HashSet<>(ITS_OWN);
        for (String[][] list : new String[][][]{BACK, STAYS, WHOLE}) for (String[] page : list) listed.addAll(Arrays.asList(page[1].split(" ")));
        final StringBuilder wrong = new StringBuilder();
        int count = 0;
        final JSONObject files = was.getJSONObject("files");
        for (Iterator<String> names = files.keys(); names.hasNext(); ) {
            final String name = names.next();
            final JSONObject before = files.getJSONObject(name);
            final Map<String, String> now = all(name);
            for (Iterator<String> keys = before.keys(); keys.hasNext(); ) {
                final String key = keys.next();
                if (listed.contains(key)) continue;
                count++;
                if (!before.getString(key).equals(now.get(key))) wrong.append(name).append('/').append(key).append(' ');
            }
        }
        Check.same("the other " + count + " values in the files of the app stay, with codes and names of accounts", "", wrong);
        Check.same("the rows of the database stay", was.getString("rows"), BackupTest.dump(UserConfig.getInstance(0).getClientUserId()));
    }

    // region tools

    /** The settings that are not as they should be: at their default, or as the old app had them. */
    private static String unlike(String[][] list, boolean usual) {
        final StringBuilder wrong = new StringBuilder();
        for (String[] page : list) {
            for (String key : page[1].split(" ")) {
                final Setting s = setting(key);
                for (int a = 0; a < (s.perAccount ? ACCOUNTS : 1); a++) {
                    final Object now = file(s, a).getAll().get(key);
                    final boolean right = usual ? now == null && s.isDefault(a) : PLACES.contains(key) ? now != null : value(s).equals(now);
                    if (!right) wrong.append(key).append('=').append(now).append(' ');
                }
            }
        }
        return wrong.toString();
    }

    /** Not the default, and nothing that a page could not have set. */
    private static Object value(Setting s) {
        switch (s.key) {
            case "quick_links_list":
                return LINKS;
            case "draft_texts":
                return "the drafts";
            case "tabs_order":
                return "user,group";
            case "tabs_pins":
                return "user:" + CHAT + ":0";
            case "chat_bars_pinned":
                return CHAT;
            case "tabs_hidden":
            case "forward_tabs_hidden":
            case "tabs_unread_first":
            case "tabs_last":
            case "forward_last_tab":
                return "bot";
            case "categories_start":
            case "categories_last":
                return "2";
            case "ai_key":
                return "nothing";
            default:
        }
        switch (s.control) {
            case SWITCH:
                return 1 - s.usual();
            case PICK:
            case SLIDER:
                return s.usual() == s.max ? s.max - 1 : s.usual() + 1;
            case FLAGS:
                return s.usual() ^ 1;
            case COLOR:
                return s.usual() ^ 0x010101;
            default:
                return "x";
        }
    }

    private static Setting setting(String key) {
        for (Section page : SettingsRegistry.sections()) for (Section.Group group : page.groups) for (Setting s : group.settings) if (s.key.equals(key)) return s;
        throw new IllegalArgumentException("no setting " + key);
    }

    private static SharedPreferences file(Setting s, int account) {
        return file(s.perAccount ? "nekograph_" + account : "nekograph");
    }

    private static SharedPreferences file(String name) {
        return ApplicationLoader.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    private static Set<String> names() {
        final Set<String> names = new TreeSet<>();
        final String[] all = new File(ApplicationLoader.applicationContext.getApplicationInfo().dataDir, "shared_prefs").list();
        if (all != null) for (String name : all) if (name.startsWith("neko") && name.endsWith(".xml")) names.add(name.substring(0, name.length() - 4));
        return names;
    }

    private static Map<String, String> all(String name) {
        final Map<String, String> all = new TreeMap<>();
        for (Map.Entry<String, ?> e : file(name).getAll().entrySet()) all.put(e.getKey(), String.valueOf(e.getValue()));
        return all;
    }

    private static File notes() {
        return new File(ApplicationLoader.getFilesDirFixed(), "start_test.json");
    }

    // endregion
}
