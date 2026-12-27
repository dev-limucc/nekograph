package org.nekograph;

import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.LaunchActivity;

import java.util.function.Consumer;

/** Says in the log what is right and what is not, and reads what a page shows. */
public final class Check {

    private Check() {
    }

    public static void say(String text) {
        Log.i("NekoTest", text);
    }

    public static void same(String what, Object want, Object got) {
        say(String.valueOf(want).equals(String.valueOf(got)) ? "ok: " + what : "FAIL " + what + ": " + got + " instead of " + want);
    }

    /** seen: from {@link #texts}. */
    public static void shows(String what, String seen, String text, boolean there) {
        say(seen.contains(text) == there ? "ok: " + what : "FAIL " + what + ": " + seen.substring(0, Math.min(seen.length(), 300)));
    }

    /** All texts of this view, also of rows that are not on the screen yet, each between two "|". */
    public static String texts(View view) {
        final StringBuilder all = new StringBuilder("|");
        collect(view, all);
        return all.toString();
    }

    private static void collect(View view, StringBuilder all) {
        if (view == null || view.getVisibility() != View.VISIBLE) return;
        if (view instanceof UniversalRecyclerView) {
            final UniversalRecyclerView list = (UniversalRecyclerView) view;
            for (int i = 0; i < list.adapter.getItemCount(); i++) {
                final UItem item = list.adapter.getItem(i);
                add(item.text, all);
                add(item.subtext, all);
                add(item.textValue, all);
            }
        }
        if (view instanceof TextView) add(((TextView) view).getText(), all);
        if (view instanceof SimpleTextView) add(((SimpleTextView) view).getText(), all);
        add(view.getContentDescription(), all);
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) collect(((ViewGroup) view).getChildAt(i), all);
    }

    private static void add(CharSequence text, StringBuilder all) {
        if (text != null && text.length() > 0) all.append(text).append('|');
    }

    /** The texts of the note at the edge of the screen; it is no part of the page. */
    public static String note() {
        return Bulletin.getVisibleBulletin() == null ? "" : texts(Bulletin.getVisibleBulletin().getLayout());
    }

    /** The first view with exactly this text or description: one that can be seen, else one that is not on the screen yet. */
    public static View find(View view, String text) {
        final View shown = find(view, text, true);
        return shown != null ? shown : find(view, text, false);
    }

    private static View find(View view, String text, boolean shown) {
        if (view == null || isNamed(view, text) && (!shown || view.isShown())) return view;
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            final View found = find(((ViewGroup) view).getChildAt(i), text, shown);
            if (found != null) return found;
        }
        return null;
    }

    private static boolean isNamed(View view, String text) {
        final CharSequence shown = view instanceof TextView ? ((TextView) view).getText() : view instanceof SimpleTextView ? ((SimpleTextView) view).getText() : null;
        return shown != null && text.contentEquals(shown) || view.getContentDescription() != null && text.contentEquals(view.getContentDescription());
    }

    /** Clicks what has this text. False when there is nothing to click. */
    public static boolean press(View root, String text) {
        View view = find(root, text);
        while (view != null && !view.hasOnClickListeners()) view = view.getParent() instanceof View ? (View) view.getParent() : null;
        return view != null && view.performClick();
    }

    /** Opens the page, reads it and closes it again; then the next step can run. */
    public static void visit(BaseFragment page, Consumer<String> seen) {
        LaunchActivity.getLastFragment().presentFragment(page, false, true);
        AndroidUtilities.runOnUIThread(() -> {
            final String texts = texts(page.getFragmentView());
            page.finishFragment(false);
            AndroidUtilities.runOnUIThread(() -> seen.accept(texts), 150);
        }, 500);
    }
}
