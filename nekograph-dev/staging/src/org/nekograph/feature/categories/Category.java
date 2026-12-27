package org.nekograph.feature.categories;

import org.telegram.messenger.R;

/** A group of chats made by hand. Name, icon and place are the same for all accounts, the chats in it are not. */
public final class Category {

    /** The database keeps the place in this list: only add to its end. */
    static final int[] ICONS = {
            R.drawable.neko_categories, R.drawable.msg_folders, R.drawable.neko_tab_user, R.drawable.neko_tab_group, R.drawable.neko_tab_channel, R.drawable.neko_tab_bot,
            R.drawable.neko_tab_favorite, R.drawable.neko_tab_admin, R.drawable.neko_tab_secret, R.drawable.msg_home, R.drawable.msg_work, R.drawable.msg_jobtitle,
            R.drawable.msg_emoji_smiles, R.drawable.msg_emoji_cat, R.drawable.msg_emoji_food, R.drawable.msg_emoji_activities, R.drawable.msg_emoji_travel, R.drawable.msg_emoji_objects,
            R.drawable.msg_emoji_flags, R.drawable.msg_emoji_question, R.drawable.msg_reactions, R.drawable.msg_calls, R.drawable.msg_videocall, R.drawable.msg_camera,
            R.drawable.msg_gallery, R.drawable.msg_video, R.drawable.msg_tone_on, R.drawable.msg_voicechat, R.drawable.msg_message, R.drawable.msg_msgbubble3,
            R.drawable.msg_discussion, R.drawable.msg_mention, R.drawable.menu_hashtag, R.drawable.msg_link, R.drawable.msg_language, R.drawable.msg_translate,
            R.drawable.msg_location, R.drawable.msg_map, R.drawable.msg_calendar2, R.drawable.msg_recent, R.drawable.msg_notifications, R.drawable.msg_mute,
            R.drawable.msg_pin, R.drawable.msg_saved, R.drawable.menu_browser_bookmarks, R.drawable.msg_archive, R.drawable.msg_download, R.drawable.msg_sendfile,
            R.drawable.msg_payment_card, R.drawable.msg_payment_delivery, R.drawable.menu_shop, R.drawable.menu_gift, R.drawable.menu_birthday, R.drawable.menu_lightbulb,
            R.drawable.msg_palette, R.drawable.msg_customize, R.drawable.msg_settings, R.drawable.msg_stats, R.drawable.msg_speed, R.drawable.msg_secret,
            R.drawable.msg_permissions, R.drawable.msg_spoiler, R.drawable.msg_mask, R.drawable.msg_rate_up,
            R.drawable.msg_fave, R.drawable.msg_groups, R.drawable.msg_channel, R.drawable.msg_bots, R.drawable.msg_admins, R.drawable.msg_contacts,
            R.drawable.msg_online, R.drawable.msg_emoji_gem, R.drawable.msg_emoji_stickers, R.drawable.msg_sticker, R.drawable.msg_gif, R.drawable.msg_photos,
            R.drawable.msg_background, R.drawable.msg_theme, R.drawable.msg_photoeditor, R.drawable.msg_voice_headphones, R.drawable.msg_newphone, R.drawable.menu_devices,
            R.drawable.msg_qrcode, R.drawable.msg_satellite, R.drawable.msg_log, R.drawable.msg_policy, R.drawable.msg_psa, R.drawable.msg_help,
            R.drawable.msg_info, R.drawable.msg_warning, R.drawable.msg_search, R.drawable.msg_autodelete, R.drawable.menu_cashtag, R.drawable.menu_website,
            R.drawable.menu_takeoff,
    };

    public final int id;
    public String name;
    int icon;

    Category(int id, String name, int icon) {
        this.id = id;
        this.name = name;
        this.icon = icon;
    }

    public int drawable() {
        return ICONS[icon < 0 || icon >= ICONS.length ? 0 : icon];
    }
}
