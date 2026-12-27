"""Sponsored content is never requested (order 24)."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
x.after(J + 'messenger/MessagesController.java', '    public SponsoredMessagesInfo getSponsoredMessages(long dialogId) {\n', '        if (org.nekograph.Hook.hideSponsored()) return null; // NEKO:A1\n')
x.after(J + 'messenger/video/VideoAds.java', '        if (loading || loaded) return;\n', '        if (org.nekograph.Hook.hideSponsored()) return; // NEKO:A2\n')
x.sub(J + 'ui/Adapters/DialogsSearchAdapter.java', '            if (query == null || query.length() < 4 || UserConfig', '            if (org.nekograph.Hook.hideSponsored() || query == null || query.length() < 4 || UserConfig')
x.sub(J + 'ui/Adapters/DialogsSearchAdapter.java', 'isSponsoredDisabled()) {\n                sponsoredQuery = null;', 'isSponsoredDisabled()) { // NEKO:A3\n                sponsoredQuery = null;')
x.after(J + 'ui/NewsAds.java', '            if (loading || exhausted || !pending.isEmpty()) return;\n', '            if (org.nekograph.Hook.hideSponsored()) return; // NEKO:A4\n')
x.sub(J + 'messenger/MessagesController.java', '                if (res.peer == null) {\n                    did = 0;', '                if (res.peer == null || org.nekograph.Hook.hideSponsored() && TextUtils.isEmpty(res.psa_type)) { // NEKO:A5\n                    did = 0;')
x.finish()
