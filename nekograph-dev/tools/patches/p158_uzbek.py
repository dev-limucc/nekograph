"""Uzbek alphabets and links without tracking in everything that is sent, the app in Uzbek Cyrillic or in the new Latin."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
S, L, E = P + 'messenger/SendMessagesHelper.java', P + 'messenger/LocaleController.java', P + 'ui/Components/ChatActivityEnterView.java'
HOOK = 'org.nekograph.Hook.'

# ---- what is sent: one door, and a mark for what went through it or belongs to somebody else
x.after(S, '''    public void sendMessage(SendMessageParams sendMessageParams) {
''', f'''        {HOOK}outgoing(currentAccount, sendMessageParams); // NEKO:UZ1
''')
x.after(S, '''        public boolean keepDraft; // NEKO:KO27
''', '''        public boolean asIs; // NEKO:UZ2
''')
x.after(S, '''            SendMessagesHelper.SendMessageParams fparams = SendMessagesHelper.SendMessageParams.of(messageObject.messageOwner.message, did, messageObject.replyMessageObject, null, webPage, true, entities, null, null, true, 0, 0, null, false);
''', '''            fparams.asIs = true; // NEKO:UZ2
''')
x.after(S, '''                        final SendMessageParams params = SendMessageParams.of(msgObj.messageText.toString(), peer, null, replyToTopMsg, webPage, webPage != null, msgObj.messageOwner.entities, null, null, notify, scheduleDate, scheduleRepeatPeriod, null, false);
''', '''                        params.asIs = true; // NEKO:UZ2
''')
x.sub(E, 'replyingMessageObject, replyToTopMsg, messageWebPage, messageWebPageSearch, entities, null, null, notify, scheduleDate, scheduleRepeatPeriod, sendAnimationData, updateStickersOrder);\n',
      f'''replyingMessageObject, replyToTopMsg, {HOOK}preview(messageWebPage), messageWebPageSearch, entities, null, null, notify, scheduleDate, scheduleRepeatPeriod, sendAnimationData, updateStickersOrder); // NEKO:UZ3
                params.asIs = true; // NEKO:UZ3
''')
x.sub(E, 'if (processSendingText(text, notify, scheduleDate, scheduleRepeatPeriod, payStars)) {', f'if (processSendingText({HOOK}look(text), notify, scheduleDate, scheduleRepeatPeriod, payStars)) {{ // NEKO:UZ4')
x.sub(E, 'editingMessageObject.messageOwner.media.webpage = parentFragment.messagePreviewParams.webpage;', f'editingMessageObject.messageOwner.media.webpage = {HOOK}preview(parentFragment.messagePreviewParams.webpage); // NEKO:UZ5')
x.after(E, '''                sendMessageParams.monoForumPeer = DialogObject.getPeerDialogId(editingMessageObject.messageOwner.saved_peer_id);
''', '''                sendMessageParams.asIs = true; // NEKO:UZ5
''')
x.after(S, '''                        inputWebpage.force_large_media = newMsg.media.force_large_media;
''', '''                        inputWebpage.optional = true; // NEKO:UZ5
''')
x.after(E, '''            SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of(keyboardButton.text, dialog_id, replyMessageObject, getThreadMessage(), null, false, null, null, null, true, 0, 0, null, false);
''', '''            params.asIs = true; // NEKO:UZ6
''')
x.sub(P + 'ui/ChatActivity.java', '''            if (editingMessageObject.editingMessage == null && !TextUtils.isEmpty(editingMessageObject.messageOwner.message)) {
                editingMessageObject.editingMessage = "";
            }
        }
''', f'''            if (editingMessageObject.editingMessage == null && !TextUtils.isEmpty(editingMessageObject.messageOwner.message)) {{
                editingMessageObject.editingMessage = "";
            }}
        }}
        {HOOK}newCaption(currentAccount, editingMessageObject); // NEKO:UZ7
''')
x.after(P + 'ui/PhotoViewer.java', '''                                editingMessageObject.editingMessageEntities = photoEntry.entities;
''', f'''                                {HOOK}newCaption(parentChatActivity.getCurrentAccount(), editingMessageObject); // NEKO:UZ8
''')

# ---- the Uzbek texts in the chosen letters; ours stand in the table of the app between the English ones of Telegram
x.sub(L, '''        value = localizationInternal.getByResNameOrResId(context, key, stringRes);
        if (value != null) {
''', f'''        value = localizationInternal.getByResNameOrResId(context, key, stringRes);
        if (value != null) {{
            if ({HOOK}hasLetters(currentLocale) && !value.equals(localizationInternalDefault.getByResNameOrResId(context, key, stringRes))) return {HOOK}letters(key, value, currentLocale); // NEKO:UZ9
''')
x.sub(L, 'value = localizationExternal.getByResNameOrResId(context, key, stringRes);', f'value = {HOOK}letters(key, localizationExternal.getByResNameOrResId(context, key, stringRes), currentLocale); // NEKO:UZ9')
x.sub(L, 'value = localizationExternal.getByResName(fallback);', f'value = {HOOK}letters(key, localizationExternal.getByResName(fallback), currentLocale); // NEKO:UZ9')
x.sub(L, 'String value = getInstance().localizationExternal.getByResName(key);', f'String value = {HOOK}letters(key, getInstance().localizationExternal.getByResName(key), getInstance().currentLocale); // NEKO:UZ9')
x.sub(L, 'getInstance().localizationExternal.getByResName(param) : null;', f'{HOOK}letters(param, getInstance().localizationExternal.getByResName(param), getInstance().currentLocale) : null; // NEKO:UZ9')
x.sub(L, 'getInstance().localizationExternal.getByResName(key + "_other") : null;', f'{HOOK}letters(key, getInstance().localizationExternal.getByResName(key + "_other"), getInstance().currentLocale) : null; // NEKO:UZ9')

# ---- names of days, months and countries
x.after(L, '''    private FastDateFormat createFormatter(Locale locale, String format, String defaultFormat) {
''', f'''        locale = {HOOK}dateLanguage(locale); // NEKO:UZ10
''')
x.after(L, '''        chatDate = null;
''', '''        chatDateShort = null; // NEKO:UZ10
''')
x.sub(L, '''    public Locale getCurrentLocale() {
        return currentLocale;
''', f'''    public Locale getCurrentLocale() {{
        return {HOOK}language(currentLocale); // NEKO:UZ11
''')
x.sub(L, 'Locale.setDefault(currentLocale);', f'Locale.setDefault({HOOK}language(currentLocale)); // NEKO:UZ11', 2)
x.sub(L, 'return RelativeIcu.format(diffMillis, locale);', f'return {HOOK}letters(null, RelativeIcu.format(diffMillis, locale), locale); // NEKO:UZ12')
x.sub(P + 'messenger/time/FastDatePrinter.java', 'final DateFormatSymbols symbols = new DateFormatSymbols(mLocale);', f'final DateFormatSymbols symbols = {HOOK}dateNames(new DateFormatSymbols(mLocale), mLocale); // NEKO:UZ13')
x.finish()
