"""Music that stops after a track keeps its place in the list, also when the list repeats.
In a list with the newest on top a new post stands under the row of its day, and this row goes with the last post of the day;
the button to the newest end points up there and comes when one scrolls up. What he has posted himself does not pull Timeline to its newest end."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
J = 'TMessagesProj/src/main/java/org/telegram/'
MEDIA, CHAT = J + 'messenger/MediaController.java', J + 'ui/ChatActivity.java'
SIDE = J + 'ui/Components/chat/layouts/ChatActivitySideControlsButtonsLayout.java'
x.sub(MEDIA, '''        boolean last = traversePlaylist(currentPlayList, isPlaylistOrderReversed() ? +1 : -1); last |= byStop && org.nekograph.Hook.stopsMusic(currentPlayList, currentPlaylistNum); // NEKO:MH5
        if (last && byStop && SharedConfig.repeatMode == 0 && !forceLoopCurrentPlaylist) {
''', '''        final int ended = currentPlaylistNum;
        boolean last = traversePlaylist(currentPlayList, isPlaylistOrderReversed() ? +1 : -1);
        final boolean stays = byStop && org.nekograph.Hook.stopsMusic(currentPlayList, currentPlaylistNum); // NEKO:MH5
        if (stays) currentPlaylistNum = ended; // NEKO:MH5
        if (stays || last && byStop && SharedConfig.repeatMode == 0 && !forceLoopCurrentPlaylist) { // NEKO:MH5
''')
x.before(CHAT, '''                if (!isQuickRepliesOrWelcomeMessagesMode() && !(obj.messageOwner.action instanceof TLGen_MessageAction_messageActionGeoProximityReached) && (!obj.isOut() || obj.messageOwner.from_scheduled) && chatMode != MODE_SAVED) {
''', '''                if (reversed && placeToPaste == 0 && !messages.isEmpty() && messages.get(0).isDateObject) placeToPaste = 1; // NEKO:RP1
''')
x.sub(CHAT, '''                            messagesByDaysSorted.remove(obj.dateKeyInt);
                            int dindex = index;
''', '''                            messagesByDaysSorted.remove(obj.dateKeyInt);
                            int dindex = reversed ? index - 1 : index; // NEKO:RP2
''')
x.sub(CHAT, '''_messageActionTodoAppendTasks) && !obj.messageOwner.from_scheduled) {
                    removeUnreadPlane(true);
''', '''_messageActionTodoAppendTasks) && !obj.messageOwner.from_scheduled && !org.nekograph.Hook.isMultiChat(this)) { // NEKO:RP3
                    removeUnreadPlane(true);
''')
x.sub(CHAT, '''                    int totalItemCount = chatAdapter.getItemCount();
                    if (firstVisibleItem == 0 && forwardEndReached[0]) {
                        if (dy >= 0) {
''', '''                    int totalItemCount = chatAdapter.getItemCount();
                    final int nekoDown = reversed ? -dy : dy; // NEKO:RP4
                    if (firstVisibleItem == 0 && forwardEndReached[0]) {
                        if (nekoDown >= 0) { // NEKO:RP4
''')
x.sub(CHAT, '''                        if (dy > 0) {
                            if (!isPageDownButtonVisible) {
                                totalDy += dy;
''', '''                        if (nekoDown > 0) { // NEKO:RP4
                            if (!isPageDownButtonVisible) {
                                totalDy += nekoDown; // NEKO:RP4
''')
x.sub(CHAT, '''                            if (pagedownButtonShowedByScroll && isPageDownButtonVisible) {
                                totalDy += dy;
''', '''                            if (pagedownButtonShowedByScroll && isPageDownButtonVisible) {
                                totalDy += nekoDown; // NEKO:RP4
''')
x.after(CHAT, '''
        sideControlsButtonsLayout = new ChatActivitySideControlsButtonsLayout(context, resourceProvider, blurredBackgroundSideButtonsColorProvider, glassBackgroundDrawableFactory);
''', '''        sideControlsButtonsLayout.newestOnTop = reversed; // NEKO:RP5
''')
x.before(SIDE, '''    private int gravity = Gravity.LEFT | Gravity.BOTTOM;
''', '''    public boolean newestOnTop; // NEKO:RP5
''')
x.sub(SIDE, '''            if (buttonId == BUTTON_SEARCH_UP) {
''', '''            if (buttonId == BUTTON_SEARCH_UP || buttonId == BUTTON_PAGE_DOWN && newestOnTop) { // NEKO:RP5
''')

# ---- an answer of Claude in a bubble: the owner edits what he has written, translates what he sees, and quotes only what the message says
CHAT = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
x.after(CHAT, """    private void startEditingMessageObject(MessageObject messageObject, boolean asSuggestion) {
        if (messageObject == null || getParentActivity() == null) {
            return;
        }
""", '        org.nekograph.feature.ai.AiTools.back(messageObject); // NEKO:AI16\n')
x.sub(CHAT, '(org.nekograph.feature.message.MessageMenu.messages(message, groupedMessages)) || selectedObject != null && (selectedObject.isPoll() ||', '(org.nekograph.feature.message.MessageMenu.messages(message, groupedMessages)) || selectedObject != null && (selectedObject.nekoAi != null || selectedObject.isPoll() ||')
x.sub(CHAT, '|| !org.nekograph.feature.kept.Kept.isDeleted(selectedView.getMessageObject())) && ( // NEKO:KE15', '|| !selectedView.getMessageObject().summarized && !org.nekograph.feature.kept.Kept.isDeleted(selectedView.getMessageObject())) && ( // NEKO:KE15')
x.sub(CHAT, 'selectedObject != null && selectedObject.messageOwner != null ? selectedObject.messageOwner.entities : null;', 'selectedObject != null && selectedObject.messageOwner != null ? selectedObject.getEntities() : null; // NEKO:AI17', 2)
x.finish()
