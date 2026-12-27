"""Phase 0: remove tracking / Google verification libraries. All-or-nothing: checks every edit first, then writes."""
import re, sys, pathlib
ROOT = pathlib.Path(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
files, fails = {}, []

def load(p):
    if p not in files:
        files[p] = (ROOT / p).read_bytes().decode('utf-8')
    return files[p]

def sub(p, old, new, count=1):
    s = load(p); crlf = '\r\n' in s
    if crlf: old, new = old.replace('\n', '\r\n'), new.replace('\n', '\r\n')
    n = s.count(old)
    if n != count: fails.append(f'{p}: expected {count}, found {n}: {old[:70]!r}'); return
    files[p] = s.replace(old, new)

def cut(p, start, end, new='', count=1):
    """replace from start (included) to end (excluded)"""
    if '\r\n' in load(p):
        start, end, new = (x.replace('\n', '\r\n') for x in (start, end, new))
    for _ in range(count):
        s = load(p); a = s.find(start); b = s.find(end, a + 1) if a >= 0 else -1
        if a < 0 or b < 0: fails.append(f'{p}: range not found: {start[:60]!r}'); return
        files[p] = s[:a] + new + s[b:]
    if load(p).count(start): fails.append(f'{p}: range still present: {start[:60]!r}')

G = 'TMessagesProj/build.gradle'
sub(G, "    implementation 'com.google.android.gms:play-services-safetynet:18.0.1'\n", '')
sub(G, '    implementation "com.google.firebase:firebase-pnv"\n', '')
sub(G, "    implementation 'com.google.firebase:firebase-appindexing:20.0.0'\n", '')
sub('build.gradle', "        classpath 'com.google.firebase:firebase-crashlytics-gradle:3.0.8'\n", '')
sub('settings.gradle', "include ':TMessagesProj_AppHuawei'\n", '')
sub('settings.gradle', "include ':TMessagesProj_AppHockeyApp'\n", '')
M = 'TMessagesProj/src/main/AndroidManifest.xml'
sub(M, 'android:allowBackup="true"', 'android:allowBackup="false"')

L = J + 'ui/LaunchActivity.java'
for i in ('Action', 'FirebaseUserActions', 'builders.AssistActionBuilder'):
    sub(L, f'import com.google.firebase.appindexing.{i};\n', '')
s = load(L)
s, n = re.subn(r'[ \t]*final boolean success = [^\n]*\n[ \t]*final Action assistAction = new AssistActionBuilder\(\).*?\.end\(assistAction\);\r?\n', '', s, flags=re.S)
if n != 2: fails.append(f'{L}: assist blocks {n}')
files[L] = s

A = J + 'ui/LoginActivity.java'
for i in ('com.google.android.gms.safetynet.SafetyNet', 'com.google.android.gms.tasks.CancellationTokenSource',
          'org.telegram.messenger.FirebasePhoneNumberVerificationHelper', 'com.google.firebase.pnv.VerificationSupportResult',
          'org.telegram.ui.Components.TableView', 'java.util.concurrent.CancellationException',
          'java.util.concurrent.Executor', 'org.json.JSONException'):
    sub(A, f'import {i};\n', '')
cut(A, '                    SafetyNet.getClient(', '                }\n            } else {\n                FileLog.d("{GOOGLE_PLAY_SERVICES_NOT_AVAILABLE}',
    '                    // no Play Integrity nonce: only the retired SafetyNet check is left, ask for another code type instead\n'
    '                    resendCodeFromSafetyNet(params, res, "PLAYINTEGRITY_NONCE_NULL");\n')
sub(A, '                    requestFpnv();\n                }\n            }, SHOW_DELAY);',
       '                    requestAutoPasskey();\n                }\n            }, SHOW_DELAY);')
cut(A, '            if (fpnvCancellationTokenSource != null) {\n                fpnvCancellationTokenSource.cancel();',
       '        }\n\n        private boolean requestedFpnv;')
cut(A, '        private CancellationTokenSource fpnvCancellationTokenSource;', '        private void requestFpnv() {',
    '\n        // Offers a passkey once the server config is loaded.\n')
sub(A, 'private void requestFpnv() {', 'private void requestAutoPasskey() {')
cut(A, '            if (!BuildVars.SUPPORTS_FPNV || !messagesController.fpnvAllowed) {', '        private boolean canStartAutoLogin() {',
    '            requestPasskey(false);\n        }\n\n')
cut(A, '        private void requestLoginViaFirebasePhoneNumberVerification() {', '        private boolean requestedPasskey = false;')
sub(A, '                        requestFpnv();\n', '                        requestAutoPasskey();\n')
for a, b in (('requestedFpnv', 'requestedAutoPasskey'), ('waitingConfigForFpnv', 'waitingConfigForPasskey'), ('fpnvDestroyed', 'destroyed')):
    files[A] = load(A).replace(a, b)
left = [w for w in ('SafetyNet.get', 'fpnvC', 'fpnvP', 'FirebasePhone' + 'NumberVerificationHelper', 'TableView', 'JSONException', 'requestFpnv') if w in load(A)]
if left: fails.append(f'{A}: left over {left}')

V = J + 'messenger/BuildVars.java'
sub(V, 'public static boolean SUPPORTS_FPNV = true;', 'public static boolean SUPPORTS_FPNV = false;')

sub(V, 'public static boolean SUPPORTS_PASSKEYS = true;', 'public static boolean SUPPORTS_PASSKEYS = false; // bound to the official signing key')

if fails:
    print('NOT APPLIED'); print('\n'.join(fails)); sys.exit(1)
if '--check' in sys.argv: print(f'check ok, {len(files)} files'); sys.exit(0)
for p, s in files.items(): (ROOT / p).write_bytes(s.encode('utf-8'))
(ROOT / (J + 'messenger/FirebasePhoneNumberVerificationHelper.java')).unlink()
print(f'applied to {len(files)} files')
