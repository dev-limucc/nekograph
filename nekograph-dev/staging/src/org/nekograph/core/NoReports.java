package org.nekograph.core;

import org.telegram.messenger.FeedTelemetry;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.RequestDelegateTimestamp;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_phone;

/**
 * The app does not tell the server how it is used. The collectors are switched off where they start; this is the
 * barrier behind them, at the one place every request passes, so a report an update of Telegram adds elsewhere with
 * the same request does not get out either.
 */
public final class NoReports {

    public static final String ERROR = "NEKO_NO_REPORTS";

    private NoReports() {
    }

    public static boolean isReport(TLObject r) {
        return r instanceof TLRPC.TL_messages_reportReadMetrics     // how long each post was looked at
                || r instanceof TLRPC.TL_messages_reportFeedEvents  // opened links, media and channels
                || r instanceof TLRPC.TL_messages_reportMusicListen // what was played and for how long
                || r instanceof TLRPC.TL_help_saveAppLog            // push timing, Premium pages, phone model
                || r instanceof TL_account.reportSimBindDiagnostics // SIM, network, background time
                || r instanceof TL_phone.saveCallDebug || r instanceof TL_phone.saveCallLog;
    }

    /** Answers a report with an error instead of sending it: the code that made it must not wait or try again. */
    public static boolean block(TLObject request, RequestDelegate done, RequestDelegateTimestamp doneAt) {
        if (!isReport(request)) return false;
        refuse(done, doneAt);
        return true;
    }

    /** Whoever has asked is told that it failed. */
    public static void refuse(RequestDelegate done, RequestDelegateTimestamp doneAt) {
        if (done == null && doneAt == null) return;
        final TLRPC.TL_error error = new TLRPC.TL_error();
        error.code = 400;
        error.text = ERROR;
        Utilities.stageQueue.postRunnable(() -> {
            if (done != null) done.run(null, error);
            else doneAt.run(null, error, 0);
        });
    }

    /** Likes and dislikes of a post share the reports' queue but are something the user does. */
    public static boolean isAction(FeedTelemetry.Event event) {
        return event.isCall();
    }
}
