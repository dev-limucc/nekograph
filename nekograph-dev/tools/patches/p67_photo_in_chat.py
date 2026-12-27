"""Radius, size and margin of the photos beside messages. Telegram: 21, 42, 6, together 48."""
import re, sys, pathlib
here = pathlib.Path(__file__).parent
sys.path[:0] = [str(here), str(here.parent)]
from patchlib import Patch
from photo_space import lines
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/'
C, A, M = U + 'ui/Cells/ChatMessageCell.java', U + 'ui/ChatActivity.java', U + 'messenger/MessageObject.java'
H = 'org.nekograph.Hook.'
s = x.load(C) or x.files[C]
t = s.split('\n')
found = lines(s)
if len(found) != 28: x.fails.append('photo_space: %d places instead of 28' % len(found))
for n, i in enumerate(found):
    if '? 42 : 0' in t[i]: t[i] = t[i].replace('? 42 : 0', '? ' + H + 'photoSpace() - 6 : 0')
    else: t[i] = re.sub(r'(?<=[ (])48(?=[ )])', H + 'photoSpace()', t[i])
    t[i] += ' // NEKO:PS%d' % (n + 1)
x.files[C] = '\n'.join(t)
x.sub(C, '        avatarImage.setRoundRadius(dp(21));\n', '        avatarImage.setRoundRadius(dp(' + H + 'photoRadius())); // NEKO:PS30\n', 1)
x.sub(C, 'avatarImage.setImageCoords(dp(currentMessageObject.isRepostPreview ? 15 : 6), avatarImage.getImageY(), dp(currentMessageObject.isRepostPreview ? 36 : 42), dp(currentMessageObject.isRepostPreview ? 36 : 42));',
      'avatarImage.setImageCoords(dp(currentMessageObject.isRepostPreview ? 15 : ' + H + 'photoMargin()), avatarImage.getImageY(), dp(currentMessageObject.isRepostPreview ? 36 : ' + H + 'photoSize()), dp(currentMessageObject.isRepostPreview ? 36 : ' + H + 'photoSize())); // NEKO:PS31', 1)
x.sub(A, '                        if (y - dp(48) < top) {\n                            y = top + dp(48);\n', '                        if (y - dp(' + H + 'photoSize() + 6) < top) { // NEKO:PS32\n                            y = top + dp(' + H + 'photoSize() + 6); // NEKO:PS33\n', 1)
x.sub(A, 'imageReceiver.setImageY(y - dp(44));', 'imageReceiver.setImageY(y - dp(' + H + 'photoSize() + 2)); // NEKO:PS34', 1)
for n, v in ((35, '()'), (36, '')):
    a = '            } else if (needDrawAvatarInternal%s && !isOutOwner() && !messageOwner.isThreadMessage) {\n                maxWidth -= dp(52);' % v
    x.sub(M, a, a.replace('dp(52);', 'dp(%sphotoSpace() + 4); // NEKO:PS%d' % (H, n)), 1)
x.finish()
