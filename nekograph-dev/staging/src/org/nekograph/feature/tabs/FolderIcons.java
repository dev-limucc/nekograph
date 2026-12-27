package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.database.Cursor;
import android.graphics.PorterDuff;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.nekograph.core.NekoDb;
import org.nekograph.core.UserMap;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The icon of a cloud folder. The server keeps it as an emoji; the official app does not know it and would delete it with every change of the folder. */
public final class FolderIcons {

    static final String[] EMOJI = {"🐱", "📕", "💰", "🎮", "💡", "👌", "🎵", "🎨", "✈", "⚽", "⭐", "🎓", "🛫", "👤", "👥", "💬", "✅", "🤖", "👑", "🌹", "🏠", "❤", "🎭", "🍸", "📈", "💼", "🔔", "📢", "📁", "📋", "💩", "👮", "🔒"};
    /** Outline and filled, for each emoji. */
    private static final int[][] PICTURES = {
            {R.drawable.neko_folder_cat, R.drawable.neko_folder_cat_on}, {R.drawable.neko_folder_book, R.drawable.neko_folder_book_on}, {R.drawable.neko_folder_money, R.drawable.neko_folder_money_on},
            {R.drawable.neko_folder_game, R.drawable.neko_folder_game_on}, {R.drawable.neko_folder_light, R.drawable.neko_folder_light_on}, {R.drawable.neko_folder_like, R.drawable.neko_folder_like_on},
            {R.drawable.neko_folder_note, R.drawable.neko_folder_note_on}, {R.drawable.neko_folder_palette, R.drawable.neko_folder_palette_on}, {R.drawable.neko_folder_travel, R.drawable.neko_folder_travel_on},
            {R.drawable.neko_folder_sport, R.drawable.neko_folder_sport_on}, {R.drawable.neko_tab_favorite, R.drawable.neko_tab_favorite_on}, {R.drawable.neko_folder_study, R.drawable.neko_folder_study_on},
            {R.drawable.neko_folder_airplane, R.drawable.neko_folder_airplane_on}, {R.drawable.neko_tab_user, R.drawable.neko_tab_user_on}, {R.drawable.neko_tab_group, R.drawable.neko_tab_group_on},
            {R.drawable.neko_tab_all, R.drawable.neko_tab_all_on}, {R.drawable.neko_tab_unread, R.drawable.neko_tab_unread_on}, {R.drawable.neko_tab_bot, R.drawable.neko_tab_bot_on},
            {R.drawable.neko_folder_crown, R.drawable.neko_folder_crown_on}, {R.drawable.neko_folder_flower, R.drawable.neko_folder_flower_on}, {R.drawable.neko_folder_home, R.drawable.neko_folder_home_on},
            {R.drawable.neko_folder_love, R.drawable.neko_folder_love_on}, {R.drawable.neko_folder_mask, R.drawable.neko_folder_mask_on}, {R.drawable.neko_folder_party, R.drawable.neko_folder_party_on},
            {R.drawable.neko_folder_trade, R.drawable.neko_folder_trade_on}, {R.drawable.neko_folder_work, R.drawable.neko_folder_work_on}, {R.drawable.neko_folder_bell, R.drawable.neko_folder_bell_on},
            {R.drawable.neko_tab_channel, R.drawable.neko_tab_channel_on}, {R.drawable.neko_tab_folder, R.drawable.neko_tab_folder_on}, {R.drawable.neko_folder_setup, R.drawable.neko_folder_setup_on},
            {R.drawable.neko_folder_poop, R.drawable.neko_folder_poop_on}, {R.drawable.neko_tab_admin, R.drawable.neko_tab_admin_on}, {R.drawable.neko_tab_secret, R.drawable.neko_tab_secret_on},
    };
    private static final Object ROW = new Object();

    /** The emoji by the id of the folder, "" without one. A folder that is missing was loaded before this app kept the icons. */
    private static final UserMap<Integer, String> KNOWN = new UserMap<>((user, into) -> {
        try (Cursor c = NekoDb.db().rawQuery("SELECT folder_id, emoji FROM folder_icon WHERE user_id=?", new String[]{"" + user})) {
            while (c.moveToNext()) into.putIfAbsent(c.getInt(0), c.getString(1));
        }
    });

    static {
        KNOWN.listen(account -> Tabs.changed());
    }

    private FolderIcons() {
    }

