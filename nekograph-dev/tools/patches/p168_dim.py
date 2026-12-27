"""Behind every menu the page gets equally dark; a menu that leaves the page as it is still does."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/ItemOptions.java', '''    public ItemOptions setDimAlpha(int dimAlpha) {
        this.dimAlpha = dimAlpha;
''', '''    public ItemOptions setDimAlpha(int dimAlpha) {
        this.dimAlpha = dimAlpha == 0 ? 0 : org.nekograph.design.glass.GlassMenu.dim(dimAlpha); // NEKO:GR13
''')
x.finish()
