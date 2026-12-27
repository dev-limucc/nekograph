package org.nekograph.design;

import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

public final class Pages {

    private Pages() {
    }

    /** Builds the pages below the open one again, after a setting that changes how they look. */
    public static void rebuild() {
        final BaseFragment page = LaunchActivity.getLastFragment();
        if (page != null && page.getParentLayout() != null) page.getParentLayout().rebuildAllFragmentViews(false, false);
    }
}
