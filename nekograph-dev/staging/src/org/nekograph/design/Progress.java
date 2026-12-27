package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;

/** A dialog that says how far something is, with a button to stop it. */
public final class Progress {

    private final BaseFragment page;
    private final Runnable onStop;
    private AlertDialog dialog;
    public volatile boolean stopped;

    public Progress(BaseFragment page) {
        this(page, null);
    }

    /** onStop runs at once when the button is pressed. */
    public Progress(BaseFragment page, Runnable onStop) {
        this.page = page;
        this.onStop = onStop;
    }

    public void say(CharSequence text) {
        if (page.getParentActivity() == null || stopped) return;
        if (dialog == null) {
            dialog = new AlertDialog(page.getParentActivity(), AlertDialog.ALERT_TYPE_LOADING, page.getResourceProvider());
            dialog.setCanCancel(false);
            dialog.setNegativeButton(getString(R.string.Cancel), (d, w) -> {
                stopped = true;
                if (onStop != null) onStop.run();
            });
            dialog.show();
        }
        dialog.setMessage(text);
    }

    /** Moves the bar too. */
    public void say(CharSequence text, int done, int of) {
        say(text);
        if (dialog != null && of > 0) dialog.setProgress((int) (100L * done / of));
    }

    public void hide() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }
}
