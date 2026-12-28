package org.nekograph.feature.kept;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.nekograph.design.Notes;
import org.nekograph.feature.download.FileSave;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Stories.DarkThemeResourceProvider;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The button that saves what can be seen once while it is open. It becomes a tick, and each message is saved one time only. */
@SuppressLint("ViewConstructor")
public final class OnceSave extends ImageView implements ViewTreeObserver.OnPreDrawListener {

    /** Of each message: false while it is being saved, true when it is there. */
    private static final Map<String, Boolean> COPIES = new HashMap<>();
    static final Set<OnceSave> SHOWN = new HashSet<>();
    private static final int TIMER = 56, GAP = 8;

    /** The view of Telegram that it comes and goes with. */
    private final View beside;
    private final boolean inBar;
    private final MessageObject message;

    private OnceSave(View beside, boolean inBar, MessageObject message) {
        super(beside.getContext());
        this.beside = beside;
        this.inBar = inBar;
        this.message = message;
        setScaleType(ScaleType.CENTER);
        setColorFilter(Color.WHITE);
        setImageResource(isSaved() ? R.drawable.floating_check : R.drawable.msg_download);
        name();
    }

    /** In the bar of the viewer, before the timer. @return whether there is one */
    public static boolean inBar(View timer, MessageObject message) {
        final OnceSave button = put(timer, true, message, 48);
        if (button == null) return false;
        button.setBackground(Theme.createSelectorDrawable(Theme.ACTION_BAR_WHITE_SELECTOR_COLOR));
        button.setOnClickListener(v -> save(message, Notes.over((FrameLayout) timer.getParent(), new DarkThemeResourceProvider())));
        return true;
    }

    /** After the button that closes a voice or round message. */
    public static void after(View close, MessageObject message, Theme.ResourcesProvider colors) {
        final OnceSave button = put(close, false, message, 44);
        if (button == null) return;
        final boolean dark = Theme.isCurrentThemeDark();
        button.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(22), dark ? 0x20ffffff : 0x2e000000, dark ? 0x33ffffff : 0x44000000));
        ScaleStateListAnimator.apply(button);
        button.setOnClickListener(v -> save(message, Notes.over((FrameLayout) close.getParent(), colors)));
    }

    private static OnceSave put(View beside, boolean inBar, MessageObject message, int size) {
        final FrameLayout box = (FrameLayout) beside.getParent();
        for (int i = box.getChildCount() - 1; i >= 0; i--) if (box.getChildAt(i) instanceof OnceSave) box.removeViewAt(i);
        if (!FileSave.can(message)) return null;
        final OnceSave button = new OnceSave(beside, inBar, message);
        box.addView(button, LayoutHelper.createFrame(size, size, Gravity.TOP | Gravity.LEFT));
        return button;
    }

    private static String key(MessageObject m) {
        return m.currentAccount + "_" + m.getDialogId() + "_" + m.getId();
    }

    /** The gallery gets a copy (voice: Downloads), unless it has one. */
    static void save(MessageObject m, Notes notes) {
        if (!FileSave.can(m)) return;
        FileSave.whenAllowed(() -> {
            final String key = key(m);
            if (COPIES.putIfAbsent(key, false) != null) return;
            FileSave.saveOnce(m, notes.then(saved -> {
                if (saved) COPIES.put(key, true);
                else COPIES.remove(key);
                for (OnceSave button : SHOWN) button.renew();
            }));
            for (OnceSave button : SHOWN) button.renew();
        });
    }

    private boolean isSaved() {
        return Boolean.TRUE.equals(COPIES.get(key(message)));
    }

    private void renew() {
        final boolean runs = Boolean.FALSE.equals(COPIES.get(key(message)));
        setImageAlpha(runs ? 128 : 255);
        AndroidUtilities.updateImageViewImageAnimated(this, isSaved() ? R.drawable.floating_check : R.drawable.msg_download);
        name();
    }

    private void name() {
        setContentDescription(getString(isSaved() ? R.string.NekoOnceSaved : FileSave.isSeen(message) ? R.string.SaveToGallery : R.string.SaveToDownloads));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        SHOWN.add(this);
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        SHOWN.remove(this);
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        setX(inBar ? beside.getRight() - dp(TIMER) - getWidth() : beside.getRight() + dp(GAP));
        setY(beside.getTop() + (beside.getHeight() - getHeight()) / 2f);
        setAlpha(beside.getAlpha());
        // what cannot be seen takes no taps
        final int visibility = beside.getAlpha() > 0 ? VISIBLE : INVISIBLE;
        if (getVisibility() != visibility) setVisibility(visibility);
        return true;
    }
}
