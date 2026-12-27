package org.nekograph.feature.files;

import org.nekograph.feature.profile.ProfileTabs;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;

import java.util.function.Predicate;
import java.util.function.Supplier;

/** The tabs of the file manager in their order. */
enum MediaKind {

    MEDIA(MediaDataController.MEDIA_PHOTOVIDEO, TLRPC.TL_inputMessagesFilterPhotoVideo::new, R.string.SharedMediaTab2, R.drawable.neko_media_media, m -> true),
    PHOTOS(MediaDataController.MEDIA_PHOTOVIDEO, TLRPC.TL_inputMessagesFilterPhotos::new, R.string.NekoFilesPhotos, R.drawable.neko_media_photos, m -> !MessageObject.isVideoMessage(m)),
    VIDEOS(MediaDataController.MEDIA_PHOTOVIDEO, TLRPC.TL_inputMessagesFilterVideo::new, R.string.NekoFilesVideos, R.drawable.neko_media_videos, MessageObject::isVideoMessage),
    GIFS(MediaDataController.MEDIA_GIF, TLRPC.TL_inputMessagesFilterGif::new, R.string.SharedGIFsTab2, R.drawable.neko_media_gifs, m -> true),
    FILES(MediaDataController.MEDIA_FILE, TLRPC.TL_inputMessagesFilterDocument::new, R.string.SharedFilesTab2, R.drawable.neko_media_files, m -> true),
    LINKS(MediaDataController.MEDIA_URL, TLRPC.TL_inputMessagesFilterUrl::new, R.string.SharedLinksTab2, R.drawable.neko_media_links, m -> true),
    MUSIC(MediaDataController.MEDIA_MUSIC, TLRPC.TL_inputMessagesFilterMusic::new, R.string.SharedMusicTab2, R.drawable.neko_media_music, m -> true),
    VOICE(MediaDataController.MEDIA_AUDIO, TLRPC.TL_inputMessagesFilterVoice::new, R.string.SharedVoiceTab2, R.drawable.neko_media_voice, m -> !MessageObject.isRoundVideoMessage(m)),
    ROUND(MediaDataController.MEDIA_AUDIO, TLRPC.TL_inputMessagesFilterRoundVideo::new, R.string.NekoFilesRound, R.drawable.neko_media_round, MessageObject::isRoundVideoMessage);

    final int stored, title, icon;
    final Supplier<TLRPC.MessagesFilter> onServer;
    final Predicate<TLRPC.Message> fits;

    MediaKind(int stored, Supplier<TLRPC.MessagesFilter> onServer, int title, int icon, Predicate<TLRPC.Message> fits) {
        this.stored = stored;
        this.onServer = onServer;
        this.title = title;
        this.icon = icon;
        this.fits = fits;
    }

    /** The kind that a tab of the media in a profile shows; null for members, stories and the like. */
    static MediaKind ofTab(int tab) {
        if (tab == ProfileTabs.PHOTOS) return PHOTOS;
        if (tab == ProfileTabs.VIDEOS) return VIDEOS;
        for (MediaKind kind : values()) if (kind.stored == tab) return kind;
        return null;
    }

    boolean isGrid() {
        return ordinal() <= GIFS.ordinal();
    }

    boolean hasSearch() {
        return this == FILES || this == LINKS || this == MUSIC;
    }

    boolean hasFilter() {
        return this != LINKS;
    }
}
