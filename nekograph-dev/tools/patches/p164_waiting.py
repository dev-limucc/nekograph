"""Messages arrive while the app is closed: Telegram's own service waits for them, because Google's push does not reach this app."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/AndroidManifest.xml'
P = 'TMessagesProj/src/main/java/org/telegram/'
KEEP = 'org.nekograph.feature.notify.KeepAlive.'

x.before(P + 'messenger/NotificationsService.java', '        return START_STICKY;\n', f'        {KEEP}run(this); // NEKO:NT41\n')
x.after(P + 'tgnet/ConnectionsManager.java', '    public static void onInternalPushReceived(final int currentAccount) {\n', f'        {KEEP}woken(); // NEKO:NT42\n')
x.after(P + 'ui/LaunchActivity.java', '''                AlertsCreator.createBackgroundActivityDialog(this).show();
                SharedConfig.BackgroundActivityPrefs.setLastCheckedBackgroundActivity(System.currentTimeMillis());
            }
        }
''', f'        {KEEP}ask(this); // NEKO:NT43\n')
x.sub(P + 'ui/LaunchActivity.java', 'org.nekograph.feature.general.ScreenLight.front(false); // NEKO:GI1', 'org.nekograph.Hook.appLeft(); // NEKO:GI1')
x.sub(P + 'messenger/AppStartReceiver.java', '                ApplicationLoader.startPushService();\n            });\n', f'                {KEEP}look(); // NEKO:NT44\n            }});\n')
x.sub(P + 'messenger/AppStartReceiver.java', '''        } else if (intent != null && "org.telegram.start".equals(intent.getAction())) { // NEKO:GH11
            AndroidUtilities.runOnUIThread(ApplicationLoader::startPushService);
        }
''', f'''        }} else {KEEP}look(); // NEKO:GH11
''')
# Telegram asks these two only of the first account, whatever account is open
N, G = P + 'ui/NotificationsSettingsActivity.java', 'MessagesController.getGlobalNotificationsSettings()'
for i, (name, default) in enumerate((('pushConnection', 'backgroundConnection'), ('pushService', 'keepAliveService'))):
    read = f'preferences.getBoolean("{name}", getMessagesController().config.{default}.get())'
    x.sub(N, f'                SharedPreferences preferences = MessagesController.getNotificationsSettings(currentAccount);\n                enabled = {read};\n',
          f'                SharedPreferences preferences = {G}; // NEKO:NT45{"ab"[i]}\n                enabled = {read};\n')
    x.sub(N, f'{read}, true, true);\n', f'{G}.getBoolean("{name}", true), true, true); // NEKO:NT45{"cd"[i]}\n')
x.sub(M, '''            android:name=".NotificationsService"
            android:enabled="true"
            android:exported="true"
            android:foregroundServiceType="dataSync"
''', '''            android:name=".NotificationsService"
            android:enabled="true"
            android:exported="false"
            android:foregroundServiceType="remoteMessaging"
''')
x.after(M, '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />\n', '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING" /> <!-- NEKO: for NotificationsService -->\n')
x.before(M, '''        <service
            android:name=".NotificationsService"
''', '''        <!-- NEKO: it waits for messages, so it is of the kind that Android does not end after some hours -->
''')
x.sub(M, '''                <action android:name="org.telegram.start" />
                <action android:name="android.intent.action.BOOT_COMPLETED" />
''', '''                <action android:name="org.telegram.start" />
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" /> <!-- NEKO: an update ends the app -->
''')
# and nothing at Google is asked for a push that could not come: neither at every start by Firebase itself nor by Telegram
x.sub(P + 'messenger/PushListenerController.java', '        private Boolean hasServices;\n', '        private Boolean hasServices = false; // NEKO:NT46\n')
x.before(M, '''        <!-- media3-session (1.11+) adds it so that Bluetooth on API 36/37 lists a
''', '''        <!-- NEKO: Firebase would register with Google at every start; the font of androidx for emoji comes from Google's
             services too, and Telegram draws its own -->
        <provider
            android:name="com.google.firebase.provider.FirebaseInitProvider"
            tools:node="remove" />
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="${applicationId}.androidx-startup"
            android:exported="false"
            tools:node="merge">
            <meta-data
                android:name="androidx.emoji2.text.EmojiCompatInitializer"
                tools:node="remove" />
        </provider>

''')
x.sub('TMessagesProj/src/main/AndroidManifest.xml', 'android:name="com.google.android.gms.vision.DEPENDENCIES" android:value="face,barcode" />', 'android:name="com.google.android.gms.vision.DEPENDENCIES" android:value="face,barcode,ocr" /> <!-- NEKO: the text of a picture can be read from the first day on -->')
x.finish()
