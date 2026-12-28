"""What the last look at everything together has found."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/messenger/'

# ---- people and bots that are used often: what a lock has taken out comes back when it is gone. Telegram never takes back the mark that it has asked the server, so that mark goes too
x.before(M + 'MediaDataController.java', '    public void loadHints(boolean cache) {\n',
         '    public void nekoLoadHintsAgain() { buildShortcuts(); if (loaded) { loaded = loading = false; loadHints(true); } } // NEKO:HC69\n\n')

# ---- a video link from another app, and the card under one
L = 'TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java'
x.before(L, "                if (!TextUtils.isEmpty(message)) {\n                    sendingText = message;\n", '                final CharSequence nekoGiven = sendingText; // NEKO:VL3\n')
x.before(L, "                        sendShareText(accountInstance, dialogsFragment, sendingText, did, replyToMsg, topicId, notify, scheduleDate, scheduleRepeatPeriod);\n", '''                        final CharSequence nekoText = sendingText;
                        final MessageObject nekoTopic = replyToMsg;
                        if (!org.nekograph.feature.links.VideoLinks.shares(accountInstance, nekoGiven, nekoText, did, nekoTopic, dids.size() == 1, notify, scheduleDate, () -> sendShareText(accountInstance, dialogsFragment, nekoText, did, nekoTopic, topicId, notify, scheduleDate, scheduleRepeatPeriod))) // NEKO:VL3
''')
x.after('TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java', "        public void didPressWebPage(ChatMessageCell cell, TLRPC.WebPage webpage, String url, boolean safe) {\n            if (url == null) {\n                return;\n            }\n",
        "            if (org.nekograph.feature.links.VideoLinks.opens(ChatActivity.this, new URLSpan(url), false)) return; // NEKO:VL4\n")
# ---- the menu of a picture beside the messages, of a person and of a channel
C, MENU = 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java', 'org.nekograph.feature.message.MemberMenu'
def more(who, mark): return f"""                final java.util.Map<AvatarPreviewer.MenuItem, Runnable> nekoMore = {MENU}.more(ChatActivity.this, cell, {who}); // NEKO:{mark}
                final AvatarPreviewer.MenuItem[] nekoItems = {MENU}.items(menuItems, nekoMore);
"""
SWITCH, LIST, PLAIN = '                        switch (item) {\n', '                    ItemOptions.makeOptions(ChatActivity.this, cell)\n', '                        .setDrawScrim(false)\n'
x.sub(C, '                final AvatarPreviewer.MenuItem[] nekoItems = org.nekograph.Hook.memberItems(menuItems, user, currentChat); // NEKO:MM8\n', more('user', 'MM8'))
x.sub(C, SWITCH + """                            case MESSAGES: // NEKO:MM9
                                org.nekograph.Hook.memberMessages(ChatActivity.this, currentChat.id, user.id);
                                break;
                            case MEDIA:
                                org.nekograph.Hook.memberMedia(ChatActivity.this, currentChat.id, user.id);
                                break;
                            case USERNAME:
                                org.nekograph.Hook.memberUsername(ChatActivity.this, user.id);
                                break;
""", f'                        if ({MENU}.click(nekoMore, item)) return; // NEKO:MM9\n' + SWITCH)
FIRST = '                        .add(R.drawable.msg_openprofile, getString(R.string.OpenProfile), () -> {\n                            openProfile(%s);\n'
for who in ('user', 'chat'): x.sub(C, LIST + FIRST % who, LIST.replace('ItemOptions', MENU + '.rows(ItemOptions', 1) + FIRST % who)
MEMBER = 'currentChat != null && !ChatObject.isChannelAndNotMegaGroup(currentChat)'
x.sub(C, f"""                        }})
                        .addIf({MEMBER}, R.drawable.msg_message, getString(R.string.NekoShowMessages), () -> org.nekograph.Hook.memberMessages(ChatActivity.this, currentChat.id, user.id)) // NEKO:MM11
                        .addIf({MEMBER}, R.drawable.msg_media, getString(R.string.NekoShowMedia), () -> org.nekograph.Hook.memberMedia(ChatActivity.this, currentChat.id, user.id)) // NEKO:MM12
                        .addIf(org.nekograph.Hook.hasUsername(user), R.drawable.msg_copy, getString(R.string.NekoCopyUsername), () -> org.nekograph.Hook.memberUsername(ChatActivity.this, user.id)) // NEKO:MM13
