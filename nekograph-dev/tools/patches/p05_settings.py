"""M1: our settings page, reachable from the official settings, their search and tg://settings/neko links."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); J = 'TMessagesProj/src/main/java/org/telegram/'; A = J + 'ui/SettingsActivity.java'
x.after(J + 'messenger/ApplicationLoader.java', '        applicationHandler = new Handler(applicationContext.getMainLooper());\n', '        org.nekograph.Hook.appStarted(); // NEKO:APP1\n')
x.before(A, '        items.add(UItem.asHeader(getString(R.string.SettingsHelp)));\n', '        org.nekograph.Hook.settingsRows(items); // NEKO:SE1\n')
x.sub(A, '        switch (item.id) {\n            case 1:\n                presentSettingFragment(new UserInfoActivity());', '        switch (item.id) {\n            case org.nekograph.Hook.SETTINGS_ROW: presentSettingFragment(org.nekograph.Hook.settingsPage()); break; // NEKO:SE2\n            case 1:\n                presentSettingFragment(new UserInfoActivity());')
x.before(J + 'ui/LinkManager.java', '        // legacy paths:\n        if ("theme".equalsIgnoreCase(first)', '        if (org.nekograph.Hook.settingsLink(segments) != null) { presentFragment(org.nekograph.Hook.settingsLink(segments)); return true; } // NEKO:SE3\n')
x.sub(J + 'ui/ProfileActivity.java', '            searchArray = onCreateSearchArray(fragment);', '            searchArray = org.nekograph.Hook.settingsSearch(onCreateSearchArray(fragment), fragment); // NEKO:SE4')
x.sub(A, 'sb.append(PhoneFormat.getInstance().format("+" + user.phone));', 'if (org.nekograph.Hook.showMyNumber()) sb.append(PhoneFormat.getInstance().format("+" + user.phone)); // NEKO:SE5')
x.sub(A, '            sb.append(" • @").append(username);', '            sb.append(sb.length() > 0 ? " • @" : "@").append(username); // NEKO:S5b')
x.finish()
