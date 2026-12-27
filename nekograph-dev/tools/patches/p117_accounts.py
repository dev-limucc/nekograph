"""Hidden accounts."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java', 'new org.nekograph.feature.account.AccountsPage())); // NEKO:NT19\n', 'new org.nekograph.feature.account.AccountsPage())); // NEKO:NT19\n        for (int i = 0; i < o.getItemsCount(); i++) org.nekograph.feature.lock.HiddenAccounts.hold(this, o.getItemAt(i), o::dismiss); // NEKO:VG74\n')
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/AlertsCreator.java', '            if (u != null) {\n                AccountSelectCell cell = new AccountSelectCell(parentActivity, false);\n', '            if (u != null && org.nekograph.feature.lock.HiddenAccounts.isShown(a)) { // NEKO:VG75\n                AccountSelectCell cell = new AccountSelectCell(parentActivity, false);\n')
x.finish()
