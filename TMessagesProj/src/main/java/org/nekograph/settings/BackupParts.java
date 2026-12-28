package org.nekograph.settings;

import org.nekograph.core.BackupPart;
import org.nekograph.core.BackupRows;
import org.nekograph.core.NekoBackup;
import org.nekograph.core.Setting;
import org.nekograph.feature.drafts.DraftTexts;
import org.nekograph.feature.emoji.FavoriteEmojis;
import org.nekograph.feature.general.ThemeBackup;
import org.nekograph.feature.hashtag.HashtagsActivity;
import org.nekograph.feature.links.QuickLinks;
import org.nekograph.feature.lock.LockBackup;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.tabs.Tabs;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** What a backup is made of, in Telegraph's order. */
final class BackupParts {

    private static final String LOCKS = "locks";
    private static final String NOBODY = "DELETE FROM person_watch WHERE IFNULL(special_since, 0)=0 AND IFNULL(tracked_since, 0)=0";

    /** Rests on the hidden section being open, for it tells which chats are hidden. */
    private static final BackupPart locks = BackupPart.account(LOCKS, R.string.NekoPartLocks).own(LOCKS, new LockBackup());

    private BackupParts() {
    }

    private static List<BackupPart> app() {
        final List<BackupPart> parts = new ArrayList<>();
        Collections.addAll(parts,
                BackupPart.app("quick_links", R.string.NekoLinks).settings(QuickLinks.store),
                BackupPart.app("categories", R.string.NekoPartCategories)
                        .rows(BackupRows.of("category").then("DELETE FROM category_chat WHERE category_id NOT IN(SELECT id FROM category)")),
                BackupPart.app("queues", R.string.NekoPartQueues)
                        .rows(BackupRows.of("download_queue").then("UPDATE download_item SET queue_id=1 WHERE queue_id NOT IN(SELECT id FROM download_queue)"))
                        .own("state", new StoredValues(account -> Setting.prefs()).numbers(1, Integer.MAX_VALUE, "downloads_default_queue").flags("downloads_scheduled")),
                BackupPart.app("emojis", R.string.NekoPartEmojis).settings(FavoriteEmojis.saved),
                BackupPart.app("drafts", R.string.NekoDrafts).settings(DraftTexts.store),
                BackupPart.app("themes", R.string.NekoPartThemes).own("files", new ThemeBackup()),
                BackupPart.app("items", R.string.NekoPartItems).settings(BackupParts::isItems));
        parts.add(0, BackupPart.app("settings", R.string.NekoSettings).rest(parts).silentAbout(LockSettings.HIDDEN, LockSettings.ACCOUNTS));
        return parts;
    }

    private static List<BackupPart> account() {
        final List<BackupPart> parts = new ArrayList<>();
        Collections.addAll(parts,
                BackupPart.account("special", R.string.NekoSpTitle)
                        .rows(BackupRows.of("person_watch").only("special_since!=0", "UPDATE person_watch SET special=0, special_since=0", "person_id", "special", "special_since").then(NOBODY)),
                BackupPart.account("tracker", R.string.NekoTrTitle)
                        .rows(BackupRows.of("person_watch").only("tracked_since!=0", "UPDATE person_watch SET tracked_since=0", "person_id", "tracked_since").then(NOBODY), BackupRows.of("online_time")),
                BackupPart.account("changes", R.string.NekoPeTitle).rows(BackupRows.of("person_event")),
                BackupPart.account("chats", R.string.NekoChatSettings).rows(BackupRows.of("chat_flags"), BackupRows.of("bookmark")),
                BackupPart.account("category_chats", R.string.NekoPartCategoryChats)
                        .rows(BackupRows.of("category").missing("id IN(SELECT category_id FROM category_chat WHERE user_id=?)"), BackupRows.of("category_chat")),
                BackupPart.account("queue_files", R.string.NekoPartQueueFiles)
                        .rows(BackupRows.of("download_queue").missing("id IN(SELECT queue_id FROM download_item WHERE user_id=?)"), BackupRows.of("download_item")),
                BackupPart.account("favorites", R.string.NekoFavMessages).rows(BackupRows.of("favorite_message")),
                BackupPart.account("telegram", R.string.NekoPartTelegram).own("app", telegram()).own("account", telegramOfAccount()).own("themes", new ThemeChoice()),
                BackupPart.account("folders", R.string.Filters).settings(Tabs.order, Tabs.hidden, Tabs.unreadFirst, Tabs.last, Tabs.pins),
                BackupPart.account("hashtags", R.string.NekoTags).settings(HashtagsActivity.saved));
        parts.add(BackupPart.account("settings", R.string.NekoPartAccount).rest(parts));
        return parts;
    }

