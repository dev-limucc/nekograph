"""Locked chats and the hidden section: our Gate stands before the pages, our Locks answers what lists and notifications may show."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[2] / 'tools/patches'))
from patchlib import Patch
x = Patch(sys.argv[1])
T = 'TMessagesProj/src/main/java/org/telegram/'
L, G = 'org.nekograph.feature.lock.Locks', 'org.nekograph.feature.lock.Gate'

# the passcode screen and the page for a new passcode can work for another code than the app's
V = T + 'ui/Components/PasscodeView.java'
x.sub(V, 'SharedConfig.passcodeType ==', 'passcodeType() ==', 19)
x.sub(V, '!SharedConfig.checkPasscode(password)', '!checkPasscode(password)')
x.sub(V, 'parentActivity != null && SharedConfig.useFingerprintLock', 'parentActivity != null && useFingerprint()')
x.sub(V, '((LaunchActivity) parentActivity).allowShowFingerprintDialog(this))) {', '!isAppLock() /* NEKO:VG2 */ || ((LaunchActivity) parentActivity).allowShowFingerprintDialog(this))) {')
x.sub(V, '.setTitle(LocaleController.getString(R.string.UnlockToUse))', '.setTitle(title) // NEKO:VG3')
x.before(V, '    protected boolean isAppLock() {\n', """    protected int passcodeType() { return SharedConfig.passcodeType; } // NEKO:VG1
    protected boolean checkPasscode(String code) { return SharedConfig.checkPasscode(code); } // NEKO:VG1
    protected boolean useFingerprint() { return SharedConfig.useFingerprintLock; } // NEKO:VG1

