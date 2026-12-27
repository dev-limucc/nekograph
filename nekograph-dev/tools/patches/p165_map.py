"""The map and the own place without Google: our own providers behind Telegram's pages, the library that draws the map, and Google's key out of the app."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])

LOADER = 'TMessagesProj/src/main/java/org/telegram/messenger/ApplicationLoader.java'
x.sub(LOADER, '        return new GoogleMapsProvider();\n', '        return new org.nekograph.feature.map.FreeMaps(); // NEKO:MP7\n')
x.sub(LOADER, '        return new GoogleLocationProvider();\n', '        return new org.nekograph.feature.map.FreeLocation(); // NEKO:MP8\n')

GOOGLE = "    implementation 'com.google.android.gms:play-services-maps:18.1.0'\n"
KEY = '        <meta-data android:name="com.google.android.maps.v2.API_KEY" android:value="AIzaSyA-t0jLPjUt2FxrA8VPK2EiYHcYcboIR6k" />\n'
for path, old, new in (
    ('TMessagesProj/build.gradle', GOOGLE, GOOGLE + "    implementation 'org.maplibre.gl:android-sdk-opengl:13.8.1'\n"),
    ('TMessagesProj/config/release/AndroidManifest_standalone.xml', KEY, ''),
):
    if (x.root / path).exists(): x.sub(path, old, new)
    else: print('NOT CHANGED, not in this folder:', path)
x.finish()
