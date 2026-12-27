package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.widget.FrameLayout;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.util.function.BiFunction;

/** Short notes at the bottom of what is open now: the page that asked for something may be closed when it is done. */
public final class Notes {

    public static final Notes HERE = new Notes(null, null);
    /** For what happens by itself. */
    public static final Notes NONE = new Notes(null, null);

    private final FrameLayout box;
    private final Theme.ResourcesProvider colors;

    private Notes(FrameLayout box, Theme.ResourcesProvider colors) {
        this.box = box;
        this.colors = colors;
    }

    /** For a viewer that covers the pages. */
    public static Notes over(FrameLayout box, Theme.ResourcesProvider colors) {
        return new Notes(box, colors);
    }

    private void show(BiFunction<BulletinFactory, Theme.ResourcesProvider, Bulletin> note) {
        if (this == NONE) return;
        if (box != null && box.isAttachedToWindow()) {
            note.apply(BulletinFactory.of(box, colors), colors).show();
            return;
        }
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page != null) note.apply(BulletinFactory.global(), page.getResourceProvider()).show();
    }

    public void loading(int text) {
        good(getString(text));
    }

    public void good(CharSequence text) {
        show((notes, colors) -> notes.createSimpleBulletin(R.raw.ic_download, text));
    }

    public void tip(CharSequence text) {
        show((notes, colors) -> notes.createSimpleBulletin(R.raw.chats_infotip, text));
    }

    public void bad(CharSequence text) {
        show((notes, colors) -> notes.createErrorBulletin(text));
    }

    public void saved(BulletinFactory.FileType kind, int count) {
        show((notes, colors) -> notes.createDownloadBulletin(kind, count, colors));
    }
}
