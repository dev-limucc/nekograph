package org.nekograph.feature.profile;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.util.Pair;

import org.nekograph.feature.files.FilesPage;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.Components.ScrollSlidingTextTabStrip;
import org.telegram.ui.Components.SharedMediaLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Order and visibility of the media tabs in a profile. The other tabs (members, stories, gifts…) keep their places.
 * Photos and Videos are tabs of the official media page: they show it with its own filter.
 */
public final class ProfileTabs {

    public static final int PHOTOS = 16, VIDEOS = 17;
    private static final int MEDIA = SharedMediaLayout.TAB_PHOTOVIDEO;
    private static final Map<String, Integer> TABS = new HashMap<>();

    public static final ItemSet ITEMS = new ItemSet("shared_media", R.string.NekoProfileTabs, R.string.NekoProfileTabsZone);

    static {
        add("media", MEDIA, R.string.SharedMediaTab2, R.drawable.msg_media);
        add("photos", PHOTOS, R.string.NekoFilesPhotos, R.drawable.msg_photos);
        add("videos", VIDEOS, R.string.NekoFilesVideos, R.drawable.msg_video);
        add("gifs", SharedMediaLayout.TAB_GIF, R.string.SharedGIFsTab2, R.drawable.msg_gif);
        add("files", SharedMediaLayout.TAB_FILES, R.string.SharedFilesTab2, R.drawable.msg_sendfile);
        add("links", SharedMediaLayout.TAB_LINKS, R.string.SharedLinksTab2, R.drawable.msg_link);
        add("audios", SharedMediaLayout.TAB_AUDIO, R.string.SharedMusicTab2, R.drawable.msg_played);
        add("voices", SharedMediaLayout.TAB_VOICE, R.string.SharedVoiceTab2, R.drawable.neko_media_voice);
    }

    private ProfileTabs() {
    }

    private static void add(String key, int tab, int title, int icon) {
        ITEMS.add(key, title, icon);
        TABS.put(key, tab);
    }

    /** The counts with 0 for every hidden tab; an official tab has the number of its media type. */
    public static int[] counts(int[] official) {
        final int[] counts = official.clone();
        for (Map.Entry<String, Integer> tab : TABS.entrySet()) {
            if (tab.getValue() < PHOTOS && !ITEMS.isShown(tab.getKey())) counts[tab.getValue()] = 0;
        }
        return counts;
    }

    private static boolean has(int tab, SharedMediaLayout.SharedMediaPreloader media) {
        if (media == null || !ITEMS.isShown(tab == PHOTOS ? "photos" : "videos")) return false;
        return media.getLastMediaCount()[tab == PHOTOS ? MediaDataController.MEDIA_PHOTOS_ONLY : MediaDataController.MEDIA_VIDEOS_ONLY] > 0;
    }

    public static boolean changed(ScrollSlidingTextTabStrip strip, SharedMediaLayout.SharedMediaPreloader media) {
        return has(PHOTOS, media) != strip.hasTab(PHOTOS) || has(VIDEOS, media) != strip.hasTab(VIDEOS);
    }

    public static void arrange(List<Pair<Integer, CharSequence>> tabs, SharedMediaLayout.SharedMediaPreloader media) {
        final int saved = indexOf(tabs, SharedMediaLayout.TAB_SAVED_MESSAGES), official = indexOf(tabs, MEDIA);
        int at = Math.max(saved, official) + 1;
        if (at == 0) at = firstPlace(tabs);
        if (has(VIDEOS, media)) tabs.add(at, new Pair<>(VIDEOS, getString(R.string.NekoFilesVideos)));
        if (has(PHOTOS, media)) tabs.add(at, new Pair<>(PHOTOS, getString(R.string.NekoFilesPhotos)));

        final List<Integer> places = new ArrayList<>();
        final Map<Integer, Pair<Integer, CharSequence>> found = new HashMap<>();
        for (int i = 0; i < tabs.size(); i++) {
            if (!TABS.containsValue(tabs.get(i).first)) continue;
            places.add(i);
            found.put(tabs.get(i).first, tabs.get(i));
        }
        if (official >= 0 && places.size() > 1) found.put(MEDIA, new Pair<>(MEDIA, getString(R.string.SharedMediaTab2)));
        int next = 0;
        for (ItemSet.Item item : ITEMS.resolve().get(0)) {
            final Pair<Integer, CharSequence> tab = found.get(TABS.get(item.key));
            if (tab != null) tabs.set(places.get(next++), tab);
        }
    }

    private static int indexOf(List<Pair<Integer, CharSequence>> tabs, int id) {
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).first == id) return i;
        }
        return -1;
    }

    private static int firstPlace(List<Pair<Integer, CharSequence>> tabs) {
        for (int i = 0; i < tabs.size(); i++) {
            if (TABS.containsValue(tabs.get(i).first)) return i;
        }
        return tabs.size();
    }

    /** The page that shows a tab. */
    public static int page(int tab) {
        return tab == PHOTOS || tab == VIDEOS ? MEDIA : tab;
    }

    /** The tab that stands for a page now. */
    public static int tab(ScrollSlidingTextTabStrip strip, int page, int filter) {
        if (page != MEDIA) return page;
        final int tab = filter == SharedMediaLayout.FILTER_PHOTOS_ONLY ? PHOTOS : filter == SharedMediaLayout.FILTER_VIDEOS_ONLY ? VIDEOS : MEDIA;
        return strip.hasTab(tab) ? tab : strip.hasTab(MEDIA) ? MEDIA : strip.getCurrentTabId();
    }

    public static int filter(int tab) {
        return tab == PHOTOS ? SharedMediaLayout.FILTER_PHOTOS_ONLY : tab == VIDEOS ? SharedMediaLayout.FILTER_VIDEOS_ONLY : SharedMediaLayout.FILTER_PHOTOS_AND_VIDEOS;
    }

    /** A held tab opens what it shows on a page of its own: the file manager with this chat, or all members. */
    public static boolean open(BaseFragment page, long dialog, int tab, TLRPC.ChatFull chat) {
        if (page == null) return false;
        if (tab != SharedMediaLayout.TAB_GROUPUSERS) return FilesPage.open(page, dialog, tab);
        final Bundle args = new Bundle();
        args.putLong("chat_id", -dialog);
        args.putInt("type", ChatUsersActivity.TYPE_USERS);
        final ChatUsersActivity members = new ChatUsersActivity(args);
        members.setInfo(chat);
        return page.presentFragment(members);
    }

    /** From one tab of the media page to the next: the page stays, only its filter changes. */
    public static void step(ScrollSlidingTextTabStrip strip, boolean forward) {
        if (strip.isAnimatingIndicator()) return;
        final int position = strip.getCurrentPosition() + (forward ? 1 : -1);
        strip.scrollTo(strip.getNextPageId(forward), position, strip.getTabsContainer().getChildAt(position));
    }

    /** Leaves a tab that was hidden in the settings. */
    public static void leaveHidden(ScrollSlidingTextTabStrip strip) {
        final int current = strip.getCurrentTabId();
        if (strip.getTabsCount() == 0 || strip.hasTab(current)) return;
        for (Map.Entry<String, Integer> tab : TABS.entrySet()) {
            if (tab.getValue() == current && !ITEMS.isShown(tab.getKey())) strip.setInitialTabId(strip.getFirstTabId());
        }
    }
}
