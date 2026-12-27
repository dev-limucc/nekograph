"""Two rows of ours in Telegram's settings: accounts and Nekograph."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java', "            case org.nekograph.Hook.SETTINGS_ROW: presentSettingFragment(org.nekograph.Hook.settingsPage()); break; // NEKO:SE2\n", "            case org.nekograph.Hook.ACCOUNTS_ROW: case org.nekograph.Hook.SETTINGS_ROW: presentSettingFragment(org.nekograph.Hook.settingsPage(item.id)); break; // NEKO:SE2\n")
x.finish()
