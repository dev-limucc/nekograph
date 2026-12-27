"""Radius, size and margin of the photos in the chat list."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C = 'TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogCell.java'
H = 'org.nekograph.Hook.'
x.sub(C, '    public int avatarStart = 11;\n    public int messagePaddingStart = 72;\n', '    public int avatarStart = ' + H + 'avatarMargin(); // NEKO:AV1\n    public int messagePaddingStart = avatarStart + ' + H + 'avatarSize() + 9; // NEKO:AV2\n', 1)
x.sub(C, '                avatarRadius = dp(28);\n', '                avatarRadius = dp(' + H + 'avatarRadius()); // NEKO:AV3\n', 1)
for size, gap, n in ((56, 13, 4), (52, 11, 7)):
    s = H + 'avatarSize()' + (' + 4' if size == 56 else '')
    x.sub(C, 'avatarLeft = getMeasuredWidth() - dp(%d + avatarStart);' % size, 'avatarLeft = getMeasuredWidth() - dp(%s + avatarStart); // NEKO:AV%d' % (s, n), 1)
    x.sub(C, 'thumbLeft = avatarLeft + dp(56 + %d);' % gap, 'thumbLeft = avatarLeft + dp(%savatarSize() + %d); // NEKO:AV%d' % (H, gap + 4, n + 1), 1)
    a = '            storyParams.originalAvatarRect.set(avatarLeft, avatarTop, avatarLeft + dp(%d), avatarTop + dp(%d));\n' % (size, size)
    x.sub(C, a, '            ' + H + 'avatarRect(storyParams.originalAvatarRect, avatarLeft, avatarTop, %d); // NEKO:AV%d\n' % (size, n + 2), 1)
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Cells/ProfileChannelCell.java', 'dialogCell.messagePaddingStart = 83;', 'dialogCell.messagePaddingStart = 31 + ' + H + 'avatarSize(); // NEKO:AV10', 1)
x.sub('TMessagesProj/src/main/java/org/telegram/ui/TopicsFragment.java', 'dialogCell.messagePaddingStart = 72;', 'dialogCell.messagePaddingStart = dialogCell.avatarStart + ' + H + 'avatarSize() + 9; // NEKO:AV11', 1)
x.finish()
