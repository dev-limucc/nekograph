# 10. Download Manager (Telegraph behaviour spec)

Citations are class:line in apk/telegraph-src/sources/org/telegram (messenger/ or ui/). Obfuscated names: m70=queue screen (extends ChatActivity jt),
u70+s70=queue list, p70+o70+n70=queue settings, r6=queue DB controller, n6/l6/m6/o6/p6=its DB tasks, q6=queue model, xb/wb=running queue/active item,
pn=MessageObject, qn=ChatActivity action handler, wy0=SharedMediaLayout, gw0=full shared-media screen, pq0=SearchViewPager, x60=DialogsActivity.

## 0. Core model (read first)
- It is NOT a separate copy of files. A queue is a list of real messages (serialized message + chat id) that are downloaded by FileLoader into the normal Telegram cache.
- The queue screen is a CHAT screen showing those messages as normal message bubbles (with sender avatar), so every message action (play, open, forward, share, save, delete) works inside it (m70:27).
- One default queue ("Main queue", id 1) always exists. Max 50 queues. Max 500 items per queue (single-add only, see 1.7).
- Queues are per device (own app DB); queue contents are per account (messages DB).

## 1. Ways to add
### 1.1 Eligibility (r6:84)
A message is addable only if its media is NOT already on disk AND it is: photo, voice, video, GIF, file/document, music, or a web-page document. Text, stickers, round videos, polls etc. are not addable.
UI paths additionally require: message is forwardable, not noforwards (chat or message), not view-once round/voice (jt:19527).
### 1.2 Message long-press menu
- Item "Add to download queue", icon msg_download_manager, internal option 1000 (jt:268, handler jt:32279). Key in menu config "download_manager" (table message_options, default shown, position 30; user can hide/reorder it in the message-menu items screen) (pd defaults; nk0:~903).
- Exact visibility condition inside the menu builder: UNKNOWN (method not decompiled). Use rule 1.1.
- Only the pressed message is added, even if it belongs to an album (jt:32279 passes selectedObject only).
- One queue -> added to it directly. Two or more -> dialog titled "Select queue" listing queue names (vi:63).
### 1.3 Chat multi-select action bar
- Action id 404 "Add to download queue", config key "add_to_download" (table message_multi_options, default position 7, shown). Depending on the user's item order it is an action-bar icon or an overflow entry (jt:12518, 12833).
- Visible only when the chat allows saving and at least one selected message is eligible (counter canAddToDownloadMessagesCount, jt:13165-13230). Removed in secret chats (jt:~12175).
- Takes every eligible selected message (ineligible ones silently skipped), main chat and merged (migrated) chat. Zero eligible -> "No download added." Then select-queue dialog (only if >1 queue). Selection mode is cleared immediately (qn:256-295).
- Albums: every selected item of the album is added separately.
### 1.4 Shared media tabs (profile media: media / files / links / music / voice)
- SharedMediaLayout action mode: overflow (three dots, id 120) holds "Save to downloads", "Add to download queue" (id 111, icon msg_download_manager), "Copy link", "Copy", "Translate" (wy0:~875, ~1491). Same rule: eligible only, else "No download added."; select queue if several; (wy0:6416-6445).
- Full-screen shared media/files screen: overflow entry id 102 "Add to download queue" next to Save to downloads / Copy link / Copy / Translate (gw0:~1475, vv0:155-190). Leaves selection mode after.
- Filter icon (id 103, ic_filter_list) on that screen: All / Show downloaded / Show not downloaded (vv0:~290). Use it to pick only missing files before "select all/between". Which tabs show the icon: UNKNOWN (gw0:1150-1162 toggles it per tab).
### 1.5 Global search results (Downloads/files/media tabs)
- Search action mode has icon id 211 "Add to download queue" (pq0:1459), same eligibility/toasts/queue dialog (pq0:870-895).
### 1.6 Ways that do NOT exist
- No "Add by link", no share-sheet target, no "add whole chat/album" button. "Download All" (string DownloadAll) belongs only to the sticker-set "save files" dialog (Components/uv:724, r21:1341), NOT to the download manager.
- To add "everything": shared media -> select one -> scroll -> select another -> Select between -> Add to download queue (selection limit 1000, see spec 11).
- Auto download (section 7) downloads directly and does not put items into a queue.
### 1.7 Results, duplicates, toasts
Single add (n6 case 0, d.java, r6:27):
- already in THIS queue -> bulletin "This message already exists in the queue."
- queue already has 500 items -> "Error: download queue is full."
- success -> "This message add to download queue."; if only one queue exists, second line "To add an download queue, go to the download manager page."
- Note: after the error cases the code ALSO shows the success bulletin (bug; do not copy).
Multi add (n6 case 1, f5/k2.java:170-202):
- title "%1$d messages add to download queue." or "No download added." when 0 new;
- subtitle lines: "%1$d messages already exists in the queue." ; "Error: download queue is full." (when some failed to insert) ; the one-queue hint.
- Lottie contact_check bulletin when there is a subtitle, else plain.
- Multi add does not check the 500 limit.
- DB primary key is (chat,message): adding a message that sits in ANOTHER queue moves it (REPLACE).