""", '                        }), nekoMore) // NEKO:MM11\n')
CHANNEL = """                final TLRPC.ChatFull chatFull = getMessagesController().getChatFull(chat.id);
                final AvatarPreviewer.Data data;
                if (chatFull != null) {
                    data = AvatarPreviewer.Data.of(chat, chatFull, menuItems);
                } else {
                    data = AvatarPreviewer.Data.of(chat, classGuid, menuItems);
"""
x.sub(C, CHANNEL, more('chat', 'MM12') + CHANNEL.replace(', menuItems)', ', nekoItems)'))
x.before(C, SWITCH + '                            case OPEN_PROFILE:\n                                openProfile(chat);\n', f'                        if ({MENU}.click(nekoMore, item)) return; // NEKO:MM13\n')
x.sub(C, '                            openSearchWithChat(chat);\n                        })\n' + PLAIN, '                            openSearchWithChat(chat);\n                        }), nekoMore) // NEKO:MM14\n' + PLAIN)
x.sub('TMessagesProj/src/main/java/org/telegram/ui/AvatarPreviewer.java', 'R.drawable.msg_menu_stories);\n', """R.drawable.msg_menu_stories),
        PERMISSION("ChangePermissions", R.string.ChangePermissions, R.drawable.msg_permissions),
        KICK("KickFromGroup", R.string.KickFromGroup, R.drawable.msg_remove); // NEKO:MM15
