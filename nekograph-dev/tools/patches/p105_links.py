"""Apps are checked before they are installed, links open in Instant View."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/messenger/'
A = J + 'AndroidUtilities.java'
S = '                    AlertsCreator.createApkRestrictedDialog(activity, resourcesProvider).show();\n                    return true;\n                }\n'
i = 'org.nekograph.feature.files.AppCheck.ask(f, activity, resourcesProvider, () -> openForView(f, fileName, mimeType, activity, resourcesProvider, restrict))'
head = '            if (realMimeType != null && realMimeType.equals("application/vnd.android.package-archive")) {\n                if (restrict) return true;\n                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ApplicationLoader.applicationContext.getPackageManager().canRequestPackageInstalls()) {\n'
x.after(A, head + S, f'                if ({i}) return true; // NEKO:XS12\n')
x.sub(J + 'browser/Browser.java', '.getCurrentUser() != null && (isTelegraphUrl(host, true) || ', '.getCurrentUser() != null && (org.nekograph.feature.message.ChatHabits.instant(uri, internalUri) /* NEKO:XS13 */ || isTelegraphUrl(host, true) || ')
x.finish()
