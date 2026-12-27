"""No usage reports to Telegram's servers (ORDERS: zero data collection). See core/NoReports."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/'
x.before(M + 'tgnet/ConnectionsManager.java', '        if (BuildVars.LOGS_ENABLED) {\n            FileLog.d("send request " + object + " with token = " + requestToken);\n', '        if (org.nekograph.Hook.blockReport(object, onComplete, onCompleteTimestamp)) return; // NEKO:R1\n')
F = M + 'messenger/FeedReports.java'
x.after(F, '    private static void enqueue(String owner, FeedTelemetry.Event event) {\n', '        if (!org.nekograph.Hook.feedAction(event)) return; // NEKO:R2\n')
x.after(F, '        ivUrl = url;\n', '        if (!org.nekograph.Hook.feedAction(event)) return; // NEKO:R3\n')
x.after(F, '        @Override public void add(FeedTelemetry.Metric metric) {\n', '            if (org.nekograph.Hook.noReports()) return; // NEKO:R4\n')
x.after(M + 'messenger/simbinding/SimBindDiagnostics.java', '    boolean isEnabled() {\n', '        if (org.nekograph.Hook.noReports()) return false; // NEKO:R5\n')
x.finish()
