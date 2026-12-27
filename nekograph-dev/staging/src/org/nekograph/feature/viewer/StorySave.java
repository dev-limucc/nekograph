package org.nekograph.feature.viewer;

import android.widget.FrameLayout;

import org.nekograph.core.Setting;
import org.nekograph.design.Notes;
import org.nekograph.feature.download.FileSave;
import org.telegram.messenger.R;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.ActionBar.Theme;

/** "Save to gallery" for the stories of others. */
public final class StorySave {

    public static final Setting on = Setting.toggle("save_stories", R.string.NekoStorySave, true).info(R.string.NekoStorySaveInfo).keywords("story download gallery");

    private StorySave() {
    }

    /** @return false when it has no file */
    public static boolean load(int account, TL_stories.StoryItem story, FrameLayout box, Theme.ResourcesProvider colors) {
        return FileSave.save(account, story, Notes.over(box, colors));
    }
}
