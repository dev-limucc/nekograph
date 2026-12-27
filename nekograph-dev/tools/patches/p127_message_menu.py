"""The menu of a message with the corners of the other glass menus."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.after('TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java', """                .setColorProvider(BlurredBackgroundProviderImpl.messageMenuBackground(resourceProvider))
                .setRadius(dp(12))
                .setPadding(dp(8)));
""", '            org.nekograph.design.glass.GlassMenu.corners(popupLayout); // NEKO:GC38\n')
x.finish()
