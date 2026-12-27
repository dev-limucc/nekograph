"""Small things seen in the pictures of m81 and m83."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'

x.after(U + 'Components/FilterTabsView.java', 'countWidth + dp(-2 * (counterText != null ? 1.0f : editingStartAnimationProgress)) : 0);\n', '            if (tabWidth != lastTabWidth && org.nekograph.design.glass.GlassFolders.works()) FilterTabsView.this.postInvalidateOnAnimation(); // NEKO:GC92\n')
x.sub(U + 'SecretVoicePlayer.java', 'isOut ? R.string.VoiceOnceClose : R.string.VoiceOnceDeleteClose));', 'isOut || closeAction == null ? R.string.VoiceOnceClose : R.string.VoiceOnceDeleteClose)); // NEKO:PV7')
x.finish()