""")

# ---- the menu of a profile: Telegraph's lines stand before "Report" and "Log Out", the ID behind them
P = 'TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java'
OWN = '        if (!myProfile && !isTopic) org.nekograph.feature.profile.ProfileMenu.add(this, otherItem, getDialogId(), gallery_menu_save, () -> avatarsViewPager); // NEKO:PM1\n'
x.sub(P, OWN, '        if (!myProfile && !isTopic) org.nekograph.feature.profile.ProfileMenu.addId(this, otherItem, getDialogId()); // NEKO:PM11\n')
x.before(P, '        if (userId != 0 && !isBot && !myProfile) {\n            otherItem.addSubItem(report, ', OWN + '\n')

# ---- the plan of a queue in another time zone, see DownloadSchedule
QUEUES = '        <receiver android:name="org.nekograph.feature.download.DownloadSchedule" android:exported="false" />\n'
x.sub('TMessagesProj/src/main/AndroidManifest.xml', QUEUES, QUEUES.replace(' />', '''> <!-- NEKO: an alarm stays at the hour of the zone in which it was set -->
            <intent-filter>
                <action android:name="android.intent.action.TIME_SET" />
                <action android:name="android.intent.action.TIMEZONE_CHANGED" />
            </intent-filter>
        </receiver>'''))

# ---- the caption of a picture: Telegram's input field has no AI in a secret chat, and here it has forgotten to ask
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/CaptionPhotoViewer.java', '        final boolean show = show_;\n', '        final boolean show = show_ && !org.nekograph.feature.input.Translator.isSecretOpen(); // NEKO:SC94\n')

# ---- a picture of a secret chat that File Manager shows between those of other chats: its viewer knows no chat, the picture does
x.sub('TMessagesProj/src/main/java/org/telegram/ui/PhotoViewer.java', '            if (DialogObject.isEncryptedDialog(currentDialogId) && !isEmbedVideo || noforwards) {\n                setItemVisible(sendItem, false, false);\n            }\n',
      '            if ((DialogObject.isEncryptedDialog(currentDialogId) || /* NEKO:FW20 */ DialogObject.isEncryptedDialog(newMessageObject.getDialogId())) && !isEmbedVideo || noforwards) {\n                setItemVisible(sendItem, false, false);\n            } else if (opennedFromMedia && newMessageObject.canForwardMessage()) { // NEKO:FW20 the one before can be of a secret chat\n                setItemVisible(sendItem, true, false);\n            }\n')

# ---- its caption: the menu of a message there has no "Translate", the viewer has forgotten to ask and would send the words to the server
x.sub('TMessagesProj/src/main/java/org/telegram/messenger/TranslateController.java', '        return messageObject != null && messageObject.messageOwner != null && !TextUtils.isEmpty(messageObject.messageOwner.message) && (\n            detectedLanguage == null',
      '        return messageObject != null && messageObject.messageOwner != null && !TextUtils.isEmpty(messageObject.messageOwner.message) && !DialogObject.isEncryptedDialog(messageObject.getDialogId()) && ( // NEKO:SC95\n            detectedLanguage == null')
# ---- the bar of the folders has Telegram's colours, also as glass
G, B = 'org.nekograph.design.glass.GlassFolders.', 'TMessagesProj/src/main/java/org/telegram/ui/Components/FilterTabsView.java'
x.sub(B, f"            if ({G}twice(FilterTabsView.this, this, canvas, this::onDraw)) return; // NEKO:GC78\n", '')
x.sub(B, f"            textPaint.setColor({G}name(FilterTabsView.this, textPaint.getColor())); // NEKO:GC79\n", '')
x.sub(B, f"                {G}counter(FilterTabsView.this, counterPaint, textCounterPaint); // NEKO:GC79b\n", '')
x.sub('TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java', f"            {G}glass(filterTabsView, filterTabsViewBackground); // NEKO:GC82\n", '')
# ---- the send button melts in when it comes: Telegram can leave it there unseen, and then drawing it began the movement again and again
E = 'TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java'
M = 'org.nekograph.design.glass.GlassMelt.'
x.sub(E, f'{{ {M}send(this); {M}circle(this, canvas, backgroundRect, dp(RADIUS), backgroundPaint); }} else // NEKO:GC31', f'{M}circle(this, canvas, backgroundRect, dp(RADIUS), backgroundPaint); else // NEKO:GC31')
x.sub(E, '        public void appear() {\n            appear.force(0);\n', f'        public void appear() {{\n            {M}send(this); // NEKO:GC96\n            appear.force(0);\n')
# ---- a switch that is seen flows to its new place, also in a row that is only told its new state, and swells while its row is held
W = 'TMessagesProj/src/main/java/org/telegram/ui/Components/Switch.java'
C = 'org.nekograph.design.glass.GlassControls.'
x.sub(W, '            if (attachedToWindow && animated) {\n                animateToCheckedState(checked);', f'            if (attachedToWindow && (animated || {C}flows())) {{ // NEKO:GC97\n                animateToCheckedState(checked);')
x.sub(W, '    @Keep\n    public void setProgress(float value) {', f"""    @Override
    public void setPressed(boolean pressed) {{
        super.setPressed(pressed);
        {C}hold(this, pressed); // NEKO:GC98
    }}

    @Keep
    public void setProgress(float value) {{""")
# ---- Ghost mode: the own row in lists of people is not called online, what was read has its ghost
O, G = 'TMessagesProj/src/main/java/org/telegram/', 'org.nekograph.feature.ghost.'
MY, STATUS = 'UserConfig.getInstance(currentAccount).getClientUserId() || ', '.status != null && '
ONLINE = '.status.expires > ConnectionsManager.getInstance(currentAccount).getCurrentTime()'
PRIVATE = ' || MessagesController.getInstance(currentAccount).onlinePrivacy.containsKey(currentUser.id)'
for name in ('GroupCreateUserCell', 'ManageChatUserCell', 'UserCell', 'UserCell2'):
    was = f'currentUser.id == {MY}currentUser{STATUS}currentUser{ONLINE}{PRIVATE}) {{'
    x.sub(O + f'ui/Cells/{name}.java', was, f'!{G}Ghost.hidesMe(currentAccount, currentUser) && ({was[:-3]})) {{ // NEKO:GH15')
x.sub(O + 'ui/Cells/ProfileSearchCell.java', f'if (user != null && (user.id == {MY}user{STATUS}user{ONLINE})) {{', f'if (user != null && !{G}Ghost.hidesMe(currentAccount, user) && (user.id == {MY}user{STATUS}user{ONLINE})) {{ // NEKO:GH15')
x.after(O + 'messenger/LocaleController.java', '    public static String formatUserStatus(int currentAccount, TLRPC.User user, boolean[] isOnline, boolean[] madeShorter) {\n', f'        if ({G}Ghost.hidesMe(currentAccount, user)) return {G}Ghost.ownStatus(); // NEKO:GH16\n')
x.after(O + 'messenger/MessagesController.java', '    public void markDialogAsRead(long dialogId, int maxPositiveId, int maxNegativeId, int maxDate, boolean popup, long threadId, int countDiff, boolean readNow, int scheduledCount) {\n', f'        {G}GhostMarks.read(currentAccount, dialogId, threadId, maxPositiveId); // NEKO:GH17\n')
x.sub(O + 'messenger/ApplicationLoader.java', '        org.nekograph.feature.kept.Kept.start(); // NEKO:KE1\n', f'        org.nekograph.feature.kept.Kept.start(); {G}GhostMarks.start(); // NEKO:KE1\n')
# ---- the groups of a menu on glass are parted by a fine line
POPUP, LINE = O + 'ui/ActionBar/ActionBarPopupWindow.java', 'org.nekograph.design.glass.GlassMenu.isLine(this)'
x.sub(POPUP, '        public void setColor(int color) {\n            setBackgroundColor(color);', f'        public void setColor(int color) {{\n            if (!{LINE}) setBackgroundColor(color); // NEKO:GC99')
x.sub(POPUP, '            super.onDraw(canvas);\n            if (shadowDrawable != null) {\n                shadowDrawable.setBounds(0, 0, getWidth(), getHeight());', f'            super.onDraw(canvas);\n            if (shadowDrawable != null && !{LINE}) {{ // NEKO:GC99b\n                shadowDrawable.setBounds(0, 0, getWidth(), getHeight());')
# ---- the tabs: "All chats", ours, a quiet line, the folders of the account. Each kind keeps to itself, and when the open tab goes, "All chats" opens
D, S, T = O + 'ui/DialogsActivity.java', O + 'ui/FiltersSetupActivity.java', 'org.nekograph.feature.tabs.'
STABLE = '                if (stableId >= 0) {\n                    if (filterTabsView.selectTabWithStableId(stableId) && '
x.before(D, STABLE, """                if (stableId >= 0 && !filterTabsView.selectTabWithStableId(stableId)) { // NEKO:T26
                    id = org.nekograph.Hook.homeTab(filters);
                    stableId = filterTabsView.getStableId(id);
                    updateCurrentTab = true;
                }
""")
x.before(D, STABLE, f'                {T}TabBorder.show(filterTabsView, filters, getResourceProvider()); // NEKO:T28\n')
x.sub(D, 'nekoStart = nekoFirst && folderId == 0 && initialDialogsType == DIALOGS_TYPE_DEFAULT ? org.nekograph.Hook.startTab(currentAccount, filters) : -1; // NEKO:T11b',
      'nekoStart = !nekoFirst ? -1 : folderId == 0 && initialDialogsType == DIALOGS_TYPE_DEFAULT ? org.nekograph.Hook.startTab(currentAccount, filters) : org.nekograph.Hook.homeTab(filters); // NEKO:T11b')
x.sub(B, '        scrollToTab(tabs.get(0), 0);\n', '        final int first = org.nekograph.Hook.homeTab(this); // NEKO:T27\n        scrollToTab(tabs.get(first), first);\n')
x.sub(B, '        return selectedTabId == tabs.get(0).id;\n', '        return selectedTabId == tabs.get(org.nekograph.Hook.homeTab(this)).id; // NEKO:T27\n')
x.sub(B, 'final int width = MeasureSpec.getSize(widthMeasureSpec) - listViewPaddingH * 2;\n', f'final int width = MeasureSpec.getSize(widthMeasureSpec) - listViewPaddingH * 2 - {T}TabBorder.room(this); // NEKO:T28\n')
x.before(B, '            positionToX.put(a, xOffset + additionalTabWidth / 2);\n', f'            xOffset += {T}TabBorder.before(this, a); // NEKO:T28\n')
x.after(B, '            notifyItemMoved(fromIndex, toIndex);\n', '            listView.invalidateItemDecorations(); // NEKO:T28\n')
x.before(B, '            if (MessagesController.getInstance(UserConfig.selectedAccount).premiumFeaturesBlocked() && (!isEditing || ', '            if (org.nekograph.Hook.tabStays(FilterTabsView.this, viewHolder.getAdapterPosition(), -1)) return makeMovementFlags(0, 0); // NEKO:T29\n')
x.before(B, '            if (MessagesController.getInstance(UserConfig.selectedAccount).premiumFeaturesBlocked() && ((source', '            if (org.nekograph.Hook.tabStays(FilterTabsView.this, source.getAdapterPosition(), target.getAdapterPosition())) return false; // NEKO:T29\n')
x.sub(B, 'premiumFeaturesBlocked() && ((source', 'premiumFeaturesBlocked() && tabs.get(0).isDefault && ((source')
x.sub(B, '            if (UserConfig.getInstance(UserConfig.selectedAccount).isPremium()) {\n                return;\n', f'            if (UserConfig.getInstance(UserConfig.selectedAccount).isPremium() || {T}TabLook.of(FilterTabsView.this) != null) {{ // NEKO:T29\n                return;\n')
# the page of the folders
x.sub(S, """            filtersSectionStart = items.size();
            items.add(ItemInner.asHeader(LocaleController.getString(R.string.Filters)));
            filtersStartPosition = items.size();
            for (MessagesController.DialogFilter tab : org.nekograph.Hook.allTabs(currentAccount)) items.add(ItemInner.asFilter(tab)); // NEKO:T17
""", f"""            final ArrayList<MessagesController.DialogFilter> nekoTabs = org.nekograph.Hook.allTabs(currentAccount); // NEKO:T17
            final int nekoOwn = {T}Tabs.border(null, nekoTabs), nekoStart = items.size();
            items.add(ItemInner.asHeader(LocaleController.getString(R.string.NekoTabsBuiltIn)));
            filtersStartPosition = items.size();
            for (MessagesController.DialogFilter tab : nekoTabs.subList(0, nekoOwn)) items.add(ItemInner.asFilter(tab));
            if (listView != null) listView.forcedSections.add(AndroidUtilities.pack(nekoStart, items.size() - 1));
            items.add(ItemInner.asShadow(LocaleController.getString(R.string.NekoTabsBuiltInInfo)));
            filtersSectionStart = items.size();
            items.add(ItemInner.asHeader(LocaleController.getString(R.string.NekoMyFolders)));
            for (MessagesController.DialogFilter tab : nekoTabs.subList(nekoOwn, nekoTabs.size())) items.add(ItemInner.asFilter(tab));
""")
CELL = '((FilterCell) %s.itemView).getCurrentFilter()'
x.sub(S, '            if (viewHolder.getItemViewType() != VIEW_TYPE_FILTER) {\n', f"            if (viewHolder.getItemViewType() != VIEW_TYPE_FILTER || {CELL % 'viewHolder'}.isDefault()) {{ // NEKO:T30\n")
x.sub(S, '            if (source.getItemViewType() != target.getItemViewType()) {\n', f"            if (source.getItemViewType() != target.getItemViewType() || !{T}Tabs.canMove({CELL % 'source'}, {CELL % 'target'})) {{ // NEKO:T30\n")
# other pages that ask for the folders of the account get them all, also the hidden ones, and none of ours: the server does not know those
for name, was in (('NewsSettings', 'controller.getDialogFilters()) {'), ('NewsSettingsActivity', 'getMessagesController().getDialogFilters()) {')):
    x.sub(O + f'ui/{name}.java', was, was.replace('getDialogFilters()) {', 'dialogFilters) { // NEKO:T31'), 2 if name == 'NewsSettings' else 1)
x.sub(O + 'ui/ArchiveSettingsActivity.java', 'getMessagesController().getDialogFilters().size() > 1;', 'getMessagesController().dialogFilters.size() > 1; // NEKO:T31')
# the marker of the chosen tab: as wide as the space between the tabs allows
x.sub(B, 'selectorDrawable.setBounds((int) (indicatorX - dp(TAB_INTERNAL_PADDING) - add), y, (int) (indicatorX + indicatorWidth + dp(TAB_INTERNAL_PADDING) + add), y + dp(28));\n',
      f'final float around = {T}TabLook.around(indicatorWidth, TAB_PADDING_WIDTH) + add; selectorDrawable.setBounds((int) (indicatorX - around), y, (int) (indicatorX + indicatorWidth + around), y + dp(28)); // NEKO:T32\n')
# a tap on a shortened text is looked up in the text that is drawn: the message itself knows nothing of "Whole message"
MO, CELLS, SHORT = O + 'messenger/MessageObject.java', O + 'ui/Cells/ChatMessageCell.java', 'org.nekograph.feature.bubble.ShortText.'
x.sub(MO, '    public int nekoShort; // NEKO:SH1\n', '    public int nekoShort; // NEKO:SH1\n    public CharSequence nekoCut; // NEKO:SH6\n')
x.sub(MO, '        public final CharSequence text;\n        public int lastLineWidth;\n', '        public final CharSequence text;\n        public CharSequence nekoCut; // NEKO:SH6\n        public int lastLineWidth;\n')
x.sub(MO, 'if (nekoText != text) textLayout = makeStaticLayout(text = nekoText, paint, maxWidth, 1f, 0f, false); // NEKO:SH2\n',
      'nekoCut = nekoText == text ? null : nekoText; // NEKO:SH6\n        if (nekoText != text) textLayout = makeStaticLayout(text = nekoText, paint, maxWidth, 1f, 0f, false); // NEKO:SH2\n')
x.sub(MO, 'if (nekoText != text) textLayout = makeStaticLayout(text = nekoText, textPaint, width, 1f, 0f, false); // NEKO:SH3\n',
      'nekoCut = nekoText == text ? null : nekoText; // NEKO:SH6\n            if (nekoText != text) textLayout = makeStaticLayout(text = nekoText, textPaint, width, 1f, 0f, false); // NEKO:SH3\n')
for all_, cut, top, height in (('currentMessageObject.messageText', 'currentMessageObject.nekoCut', 'textY', 'currentMessageObject.textHeight(transitionParams)'),
                               ('currentCaption', 'captionLayout.nekoCut', 'captionY', 'captionLayout.textHeight(transitionParams)')):
    x.sub(CELLS, f'                        Spannable buffer = (Spannable) {all_};\n', f'                        Spannable buffer = (Spannable) {SHORT}drawn({cut}, {all_}); // NEKO:SH7\n')
    left, wide = 'textX' if top == 'textY' else 'captionX', 'currentMessageObject.textWidth' if top == 'textY' else 'captionLayout.textWidth'
    x.sub(CELLS, f'            if (x >= {left} && y >= {top} && x <= {left} + {wide} && y <= {top} + {height}) {{\n                y -= {top};\n                int blockNum = 0;\n',
          f'            if (x >= {left} && y >= {top} && x <= {left} + {wide} && y <= {top} + {height} + {SHORT}below({cut})) {{ // NEKO:SH8\n                y -= {top};\n                int blockNum = 0;\n')
x.sub(CELLS, '!(currentMessageObject.messageText instanceof Spannable)) {', f'!({SHORT}drawn(currentMessageObject.nekoCut, currentMessageObject.messageText) instanceof Spannable)) {{ // NEKO:SH7')
x.sub(CELLS, '        if (!(currentCaption instanceof Spannable) || captionLayout == null || touchedByExpanation) {\n',
      f'        if (captionLayout == null || !({SHORT}drawn(captionLayout.nekoCut, currentCaption) instanceof Spannable) || touchedByExpanation) {{ // NEKO:SH7\n')
x.finish()
