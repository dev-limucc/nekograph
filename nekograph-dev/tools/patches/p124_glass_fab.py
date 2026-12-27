"""The round floating button gets the edge of glass."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
F = 'TMessagesProj/src/main/java/org/telegram/ui/Components/FragmentFloatingButton.java'
x.before(F, '            final int iconColor = Theme.getColor(Theme.key_chats_actionIcon, resourcesProvider);\n', '            org.nekograph.design.glass.GlassRim.set(this, true, SIZE); // NEKO:GC22\n')
x.finish()
