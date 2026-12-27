"""The normal font for the text that Telegram draws itself."""
import re, sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
H = 'org.nekograph.Hook.'
x.sub(U + 'ActionBar/SimpleTextView.java', 'textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);', 'textPaint = ' + H + 'paint(new TextPaint(Paint.ANTI_ALIAS_FLAG)); // NEKO:FO2', 1)
x.sub(U + 'Components/AnimatedTextView.java', 'textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);', 'textPaint = ' + H + 'paint(new TextPaint(Paint.ANTI_ALIAS_FLAG)); // NEKO:FO3', 1)
x.sub(U + 'Components/Text.java', 'paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);', 'paint = ' + H + 'paint(new TextPaint(Paint.ANTI_ALIAS_FLAG)); // NEKO:FO4', 1)
T = U + 'ActionBar/Theme.java'
x.load(T)
for n, (method, probe) in enumerate((('createCommonMessageResources()', 'chat_msgTextPaint'), ('createCommonChatResources()', 'chat_timePaint'), ('createDialogsResources(Context context)', 'dialogs_timePaint'), ('createProfileResources(Context context)', 'profile_aboutTextPaint')), 5):
    s = x.files[T]
    a = s.index('    public static void ' + method); b = re.compile(r'\r?\n    }\r?\n').search(s, a).start()
    x.files[T] = s[:b] + '\n        %sthemePaints(%s); // NEKO:FO%d' % (H, probe, n) + s[b:]
x.finish()
