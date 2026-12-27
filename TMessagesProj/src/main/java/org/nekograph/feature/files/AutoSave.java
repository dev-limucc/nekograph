package org.nekograph.feature.files;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;

import org.nekograph.core.Setting;
import org.nekograph.design.Notes;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.lock.HiddenAccounts;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.Stories.StoriesController;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Voice messages and round videos that come in, and stories of others that are looked at, are saved by themselves. */
public final class AutoSave {

    private static final int VOICE = 1, ROUND = 2, STORY = 4, REMEMBERED = 500;
    public static final Setting kinds = Setting.flags("autosave", R.string.NekoAutoSave, 0, R.string.AttachAudio, R.string.AttachRound, R.string.AutoDownloadStories).info(R.string.NekoAutoSaveInfo).keywords("automatic voice round video story download");

    /** The same message can come in several updates. */
    private static final Set<String> DONE = new HashSet<>();
    private static TL_stories.StoryItem shown;

    private AutoSave() {
    }

    public static void came(int account, long dialog, List<MessageObject> messages) {
        if (!kinds.on() || !may(account, dialog)) return;
        for (MessageObject m : messages) {
            final int kind = m.isVoice() ? VOICE : m.isRoundVideo() ? ROUND : 0;
            if ((kinds.get() & kind) == 0 || m.isOut() || !FileSave.can(m) || m.messageOwner.media.ttl_seconds != 0) continue;
            if (!DownloadController.getInstance(account).canDownloadMedia(m)) continue;
            if (isNew(account + "_" + dialog + "_" + m.getId())) FileSave.save(Collections.singletonList(m), FileSave.Place.FITTING, Notes.NONE);
        }
    }

    /** A story is on the screen; called with every frame. */
    public static void seen(int account, long dialog, TL_stories.StoryItem story) {
        if (story == shown || (kinds.get() & STORY) == 0) return;
        shown = story;
        if (story.out || story instanceof StoriesController.BotPreview || dialog == UserConfig.getInstance(account).getClientUserId() || !may(account, dialog)) return;
        if (isNew(account + "_" + dialog + "_story" + story.id)) FileSave.saveOnce(account, story);
    }

    private static boolean isNew(String name) {
        if (DONE.size() >= REMEMBERED) DONE.clear();
        return DONE.add(name);
    }

    /** Nobody is there who could be asked for the right to write. */
    private static boolean may(int account, long dialog) {
        if (HiddenAccounts.isHidden(account) || Locks.isGuarded(account, dialog) || DialogObject.isEncryptedDialog(dialog)) return false;
        return Build.VERSION.SDK_INT >= 29 || ApplicationLoader.applicationContext.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }
}
