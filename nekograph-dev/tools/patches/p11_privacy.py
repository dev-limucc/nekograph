"""Rest of the privacy audit: maps through Telegram only, no typing sent to a search engine, fewer permissions, exact alarms."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); J = 'TMessagesProj/src/main/java/org/telegram/'; M = J + 'messenger/MessagesController.java'
x.sub(M, '        mapProvider = mainPreferences.getInt("mapProvider", 0);\n', '        mapProvider = org.nekograph.Hook.MAPS_BY_TELEGRAM; // NEKO:P1\n')
x.before(M, '            editor.putInt("mapProvider", mapProvider);\n', '            mapProvider = org.nekograph.Hook.MAPS_BY_TELEGRAM; // NEKO:P2\n')
x.sub(J + 'ui/web/AddressBarList.java', '        if (TextUtils.isEmpty(input)) {\n            suggestions.clear();\n', '        if (TextUtils.isEmpty(input) || !org.nekograph.Hook.searchSuggestions()) { // NEKO:P3\n            suggestions.clear();\n')
U = '    <uses-permission android:name="android.permission.%s" />\n'
x.sub('TMessagesProj/src/main/AndroidManifest.xml', U % 'READ_PHONE_NUMBERS', U % 'SCHEDULE_EXACT_ALARM')
for p in ('CALL_PHONE', 'READ_CALL_LOG', 'READ_PHONE_NUMBERS'):
    x.sub('TMessagesProj/config/release/AndroidManifest_standalone.xml', U % p, '')
x.finish()