    /** What Telegram's own settings pages keep; nothing about servers, codes and logins. */
    private static StoredValues telegram() {
        final StoredValues values = new StoredValues(account -> MessagesController.getGlobalMainSettings())
                .flags("raise_to_listen", "raise_to_speak", "next_media_on_tap", "record_via_sco", "adaptableBrowser", "onlyLocalInstantView", "direct_share", "shuffleMusic", "playOrderReversed", "inappCamera",
                        "allowBigEmoji", "useSystemEmoji", "streamMedia", "saveStreamMedia", "streamAllVideo", "streamMkv", "pauseMusicOnRecord", "pauseMusicOnMedia", "suggestAnimatedEmoji", "sortContactsByName",
                        "sortFilesByName", "useThreeLinesLayout", "archiveHidden", "disableVoiceAudioEffects", "noiseSupression", "updateStickersOrderOnSend", "photoViewerBlur", "photoHighQualityDefault", "photoLiveDefault",
                        "view_animations", "send_by_enter", "callmiconstart")
                .numbers(12, 30, "fons_size", "iv_font_size").numbers(0, 17, "bubbleRadius").numbers(0, 2, "repeatMode", "suggestStickers", "distanceSystemType").numbers(0, 3, "mapPreviewType")
                .numbers(0, 100, "searchEngineType", "lite_mode_battery_level").numbers(0, 6, "keep_media").numbers(-1, 5, "ChatSwipeAction").numbers(2, 9, "mediaColumnsCount", "storiesColumnsCount")
                .numbers(0, Integer.MAX_VALUE, "lite_mode6");
        for (String kind : new String[]{"user", "groups", "channels"}) {
            values.flags(kind + "_save_gallery_photo", kind + "_save_gallery_video").longs(kind + "_save_gallery_limitVideo");
        }
        return values;
    }

    /** When files load by themselves. */
    private static StoredValues telegramOfAccount() {
        return new StoredValues(MessagesController::getMainSettings).texts("mobilePreset", "wifiPreset", "roamingPreset").numbers(0, 3, "currentMobilePreset", "currentWifiPreset", "currentRoamingPreset");
    }

    static List<BackupPart> of(int account, boolean ofAccount) {
        final List<BackupPart> parts = ofAccount ? account() : app();
        if (ofAccount && Locks.isOpen(account)) parts.add(locks);
        return parts;
    }

    /** Those of the file that {@link CleanStart} has written, with nothing but what it has changed. */
    static List<BackupPart> of(List<Setting> changed, boolean ofAccount) {
        if (ofAccount) return Arrays.asList(BackupPart.account("settings", R.string.NekoPartAccount).settings(changed::contains),
                BackupPart.account("telegram", R.string.NekoPartTelegram).own("themes", new ThemeChoice()));
        return Arrays.asList(BackupPart.app("settings", R.string.NekoSettings).settings(s -> changed.contains(s) && !isItems(s)),
                BackupPart.app("items", R.string.NekoPartItems).settings(s -> changed.contains(s) && isItems(s)));
    }

    private static boolean isItems(Setting s) {
        return s.key.startsWith("items_");
    }

    /** Is not ticked before somebody does it. */
    static boolean isSecret(BackupPart part) {
        return part == locks;
    }

    /** The chats that the file tells to be hidden or locked. */
    static Set<Long> secret(NekoBackup backup) {
        return LockBackup.chats(backup.own(locks, LOCKS));
    }
}
