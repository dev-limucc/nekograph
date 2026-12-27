package org.nekograph.design.glass;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import org.nekograph.Proof;
import org.telegram.messenger.R;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.List;

/** Every switch on the page in front: tapped, its drop flows to the other side; held, it swells; then it rests. Each is tapped twice and is as before. */
public final class FlowTest {

    private static final int TIME = 900, HELD = 500;

    private static Switch now;
    private static float widest;
    private static int between, seen;

    private static final ViewTreeObserver.OnPreDrawListener WATCH = () -> {
        final GlassBead bead = now == null ? null : (GlassBead) now.getTag(R.id.neko_glass_bead);
        if (bead == null) return true;
        final float middle = (bead.left.at + bead.right.at) / 2 / now.getWidth();
        if (middle > .35f && middle < .65f) between++;
        widest = Math.max(widest, (bead.right.at - bead.left.at) / now.getWidth());
        return true;
    };

    private FlowTest() {
    }

    public static String run() {
        final Proof proof = new Proof("flow");
        final View page = LaunchActivity.getLastFragment().getFragmentView();
        final List<Switch> all = new ArrayList<>();
        collect(page, all);
        seen = 0;
        proof.then(0, () -> page.getViewTreeObserver().addOnPreDrawListener(WATCH));
        for (Switch one : all) {
            final View row = row(one);
            if (row == null || !row.isEnabled() || name(row).isEmpty()) continue;
            for (int i = 0; i < 2; i++) {
                final boolean[] was = new boolean[1];
                proof.then(0, () -> {
                    now = one;
                    was[0] = one.isChecked();
                    widest = between = 0;
                    Proof.row(name(row));
                }).then(TIME, () -> {
                    if (LaunchActivity.getLastFragment().getVisibleDialog() != null) {
                        LaunchActivity.getLastFragment().getVisibleDialog().dismiss();
                        Proof.say(name(row) + ": asks first");
                        return;
                    }
                    if (one.isChecked() == was[0]) {
                        Proof.say(name(row) + ": stays as it is");
                        return;
                    }
                    seen++;
                    final boolean glass = Glass.on();
                    Proof.that(glass == between > 0, name(row) + (glass ? ": the drop is seen on its way" : ": without glass nothing flows"), between + " pictures of it");
                    if (glass) Proof.that(widest > .5f, name(row) + ": and stretches", widest);
                });
            }
        }
        if (Glass.on() && !all.isEmpty()) proof.then(0, () -> row(all.get(0)).setPressed(true)).then(HELD, () -> {
            Proof.that(press(all.get(0)) > .95f, "held, the drop swells", press(all.get(0)));
            row(all.get(0)).setPressed(false);
        }).then(TIME, () -> Proof.that(press(all.get(0)) == 0, "let go, it is as before", press(all.get(0))));
        proof.then(0, () -> {
            now = null;
            page.getViewTreeObserver().removeOnPreDrawListener(WATCH);
            Proof.that(seen > 0, "there are switches here", all.size() + ", changed " + seen + " times");
        });
        return proof.run();
    }

    private static float press(Switch one) {
        return GlassBead.of(one).hold.press.at;
    }

    private static void collect(View in, List<Switch> to) {
        if (in.getVisibility() != View.VISIBLE) return;
        if (in instanceof Switch) to.add((Switch) in);
        for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) collect(((ViewGroup) in).getChildAt(i), to);
    }

    /** The row of a list that it is in. */
    private static View row(View view) {
        while (view != null && !(view.getParent() instanceof RecyclerListView)) view = view.getParent() instanceof View ? (View) view.getParent() : null;
        return view;
    }

    private static String name(View row) {
        final View text = Proof.find(row, v -> v instanceof TextView && ((TextView) v).getText().length() > 0);
        return text == null ? "" : ((TextView) text).getText().toString();
    }
}