## 2. Entry points to the screen
- Side/main menu item "Download Manager" (icon msg_download_manager, key "download_manager" in main_page_icons2, position 19; can be hidden/reordered in main-page icon settings; can also be placed as a chat-list action icon) (x60:5402, 5838; nk0:599).
- Tapping the foreground notification (action com.tmessages.opendownloadmanager, extras currentAccount, queue_id). LaunchActivity handler: UNKNOWN (not found).
- From queue list: tapping a queue.
- Opens the default queue (pref download_manager_default, 1) unless queue_id is given; unknown id falls back to 1 (m70 multiChatOnFragmentCreate).
- Chat-list "active downloads" button: setting "Show active downloads button" (pref main_page_show_downloads, default off, Dialogs settings; lv1:156) adds the official animated download-progress icon to the chat-list bar (x60:14382). It reflects ordinary Telegram downloads, not queues. Tap behaviour: UNKNOWN (official opens search > Downloads).

## 3. Queue screen (m70)
Top to bottom:
1. Action bar: back; avatar slot with custom download icon (custom avatar type 101) and title "Download Manager", no subtitle.
2. Action bar buttons: [queues icon ic_queue, id 1002] [three dots, id 1001] (plus the proxy button, multiChatAddProxyButton=true).
   Overflow in order: Start download queue (msg_start,1003); Stop download queue (msg_cancel,1004); Start all downloads (msg_start,1005); Stop all downloads (msg_cancel,1006); Delete downloaded (msg_delete,1007); Delete all (msg_delete_forever,1008); Queue setting (msg_settings,1009).
3. Info strip under the bar (36dp, one line, bold 14sp): "%1$s - %2$d downloads - %3$d downloaded" = queue name, item count, completed count (l9).
4. Message list: queued messages as chat bubbles. Order is by add time (query ORDER BY date ASC, then shown as a chat: newest added at the bottom). Each bubble gives the normal Telegram file cell: thumbnail, file name, size, circular download/cancel/open control, progress and "x of y" text. There is no custom row, no speed text, no per-item status label. No manual drag sorting of items.
5. Bottom bar (56dp, replaces the chat input; whole bar clickable, b7:278): 44dp round icon on the left + centred 12sp two-line text (j9):
   - empty: file icon, "Queue is empty. first add downloads to this queue.", disabled.
   - stopped: load icon (msg_round_load_m), "Click to start the download queue.\ndownloads size %1$s - downloaded size %2$s"
   - running, nothing active yet: cancel icon, "Loading…"
   - running: cancel icon (msg_round_cancel_m), "%1$d of %2$d - %3$d active downloads\n%4$s - %5$s of %6$s downloaded" = position of the shown item, total, active count, percent (2 digits + %), bytes done, item size. The shown item rotates among active ones every 3 s.
   Tap: start queue if stopped, stop it if running.
No floating button on this screen.
Empty state (centre): "No downloads here yet…\nTo add download to this list\nIn the chat page:\nClick on the message and select\n'Add to download queue'."

