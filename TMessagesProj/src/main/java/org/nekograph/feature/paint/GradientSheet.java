package org.nekograph.feature.paint;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.core.widget.NestedScrollView;

import org.nekograph.design.Press;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.RadioColorCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ColorPicker;
import org.telegram.ui.Components.FilledTabsView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SeekBarView;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;
import org.telegram.utils.wallpaper.drawable.MotionBackgroundDrawable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Colours, pattern, movement and shape of a ground, each on its own tab. */
final class GradientSheet extends BottomSheet {

    private static final int PREVIEW = 150;
    private static final int LONGEST = 30;
    private static final float FASTEST = 10, SLOWEST = .1f;

    private final Gradient gradient;
    private final boolean ground;
    private final MotionBackgroundDrawable shown = new MotionBackgroundDrawable();
    private final View preview;
    private final FilledTabsView tabs;
    private final List<View> pages = new ArrayList<>();
    private final ButtonWithCounterView button;
    private ColorPicker picker;
    /** Another number makes the picker choose its first colour again; 1 would take room for a menu. */
    private int fills = 1;
    private PatternStrip patterns;
    private float tab;

    /** ground: for a painting that is open; it has its shape already and stands still. */
    GradientSheet(ChatActivity chat, Gradient start, boolean ground, Theme.ResourcesProvider colors, Consumer<Gradient> done) {
        super(chat.getParentActivity(), true, colors);
        fixNavigationBar();
        gradient = new Gradient(start);
        this.ground = ground;
        final Context context = getContext();

        final LinearLayout list = column(context);
        preview = new View(context);
        shown.setRoundRadius(dp(15));
        preview.setBackground(shown);
        preview.setContentDescription(getString(R.string.NekoPaintTurn));
        list.addView(preview, LayoutHelper.createLinear(PREVIEW, PREVIEW, Gravity.CENTER_HORIZONTAL, 0, 16, 0, 12));
        tabs = new FilledTabsView(context);
        colorTabs();
        list.addView(tabs, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40, 0, 0, 0, 12));

