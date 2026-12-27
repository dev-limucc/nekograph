"""Telegram's own glass unless MaterialGlass is chosen."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/blur3/LiquidGlassEffect.java', 'AndroidUtilities.readRes(R.raw.neko_liquid_glass); // NEKO:G1', 'AndroidUtilities.readRes(org.nekograph.Neko.skin.get() == 1 ? R.raw.neko_liquid_glass : R.raw.liquid_glass_shader); // NEKO:G1')
x.finish()
