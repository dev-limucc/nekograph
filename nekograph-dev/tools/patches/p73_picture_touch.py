"""A tap on the picture in a list, three more lines for Telegram's picture menu, own fonts, own status bar icon."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
R = U + 'Components/RecyclerListView.java'
for n, pad in ((1, 28), (2, 44)):
    a = '\n' + ' ' * pad + 'if (onItemClickListener != null) {\n' + ' ' * (pad + 4) + 'onItemClickListener.onItemClick(view, position);'
    x.sub(R, a, a.replace('if (onItem', 'if (org.nekograph.Hook.pictureTouch(RecyclerListView.this, view, x - view.getX(), y - view.getY())) { // NEKO:TP%d\n' % n + ' ' * pad + '} else if (onItem'), 1)
x.sub(U + 'AvatarPreviewer.java', 'R.string.AvatarPreviewSearchMessages, R.drawable.msg_search);', """R.string.AvatarPreviewSearchMessages, R.drawable.msg_search),
        USERNAME("NekoCopyUsername", R.string.NekoCopyUsername, R.drawable.msg_copy), // NEKO:TP3
        AVATAR("NekoShowPictures", R.string.NekoShowPictures, R.drawable.msg_photos),
        STORIES("NekoShowStories", R.string.NekoShowStories, R.drawable.msg_menu_stories);""", 1)
x.sub('TMessagesProj/src/main/java/org/telegram/messenger/AndroidUtilities.java', '    public static Typeface getTypeface(String assetPath) {\n        synchronized (typefaceCache) {\n            if (!typefaceCache.containsKey(assetPath)) {\n                try {\n                    Typeface t;\n                    if (Build', '    public static Typeface getTypeface(String assetPath) {\n        synchronized (typefaceCache) {\n            if (!typefaceCache.containsKey(assetPath)) {\n                try {\n                    Typeface t = org.nekograph.Hook.font(assetPath); // NEKO:FO1\n                    if (t != null) {\n                    } else if (Build', 1)
N = 'TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java'
x.load(N); parts = x.files[N].split('.setSmallIcon(R.drawable.notification)')
if len(parts) != 4: x.fails.append('small icon: %d places instead of 3' % (len(parts) - 1))
x.files[N] = parts[0] + ''.join('.setSmallIcon(org.nekograph.Hook.notifyIcon()) // NEKO:NI%d' % i + p for i, p in enumerate(parts[1:], 1))
x.finish()
