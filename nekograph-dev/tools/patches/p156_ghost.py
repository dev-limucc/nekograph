"""Ghost mode without leaks (secret chats, reactions, edits, counters, stories, live stories) and Always online that survives a closed app."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/'
GHOST = 'org.nekograph.feature.ghost.'
NET, MC, STORIES = P + 'tgnet/ConnectionsManager.java', P + 'messenger/MessagesController.java', P + 'ui/Stories/'

# ---- what others see
x.sub(MC, '        getSecretChatHelper().sendMessagesReadMessage(chat, randomIds, null);\n',
      f'        if (!{GHOST}Ghost.hidesRead()) getSecretChatHelper().sendMessagesReadMessage(chat, randomIds, null); // NEKO:GH1\n')
x.after(NET, '''                        if (finalResponse != null) {
                            finalResponse.freeResources();
                        }
''', f'                        {GHOST}Ghost.answered(currentAccount, object, finalError); // NEKO:GH2\n')
x.before(MC, '                            getMessagesStorage().overwriteChannel(channelId, (TLGen_updates_ChannelDifference_channelDifferenceTooLong) res, newDialogType, ',
         f'                            {GHOST}Ghost.keepRead(channelFinal, ((TLGen_updates_ChannelDifference_channelDifferenceTooLong) res).dialog, inboxValue); // NEKO:GH3\n')
x.sub(P + 'ui/ProfileActivity.java', 'newString2 = LocaleController.getString(R.string.Online);', f'newString2 = {GHOST}Ghost.ownStatus(); // NEKO:GH4', 2)

# ---- stories: the larger number of the read ones wins
x.sub(STORIES + 'StoriesStorage.java', '"REPLACE INTO stories_counter VALUES(%d, %d, %d)", dialogId, 0, userStories.max_read_id)).stepThis().dispose();',
      '"REPLACE INTO stories_counter VALUES(%d, %d, MAX(%d, COALESCE((SELECT max_read FROM stories_counter WHERE dialog_id = %d), 0)))", dialogId, 0, userStories.max_read_id, dialogId)).stepThis().dispose(); // NEKO:GH5')
x.sub(STORIES + 'StoriesController.java', '            if (!profile) {\n                storiesStorage.updateMaxReadId(dialogId, newReadId);',
      f'            if (!profile || {GHOST}Ghost.hidesStories()) {{ // NEKO:GH6\n                storiesStorage.updateMaxReadId(dialogId, newReadId);')
KEEP = f'{GHOST}Ghost.keepSeen(stories, dialogIdToMaxReadId); // NEKO:GH7\n'
x.sub(STORIES + 'StoriesController.java', '            }\n        }\n        allStoriesMap.put(dialogId, stories);\n', f'            }}\n        }}\n        {KEEP}        allStoriesMap.put(dialogId, stories);\n')
x.sub(STORIES + 'StoriesController.java', '            long dialogId = DialogObject.getPeerDialogId(stories.peer);\n            allStoriesMap.put(dialogId, stories);\n',
      f'            long dialogId = DialogObject.getPeerDialogId(stories.peer);\n            {KEEP}            allStoriesMap.put(dialogId, stories);\n')
x.before(STORIES + 'StoriesController.java', '        stories.checkedExpired = true;\n', f'        {KEEP}')
x.sub(STORIES + 'StoryViewer.java', '''                                livePlayer = LivePlayer.recording;
                            } else {
''', f'''                                livePlayer = LivePlayer.recording;
                            }} else if ({GHOST}LiveQuestion.asks(StoryViewer.this, currentDialog, context, dialogId, storyItem, call)) {{ // NEKO:GH8
                                return;
                            }} else {{
''')

# ---- what goes on while the app is closed
x.before(P + 'messenger/ApplicationLoader.java', '''        if (enabled) {
            try {
                applicationContext.startService(new Intent(applicationContext, NotificationsService.class));
''', f'        enabled |= org.nekograph.feature.notify.KeepAlive.isNeeded(); // NEKO:GH9\n')
x.sub(P + 'messenger/NotificationsService.java', '        if (preferences.getBoolean("pushService", true)) {\n', f'        if (preferences.getBoolean("pushService", true) || org.nekograph.feature.notify.KeepAlive.isNeeded()) {{ // NEKO:GH10\n')
x.sub(P + 'messenger/AppStartReceiver.java', '''                ApplicationLoader.startPushService();
            });
        }
''', '''                ApplicationLoader.startPushService();
            });
        } else if (intent != null && "org.telegram.start".equals(intent.getAction())) { // NEKO:GH11
            AndroidUtilities.runOnUIThread(ApplicationLoader::startPushService);
        }
''')
x.sub(NET, '            native_pauseNetwork(currentAccount);\n', f'            if (!org.nekograph.feature.notify.KeepAlive.holds(currentAccount)) native_pauseNetwork(currentAccount); // NEKO:GH12\n')
x.sub(NET, '        native_resumeNetwork(currentAccount, true);\n', f'        native_resumeNetwork(currentAccount, !org.nekograph.feature.notify.KeepAlive.holds(currentAccount)); // NEKO:GH13\n')
x.after(NET, '    public boolean isPushConnectionEnabled() {\n', f'        if (org.nekograph.feature.notify.KeepAlive.isNeeded()) return true; // NEKO:GH14\n')
x.sub(NET, 'native_setPushConnectionEnabled(currentAccount, value && !org.nekograph.feature.account.Accounts.isOff(currentAccount)); // NEKO:NT15b',
      f'native_setPushConnectionEnabled(currentAccount, (value || org.nekograph.feature.notify.KeepAlive.isNeeded()) && !org.nekograph.feature.account.Accounts.isOff(currentAccount)); // NEKO:NT15b')
x.after('TMessagesProj/src/main/AndroidManifest.xml', '    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>\n', '''    <!-- NEKO: only the question of Android to leave the app out of saving battery, asked when "Always online" is switched on. -->
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"/>
''')
x.finish()
