package org.nekograph;

import android.util.Log;
import android.util.Pair;

import org.nekograph.core.Section;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** From the first page of the settings: opens every entry as a tap does, one after another, and every page that a row leads to. */
final class WalkTest {

    /** These open another app. */
    private static final Set<String> OUTSIDE = new HashSet<>(Arrays.asList("ai_sent", "special_sound"));

    private final BaseFragment from = LaunchActivity.getLastFragment();
    private final List<Pair<String, Runnable>> doors = new ArrayList<>();
    private final StringBuilder seen = new StringBuilder(), shut = new StringBuilder();

    static String run() {
        final WalkTest walk = new WalkTest();
        for (Section s : SettingsRegistry.sections()) {
            if (s.isEmpty()) continue;
            if (!s.inline) walk.doors.add(new Pair<>(s.id, () -> NekoSettingsActivity.open(walk.from, s)));
            for (Section.Group g : s.groups) {
                for (Setting one : g.settings) {
                    if (one.control == Setting.Control.OPEN && one.isVisible() && !OUTSIDE.contains(one.key)) walk.doors.add(new Pair<>(one.key, () -> one.open.run(walk.from)));
                }
            }
        }
        walk.next(0);
        return "walk " + walk.doors.size();
    }

    private void next(int i) {
        if (i == doors.size()) {
            Log.i("NekoTest", "walked " + i + "; opened nothing: " + shut + "; pages: " + seen);
            return;
        }
        final String name = doors.get(i).first;
        Log.i("NekoTest", "door " + name);
        doors.get(i).second.run();
        AndroidUtilities.runOnUIThread(() -> {
            final BaseFragment top = LaunchActivity.getLastFragment();
            if (top != from) {
                seen.append(name).append('=').append(top.getClass().getSimpleName()).append(' ');
                top.finishFragment(false);
            } else if (from.getVisibleDialog() != null) {
                seen.append(name).append("=dialog ");
                from.dismissCurrentDialog();
            } else shut.append(name).append(' ');
            AndroidUtilities.runOnUIThread(() -> next(i + 1), 150);
        }, 450);
    }
}
