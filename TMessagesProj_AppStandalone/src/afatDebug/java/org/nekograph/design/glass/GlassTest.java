package org.nekograph.design.glass;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CheckBox2;
import org.telegram.ui.Components.CheckBoxSquare;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadioButton;
import org.telegram.ui.Components.SeekBarView;
import org.telegram.ui.Components.SlideChooseView;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

/** Every control of Telegram on one page. */
public final class GlassTest extends BaseFragment {

    private LinearLayout page;

    public static String open() {
        return "glass " + LaunchActivity.getLastFragment().presentFragment(new GlassTest());
    }

    public static String toggle() {
        final GlassTest t = (GlassTest) LaunchActivity.getLastFragment();
        for (int i = 0; i < t.page.getChildCount(); i++) {
            if (!(t.page.getChildAt(i) instanceof LinearLayout)) continue;
            final LinearLayout row = (LinearLayout) t.page.getChildAt(i);
            for (int j = 0; j < row.getChildCount(); j++) {
                final View v = row.getChildAt(j);
                if (v instanceof Switch) ((Switch) v).setChecked(!((Switch) v).isChecked(), true);
                if (v instanceof CheckBoxSquare) ((CheckBoxSquare) v).setChecked(!((CheckBoxSquare) v).isChecked(), true);
                if (v instanceof CheckBox2) ((CheckBox2) v).setChecked(!((CheckBox2) v).isChecked(), true);
                if (v instanceof RadioButton) ((RadioButton) v).setChecked(!((RadioButton) v).isChecked(), true);
            }
        }
        return "toggled";
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Controls");
        page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(24), dp(16), 0);
        page.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        final LinearLayout switches = row(context), squares = row(context), rounds = row(context), radios = row(context);
        for (int i = 0; i < 4; i++) {
            final boolean on = i % 2 == 1;
            final Switch s = new Switch(context);
            s.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
            s.setChecked(on, false);
            switches.addView(s, LayoutHelper.createLinear(37, 20, 0, 0, 32, 0));
            final CheckBoxSquare q = new CheckBoxSquare(context, i > 1);
            q.setChecked(on, false);
            squares.addView(q, LayoutHelper.createLinear(18, 18, 0, 0, 50, 0));
            final CheckBox2 c = new CheckBox2(context, 21);
            c.setColor(i > 1 ? Theme.key_radioBackgroundChecked : -1, i > 1 ? Theme.key_checkboxDisabled : Theme.key_windowBackgroundWhite, Theme.key_checkboxCheck);
            c.setDrawUnchecked(true);
            c.setDrawBackgroundAsArc(i > 1 ? 10 : 3);
            c.setChecked(on, false);
            rounds.addView(c, LayoutHelper.createLinear(24, 24, 0, 0, 44, 0));
            final RadioButton r = new RadioButton(context);
            r.setSize(dp(20));
            r.setColor(Theme.getColor(Theme.key_radioBackground), Theme.getColor(Theme.key_radioBackgroundChecked));
            r.setChecked(on, false);
            radios.addView(r, LayoutHelper.createLinear(22, 22, 0, 0, 46, 0));
        }
        final SeekBarView seek = new SeekBarView(context);
        page.addView(seek, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 38, 0, 12, 0, 0));
        seek.setReportChanges(true);
        seek.setProgress(.4f);
        final SlideChooseView steps = new SlideChooseView(context);
        steps.setOptions(1, "Low", "Medium", "High", "Highest");
        page.addView(steps, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 74, 0, 12, 0, 0));
        for (int i = 0; i < 3; i++) {
            final ButtonWithCounterView b = new ButtonWithCounterView(context, i < 2, null);
            b.setText(i == 0 ? "Round button" : i == 1 ? "Button" : "Text button", false);
            if (i == 0) b.setRoundRadius(24);
            b.setOnClickListener(v -> {
            });
            page.addView(b, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 12, 12, 12, 0));
        }
        final FrameLayout root = new FrameLayout(context);
        root.addView(page, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        return fragmentView = root;
    }

    private LinearLayout row(Context context) {
        final LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        page.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));
        return row;
    }
}
