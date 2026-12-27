package org.nekograph.feature.tabs;

import android.annotation.SuppressLint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import org.nekograph.Hook;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.MainTabsLayout;

/** The bottom tabs: a flick up does the same as holding the tab. */
public final class TabGestures {

    private static final float SPEED = 1000;

    private TabGestures() {
    }

    public static void add(BaseFragment page, MainTabsLayout bar, View[] tabs, View settings) {
        settings.setOnLongClickListener(v -> page.presentFragment(Hook.settingsPage(Hook.SETTINGS_ROW)));
        bar.addTabToIgnoreClick(settings);
        for (View tab : tabs) flick(tab);
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void flick(View tab) {
        final GestureDetector detector = new GestureDetector(tab.getContext(), new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent down, MotionEvent up, float x, float y) {
                if (y > -SPEED || Math.abs(x) > -y) return false;
                tab.post(tab::performLongClick);
                return true;
            }
        });
        tab.setOnTouchListener((v, event) -> {
            // the tab must not take the end of a flick for a tap
            if (detector.onTouchEvent(event)) event.setAction(MotionEvent.ACTION_CANCEL);
            return false;
        });
    }
}
