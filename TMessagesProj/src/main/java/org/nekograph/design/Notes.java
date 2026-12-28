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
import java.util.function.Consumer;

/** Short notes at the bottom of what is open now: the page that asked for something may be closed when it is done. */
public final class Notes {

    public static final Notes HERE = new Notes(null, null, null);
    /** For what happens by itself. */
    public static final Notes NONE = new Notes(null, null, null);

    private final FrameLayout box;
    private final Theme.ResourcesProvider colors;
    private final Consumer<Boolean> end;

    private Notes(FrameLayout box, Theme.ResourcesProvider colors, Consumer<Boolean> end) {
        this.box = box;
        this.colors = colors;
        this.end = end;
    }

    /** For a viewer that covers the pages. */
    public static Notes over(FrameLayout box, Theme.ResourcesProvider colors) {
        return new Notes(box, colors, null);
    }

    /** The same notes; end hears when it is over, and whether it went well. */
    public Notes then(Consumer<Boolean> end) {
        return new Notes(box, colors, end);
    }

    /** Without a word to the user. */
    public void ended(boolean well) {
        if (end != null) end.accept(well);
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
        show((notes, colors) -> notes.createSimpleBulletin(R.raw.ic_download, getString(text)));
    }

    public void good(CharSequence text) {
        show((notes, colors) -> notes.createSimpleBulletin(R.raw.ic_download, text));
        ended(true);
    }

    public void tip(CharSequence text) {
        show((notes, colors) -> notes.createSimpleBulletin(R.raw.chats_infotip, text));
    }

    public void bad(CharSequence text) {
        show((notes, colors) -> notes.createErrorBulletin(text));
        ended(false);
    }

    public void saved(BulletinFactory.FileType kind, int count) {
        show((notes, colors) -> notes.createDownloadBulletin(kind, count, colors));
        ended(true);
    }
}
