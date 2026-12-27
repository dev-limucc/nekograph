"""An edited text stays within its length when letters or a decoration make it longer, and Recent actions asks once about a suspicious link."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/ui/'
x.sub(P + 'Components/ChatActivityEnterView.java', 'CharSequence text = org.nekograph.Hook.look(messageEditText == null ? "" : messageEditText.getTextToUse()); // NEKO:SC5',
      'CharSequence text = org.nekograph.Hook.edited(messageEditText == null ? "" : messageEditText.getTextToUse(), currentLimit); // NEKO:SC5')
x.sub(P + 'ChannelAdminLogActivity.java', '''    public void showOpenUrlAlert(final String url, boolean ask) {
        if (Browser.isInternalUrl(url, null) || !ask) {
''', '''    public void showOpenUrlAlert(final String url, boolean ask) {
        if (Browser.isInternalUrl(url, null) || !ask || org.nekograph.feature.links.LinkCheck.suspects(url)) { // NEKO:RK1
''')
x.finish()
