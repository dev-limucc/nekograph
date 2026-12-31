package org.nekograph.feature.stats;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.ServerMessages;
import org.nekograph.design.Notes;
import org.nekograph.design.Progress;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLMethod;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.function.IntFunction;
import java.util.function.Predicate;

/** Reads chats from Telegram page by page, newest first, with a dialog to stop it. Nothing of it is stored. Everything runs on the main thread. */
final class Walk {

    private static final String WAIT = "FLOOD_WAIT_";

    private final BaseFragment page;
    private final Runnable broken;
    private final Progress progress;
    private String text = getString(R.string.Loading);
    private int request;
    private boolean over;

    /** broken: the person has stopped it, or {@link #fail}. */
    Walk(BaseFragment page, Runnable broken) {
        this.page = page;
        this.broken = broken;
        progress = new Progress(page, this::stop);
        progress.say(text);
    }

    void say(String text, int done, int of) {
        this.text = text;
        progress.say(text, done, of);
    }

    /** before makes the request for what is older than a message, 0 for the newest. take answers whether to go on; then comes done, or refused when Telegram gives an error. */
    void go(long dialog, IntFunction<TLMethod<?>> before, Predicate<TLGen_messages_Messages> take, Runnable done, Runnable refused) {
        load(dialog, 0, before, take, done, refused);
    }

    private void load(long dialog, int from, IntFunction<TLMethod<?>> before, Predicate<TLGen_messages_Messages> take, Runnable done, Runnable refused) {
        request = ServerMessages.load(page.getCurrentAccount(), dialog, before.apply(from), ConnectionsManager.RequestFlagDoNotWaitFloodWait, got -> {
            if (over) return;
            final int last = got.messages.isEmpty() ? 0 : got.messages.get(got.messages.size() - 1).id;
            if (take.test(got) && last > 1 && (from == 0 || last < from)) load(dialog, last, before, take, done, refused);
            else done.run();
        }, error -> {
            if (over) return;
            if (error.startsWith(WAIT)) pause(Utilities.parseInt(error.substring(WAIT.length())), () -> load(dialog, from, before, take, done, refused));
            else refused.run();
        });
    }

    /** Ends it, and says that Telegram has refused something. */
    void fail() {
        stop();
        Notes.HERE.bad(getString(R.string.NekoStatsFailed));
    }

    private void pause(int seconds, Runnable then) {
        progress.say(formatString(R.string.NekoStatsWait, seconds));
        AndroidUtilities.runOnUIThread(() -> {
            if (over) return;
            if (seconds > 1) {
                pause(seconds - 1, then);
                return;
            }
            progress.say(text);
            then.run();
        }, 1000);
    }

    private void stop() {
        end();
        broken.run();
    }

    /** Everything is there, or nobody waits for it any more. */
    void end() {
        over = true;
        ConnectionsManager.getInstance(page.getCurrentAccount()).cancelRequest(request, true);
        progress.hide();
    }
}
