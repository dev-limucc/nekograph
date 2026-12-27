"""Own folder name and readable names for downloaded videos; no song names to Apple."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/messenger/'
I = M + 'ImageLoader.java'
for n, (var, base) in enumerate((('publicMediaDir', 'publicMediaDir'), ('telegramPath', 'newPath')), 1):
    x.sub(I, '%s = new File(%s, "Telegram");' % (var, base), '%s = new File(%s, org.nekograph.Hook.folder()); // NEKO:FD%d' % (var, base, n), 1)
x.sub(I, 'telegramPath = new File(path, "Telegram");', 'telegramPath = new File(path, org.nekograph.Hook.folder()); /* NEKO:FD3 */', 2)
x.before(M + 'FileLoader.java', '                    if (saveCustomPath) {\n                        operation.pathSaveData', '''                    final String nekoName = saveCustomPath ? null : org.nekograph.Hook.fileName(document); // NEKO:FD4
                    if (nekoName != null) {
                        storeFileName = nekoName;
                        saveCustomPath = true;
                    }
''', 1)
x.sub(M + 'MessageObject.java', '    public static String getArtworkUrl(TLRPC.Document document, boolean small) {\n        if (document == null) {', '    public static String getArtworkUrl(TLRPC.Document document, boolean small) {\n        if (document == null || !org.nekograph.Hook.songCovers()) { // NEKO:FD5', 1)
x.finish()
