"""MaterialGlass draws the glass of every bar and button (orders 22, 23)."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
x.sub(J + 'ui/Components/blur3/LiquidGlassEffect.java', '        final String code = AndroidUtilities.readRes(R.raw.liquid_glass_shader);\n', '        final String code = AndroidUtilities.readRes(R.raw.neko_liquid_glass); // NEKO:G1\n')
x.sub(J + 'messenger/LiteMode.java', '        value = preferences.getInt("lite_mode6", defaultValue);\n', '        value = preferences.getInt("lite_mode6", org.nekograph.Hook.liteDefault(defaultValue)); // NEKO:G2\n')
x.sub(J + 'ui/Components/blur3/drawable/BlurredBackgroundDrawable.java', '    private float lightAngle = GlassRim.LIGHT_TOP;\n', '    private float lightAngle = GlassRim.LIGHT_TOP_LEFT; // NEKO:G3\n')
x.finish()
