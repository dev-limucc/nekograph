"""People and the small additions: changed people, whole signs, the own number, three times the speed, no offers above the chats, the main tab can go."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
M, U = P + 'messenger/', P + 'ui/'
HOOK, HEAD = 'org.nekograph.Hook.', 'org.nekograph.core.Texts.head('
FIRST = 'org.telegram.ui.Components.AvatarDrawable.takeFirstCharacter('

# ---- a person who is not in memory is compared with what the database has
x.sub(M + 'MessagesStorage.java', '''            TLGen_User user = users.get(a);
            if (user == null) continue;
            if (user.min) {
''', '''            TLGen_User user = users.get(a);
            if (user == null) continue;
            org.nekograph.feature.people.PersonEvents.saved(currentAccount, user); // NEKO:PX1
            if (user.min) {
''')
# the same type; the desktop compiler of our check takes LinkedHashMap.Entry for a private class of its own
x.sub(M + 'MessagesStorage.java', 'for (LinkedHashMap.Entry<Integer, Long> entry : secretChatsMap.entrySet()) {', 'for (Map.Entry<Integer, Long> entry : secretChatsMap.entrySet()) { // NEKO:PX1')

# ---- no sign is cut in half
C, N = M + 'ContactsController.java', M + 'NotificationsController.java'
x.sub(C, 'return first_name.substring(0, 1);', f'return {FIRST}first_name); // NEKO:PX2')
x.sub(C, 'return last_name.substring(0, 1);', f'return {FIRST}last_name); // NEKO:PX2')
x.sub(C, 'key = key.substring(0, 1);', f'key = {FIRST}key); // NEKO:PX2', 2)
for name in ('firstName', 'lastName'):
    x.sub(C, f'result.append({name}.charAt(0));', f'result.append({FIRST}{name})); // NEKO:PX2')
    x.sub(C, f'return {name}.substring(0, maxLength) + "…";', f'return {HEAD}{name}, maxLength) + "…"; // NEKO:PX2', 2)
x.sub(U + 'Components/AvatarDrawable.java', 'private static String takeFirstCharacter(String text) {', 'public static String takeFirstCharacter(String text) { // NEKO:PX3')
x.sub(N, 'message = message.subSequence(0, 20) + "...";', f'message = {HEAD}message, 20) + "..."; // NEKO:PX4', 5)
x.sub(N, 'username = username.substring(0, 25) + "…";', f'username = {HEAD}username, 25) + "…"; // NEKO:PX4')
x.sub(M + 'MessageObject.java', 'mess = mess.subSequence(0, 20);', f'mess = {HEAD}mess, 20); // NEKO:PX5')
x.sub(M + 'BotForumHelper.java', 'topicName = messageText.substring(0, 16) + "...";', f'topicName = {HEAD}messageText, 16) + "..."; // NEKO:PX6')

# ---- the own number
x.sub(U + 'SettingsActivity.java', 'formatString(R.string.CheckPhoneNumber, PhoneFormat.getInstance().format("+" + getUserConfig().getCurrentUser().phone)),',
      f'{HOOK}showMyNumber() ? formatString(R.string.CheckPhoneNumber, PhoneFormat.getInstance().format("+" + getUserConfig().getCurrentUser().phone)) : getString(R.string.NekoNumberCheck), // NEKO:PX7')
x.sub(U + 'UserInfoActivity.java', 'PhoneFormat.getInstance().format("+" + user.phone), getString(R.string.TapToChangePhone)));',
      f'{HOOK}showMyNumber() ? PhoneFormat.getInstance().format("+" + user.phone) : getString(R.string.TapToChangePhone), {HOOK}showMyNumber() ? getString(R.string.TapToChangePhone) : null)); // NEKO:PX8')
x.sub(U + 'ProfileActivity.java', 'if (!isBot && (hasPhone || !hasInfo)) {', f'if (!isBot && (hasPhone || !hasInfo) && (!myProfile || {HOOK}showMyNumber())) {{ // NEKO:PX9')

# ---- three times the speed
x.sub(U + 'Components/FragmentContextView.java', 'new float[] { 1.0F, 1.5F, 2F };', 'new float[] { 1.0F, 1.5F, 2F, 3F }; // NEKO:PX10')
x.sub(U + 'Components/AudioPlayerAlert.java', 'new float[] { 1.0F, 1.5F, 2F };', 'new float[] { 1.0F, 1.5F, 2F, 3F }; // NEKO:PX11')

# ---- the chat list
D = U + 'DialogsActivity.java'
FREE = 'MessagesController.getInstance(currentAccount).premiumFeaturesBlocked() && folderId == 0 && communityId == 0) {'
x.sub(D, f'if (!{FREE}', f'if (!{HOOK}hidesOffers() && !{FREE} // NEKO:PX12', 3)
x.sub(D, '''                if (id != filterTabsView.getDefaultTabId() && id >= filters.size()) {
                    filterTabsView.resetTabId();
                    selectWithStableId = true;
''', '''                if (id >= filters.size()) { // NEKO:PX13
                    filterTabsView.resetTabId();
                    selectWithStableId = updateCurrentTab = true;
''')
x.finish()
