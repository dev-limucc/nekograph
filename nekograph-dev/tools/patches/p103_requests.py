"""All join requests at once."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
A = 'TMessagesProj/src/main/java/org/telegram/ui/MemberRequestsActivity.java'
F = 'org.nekograph.feature.people.JoinRequests'
x.after(A, '    private final MemberRequestsDelegate delegate;\n', '    private final long chatId; // NEKO:XS9\n')
x.after(A, '    public MemberRequestsActivity(long chatId) {\n', '        this.chatId = chatId; // NEKO:XS9\n')
x.after(A, '                if (id == -1) {\n                    finishFragment();\n                }\n', f'                {F}.click(MemberRequestsActivity.this, chatId, id); // NEKO:XS9\n')
x.after(A, '        searchItem.setVisibility(View.GONE);\n', f'        {F}.menu(menu); // NEKO:XS9\n')
x.finish()
