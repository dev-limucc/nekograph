package org.nekograph.core;

import android.util.Log;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FeedReports;
import org.telegram.messenger.FeedTelemetry;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLMethod;
import org.telegram.tlgen.*;

/** Sends one of every report through the app's own network function: each must come back refused by us. The control request must not. */
public final class NoReportsTest {

    public static String run(int account) {
        final TLMethod<?>[] reports = {new TLMethod_messages_reportReadMetrics(), new TLMethod_messages_reportFeedEvents(), new TLMethod_messages_reportMusicListen(),
                new TLMethod_help_saveAppLog(), new TLMethod_account_reportSimBindDiagnostics(), new TLMethod_phone_saveCallDebug(), new TLMethod_phone_saveCallLog()};
        for (TLMethod<?> r : reports) {
            ConnectionsManager.getInstance(account).sendRequest(r, (response, error) ->
                    Log.i("NekoTest", "report " + r.getClass().getSimpleName() + " " + (error != null && NoReports.ERROR.equals(error.text) ? "BLOCKED" : "SENT")));
        }
        final TLMethod<?> control =new TLMethod_help_getNearestDc();
        ConnectionsManager.getInstance(account).sendRequest(control, (response, error) ->
                Log.i("NekoTest", "report control " + (response != null ? "ANSWERED" : "error " + (error == null ? "none" : error.text))), ConnectionsManager.RequestFlagWithoutLogin);
        FeedReports.event(account, new FeedTelemetry.Event(-1, 1, 1, "open_link", null, "chat", null, 0, 1L));
        final boolean stored = !ApplicationLoader.applicationContext.getSharedPreferences("feed_events", 0).getAll().isEmpty();
        return "reports=" + reports.length + " loggedIn=" + UserConfig.getInstance(account).isClientActivated() + " storedEvents=" + stored;
    }
}
