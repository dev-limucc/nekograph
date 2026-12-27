package org.nekograph.design;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SectionsScrollView;

/** A page that scrolls as one piece: fields and texts in a box, which gives them the look of rounded sections. */
public abstract class ScrollPage extends BarPage {

    protected LinearLayout box;
    private SectionsScrollView scroll;

    /** Puts everything into {@link #box}. */
    protected abstract void fillBox(Context context);

    protected FrameLayout createRoot(Context context) {
        return new FrameLayout(context);
    }

    @Override
    protected final SectionsScrollView getScrollViewForSimpleGlass() {
        return scroll;
    }

    @Override
    public View createView(Context context) {
        fillBar();
        final FrameLayout root = createRoot(context);
        fragmentView = root;
        ThemeBind.backgroundColor(root, Theme.key_windowBackgroundGray, resourceProvider);
        box = new SectionsScrollView.SectionsLinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        scroll = new SectionsScrollView(context, box, resourceProvider);
        scroll.setDrawBackground(true);
        scroll.addView(box);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        fillBox(context);
        return root;
    }
}