        final List<CharSequence> names = new ArrayList<>();
        names.add(getString(R.string.BackgroundColors));
        pages.add(colorsPage(context));
        names.add(getString(R.string.BackgroundPattern));
        pages.add(patternPage(context, chat.getCurrentAccount()));
        if (!ground && (chat.getCurrentChat() == null || ChatObject.canSendVideo(chat.getCurrentChat()))) {
            names.add(getString(R.string.NekoPaintMotion));
            pages.add(motionPage(context));
        }
        if (!ground) {
            names.add(getString(R.string.NekoPaintShape));
            pages.add(shapePage(context));
        }
        tabs.setTabs(names.toArray(new CharSequence[0]));
        tabs.onTabSelected(this::open);
        final FrameLayout page = new FrameLayout(context);
        for (View p : pages) {
            page.addView(p);
            p.setVisibility(p == pages.get(0) ? View.VISIBLE : View.GONE);
        }
        list.addView(page, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 376));

        // the buttons stay in sight when the rest needs more room than the screen has
        final NestedScrollView scroll = new NestedScrollView(context);
        scroll.addView(list);
        final LinearLayout box = column(context);
        box.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 1f));

        final ImageView arrow = new ImageView(context);
        arrow.setImageResource(R.drawable.bg_rotate_large);
        arrow.setScaleType(ImageView.ScaleType.CENTER);
        ThemeBind.colorFilter(arrow, Theme.key_featuredStickers_buttonText, resourcesProvider, PorterDuff.Mode.SRC_IN);
        final FrameLayout turner = new FrameLayout(context);
        ThemeBind.selectorBackground(turner, Theme.createSimpleSelectorRoundRectDrawable(dp(8), getThemedColor(Theme.key_featuredStickers_addButton), getThemedColor(Theme.key_featuredStickers_addButtonPressed)),
                ThemeBind.of(Theme.key_featuredStickers_addButton), ThemeBind.of(Theme.key_featuredStickers_addButtonPressed), resourcesProvider);
        turner.setContentDescription(getString(R.string.NekoPaintTurn));
        turner.addView(arrow, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        final View.OnClickListener turn = v -> {
            arrow.animate().rotationBy(-45).setDuration(300).start();
            gradient.turn = (gradient.turn + 1) % 8;
            move();
        };
        turner.setOnClickListener(turn);
        preview.setOnClickListener(turn);
        button = new ButtonWithCounterView(context, resourcesProvider).setRound();
        button.setOnClickListener(v -> {
            dismiss();
            done.accept(gradient);
        });
        final LinearLayout buttons = new LinearLayout(context);
        buttons.addView(turner, LayoutHelper.createLinear(48, 48, 16, 8, 0, 8));
        buttons.addView(button, LayoutHelper.createLinear(0, 48, 1f, 8, 8, 16, 8));
        box.addView(buttons);
        setCustomView(box);

        fillPicker();
        resize();
        move();
    }

    private static LinearLayout column(Context context) {
        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private void open(int to) {
        AndroidUtilities.hideKeyboard(getCurrentFocus());
        for (int i = 0; i < pages.size(); i++) pages.get(i).setVisibility(i == to ? View.VISIBLE : View.GONE);
        if (to == 1) patterns.open();
        final ValueAnimator slide = ValueAnimator.ofFloat(tab, to);
        slide.addUpdateListener(a -> tabs.setSelected(tab = (float) a.getAnimatedValue()));
        slide.setDuration(180).start();
    }

    private View colorsPage(Context context) {
        picker = new ColorPicker(context, false, (color, index, now) -> {
            gradient.colors[index] = color;
            redraw();
        });
        picker.setResourcesProvider(resourcesProvider);
        final LinearLayout page = column(context);
        page.addView(picker, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 280));
        page.addView(circles(context, Gradient.READY), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        page.addView(circles(context, Gradient.SINGLE), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        return page;
    }

    private View circles(Context context, int[][] sets) {
        final LinearLayout row = new LinearLayout(context);
        row.setPadding(dp(12), 0, dp(12), 0);
        for (int[] set : sets) {
            final MotionBackgroundDrawable look = new MotionBackgroundDrawable(set[0], set[1], set[2], set[3], true);
            look.setRoundRadius(dp(19));
            // keeps white on white and black on black in sight
            final GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setStroke(dp(1), 0x40808080);
            final View circle = new View(context);
            circle.setBackground(look);
            circle.setForeground(ring);
            circle.setOnClickListener(v -> {
                System.arraycopy(set, 0, gradient.colors, 0, set.length);
                fillPicker();
                redraw();
            });
            row.addView(circle, LayoutHelper.createLinear(38, 38, 5, 0, 5, 0));
        }
        final HorizontalScrollView strip = new HorizontalScrollView(context);
        strip.setHorizontalScrollBarEnabled(false);
        strip.addView(row);
        return strip;
    }

    private View patternPage(Context context, int account) {
        patterns = new PatternStrip(context, resourcesProvider, account, gradient, this::redraw);
        final SeekBarView strength = slider(context, 0, value -> {
            gradient.strength = (int) (value * 100);
            redraw();
        });
        strength.setTwoSided(true);
        strength.setProgress(gradient.strength / 100f);
        final LinearLayout rows = column(context);
        rows.addView(header(context, R.string.BackgroundChoosePattern));
        rows.addView(patterns, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 100));
        rows.addView(header(context, R.string.BackgroundIntensity));
        rows.addView(strength, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 38, 5, 0, 5, 0));
        return switched(context, R.string.NekoPaintPatternOn, gradient.pattern != null, rows, on -> {
            gradient.strength = Gradient.STRENGTH;
            strength.setProgress(gradient.strength / 100f);
            patterns.clear();
            redraw();
        });
    }

    private View motionPage(Context context) {
        final HeaderCell longName = header(context, 0), fastName = header(context, 0);
        final Runnable name = () -> {
            longName.setText(formatString(R.string.NekoPaintSeconds, formatPluralString("Seconds", gradient.seconds)));
            fastName.setText(formatString(R.string.NekoPaintSpeed, String.format(Locale.getDefault(), "%.1f", gradient.speed)));
        };
        final SeekBarView length = slider(context, LONGEST, value -> {
            gradient.seconds = 1 + Math.round(value * (LONGEST - 1));
            name.run();
        });
        final SeekBarView speed = slider(context, 20, value -> {
            gradient.speed = SLOWEST + value * (FASTEST - SLOWEST);
            shown.setIndeterminateSpeedScale(gradient.speed);
            name.run();
        });
        final LinearLayout rows = column(context);
        rows.addView(longName);
        rows.addView(length, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 38, 5, 0, 5, 0));
        rows.addView(fastName);
        rows.addView(speed, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 38, 5, 0, 5, 0));
        return switched(context, R.string.NekoPaintMotionOn, gradient.seconds > 0, rows, on -> {
            gradient.seconds = on ? Gradient.SECONDS : 0;
            gradient.speed = Gradient.SPEED;
            length.setProgress((Gradient.SECONDS - 1f) / (LONGEST - 1));
            speed.setProgress((gradient.speed - SLOWEST) / (FASTEST - SLOWEST));
            name.run();
            move();
        });
    }

    private void colorTabs() {
        tabs.setColors(getThemedColor(Theme.key_dialogBackgroundGray), getThemedColor(Theme.key_featuredStickers_addButton), getThemedColor(Theme.key_dialogTextBlack), getThemedColor(Theme.key_featuredStickers_buttonText));
    }

    @Override
    public void onThemeColorsChanged() {
        super.onThemeColorsChanged();
        colorTabs();
    }

    private View shapePage(Context context) {
        final LinearLayout page = column(context);
        page.addView(header(context, R.string.NekoPaintShape));
        final RadioColorCell[] cells = new RadioColorCell[Painting.SHAPES.length];
        for (int i = 0; i < cells.length; i++) {
            final int shape = i;
            cells[i] = new RadioColorCell(context, resourcesProvider);
            cells[i].setPadding(dp(4), 0, dp(4), 0);
            cells[i].setTextAndValue(Painting.nameOf(i), i == gradient.shape);
            Press.row(cells[i], resourcesProvider);
            cells[i].setOnClickListener(v -> {
                gradient.shape = shape;
                for (int j = 0; j < cells.length; j++) cells[j].setChecked(j == shape, true);
                resize();
            });
            page.addView(cells[i]);
        }
        return page;
    }

    /** Rows that are there only while the switch above them is on. */
    private View switched(Context context, int title, boolean on, View rows, Consumer<Boolean> changed) {
        final TextCheckCell cell = new TextCheckCell(context, 21, true, resourcesProvider);
        Press.row(cell, resourcesProvider);
        cell.setTextAndCheck(getString(title), on, false);
        cell.setOnClickListener(v -> {
            cell.setChecked(!cell.isChecked());
            rows.setVisibility(cell.isChecked() ? View.VISIBLE : View.GONE);
            changed.accept(cell.isChecked());
        });
        rows.setVisibility(on ? View.VISIBLE : View.GONE);
        final LinearLayout page = column(context);
        page.addView(cell);
        page.addView(rows);
        return page;
    }

    private HeaderCell header(Context context, int text) {
        final HeaderCell header = new HeaderCell(context, resourcesProvider);
        if (text != 0) header.setText(getString(text));
        return header;
    }

    private SeekBarView slider(Context context, int steps, Consumer<Float> moved) {
        final SeekBarView slider = new SeekBarView(context, resourcesProvider);
        slider.setReportChanges(true);
        slider.setSeparatorsCount(steps);
        slider.setDelegate((stop, value) -> moved.accept(value));
        return slider;
    }

    private void fillPicker() {
        int count = 4;
        while (count > 1 && gradient.colors[count - 1] == 0) count--;
        picker.setType(++fills, false, 4, count, false, 0, false);
        for (int i = 3; i >= 0; i--) picker.setColor(gradient.colors[i], i);
    }

    private void resize() {
        final int[] shape = Painting.SHAPES[gradient.shape];
        preview.getLayoutParams().width = dp(PREVIEW) * shape[0] / shape[1];
        preview.requestLayout();
    }

    private void move() {
        final boolean moves = gradient.seconds > 0;
        shown.setIndeterminateAnimation(moves);
        shown.setIndeterminateSpeedScale(gradient.speed);
        shown.posAnimationProgress = moves ? gradient.after(0) : 1;
        button.setText(getString(ground ? R.string.Set : moves ? R.string.NekoPaintMakeVideo : R.string.NekoPaintMake), true);
        redraw();
    }

    private void redraw() {
        gradient.dress(shown);
        gradient.turnTo(shown, gradient.seconds > 0 ? shown.posAnimationProgress : gradient.after(0));
    }

    @Override
    protected boolean canDismissWithSwipe() {
        return false;
    }
}
