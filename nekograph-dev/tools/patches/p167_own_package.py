"""Google and passkeys know only the official app, so nothing offers them here."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
U = 'TMessagesProj/src/main/java/org/telegram/ui/'
L, D = U + 'LoginActivity.java', U + 'DialogsActivity.java'
for i, kind in ((6, 'SetUpEmailRequired'), (7, 'EmailCode')):
    head = f'''TLGen_auth_SentCodeType_sentCodeType{kind}) {{
                params.putBoolean("googleSignInAllowed", '''
    x.sub(L, head + 'res.type.google_signin_allowed);', head + f'false); // NEKO:LG{i}')
x.sub(D, 'getMessagesController().pendingSuggestions.contains("SETUP_PASSKEY")) {', 'BuildVars.SUPPORTS_PASSKEYS && getMessagesController().pendingSuggestions.contains("SETUP_PASSKEY")) { // NEKO:PK1')
x.sub(U + 'LinkManager.java', '"passkey".equalsIgnoreCase(second) && Build', '"passkey".equalsIgnoreCase(second) && org.telegram.messenger.BuildVars.SUPPORTS_PASSKEYS && /* NEKO:PK2 */ Build')
x.finish()