    /** Early, so that the tabs do not change their icons at the start. */
    static void load(int account) {
        KNOWN.of(account);
    }

    static String of(int account, int folder) {
        return KNOWN.of(account).getOrDefault(folder, "");
    }

    /** -1 without an icon, or with an emoji that is none. */
    static int indexOf(String emoji) {
        final String plain = emoji.replace("\uFE0F", "");
        for (int i = 0; i < EMOJI.length; i++) {
            if (EMOJI[i].equals(plain)) return i;
        }
        return -1;
    }

    /** Outline and filled, or null. */
    static int[] picture(String emoji) {
        final int index = indexOf(emoji);
        return index < 0 ? null : PICTURES[index];
    }

    static void set(int account, int folder, String emoji) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        KNOWN.of(account).put(folder, emoji);
        NekoDb.write(db -> db.execSQL("REPLACE INTO folder_icon VALUES(?,?,?)", new Object[]{user, folder, emoji}));
        KNOWN.tell(account);
    }

    public static void removed(int account, int folder) {
        final long user = UserConfig.getInstance(account).getClientUserId();
        KNOWN.of(account).remove(folder);
        Tabs.dropFolders(account, id -> id == folder);
        NekoDb.write(db -> db.execSQL("DELETE FROM folder_icon WHERE user_id=" + user + " AND folder_id=" + folder));
    }

    /** All folders as the server has them. */
    public static void loaded(int account, List<TLRPC.DialogFilter> folders) {
        final Map<Integer, String> now = new HashMap<>();
        for (TLRPC.DialogFilter f : folders) {
            if (!(f instanceof TLRPC.TL_dialogFilterDefault)) now.put(f.id, f.emoticon == null ? "" : f.emoticon);
        }
        AndroidUtilities.runOnUIThread(() -> Tabs.dropFolders(account, id -> !now.containsKey(id)));
        final Map<Integer, String> known = KNOWN.of(account);
        if (now.equals(known)) return;
        final long user = UserConfig.getInstance(account).getClientUserId();
        known.keySet().retainAll(now.keySet());
        known.putAll(now);
        NekoDb.write(db -> {
            db.execSQL("DELETE FROM folder_icon WHERE user_id=" + user);
            for (Map.Entry<Integer, String> e : now.entrySet()) db.execSQL("INSERT INTO folder_icon VALUES(?,?,?)", new Object[]{user, e.getKey(), e.getValue()});
        });
        AndroidUtilities.runOnUIThread(() -> KNOWN.tell(account));
    }

    /** Asks the server once for the icons of folders that were loaded earlier. */
    public static void check(int account) {
        load(account);
        // behind the reading that has just begun
        NekoDb.queue.postRunnable(() -> AndroidUtilities.runOnUIThread(() -> {
            final MessagesController mc = MessagesController.getInstance(account);
            for (DialogFilter f : mc.dialogFilters) {
                if (f.isDefault() || KNOWN.of(account).containsKey(f.id)) continue;
                mc.loadRemoteFilters(true);
                return;
            }
        }));
    }

    /** Before a folder is sent to the server. */
    public static void send(int account, TLRPC.DialogFilter folder, boolean creating) {
        final String emoji = of(account, folder.id);
        if (creating && emoji.isEmpty()) set(account, folder.id, emoji);
        if (emoji.isEmpty()) return;
        folder.flags |= TLObject.FLAG_25;
        folder.emoticon = emoji;
    }

    /** In a row of the page with all folders, between the handle and the name. */
    public static void show(FrameLayout row, View name, View info, int account, DialogFilter folder) {
        ImageView icon = row.findViewWithTag(ROW);
        if (icon == null) {
            final boolean rtl = LocaleController.isRTL;
            icon = new ImageView(row.getContext());
            icon.setTag(ROW);
            ThemeBind.colorFilter(icon, Theme.key_stickers_menu, PorterDuff.Mode.SRC_IN);
            row.addView(icon, LayoutHelper.createFrame(24, 24, (rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL, 64, 0, 64, 0));
            for (View text : new View[]{name, info}) {
                final ViewGroup.MarginLayoutParams place = (ViewGroup.MarginLayoutParams) text.getLayoutParams();
                if (rtl) place.rightMargin += dp(34);
                else place.leftMargin += dp(34);
            }
        }
        icon.setImageResource(TabTitle.icons(account, folder)[0]);
    }
}
