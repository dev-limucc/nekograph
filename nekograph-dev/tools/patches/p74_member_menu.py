"""Show messages, show media and copy username for the members of a group."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
H = 'org.nekograph.Hook.'
C, P, L = U + 'ChatActivity.java', U + 'ProfileActivity.java', U + 'ChatUsersActivity.java'
def rows(pad, id, on, n):
    lines = ((on, 'msg_message', 'NekoShowMessages', 'memberMessages(this, chatId, %s)'), (on, 'msg_media', 'NekoShowMedia', 'memberMedia(this, chatId, %s)'), (H + 'hasUsername(user)', 'msg_copy', 'NekoCopyUsername', 'memberUsername(this, %s)'))
    return ''.join('%s.addIf(%s, R.drawable.%s, getString(R.string.%s), () -> %s) // NEKO:MM%d\n' % (pad, on, icon, text, H + do % id, n + i) for i, (on, icon, text, do) in enumerate(lines))
x.before(P, '                    .addGapIf(!self && (canEditAdmin || canEditTag || canRestrict || allowKick))\n', rows(' ' * 20, 'user.id', 'true', 1), 1)
x.before(L, '                .addIf(allowSetAdmin, R.drawable.msg_admins, editingAdmin ? getString(R.string.EditAdminRights) : getString(R.string.SetAsAdmin), () -> openRightsFor.run(0))\n', rows(' ' * 16, 'peerId', '!isChannel', 4), 1)
x.sub(L, '            boolean result = allowSetAdmin || (ChatObject.canBlockUsers(currentChat) && canEditAdmin);\n            if (resultOnly || !result) {', '            boolean result = allowSetAdmin || (ChatObject.canBlockUsers(currentChat) && canEditAdmin) || !isChannel && user != null && selectType == SELECT_TYPE_MEMBERS; // NEKO:MM7\n            if (resultOnly || !result) {', 1)
a = '''                    data = AvatarPreviewer.Data.of(user, userFull, menuItems);
                    if (!AvatarPreviewer.canPreview(data)) {
                        data = AvatarPreviewer.Data.of(user, classGuid, menuItems);
                    }
                } else {
                    data = AvatarPreviewer.Data.of(user, classGuid, menuItems);
                }
                if (AvatarPreviewer.canPreview(data)) {
                    AvatarPreviewer.getInstance().show((ViewGroup) fragmentView, themeDelegate, data, item -> {
                        switch (item) {
'''
x.sub(C, a, a.replace('menuItems)', 'nekoItems)').replace('                    data = ', '                    data = ', 1) + '''                            case MESSAGES: // NEKO:MM9
                                org.nekograph.Hook.memberMessages(ChatActivity.this, currentChat.id, user.id);
                                break;
                            case MEDIA:
                                org.nekograph.Hook.memberMedia(ChatActivity.this, currentChat.id, user.id);
                                break;
                            case USERNAME:
                                org.nekograph.Hook.memberUsername(ChatActivity.this, user.id);
                                break;
''', 1)
b = '''                    menuItems[a++] = AvatarPreviewer.MenuItem.SEARCH_MESSAGES;
                }
                final TLGen_UserFull userFull = getMessagesController().getUserFull(user.id);
'''
x.sub(C, b, b.replace('                final TLGen_UserFull', '                final AvatarPreviewer.MenuItem[] nekoItems = org.nekograph.Hook.memberItems(menuItems, user, currentChat); // NEKO:MM8\n                final TLGen_UserFull'), 1)
x.sub(U + 'AvatarPreviewer.java', '        STORIES("NekoShowStories"', '        MESSAGES("NekoShowMessages", R.string.NekoShowMessages, R.drawable.msg_message),\n        MEDIA("NekoShowMedia", R.string.NekoShowMedia, R.drawable.msg_media), // NEKO:MM10\n        STORIES("NekoShowStories"', 1)
x.finish()