""")
W = T + 'ui/Components/PasscodeViewDialog.java'
x.sub(W, '    public PasscodeViewDialog(@NonNull Context context) {\n', """    public PasscodeViewDialog(@NonNull Context context) { this(context, null); }
    public void close() { super.dismiss(); }

    public PasscodeViewDialog(@NonNull Context context, PasscodeView own) { // NEKO:VG4
""")
x.sub(W, '        passcodeView = new PasscodeView(context) {', '        passcodeView = own != null ? own : /* NEKO:VG4 */ new PasscodeView(context) {')
A = T + 'ui/PasscodeActivity.java'
x.before(A, '            boolean isFirst = SharedConfig.passcodeHash.isEmpty();\n', '            if (storeCode(password, currentPasswordType)) return; // NEKO:VG5\n')
x.before(A, '    private void processDone() {\n', """    protected boolean storeCode(String code, int type) { return false; } // NEKO:VG5
    protected boolean hasCode() { return !SharedConfig.passcodeHash.isEmpty(); } // NEKO:VG5

""")
x.sub(A, """                if (type == TYPE_SETUP_CODE) {
                    if (!SharedConfig.passcodeHash.isEmpty()) {""", """                if (type == TYPE_SETUP_CODE) {
                    if (hasCode()) { // NEKO:VG5""")

# pages
B = T + 'ui/ActionBar/BaseFragment.java'
x.after(B, '    public void onResume() {\n        isPaused = false;\n', f'        {G}.resumed(this); // NEKO:VG6\n')
x.after(B, '        isPaused = true;\n', f'        {G}.paused(this); // NEKO:VG7\n')
x.after(B, '    public void onFragmentDestroy() {\n', f'        {G}.destroyed(this); // NEKO:VG8\n')
x.sub(T + 'ui/ChatActivity.java', 'if (!firstLoading && !paused && !inPreviewMode && (chatMode == 0', f'if (!{G}.isCovered(this) /* NEKO:VG9 */ && !firstLoading && !paused && !inPreviewMode && (chatMode == 0')
N = T + 'ui/LaunchActivity.java'
x.sub(N, '() -> SharedConfig.passcodeHash.length() > 0 && !SharedConfig.allowScreenCapture);', f'() -> (SharedConfig.passcodeHash.length() > 0 || {L}.isOpen()) && !SharedConfig.allowScreenCapture); // NEKO:VG10')
x.after(N, '        UserConfig.selectedAccount = account;\n        UserConfig.getInstance(0).saveConfig(false);\n\n        checkCurrentAccount();\n', f'        {L}.close(); // NEKO:VG11\n')

# the chat list
D = T + 'ui/DialogsActivity.java'
MAIN = '!onlySelect && initialDialogsType == DIALOGS_TYPE_DEFAULT'
x.after(D, '        contentView.addView(floatingButton3, FragmentFloatingButton.createDefaultLayoutParams());\n', f'        if ({MAIN} && folderId == 0 && communityId == 0) {G}.gestures(this, floatingButton3, fragmentSearchField.editText); // NEKO:VG12\n')
x.sub(D, """        final ArrayList<MessagesController.DialogFilter> filters = getMessagesController().getDialogFilters();
        if (filters.size() > 1) {""", f"""        final ArrayList<MessagesController.DialogFilter> filters = getMessagesController().getDialogFilters();
        if (filters.size() > 1 && !({MAIN} && {L}.isOpen(currentAccount))) {{ // NEKO:VG13""")
x.before(D, '        return super.onBackPressed(invoked);\n', f'        if ({MAIN} && {G}.back(this, invoked)) return false; // NEKO:VG14\n')
x.sub(D, """        int message_id = cell.getMessageId();
        if (DialogObject.isEncryptedDialog(dialogId)) {""", f"""        int message_id = cell.getMessageId();
        if (DialogObject.isEncryptedDialog(dialogId) || {L}.isLocked(currentAccount, dialogId)) {{ // NEKO:VG15""")
C = T + 'ui/Cells/DialogCell.java'
x.sub(C, """            if (isForumCell()) {
                draftMessage = null;
                draftVoice = false;
                needEmoji = true;
                updateMessageThumbs();""", f"""            final String nekoLocked = isDialogCell && !isTopic ? {L}.preview(currentAccount, currentDialogId) : null; // NEKO:VG16
            if (nekoLocked != null) {{
                draftMessage = null;
                draftVoice = false;
                printingString = lastPrintString = null;
                messageString = nekoLocked;
            }} else if (isForumCell()) {{
                draftMessage = null;
                draftVoice = false;
                needEmoji = true;
                updateMessageThumbs();""")
x.sub(C, 'if (!drawForwardIcon && !isFolderCell() && !isForumCell() && !isDialogFolder() && draftMessage == null && message != null', 'if (nekoLocked == null /* NEKO:VG17 */ && !drawForwardIcon && !isFolderCell() && !isForumCell() && !isDialogFolder() && draftMessage == null && message != null')
x.after(C, """                    (dialog.unread_mentions_count > 0 ? (1 << 19) : 0) +
                    (dialog.unread_poll_votes_count > 0 ? (1 << 21) : 0);
""", f'            readHash ^= {L}.look(currentAccount, currentDialogId); // NEKO:VG18\n')

M = T + 'messenger/MessagesController.java'
x.sub(M, """    public ArrayList<TLGen_Dialog> getAllDialogs() {
        return allDialogs;
    }
""", f"""    public ArrayList<TLGen_Dialog> getAllDialogs() {{
        return {L}.dialogs(currentAccount, allDialogs); // NEKO:VG19
    }}
    public ArrayList<TLGen_Dialog> nekoAllDialogs() {{ return allDialogs; }} // NEKO:VG19
""")
x.sub(M, 'return SharedConfig.archiveHidden && dialogs_dict', f'return !{L}.isOpen(currentAccount) /* NEKO:VG20 */ && SharedConfig.archiveHidden && dialogs_dict')
x.before(M, '                        long dialogId = d.id;\n                        if (isCommunity) {\n', f'                        if ({L}.sealed(currentAccount, d.id)) continue; // NEKO:VG21\n')
x.sub(M, """            if (d instanceof TLGen_Dialog_dialog) {
                ArrayList<MessageObject> messageObjects = dialogMessage.get(d.id);""", f"""            if ({L}.sealed(currentAccount, d.id)) {{ // NEKO:VG22
                if ({L}.canForward(currentAccount, d.id) && canAddToForward(d) && d.folder_id == 0) dialogsForward.add(d);
                continue;
            }}
            if (d instanceof TLGen_Dialog_dialog) {{
                ArrayList<MessageObject> messageObjects = dialogMessage.get(d.id);""")
x.sub(M, '            boolean addToFolder = true;\n            if (addDialogToItsCommunity(d)) {', f'            boolean addToFolder = !{L}.excludes(currentAccount, d.id); // NEKO:VG23\n            if (addDialogToItsCommunity(d)) {{')

# contacts
K = T + 'messenger/ContactsController.java'
KEY = 'String key = UserObject.getFirstName(user);\n'
for pad, cont in ((' ' * 20, ' ' * 20 + 'if (key.length() > 1) {\n'), ('\n' + ' ' * 12, ' ' * 12 + 'if (key.length() > 1) {\n')):
    x.sub(K, pad + KEY + cont, pad + f'if ({L}.excludes(currentAccount, value.user_id)) continue; // NEKO:VG24\n' + pad.lstrip('\n') + KEY + cont)
x.before(K, '    private void buildContactsSectionsArrays(boolean sort) {\n', '    public void nekoRebuildSections() { buildContactsSectionsArrays(false); } // NEKO:VG25\n\n')
CONTACTS = 'new ArrayList<>(ContactsController.getInstance(currentAccount).contacts)'
for i, f in ((26, 'DialogsAdapter'), (27, 'ContactsAdapter'), (28, 'SearchAdapter')):
    x.sub(T + f'ui/Adapters/{f}.java', CONTACTS, f'{L}.contacts(currentAccount) /* NEKO:VG{i} */')
x.sub(T + 'ui/GroupCreateActivity.java', """                TLGen_User user = getMessagesController().getUser(arrayList.get(a).user_id);
                if (user == null || user.self || user.deleted) {""", f"""                TLGen_User user = getMessagesController().getUser(arrayList.get(a).user_id);
                if (user == null || user.self || user.deleted || {L}.sealed(currentAccount, user.id)) {{ // NEKO:VG29""")

# search
S = T + 'ui/Adapters/DialogsSearchAdapter.java'
x.sub(S, '!filter(recentSearchObjects.get(i).object)', f'({L}.sealed(currentAccount, recentSearchObjects.get(i).did) /* NEKO:VG30 */ || !filter(recentSearchObjects.get(i).object))', 2)
x.sub(S, """                    long did = cursor.longValue(0);

                    boolean add = false;
""", f"""                    long did = cursor.longValue(0);
                    if ({L}.sealed(currentAccount, did)) continue; // NEKO:VG31

                    boolean add = false;
""")
x.sub(S, """                            if (maxId != 0 && message.id <= maxId) {
                                continue;
                            }
                            MessageObject msg""", f"""                            if (maxId != 0 && message.id <= maxId || {L}.covers(currentAccount, did)) {{ // NEKO:VG32
                                continue;
                            }}
                            MessageObject msg""")
x.sub(S, 'getAllDialogs().add(newDialog);', 'nekoAllDialogs().add(newDialog); // NEKO:VG33')
x.before(T + 'ui/FilteredSearchView.java', """                        MessageObject messageObject = new MessageObject(currentAccount, res.messages.get(i), false, true);
                        messageObject.setQuery(finalQuery);""", f'                        if ({L}.covers(currentAccount, MessageObject.getDialogId(res.messages.get(i)))) continue; // NEKO:VG34\n')
H = T + 'ui/Adapters/SearchAdapterHelper.java'
x.after(H, 'TLGen_contacts_Found res = (TLGen_contacts_Found) response;\n', f'                        {L}.drop(currentAccount, res); // NEKO:VG35\n')
x.sub(H, """TLGen_User user = MessagesController.getInstance(currentAccount).getUser(contact.user_id);
                if (user == null) {""", f"""TLGen_User user = MessagesController.getInstance(currentAccount).getUser(contact.user_id);
                if (user == null || {L}.sealed(currentAccount, contact.user_id)) {{ // NEKO:VG36""")
R = T + 'messenger/MessagesStorage.java'
x.before(R, '                dialogsResult.put(id, dialogSearchResult);\n\n                if (dialogsType == DialogsActivity.DIALOGS_TYPE_BOT_REQUEST_PEER', f'                if ({L}.sealed(currentAccount, id)) continue; // NEKO:VG37\n')
x.sub(R, '                    if (dialogsResult.indexOfKey(uid) >= 0) {\n', f'                    if (dialogsResult.indexOfKey(uid) >= 0 || {L}.sealed(currentAccount, uid)) {{ // NEKO:VG38\n')

# widgets, sharing, shortcuts
x.sub(R, """                    if (id == -1) {
                        continue;
                    }
                    dids.add(id);""", f"""                    if (id == -1 || {L}.isGuarded(currentAccount, id)) {{ // NEKO:VG39
                        continue;
                    }}
                    dids.add(id);""", 2)
for pad, rest in (' ' * 20, 'if (add) {'), (' ' * 28, 'dids.add(dialogId);'):
    end = f'{pad}    continue;\n{pad}}}\n{pad}{rest}\n'
    x.sub(R, f'\n{pad}if (DialogObject.isFolderDialogId(dialogId)) {{\n{end}', f'\n{pad}if (DialogObject.isFolderDialogId(dialogId) || {L}.isGuarded(currentAccount, dialogId)) {{ // NEKO:VG40\n{end}')
for pad in ' ' * 24, ' ' * 28:
    x.sub(R, f'\n{pad}long dialogId = cursor.longValue(0);\n{pad}dids.add(dialogId);\n', f'\n{pad}long dialogId = cursor.longValue(0);\n{pad}if ({L}.isGuarded(currentAccount, dialogId)) continue; // NEKO:VG41\n{pad}dids.add(dialogId);\n')
E = T + 'ui/Components/ShareAlert.java'
x.sub(E, 'ArrayList<TLGen_Dialog> allDialogs = MessagesController.getInstance(currentAccount).getAllDialogs();', f'ArrayList<TLGen_Dialog> allDialogs = {L}.shareDialogs(currentAccount); // NEKO:VG42')
x.before(E, '                        dialogsResult.put(id, dialogSearchResult);\n', f'                        if (!{L}.canForward(currentAccount, id)) continue; // NEKO:VG43\n')
x.sub(E, '                        if (dialogsResult.indexOfKey(uid) >= 0) {\n', f'                        if (dialogsResult.indexOfKey(uid) >= 0 || !{L}.canForward(currentAccount, uid)) {{ // NEKO:VG44\n')
Q = T + 'messenger/MediaDataController.java'
x.after(Q, '    public void buildShortcuts() {\n', f'        hints = {L}.hints(currentAccount, hints); // NEKO:VG45\n')
x.sub(Q, '        TLGen_User user = getMessagesController().getUser(dialogId);\n        if (user == null || user.bot || user.self) {', f'        TLGen_User user = getMessagesController().getUser(dialogId);\n        if (user == null || user.bot || user.self || {L}.isGuarded(currentAccount, dialogId)) {{ // NEKO:VG46')

# notifications
O = T + 'messenger/NotificationsController.java'
x.before(O, """        if (messageObjects != null) {
            for (int i = 0; i < messageObjects.size(); ++i) {
                final MessageObject messageObject = messageObjects.get(i);""", f'        {L}.dropSilent(currentAccount, messageObjects); // NEKO:VG47\n')
x.sub(O, 'if (messageObject.isStoryReactionPush) return 0;\n        int popup = 0;', f'if (messageObject.isStoryReactionPush || {L}.isGuarded(currentAccount, dialogId)) return 0; // NEKO:VG48\n        int popup = 0;')
x.sub(O, '                int newCount = dialogsToUpdate.get(dialogId);\n', f'                int newCount = {L}.silent(currentAccount, dialogId) ? 0 : dialogsToUpdate.get(dialogId); // NEKO:VG49\n')
x.before(O, """        getMessagesController().putUsers(users, true);
        getMessagesController().putChats(chats, true);
        getMessagesController().putEncryptedChats(encryptedChats, true);

        notificationsQueue.postRunnable(() -> {
            pushDialogs.clear();""", f'        {L}.dropSilent(currentAccount, dialogs, messages, push); // NEKO:VG50\n')
x.sub(O, 'new ArrayList<>(MessagesController.getInstance(a).allDialogs)', f'{L}.counted(a, MessagesController.getInstance(a).allDialogs) /* NEKO:VG51 */')
x.after(O, '                            TLGen_Dialog dialog = MessagesController.getInstance(a).allDialogs.get(i);\n', f'                            if ({L}.silent(a, dialog.id)) continue; // NEKO:VG52\n')
VEIL = f'final String nekoVeil = {L}.veil(currentAccount, messageObject.getDialogId()); if (nekoVeil != null) return nekoVeil; // NEKO:VG'
x.sub(O, """            return LocaleController.getString(R.string.NotificationHiddenMessage);
        }
        long dialogId = messageObject.messageOwner.dialog_id;""", f"""            return LocaleController.getString(R.string.NotificationHiddenMessage);
        }}
        {VEIL}53
        long dialogId = messageObject.messageOwner.dialog_id;""")
x.sub(O, """            return LocaleController.getString(R.string.YouHaveNewMessage);
        }
        if (messageObject.isStoryPush || messageObject.isStoryMentionPush) {""", f"""            return LocaleController.getString(R.string.YouHaveNewMessage);
        }}
        {VEIL}54
        if (messageObject.isStoryPush || messageObject.isStoryMentionPush) {{""")
x.before(O, '            boolean passcode = AndroidUtilities.needShowPasscode() || SharedConfig.isWaitingForPasscodeEnter;\n            final boolean allowSummary', f'            chatName = {L}.shownName(currentAccount, dialog_id, chatName); // NEKO:VG55\n')
x.sub(O, 'if (pushDialogs.size() == 1 && Build.VERSION.SDK_INT < 28) {', f'if (pushDialogs.size() == 1 && Build.VERSION.SDK_INT < 28 && !{L}.isHidden(currentAccount, dialog_id)) {{ // NEKO:VG56')
x.sub(O, """            if (chat == null && user != null && user.phone != null && user.phone.length() > 0) {
                mBuilder.addPerson""", f"""            if (chat == null && user != null && user.phone != null && user.phone.length() > 0 && !{L}.isHidden(currentAccount, dialog_id)) {{ // NEKO:VG57
                mBuilder.addPerson""")
for i, d, t in ((58, 'dialogId', 'topicId'), (59, 'lastDialogId', 'lastTopicId')):
    x.sub(O, f'setChannelId(validateChannelId({d}, {t}, ', f'setChannelId({L}.isHidden(currentAccount, {d}) ? {L}.channel(!isSilent && !isInApp) : /* NEKO:VG{i} */ validateChannelId({d}, {t}, ')
x.before(O, '            if (photoPath != null) {\n                avatarFile = ', f"""            final boolean nekoVeiled = {L}.veil(currentAccount, dialogId) != null; // NEKO:VG60
            if (nekoVeiled) canReply = false;
            if ({L}.isHidden(currentAccount, dialogId)) {{
                name = {L}.shownName(currentAccount, dialogId, name);
                photoPath = null;
                user = null;
                chat = null;
            }}
""")
x.sub(O, '            if (lastMessageObject != null && lastMessageObject.messageOwner != null && lastMessageObject.messageOwner.reply_markup instanceof TLRPC.TL_replyInlineMarkup) {', '            if (!nekoVeiled /* NEKO:VG61 */ && lastMessageObject != null && lastMessageObject.messageOwner != null && lastMessageObject.messageOwner.reply_markup instanceof TLRPC.TL_replyInlineMarkup) {')
x.sub(O, '                    CharSequence personName = "";\n', '                    CharSequence personName = nekoVeiled ? name : ""; // NEKO:VG64\n')
x.sub(O, 'if (unsupportedNotificationShortcut() || ChatObject.isChannel(chat) && !chat.megagroup) {', f'if ({L}.isGuarded(currentAccount, did) /* NEKO:VG62 */ || unsupportedNotificationShortcut() || ChatObject.isChannel(chat) && !chat.megagroup) {{')
x.sub(T + 'ui/Stories/StoriesController.java', 'if (user != null && !isContactOrService(user)) {\n                    list.remove(k);', f'if (user != null && (!isContactOrService(user) || {L}.sealed(currentAccount, dialogId))) {{ // NEKO:VG63\n                    list.remove(k);')
x.finish()