### 3.1 Menu actions
- Start download queue: only if count > 0; runs the service queue (ordered, limited by "simultaneous").
- Stop download queue: stops the service queue and cancels its active loads.
- Start all downloads: stops the queue run, then calls loadFile for EVERY item at once (priority 1, FileLoader's own limits), refreshes rows. (Uses the document only; photos need handling in our version.)
- Stop all downloads: stops queue run, cancels every item's load.
- Delete downloaded: confirm "Delete downloaded" / "Are you sure?" OK/Cancel -> removes from the queue every item whose file exists. Files are kept on disk (i70 default branch).
- Delete all: only if count>0; confirm "Delete all" -> stops, empties the queue, zeroes counters. Files kept (i70 case 0).
- Queue setting: section 5.

### 3.2 Gestures
- Tap bubble: normal chat behaviour (download/cancel that single file, open/play when done). A manual cancel of an active queue item makes the service drop to the next item.
- Long press: chat-style selection mode (menu items as in any chat message; plus spec 11).
- Swipe to reply: none expected (no input) — UNKNOWN.

### 3.3 Selection mode (m70 multiChatCreateActionModeIcons)
Count title, then icons in order: Select between (403, msg_check_between; hidden until 2+ selected), Start selected (1050, msg_start), Cancel selected (1051, msg_cancel), Forward (arrow icon with submenu: Forward / Forward without name (quote) / Special forward), Delete, three dots: Save to downloads, Copy, Translate message.
Long press on "Copy" or "Save to downloads" with exactly one selected opens a dialog showing / editing the file name (k70, md0.h).
- Start selected / Cancel selected: first stop the running queue, then load/cancel those items and leave selection. Exact scope: the loop runs over the whole message list, not only the selection (m70 menu 1050/1051) — verify on device; our version must act on the SELECTED ones.
- Delete (i9 + j70:292-345): dialog title "Delete download", "Are you sure?". If any selected item is downloaded two checkboxes: "Delete media" and "Delete only media". 
  none checked: remove from queue, keep files. "Delete media": delete files AND remove from queue. "Delete only media": delete files but keep items in the queue (rows go back to not-downloaded). Stops the running queue first.
  Deleting here never deletes the Telegram message.

## 4. Queue list screen (u70/s70, "Download queues")
- Bar: back, title "Download queues", info (i) button.
- List of queue rows (cell o3): name (16sp), under it "%1$d downloads", a default-queue badge on the default one, a settings gear button, and a trash button.
- Footer hint: "To see the downloads in the queue, click on the queue item.\n\nTo rearrange the items, tap and hold them, then move them up or down."
- Floating + button (msg_filled_plus, hides on scroll): creates a queue immediately, no name prompt: name "Queue N" (N = count+1), schedule off, 02:00-08:00, all days, simultaneous 1; scrolls to it. Silently nothing at 50 queues (u70:o).
- Tap row: open that queue (replaces the list screen).
- Long press + drag: reorder (column ordering). No swipe actions (t70 movement flags: up/down only).
- Gear: dialog titled with queue name: "Queue setting", "Set to default queue". For the current default queue the dialog is skipped and settings open directly.
- Trash: not for id 1. Confirm (title app name) "Are you sure to remove this queue?\nThis operation remove this queue downloads list." -> cancel its alarms, delete row; if it was default, default becomes 1; open screen of that queue closes (z20 case 7).
- Rename: only in queue settings ("Queue name"). The main queue's name is always the localized "Main queue" (r6:157/204).

## 5. Queue settings (p70/o70; title "Queue setting")
Rows in order:
1. Queue name (text input dialog; saves on OK).
2. separator
3. Schedule (switch). Following rows disabled while off (assumed from o70:44 isEnabled; verify).
4. Schedule day of week (multi-choice Saturday..Friday; value shows chosen days comma-joined; Save button).
5. Start time (time picker, 24h; title "Start time").
6. Stop time.
7. "Start WiFi when start download" (switch).
8. "Stop WiFi when stop download" (switch). Both request CHANGE_WIFI_STATE.
9. "Simultaneous downloads" number picker 1..5, button CHANGE, default 1.
10. separator
11. "Reset queue settings" (confirm "Are you sure?") -> schedule off, days all(127), 02:00, 08:00, wifi flags off, simultaneous 1 (name kept).
12. Only for non-main queues: "Get main queue settings" (confirm) -> copies the main queue's schedule, days, times, wifi/data flags, simultaneous.
Every change is saved at once: cancel old alarms, write row, set new alarms (p70:270). On Android 12+ without exact-alarm permission the system permission page is opened and alarms are not set.
start_data/stop_data columns exist but have no UI.

## 6. Scheduling (r6:36, 283; DownloadManagerReceiver; l6:440-490)
- For a queue with schedule on: two exact allow-while-idle alarms (type RTC_WAKEUP=0), request code = queue id, broadcast to DownloadManagerReceiver with actions "startQueue<id>" and "stopQueue<id>", extra trigger_time; next occurrence today or tomorrow. Times stored as minutes after midnight.
- Receiver: re-arms same alarm +24h, then startService(GraphDownloadManagerService, action, queue_id).
- Start: only if today's day bit is set (Saturday=1, Sunday=2, Monday=4, ... Friday=64); optionally setWifiEnabled(true); start queue.
- Stop: same day check; stop queue; optionally setWifiEnabled(false).
- Telegraph does not re-arm alarms after reboot and uses startService from background (can fail on Android 8+). setWifiEnabled is a no-op on Android 10+. Our version: re-arm on boot/app start, startForegroundService, and hide or replace WiFi switches on Android 10+.

## 7. Engine (GraphDownloadManagerService, a started+bound Service; one instance, several queues at once)
- Started when the queue screen resumes, or by an alarm. State in memory: per running queue {name, limit, pending message list, active items}.
- Start: loads queue messages from DB (async), downloads newest-added first; keeps up to "simultaneous" (1..5) active; skips items whose file exists; photos load the closest preview size; documents loadFile priority 1 with the message as parent.
- Listens: fileLoaded, fileLoadFailed, fileLoadProgressChanged (both the file and http variants). Any finish or failure removes the item and starts the next pending one. Failed items are NOT retried until the queue is restarted; they stay in the list.
- Nothing left and no active: queue stops, long toast "Downloading '%1$s' completed."
- Manual stop: cancelLoadFile all active, toast "Downloading '%1$s' stopped."
- Settings change while running: name and limit update live (N4). Queue deleted: stopped (O4).
- Pause = stop; resume = start again, FileLoader continues partial files. Items added while running are not picked up until restart.
- Account switch: cancels nothing explicitly; resets indices and reloads the same queue ids from the new account DB (service didReceivedNotification).
- Network change / app kill / reboot: no special handling; running state is not persisted, onStartCommand with null intent does nothing. (FileLoader itself resumes on reconnect.)
- Never calls stopSelf.

## 8. Notification
- One per running queue, id queueId+1000; the first is the foreground one (foregroundServiceType dataSync); if it ends, another takes over. Channel: the app's shared "other" channel. Ongoing, no sound.
- Icon stat_sys_download; subtext "Download Manager - <queue name>"; no title.
- Text "(%1$d) - %2$d of %3$d - %4$s - %5$s of %6$s downloaded" = active count, shown item position, total, percent, bytes, size; determinate progress bar 0..100 of shown item. Before first item: "Loading…" indeterminate. Rotates every 3 s among active items.
- No action buttons. Tap: open the manager.

## 9. Storage
- App DB table download_manager_queue(id, name, ordering, schedule, start_time=120, stop_time=480, start_wifi, stop_wifi, start_data, stop_data, day_of_week=127, simultaneous=1); row 1 inserted at creation (pd.java).
- Account messages DB table download_manager_messages(mid, uid, queue_id, date(added), data(serialized Message), text, PRIMARY KEY(uid,mid)).
- Pref download_manager_default (int, 1).
- Backup/restore: settings backup has items "Download Manager Queues Name" (file 8.backup = JSON of the queue table) and "Download Manager Queues Messages" (message rows) (c1.java:203, r6:114/295, TelegraphSettingsActivity:121/569). Restore replaces the queue table.

## 10. Related settings
| Setting | Where | pref / default | Effect |
|---|---|---|---|
| Boost Download Speed: Off / Fast / Ultra (slider) with warning "If the internet connection is slow, Ultra boost can cause issues..." | Telegraph settings (tv1 cell; search row boostDownloadSpeed) | boost_download_speed 0/1/2 | chunk/parallel requests: Off 128KB x4, Fast 512KB x8, Ultra 1MB x12 (FileLoadOperation:1908). Applies to all downloads |
| Auto download favorites (multi-choice: photos, voice, video, files, music, GIF, round) | Telegraph chat settings (dv1:284) | fav_download_mask 0 | chats marked favourite auto-download these types in addition to global rules (DownloadController:167,935-952) |
| Auto download this chat media (same choices) | per-chat "Chat settings" page (ou1/nu1; from chat menu or chat-list action) | per-dialog mask | that chat auto-downloads these types |
| Download next photo ("Ensure that the next photo is downloaded when viewing a photo.") | chat settings (dv1:468) | download_next_photo false | photo viewer preloads neighbour (PhotoViewer:4945) |
| Don't download next music | chat settings (dv1:492), also a checkbox in the player menu (Components/com9:101, j7:1829) | dont_download_next_music false | player does not prefetch next track; does not auto-advance to a missing one (MediaController:4867,7450) |
| Show active downloads button | dialogs settings | main_page_show_downloads false | section 2 |
| Menu/icon order: message menu, multi-select bar, main-page icons | Telegraph settings item screens (nk0) | DB tables | show/hide/reorder the download entries |

## Hooks in official source (app/TMessagesProj/src/main/java/org/telegram; existence checked with rg)
- ui/ChatActivity: createActionMode (10948), addToSelectedMessages (20318), updateActionModeTitle (20683), clearSelectionMode (36455), fillMessageMenu (called 32618), processSelectedOption (34990), OPTION_* constants (~1253). Queue screen: subclass or a ChatActivity mode fed from our table.
- ui/Components/SharedMediaLayout: onActionBarItemClick (5084), onItemLongClick (7507), selection code (~2193).
- ui/Components/SearchViewPager.onActionBarItemClick (937); ui/Components/SearchDownloadsContainer (50).
- ui/DialogsActivity: downloadsItem / downloadProgressIcon (506-507, 3198); ui/DownloadProgressIcon.
- ui/LaunchActivity: intent actions (~2945) for the notification tap.
- messenger/DownloadController: canDownloadMedia (609), canDownloadMediaInternal (688), startDownloadFile (1442), onDownloadFail (1550).
- messenger/FileLoader: loadFile(Document,...) (807), cancelLoadFile (549), changePriority (649).
- messenger/FileLoadOperation.updateParams (301) for speed boost.
- messenger/NotificationCenter: fileLoadProgressChanged/fileLoaded/fileLoadFailed (182-184).
- messenger/MessageObject.checkMediaExistance (12309); messenger/MessagesStorage schema (699) for the new table; messenger/MediaController.saveFilesFromMessages (5991).
- messenger/NotificationsController.OTHER_NOTIFICATIONS_CHANNEL (107).

## Acceptance tests
1. Long-press a not-downloaded video -> "Add to download queue" -> bulletin "This message add to download queue." + hint line when only one queue.
2. Repeat on the same video -> "This message already exists in the queue."
3. Long-press a text message -> adding is not offered (or adds nothing). Long-press an already downloaded file -> not addable.
4. Select 5 messages (3 new files, 1 text, 1 already queued) -> add -> "3 messages add to download queue." + "1 messages already exists in the queue."; selection closes.
5. Select only text messages -> no download entry (or "No download added.").
6. Create a second queue, add again -> "Select queue" dialog lists "Main queue" and "Queue 2".
7. Profile > Files > select several > three dots > Add to download queue -> same bulletins; items appear in the queue.
8. Global search > files > select > download-manager icon -> items added.
9. Open Download Manager from the main menu -> default queue; top strip shows "Main queue - N downloads - M downloaded"; items are message bubbles.
10. Empty queue -> empty text; bottom bar disabled.
11. Tap bottom bar -> running; text shows "i of N - 1 active downloads ..."; notification "Download Manager - Main queue" with progress. Tap again -> stops, toast "Downloading 'Main queue' stopped."
12. Set simultaneous 3 -> up to 3 files load together; notification shows (3).
13. Let a queue finish -> toast "Downloading 'Main queue' completed.", notification gone, strip count = N.
14. Turn network off and on during run -> loading resumes. Kill app -> queue is stopped, items intact, start again continues partial files.
15. Start all downloads -> every item starts; Stop all -> all cancel.
16. Delete downloaded -> only finished rows disappear, files still in storage.
17. Select a downloaded item > Delete > "Delete only media" -> row stays, shows download arrow; "Delete media" -> row gone and file gone; no checkbox -> row gone, file kept. Original chat message still exists in all cases.
18. Select between in the queue: select items 2 and 6 -> Select between -> 2..6 selected -> Forward.
19. Queue list: + creates "Queue N"; drag reorders and survives restart; gear > Set to default moves badge and the manager opens that queue; trash removes queue (main queue cannot be removed).
20. Queue settings: rename; schedule start 1 minute ahead with today checked, app in background -> queue starts; stop time stops it; uncheck today -> nothing.
21. Reset queue settings restores 02:00/08:00/1; "Get main queue settings" copies main values.
22. Boost Off/Fast/Ultra selectable; a large download is faster on Ultra.
23. Mark chat favourite and set Auto download favorites = files -> new file in that chat downloads by itself; per-chat "Auto download media" does the same for one chat.
24. Backup settings with queue items, wipe data, restore -> queues and their messages return.
25. Delete or switch account while running -> no crash; queues of other account show its own items.
