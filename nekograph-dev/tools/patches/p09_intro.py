"""M2: welcome screen with our mark, name and texts."""
import sys, pathlib, shutil; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); I = 'TMessagesProj/src/main/java/org/telegram/ui/IntroActivity.java'
x.sub(I, '        titles[0] = ssb;\n', '        titles[0] = ssb; org.nekograph.Hook.intro(titles, messages); // NEKO:I1\n')
x.sub(I, "paint.setColor(ThemeColors.TELEGRAM_COLOR); // It's logo color, it should not be colored by the theme", "paint.setColor(org.nekograph.Hook.LOGO_COLOR); // NEKO:I2")
if x.finish():
    res = pathlib.Path(sys.argv[1]) / 'TMessagesProj/src/main/res'
    for f in (pathlib.Path(__file__).parents[2] / 'staging/intro').glob('drawable-*/*.webp'): shutil.copy(f, res / f.parent.name / f.name)
