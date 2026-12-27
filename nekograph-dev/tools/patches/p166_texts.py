"""The phone build keeps no Android texts, only Telegram's tables: the name of the app comes from there too."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java',
      'return ApplicationLoader.applicationContext.getString(org.nekograph.Hook.ownName(stringRes)); // NEKO:NM1',
      'return getStringV2("NekoName", org.nekograph.Hook.ownName(stringRes), null); // NEKO:NM1')
x.sub('TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java',
      '    private String getStringV2(String key, @StringRes int stringRes, String fallback) {\n',
      '    private String getStringV2(String key, @StringRes int stringRes, String fallback) { return org.nekograph.core.OwnName.in(stringRes, getTheirString(key, stringRes, fallback)); } // NEKO:NM2\n'
      '    private String getTheirString(String key, @StringRes int stringRes, String fallback) { // NEKO:NM2\n')
# "Update Telegram" on a message of a newer kind
x.sub('TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java', '''        if (!force && !BuildVars.CHECK_UPDATES) {
            return;
        }
''', '''        if (!BuildVars.CHECK_UPDATES) { if (force) org.nekograph.Hook.noUpdate(progress); return; } // NEKO:UP1
''')
x.finish()
