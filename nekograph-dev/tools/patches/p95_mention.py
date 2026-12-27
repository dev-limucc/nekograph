"""Marked words become a mention: with an ID or from the contacts."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
C, E, F, M = ('TMessagesProj/src/main/java/org/telegram/' + n for n in ('ui/ChatActivity.java', 'ui/Components/EditTextCaption.java', 'ui/ActionBar/FloatingToolbar.java', 'messenger/MediaDataController.java'))
K = 'org.nekograph.feature.send.Mention'
x.after(C, 'R.id.menu_link, order++, LocaleController.getString(R.string.CreateLink));\n', f'        if (includeLinks && encryptedChat == null) order = {K}.add(menu, order); // NEKO:ME1\n')
x.after(E, '    public boolean performMenuAction(int itemId) {\n', f'        if ({K}.click(this, itemId, selectionStart, selectionEnd)) return true; // NEKO:ME2\n')
x.sub(E, '    protected void notifySpansChanged() {', '    public void notifySpansChanged() { // NEKO:ME3')
x.sub('TMessagesProj/src/main/java/org/telegram/ui/iv/RichEditText.java', '    protected void notifySpansChanged() {', '    public void notifySpansChanged() { // NEKO:ME6')
x.sub(F, '''        R.id.menu_link,
        R.id.menu_quote,
''', '''        R.id.menu_link,
        R.id.neko_mention_id, R.id.neko_mention_contact, // NEKO:ME4
        R.id.menu_quote,
''')
x.after(M, '                    entity.user_id = getMessagesController().getInputUser(Utilities.parseLong(spansMentions[b].getURL()));\n', f'                    entity.user_id = {K}.user(entity.user_id, spansMentions[b]); // NEKO:ME5\n')
x.finish()
