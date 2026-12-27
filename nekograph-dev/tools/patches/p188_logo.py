"""Our logo where Telegram's code names its own. Its pictures are replaced by name: staging/over, made by tools/icon/make_logo.py, is a picture folder of the app module, and that one wins over the library's."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])

x.sub('TMessagesProj/src/main/java/org/telegram/ui/LauncherIconController.java', 'R.string.NekoIconGraphite),\n', 'R.string.NekoName), // NEKO:IC1\n')
x.sub('TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPService.java', '.setHighlightColor(0xff2ca5e0)\n', '.setHighlightColor(org.nekograph.Hook.LOGO_COLOR) // NEKO:IC2\n')

GRADLE = 'TMessagesProj_AppStandalone/build.gradle'
if (x.root / GRADLE).exists(): x.once(GRADLE, "    defaultConfig.applicationId = APP_PACKAGE\n", "    sourceSets.main.res.srcDirs += 'src/neko/res' // NEKO:B14\n")
STANDALONE = 'TMessagesProj/config/release/AndroidManifest_standalone.xml'
if (x.root / STANDALONE).exists():
    for a in ('icon', 'roundIcon'): x.sub(STANDALONE, f'        android:{a}="@mipmap/ic_launcher_sa"\n', f'        android:{a}="@mipmap/neko_icon_graphite"\n')
    for name, number in (('Vintage', 6), ('Aqua', 4), ('Premium', 3), ('Turbo', 5), ('Nox', 2)):
        x.sub(STANDALONE, f'''        <activity-alias
            android:enabled="false"
            android:name="org.telegram.messenger.{name}Icon"
            android:targetActivity="org.telegram.ui.LaunchActivity"
            android:icon="@mipmap/icon_{number}_launcher_sa"
            android:roundIcon="@mipmap/icon_{number}_launcher_sa"
            android:exported="true"
            tools:node="replace">

            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="android.intent.category.MULTIWINDOW_LAUNCHER" />
            </intent-filter>
        </activity-alias>
''', '')
else: print('NOT CHANGED, not in this folder:', STANDALONE)
x.finish()
