"""Login: no phone-call permissions (the code arrives by app or SMS as well), one background to the screen edge."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1]); U = 'TMessagesProj/src/main/java/org/telegram/ui/'
x.sub(U + 'LoginActivity.java', '                checkPermissions = true;\n                checkShowPermissions = true;\n', '                checkPermissions = checkShowPermissions = org.nekograph.Hook.ASK_CALL_PERMISSIONS; // NEKO:LG1\n')
x.sub(U + 'LoginActivity.java', '    private boolean checkPermissions = true;\n    private boolean checkShowPermissions = true;\n', '    private boolean checkPermissions = org.nekograph.Hook.ASK_CALL_PERMISSIONS; // NEKO:LG2\n    private boolean checkShowPermissions = checkPermissions;\n')
for f, i in (('LoginActivity', 3), ('IntroActivity', 4)):
    x.before(U + f + '.java', '    @Override\n    public View createView(Context context) {\n', '    @Override\n    public int getNavigationBarColor() { return Theme.getColor(Theme.key_windowBackgroundWhite); } // NEKO:LG%d\n\n' % i)
x.sub('TMessagesProj/jni/intro/IntroRenderer.c', '    telegram_plane = create_textured_rectangle(CSizeMake(82, 74), telegram_plane_texture);\n    telegram_plane.params.anchor = xyzMake(6, -5, 0);\n', '    telegram_plane = create_textured_rectangle(CSizeMake(100, 100), telegram_plane_texture); // our mark: square, exactly in the middle\n    telegram_plane.params.anchor = xyzMake(0, 0, 0);\n')
x.after(U + 'IntroActivity.java', '        bottomPages = new BottomPagesView(context, viewPager, 6);\n', '        bottomPages.setColor(Theme.key_windowBackgroundWhiteGrayText4, Theme.key_featuredStickers_addButton); // NEKO:LG5\n')
if x.finish():
    import shutil
    res = pathlib.Path(sys.argv[1]) / 'TMessagesProj/src/main/res'
    for f in (pathlib.Path(__file__).parents[2] / 'staging/intro').glob('drawable-*/*.webp'): shutil.copy(f, res / f.parent.name / f.name)
