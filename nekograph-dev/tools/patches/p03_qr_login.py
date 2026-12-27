"""M1: QR login. Our classes + three one-line hooks."""
import sys, shutil, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); J = 'TMessagesProj/src/main/java/org/telegram/'
A = J + 'ui/LoginActivity.java'
x.sub(A, 'final boolean allowTestBackend = (BuildVars.DEBUG_VERSION || TEST_BACKEND_IN_STORE && !BuildConfig.BUNDLE) || getConnectionsManager().isTestBackend();', 'final boolean allowTestBackend = false; // NEKO:Q3')
x.before(A, '            if (bottomMargin > 0 && !AndroidUtilities.isSmallScreen()) {\n                Space bottomSpacer', '            if (activityMode == MODE_LOGIN) org.nekograph.Hook.loginPhoneView(this, currentAccount, auth -> onAuthSuccess(auth), this::requestPassword); // NEKO:Q1\n')
x.before(J + 'messenger/MessagesController.java', '            } else if (baseUpdate instanceof TL_update.TL_updateServiceNotification) {\n                TL_update.TL_updateServiceNotification update =', '            } else if (baseUpdate instanceof TL_update.TL_updateLoginToken) {\n                org.nekograph.Hook.loginTokenAccepted(currentAccount); // NEKO:Q2\n')
if x.finish():
    st = x.root.parent / 'staging'
    shutil.copytree(st / 'src/org/nekograph', x.root / 'TMessagesProj/src/main/java/org/nekograph', dirs_exist_ok=True)
    shutil.copytree(st / 'res', x.root / 'TMessagesProj/src/neko/res', dirs_exist_ok=True)
