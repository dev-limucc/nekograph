"""F03: nothing works for others in the background. SMS jobs (Telegram's programme that sends login SMS from the user's phone)
is taken out, Google's telemetry upload has no address to go to, contacts are uploaded only when the user ticks the box."""
import sys, pathlib, re; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); J = 'TMessagesProj/src/main/java/org/telegram/'; A = 'TMessagesProj_AppStandalone/src/main/'
L = A + 'java/org/telegram/messenger/ApplicationLoaderImpl.java'
s = x.load(L)
def cut(name):
    """Takes out one overriding method, from @Override to its closing brace."""
    global s
    m = re.search(r'    @Override\r?\n    public [\w.<>]+ ' + name + r'\(.*?\r?\n    \}\r?\n(\r?\n)?', s, re.S)
    if not m: x.fails.append(f'{L}: no method {name}'); return
    s = s[:m.start()] + s[m.end():]
for name in ('parseTLUpdate', 'processUpdate', 'addItemOptions', 'checkRequestPermissionResult', 'onSuggestionFill', 'onSuggestionClick', 'consumePush', 'onPause', 'onResume', 'openSettings'): cut(name)
for i in re.findall(r'^import (?:static )?([\w.]+);\r?$', s, re.M):
    n = i.split('.')[-1]
    if len(re.findall(r'\b' + n + r'\b', s)) == 1: s = re.sub(r'import (?:static )?' + re.escape(i) + r';\r?\n', '', s)
if re.search(r'SMS|smsjobs', s): x.fails.append(L + ': something of SMS jobs is left')
x.files[L] = s
x.sub(A + 'AndroidManifest.xml', '''        <service
            android:name="org.telegram.messenger.SMSJobsNotification"
            android:enabled="true"
            android:exported="true"
            android:foregroundServiceType="dataSync|remoteMessaging"
        />
''', '')
x.sub('TMessagesProj/config/release/AndroidManifest_standalone.xml', '''        <receiver
            android:name="org.telegram.messenger.SMSResultService"
            android:exported="false">
        </receiver>
''', '')
x.before('TMessagesProj/src/main/AndroidManifest.xml', '        <!-- usesCleartextTraffic for browser', '''        <!-- NEKO: ML Kit and Firebase hand usage numbers to Google's "datatransport". Without this entry it knows no
             address and throws them away. -->
        <service
            android:name="com.google.android.datatransport.runtime.backends.TransportBackendDiscovery"
            tools:node="remove" />

''')
x.sub(J + 'messenger/BuildVars.java', 'SAFETYNET_KEY = "AIzaSyDqt8P-7F7CPCseMkOiVRgb1LY8RN1bvH8"', 'SAFETYNET_KEY = ""')
x.sub(J + 'ui/LoginActivity.java', '    private boolean syncContacts = true;', '    private boolean syncContacts = false; // NEKO:P4')
x.sub(J + 'messenger/UserConfig.java', '    public boolean syncContacts = true;', '    public boolean syncContacts = false; // NEKO:P5')
x.sub(J + 'messenger/UserConfig.java', 'preferences.getBoolean("syncContacts", true)', 'preferences.getBoolean("syncContacts", false)')
x.sub(J + 'messenger/UserConfig.java', '        syncContacts = true;', '        syncContacts = false;')
if x.finish():
    root = pathlib.Path(sys.argv[1]) / A / 'java/org/telegram'
    for f in ('messenger/SMSJobController', 'messenger/SMSJobsNotification', 'messenger/SMSResultService', 'ui/SMSStatsActivity', 'ui/SMSSubscribeSheet'): (root / (f + '.java')).unlink()
