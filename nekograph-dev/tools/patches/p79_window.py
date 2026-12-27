"""Lines about a member without a photo; the small window button on videos."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
C, M, V = U + 'ChatActivity.java', U + 'Cells/ChatMessageCell.java', U + 'PhotoViewer.java'
H = 'org.nekograph.Hook.'
s = x.load(C); a = s.index('                            openSearchWithUser(user);\n                        })\n                        .setDrawScrim(false)')
b = s.index('                        .setDrawScrim(false)', a)
P = '                        .addIf(' 
G = 'currentChat != null && !ChatObject.isChannelAndNotMegaGroup(currentChat)'
x.files[C] = (s[:b] + P + G + ', R.drawable.msg_message, getString(R.string.NekoShowMessages), () -> ' + H + 'memberMessages(ChatActivity.this, currentChat.id, user.id)) // NEKO:MM11\n'
    + P + G + ', R.drawable.msg_media, getString(R.string.NekoShowMedia), () -> ' + H + 'memberMedia(ChatActivity.this, currentChat.id, user.id)) // NEKO:MM12\n'
    + P + H + 'hasUsername(user), R.drawable.msg_copy, getString(R.string.NekoCopyUsername), () -> ' + H + 'memberUsername(ChatActivity.this, user.id)) // NEKO:MM13\n' + s[b:])
N = 'org.nekograph.feature.bubble.SideButtons nekoSide = new org.nekograph.feature.bubble.SideButtons(this); // NEKO:SB1\n'
x.sub(M, N, N + '    private final org.nekograph.feature.message.SmallWindow nekoWindow = new org.nekograph.feature.message.SmallWindow(this); // NEKO:SW1\n', 1)
x.sub(M, '        if (nekoSide.touch(event)) return true; // NEKO:SB6\n', '        if (nekoSide.touch(event)) return true; // NEKO:SB6\n        if (nekoWindow.touch(event)) return true; // NEKO:SW2\n', 1)
s = x.load(M); a = s.index('    public void drawOverlays(Canvas canvas) {'); b = s.index('        long newAnimationTime', a)
x.files[M] = s[:b] + '        nekoWindow.draw(canvas); // NEKO:SW3\n' + s[b:]
s = x.load(V); a = s.index('public void onRenderedFirstFrame() {'); t = 'textureUploaded = true;'; b = s.index(t, a) + len(t)
x.files[V] = s[:b] + ' if (' + H + 'startsInWindow()) AndroidUtilities.runOnUIThread(PhotoViewer.this::switchToPip); // NEKO:SW4' + s[b:]
x.finish()
