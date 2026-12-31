package org.nekograph;

import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.AlertDialog;

import java.util.ArrayList;
import java.util.List;

/** Does one thing after another; each has to bring exactly one question with the right words and no other app. Every question is answered with Cancel. */
public final class QuestionsTest {

    /** The newest message of the chats that are filled for these tests. */
    public static final int LAST = 40;

    private static String result = "nothing asked";

    private final List<Runnable> acts = new ArrayList<>();
    private final List<String[]> words = new ArrayList<>();
    private final StringBuilder wrong = new StringBuilder();
    private int faults;

    /** @param says all of it stands in the question */
    public QuestionsTest add(Runnable act, String... says) {
        acts.add(act);
        words.add(says);
        return this;
    }

    public String run() {
        result = "still asking";
        next(0);
        return "asking " + acts.size();
    }

    public static String result() {
        return result;
    }

    /** The questions that are on the screen now. */
    public static String shown() {
        final StringBuilder all = new StringBuilder("shown ").append(questions().size());
        for (View question : questions()) read(question, all.append(" / "));
        return all.toString();
    }

    private void next(int i) {
        if (i < acts.size()) {
            acts.get(i).run();
            await(i, 30);
        } else result = "questions " + i + " wrong " + faults + wrong;
    }

    /** A file is read before the question comes. A second question would come a moment after the first. */
    private void await(int i, int times) {
        if (times > 0 && questions().isEmpty()) AndroidUtilities.runOnUIThread(() -> await(i, times - 1), 100);
        else AndroidUtilities.runOnUIThread(() -> judge(i), 300);
    }

    private void judge(int i) {
        final String fault = fault(words.get(i));
        if (fault != null && ++faults > 0) wrong.append(" | ").append(i + 1).append(": ").append(fault);
        for (View question : questions()) {
            final View no = question.findViewWithTag(DialogInterface.BUTTON_NEGATIVE);
            if (no != null) no.performClick();
        }
        gone(i, 30);
    }

    /** A cancelled question leaves with an animation. */
    private void gone(int i, int times) {
        if (times > 0 && !questions().isEmpty()) AndroidUtilities.runOnUIThread(() -> gone(i, times - 1), 100);
        else AndroidUtilities.runOnUIThread(() -> next(i + 1), 150);
    }

    private static String fault(String[] says) {
        if (ApplicationLoader.mainInterfacePaused) return "another app came";
        final String text = shown();
        if (!text.startsWith("shown 1 ")) return text;
        for (String part : says) if (!text.contains(part)) return "no '" + part + "' in " + text;
        return null;
    }

    private static List<View> questions() {
        final List<View> found = new ArrayList<>(), windows = AndroidUtilities.allGlobalViews();
        if (windows != null) for (View window : windows) find(window, found);
        return found;
    }

    private static void find(View view, List<View> found) {
        if (view instanceof AlertDialog.AlertDialogView) found.add(view);
        else if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) find(((ViewGroup) view).getChildAt(i), found);
    }

    private static void read(View view, StringBuilder text) {
        if (view.getVisibility() != View.VISIBLE) return;
        if (view instanceof TextView && ((TextView) view).length() > 0) text.append(((TextView) view).getText().toString().replace('\n', ' ')).append(" / ");
        else if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) read(((ViewGroup) view).getChildAt(i), text);
    }
}
