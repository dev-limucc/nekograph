"""Phase 0: our own app id, name, icon, account type, API settings from local.properties, no update checks."""
import sys, shutil, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); J = 'TMessagesProj/src/main/java/org/telegram/'
x.sub('gradle.properties', 'APP_PACKAGE=org.telegram.messenger', 'APP_PACKAGE=app.nekograph')
S = 'TMessagesProj_AppStandalone/build.gradle'
x.sub(S, '            signingConfig signingConfigs.debug\n            applicationIdSuffix ".web"\n', '            signingConfig signingConfigs.debug\n            applicationIdSuffix ".beta"\n')
x.sub(S, '            signingConfig signingConfigs.release\n            applicationIdSuffix ".web"\n', '            signingConfig signingConfigs.release\n')
G = 'TMessagesProj/build.gradle'
x.sub(G, "        multiDexEnabled true\n\n        externalNativeBuild {\n", "        multiDexEnabled true\n\n        buildConfigField 'int', 'API_ID', getProps('apiId') ?: '0'\n        buildConfigField 'String', 'API_HASH', '\"' + (getProps('apiHash') ?: '') + '\"'\n\n        externalNativeBuild {\n")
x.sub(G, "    namespace 'org.telegram.messenger'\n", "    namespace 'org.telegram.messenger'\n\n    sourceSets.main.res.srcDirs += 'src/neko/res'\n")
B = 'buildSrc/src/main/kotlin/org/telegram/plugin/TelegramBuildAppPlugin.kt'
x.sub(B, '''                stringsXml.from(
                    telegramModule.fileTree("src/main/res/values") {
                        include("strings.xml")
                    },
''', '''                stringsXml.from(
                    telegramModule.fileTree("src/main/res/values") {
                        include("strings.xml")
                    },
                    telegramModule.fileTree("src/neko/res/values") {
                        include("strings_neko.xml")
                    },
''')
V = J + 'messenger/BuildVars.java'
s = x.load(V); import re
s, n = re.subn(r'public static int APP_ID = 4;', 'public static int APP_ID = BuildConfig.API_ID;', s); assert n == 1
s, n = re.subn(r'public static String APP_HASH = "[0-9a-f]{32}";', 'public static String APP_HASH = BuildConfig.API_HASH;', s); assert n == 1
x.files[V] = s
x.sub(V, 'public static boolean CHECK_UPDATES = true;', 'public static boolean CHECK_UPDATES = false; // updates would offer the official app')
R = 'TMessagesProj/src/main/res/xml/'
x.sub(R + 'auth.xml', 'android:accountType="org.telegram.messenger"', 'android:accountType="app.nekograph"')
x.sub(R + 'sync_contacts.xml', 'android:accountType="org.telegram.messenger"', 'android:accountType="app.nekograph"')
x.sub(R + 'auth_menu.xml', 'android:targetPackage="org.telegram.messenger"', 'android:targetPackage="app.nekograph"')
C = J + 'messenger/ContactsController.java'
x.sub(C, 'am.getAccountsByType("org.telegram.messenger")', 'am.getAccountsByType("app.nekograph")', 3)
x.sub(C, 'getUserConfig().getClientUserId(), "org.telegram.messenger")', 'getUserConfig().getClientUserId(), "app.nekograph")', 2)
for f, n in ((R + 'contacts.xml', 3), ('TMessagesProj/src/main/AndroidManifest.xml', 3), (C, 3), (J + 'ui/LaunchActivity.java', 2)):
    x.sub(f, 'vnd.android.cursor.item/vnd.org.telegram.messenger.android.', 'vnd.android.cursor.item/vnd.app.nekograph.android.', n)
x.sub('TMessagesProj_AppStandalone/src/main/res/values/strings.xml', '<resources>\n', '<resources>\n    <string name="AppName">Nekograph</string>\n    <string name="AppNameBeta">Nekograph Beta</string>\n')
x.sub('TMessagesProj/config/release/AndroidManifest_standalone.xml', '    <uses-permission android:name="android.permission.SEND_SMS" />\n', '    <uses-permission android:name="com.google.android.gms.permission.AD_ID" tools:node="remove" />\n')
if x.finish():
    old = pathlib.Path('C:/nekograph'); root = x.root; res = root / 'TMessagesProj/src/neko/res'
    shutil.copy(old / 'TMessagesProj_App/google-services.json', root / 'TMessagesProj_AppStandalone/google-services.json')
    # API settings: copied between two git-ignored files, never printed
    lp = root / 'local.properties'; have = lp.read_text(encoding='utf-8')
    add = [l for l in (old / 'local.properties').read_text(encoding='utf-8').splitlines() if l.startswith(('apiId=', 'apiHash=')) and l.split('=')[0] + '=' not in have]
    if add: lp.write_text(have.rstrip('\n') + '\n' + '\n'.join(add) + '\n', encoding='utf-8')
    print('api settings present:', sum(k in lp.read_text(encoding='utf-8') for k in ('apiId=', 'apiHash=')), 'of 2')
